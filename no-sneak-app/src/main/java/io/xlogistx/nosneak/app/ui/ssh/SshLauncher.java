package io.xlogistx.nosneak.app.ui.ssh;

import io.xlogistx.opsec.OPSecUtil;
import io.xlogistx.gui.BackgroundTask;
import io.xlogistx.jssh.control.SSHClientController;
import io.xlogistx.nosneak.app.NSAppUtil;
import io.xlogistx.nosneak.app.NSAppUtil.SshLoginsText;
import io.xlogistx.nosneak.app.ui.utility.Session;
import org.zoxweb.shared.io.BytesArray;
import org.zoxweb.shared.security.CredentialInfo;
import org.zoxweb.shared.security.SubjectCredential;
import org.zoxweb.shared.session.SessionActionResult;

import javax.swing.*;
import java.awt.*;
import java.nio.ByteBuffer;
import java.nio.CharBuffer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;

/**
 * Opens an SSH session in JSSH with one of the subject's stored logins (2026-12-02, step 3 of
 * the SSH control plan). Two ways in: {@link #connect}, for a login and a host the subject
 * picked on the SSH Logins page, and {@link #open}, for a host of a scan result — the subject
 * is shown their logins and picks one, or chooses to type the login in JSSH as before.
 * <p>
 * <b>A login is tied to no host.</b> Nothing here remembers which login went with which host,
 * and nothing tries a second login when one is refused: one pick, one connection, and the
 * host's answer is reported as it came.
 * <p>
 * The secret is read from the store at the moment of the connection, handed to JSSH (which
 * copies it before {@code connect} returns) and wiped here straight after.
 */
public final class SshLauncher {

    /** What the chooser returns for "type the login in the SSH client". */
    public static final SshLoginModel.Row BY_HAND = new SshLoginModel.Row(null, "", "", false, "", "");

    private final Session session;
    private final SSHClientController controller;

    /**
     * Asks which login to use for a host: ({@code host:port}, the subject's logins) → the row
     * picked, {@link #BY_HAND}, or null for no connection. A field so a test can answer.
     */
    public BiFunction<String, List<SshLoginModel.Row>, SshLoginModel.Row> chooser;
    /** Shows a refused login: (parent, message). A field so a test can record it. */
    public BiConsumer<Component, String> report = (parent, message) -> JOptionPane.showMessageDialog(parent, message,
            NSAppUtil.HostDetail.SSH_FAILED_DIALOG.getDisplayName(), JOptionPane.WARNING_MESSAGE);

    public SshLauncher(Session session, SSHClientController controller) {
        this.session = session;
        this.controller = controller;
    }

    /**
     * Open SSH on a scanned host. With no stored login the Connect dialog opens filled with the
     * host and the port, as before. With some, the subject picks one of them or the dialog.
     */
    public void open(Component parent, String host, int port) {
        BackgroundTask.run(parent, null,
                () -> SshLoginModel.rows(session.getAllSubjectCredentials()),
                rows -> {
                    if (rows.isEmpty()) {
                        controller.open(host, port, null);
                        return;
                    }
                    SshLoginModel.Row pick = (chooser != null ? chooser : defaultChooser(parent)).apply(host + ":" + port, rows);
                    if (pick == null) return;
                    if (pick == BY_HAND) {
                        controller.open(host, port, null);
                        return;
                    }
                    BackgroundTask.run(parent, null,
                            () -> connect(pick.login().getGUID(), host, port),
                            result -> {
                                if (!result.success()) report.accept(parent, failure(pick.loginName(), host, port, result));
                            });
                });
    }

    private static BiFunction<String, List<SshLoginModel.Row>, SshLoginModel.Row> defaultChooser(Component parent) {
        return (endpoint, rows) -> {
            List<String> options = new ArrayList<>();
            for (SshLoginModel.Row r : rows) options.add(r.summary());
            options.add(NSAppUtil.HostDetail.SSH_BY_HAND.getDisplayName());
            Object picked = JOptionPane.showInputDialog(parent,
                    NSAppUtil.HostDetail.SSH_CHOOSE_TEXT.getDisplayName() + " " + endpoint,
                    NSAppUtil.HostDetail.SSH_CHOOSE_DIALOG.getDisplayName(), JOptionPane.QUESTION_MESSAGE,
                    null, options.toArray(), options.getFirst());
            if (picked == null) return null;
            int i = options.indexOf(picked);
            return i == rows.size() ? BY_HAND : rows.get(i);
        };
    }

    public static String failure(String loginName, String host, int port, SessionActionResult result) {
        String why = result == null || result.message() == null ? SshLoginsText.NO_REASON.getDisplayName() : result.message();
        return NSAppUtil.text(SshLoginsText.FAILURE, SshLoginModel.endpoint(loginName, host, port), why);
    }

    /**
     * Connects to {@code host:port} with the stored login {@code guid} and waits for the
     * outcome. <b>Blocking</b>: call it off the event thread. The result is JSSH's own, success
     * or failure; a login that is gone, or a signed-out subject, is a failure with the reason.
     */
    public SessionActionResult connect(String guid, String host, int port) {
        SubjectCredential login = session.getSubjectCredential(guid);
        if (login == null) return failed(SshLoginsText.LOGIN_GONE.getDisplayName());
        byte[] secret = login.getSecret();
        if (secret == null || secret.length == 0) return failed(SshLoginsText.NO_SECRET.getDisplayName());
        CompletableFuture<SessionActionResult> pending;
        try {
            if (login.getCredentialType() == CredentialInfo.Type.PASSWORD) {
                CharBuffer chars = StandardCharsets.UTF_8.decode(ByteBuffer.wrap(secret));
                char[] password = new char[chars.remaining()];
                chars.get(password);
                try {
                    pending = controller.connect(host, port, login.getSubjectID(), password);
                } finally {
                    Arrays.fill(password, '\0');
                    if (chars.hasArray()) Arrays.fill(chars.array(), '\0');
                }
            } else {
                byte[] pem = OPSecUtil.singleton().toPKCS8PEM(login);
                try {
                    pending = controller.connect(host, port, login.getSubjectID(), new BytesArray(pem), null);
                } finally {
                    Arrays.fill(pem, (byte) 0);
                }
            }
        } catch (RuntimeException e) {
            return failed(String.valueOf(e.getMessage()));
        } finally {
            Arrays.fill(secret, (byte) 0);
        }
        try {
            SessionActionResult result = pending.get();
            return result != null ? result : failed(SshLoginsText.NO_ANSWER.getDisplayName());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return failed(SshLoginsText.INTERRUPTED.getDisplayName());
        } catch (java.util.concurrent.ExecutionException e) {
            return failed(String.valueOf(e.getCause() != null ? e.getCause().getMessage() : e.getMessage()));
        }
    }

    private static SessionActionResult failed(String message) {
        return new SessionActionResult() {
            @Override
            public String sessionId() {
                return null;
            }

            @Override
            public boolean success() {
                return false;
            }

            @Override
            public String message() {
                return message;
            }

            @Override
            public Throwable error() {
                return null;
            }
        };
    }
}
