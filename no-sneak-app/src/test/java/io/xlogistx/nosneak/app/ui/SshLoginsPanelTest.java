package io.xlogistx.nosneak.app.ui;

import com.formdev.flatlaf.FlatLaf;
import io.xlogistx.nosneak.app.NSAppUtil;
import io.xlogistx.nosneak.app.NoSneakMain;
import io.xlogistx.nosneak.app.NoSneakStore;
import io.xlogistx.opsec.OPSecUtil;
import io.xlogistx.nosneak.app.ui.ssh.SshLauncher;
import io.xlogistx.nosneak.app.ui.ssh.SshLoginModel;
import io.xlogistx.nosneak.app.ui.utility.AppContext;
import io.xlogistx.nosneak.app.ui.utility.Session;
import io.xlogistx.shiro.ds.ShiroDSDomainSecurityManager;
import org.apache.sshd.common.NamedResource;
import org.apache.sshd.common.config.keys.PublicKeyEntry;
import org.apache.sshd.common.config.keys.writer.openssh.OpenSSHKeyPairResourceWriter;
import org.apache.sshd.common.util.security.SecurityUtils;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.zoxweb.shared.crypto.CryptoConst;
import org.zoxweb.shared.io.BytesArray;
import org.zoxweb.shared.security.AccessSecurityException;
import org.zoxweb.shared.security.CredentialInfo;
import org.zoxweb.shared.security.SubjectCredential;
import org.zoxweb.shared.session.SessionActionResult;

import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.security.KeyPair;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

/**
 * <b>The SSH Logins page</b> (2026-12-02, step 3 of the SSH control plan), on a real encrypted
 * store and a recording SSH client, so no window opens and nothing leaves the machine. A login
 * is stored per subject with its secret sealed and left out of the list; a password login, a
 * generated key pair and an imported key file are saved; <b>Connect</b> hands the picked login
 * to the picked host, whatever host it is, and shows a refusal as it came; <b>Publish key</b>
 * types one line into the picked session after the confirmation; Open SSH on a scanned host
 * offers the logins or the Connect dialog; a sign out empties the page. With
 * {@code -Drender.dir} (or {@code RENDER_DIR}) the page is painted in each theme.
 */
class SshLoginsPanelTest {

    private static final String OPERATOR = "operator.local", OPERATOR_PWD = "Operat0r-pass!";
    private static final String OTHER = "other.local", OTHER_PWD = "0ther-Pass!!";
    private static ShiroDSDomainSecurityManager dsm;
    private static File dir;

    @BeforeAll
    static void createStore() throws Exception {
        System.setProperty("java.awt.headless", "true");
        FlatLaf.registerCustomDefaultsSource("themes");
        dir = new File("target/no-sneak-setup-test/" + UUID.randomUUID().toString().substring(0, 8)).getAbsoluteFile();
        assertTrue(dir.mkdirs() || dir.isDirectory(), "cannot create " + dir);
        dsm = NoSneakStore.create(dir.getPath(), "V4ult-pass!".toCharArray(),
                new NoSneakStore.FirstRun(OPERATOR, OPERATOR_PWD.toCharArray(), "", null, null));
        new Session(dsm).registerUsernamePassword(OTHER, OTHER_PWD.toCharArray());
    }

    @AfterAll
    static void closeStore() {
        if (dsm != null) dsm.getDataStore().close();
    }

    /** Records what a connection was handed; refuses the login name in {@code refuse}. */
    static final class LoginController extends ScriptsPanelTest.FakeController {
        final List<String> connects = java.util.Collections.synchronizedList(new ArrayList<>());
        String refuse;
        /** A host that refuses every login. */
        String refuseHost;
        int dialogs;

        private synchronized CompletableFuture<SessionActionResult> answer(String host, int port, String subject) {
            boolean ok = !subject.equals(refuse) && !host.equals(refuseHost);
            String id = ok ? "s" + (open.size() + 1) : null;
            if (ok) add(id, host, port, subject);
            return CompletableFuture.completedFuture(new SessionActionResult() {
                public String sessionId() {
                    return id;
                }

                public boolean success() {
                    return ok;
                }

                public String message() {
                    return ok ? "Connected" : "Login failed: Permission denied";
                }

                public Throwable error() {
                    return null;
                }
            });
        }

        @Override
        public void open(String host, int port, String subject) {
            dialogs++;
            connects.add("dialog " + host + ":" + port);
        }

        @Override
        public CompletableFuture<SessionActionResult> connect(String host, int port, String subject, char[] password) {
            connects.add("password " + subject + "@" + host + ":" + port + " " + new String(password));
            return answer(host, port, subject);
        }

        @Override
        public CompletableFuture<SessionActionResult> connect(String host, int port, String subject, BytesArray privateKey, char[] passphrase) {
            try {
                byte[] pem = privateKey.toInputStream().readAllBytes();
                KeyPair kp = SecurityUtils.getKeyPairResourceParser().loadKeyPairs(null, NamedResource.ofName("k"), null,
                        new ByteArrayInputStream(pem)).iterator().next();
                connects.add("key " + subject + "@" + host + ":" + port + " " + PublicKeyEntry.toString(kp.getPublic()));
            } catch (Exception e) {
                connects.add("key unreadable " + e);
            }
            return answer(host, port, subject);
        }
    }

    @Test
    void aLoginIsSealedPerSubjectAndTheListCarriesNoSecret() throws Exception {
        Session s = new Session(dsm);
        assertTrue(s.getAllSubjectCredentials().isEmpty(), "signed out: nothing");
        s.loginUsernamePassword(OTHER, OTHER_PWD.toCharArray());
        String guid;
        try {
            SubjectCredential sc = new SubjectCredential();
            sc.setName("theirs");
            sc.setSubjectID("admin");
            sc.setCredentialType(CredentialInfo.Type.PASSWORD);
            sc.setSecret("s3cret-of-other".getBytes(StandardCharsets.UTF_8));
            SubjectCredential saved = s.saveSubjectCredential(sc);
            guid = saved.getGUID();
            assertNotNull(guid);
            assertEquals(s.getSubjectGUID(), saved.getSubjectGUID());

            List<SubjectCredential> list = s.getAllSubjectCredentials();
            assertEquals(1, list.size());
            assertEquals("theirs", list.getFirst().getName());
            assertEquals("admin", list.getFirst().getSubjectID());
            byte[] listed = list.getFirst().getSecret();
            assertTrue(listed == null || listed.length == 0, "the list reads no secret");
            assertThrows(AccessSecurityException.class, () -> s.saveSubjectCredential(list.getFirst()),
                    "a listed row is not saved over the stored secret");

            SubjectCredential whole = s.getSubjectCredential(guid);
            assertEquals("s3cret-of-other", new String(whole.getSecret(), StandardCharsets.UTF_8), "opened for its owner");
            assertEquals(org.zoxweb.shared.security.SecConst.SecStatus.ACTIVE, whole.getCredentialStatus(), "a saved login is active");
            assertEquals(org.zoxweb.shared.security.SecConst.SecStatus.ACTIVE, list.getFirst().getCredentialStatus(), "and the list reads the status");
        } finally {
            s.logout();
        }
        assertNull(s.getSubjectCredential(guid), "signed out: not readable");
        Session operator = new Session(dsm);
        operator.loginUsernamePassword(OPERATOR, OPERATOR_PWD.toCharArray());
        try {
            assertNull(operator.getSubjectCredential(guid), "another subject's login is not the operator's");
            for (SubjectCredential sc : operator.getAllSubjectCredentials()) assertNotEquals("theirs", sc.getName());
        } finally {
            operator.logout();
        }
    }

    @Test
    void thePageKeepsLoginsAndConnectsThePickedOneToThePickedHost() throws Exception {
        AppContext ctx = new AppContext(dsm);
        ctx.session().loginUsernamePassword(OPERATOR, OPERATOR_PWD.toCharArray());
        try {
            for (NSAppUtil.Theme theme : NSAppUtil.Theme.values()) {
                String tag = theme.name().toLowerCase();
                for (SubjectCredential old : ctx.session().getAllSubjectCredentials()) ctx.session().deleteSubjectCredential(old);
                LoginController controller = new LoginController();
                SshLauncher launcher = new SshLauncher(ctx.session(), controller);
                List<String> asked = new ArrayList<>();
                SshLoginsPanel panel = onEDT(() -> {
                    NoSneakMain.installLookAndFeel(theme);
                    ctx.session().removeListeners();
                    SshLoginsPanel p = new SshLoginsPanel(ctx, controller, launcher);
                    p.confirm = (title, question) -> {
                        asked.add(title + "|" + question);
                        return true;
                    };
                    p.showPage();
                    return p;
                });
                JButton connect = find(panel, NSAppUtil.SshLoginsPage.CONNECT.getName());
                JButton publish = find(panel, NSAppUtil.SshLoginsPage.PUBLISH.getName());
                JTextField host = find(panel, NSAppUtil.SshLoginsPage.HOST.getName());
                JTextField port = find(panel, NSAppUtil.SshLoginsPage.PORT.getName());
                JLabel count = find(panel, NSAppUtil.SshLoginsPage.COUNT.getName());
                await(() -> NSAppUtil.SshLoginsPage.EMPTY.getDisplayName().equals(count.getText()), "the empty list");
                assertFalse(connect.isEnabled(), "no login selected");
                render(panel, "logins-empty-" + tag + ".png");

                // a password login: refused without a password, then saved
                onEDT(() -> {
                    panel.openEditor("PASSWORD", null);
                    this.<JTextField>find(panel, NSAppUtil.SshLoginEditor.LABEL_FIELD.getName()).setText("lab router");
                    this.<JTextField>find(panel, NSAppUtil.SshLoginEditor.LOGIN_FIELD.getName()).setText("admin");
                    panel.saveEditor();
                    return null;
                });
                assertEquals(0, ctx.session().getAllSubjectCredentials().size(), "no password, no save");
                render(panel, "logins-editor-" + tag + ".png");
                onEDT(() -> {
                    this.<JPasswordField>find(panel, NSAppUtil.SshLoginEditor.PASSWORD_FIELD.getName()).setText("r0uter-pass");
                    panel.saveEditor();
                    return null;
                });
                await(() -> panel.loginCount() == 1, "the password login is listed");

                // a generated key pair
                onEDT(() -> {
                    panel.openEditor("KEY", null);
                    this.<JTextField>find(panel, NSAppUtil.SshLoginEditor.LABEL_FIELD.getName()).setText("deploy key");
                    this.<JTextField>find(panel, NSAppUtil.SshLoginEditor.LOGIN_FIELD.getName()).setText("root");
                    panel.saveEditor();
                    return null;
                });
                await(() -> panel.loginCount() == 2, "the key login is listed");
                await(() -> panel.selectedRow() != null && "deploy key".equals(panel.selectedRow().label()), "and selected");
                SshLoginModel.Row keyRow = panel.selectedRow();
                assertEquals("EdDSA:Ed25519", keyRow.algorithm(), "Ed25519 is the first key type offered");
                byte[] rowSecret = keyRow.login().getSecret();
                assertTrue(rowSecret == null || rowSecret.length == 0, "the page's rows hold no private key");
                String keyLine = OPSecUtil.singleton().toSSHPublicKeyLine(keyRow.login(), null);
                JTextArea shown = find(panel, NSAppUtil.SshLoginsPage.PUBLIC_KEY.getName());
                assertEquals(keyLine + " nosneak-deploy-key", shown.getText());
                render(panel, "logins-key-" + tag + ".png");

                // an existing key file
                KeyPair existing = SecurityUtils.getKeyPairResourceParser().loadKeyPairs(null, NamedResource.ofName("k"), null,
                        new ByteArrayInputStream(OPSecUtil.singleton().toPKCS8PEM(fresh(CryptoConst.PKInfo.EC_256)))).iterator().next();
                File keyFile = new File(dir, "id_ecdsa_" + tag);
                try (FileOutputStream out = new FileOutputStream(keyFile)) {
                    OpenSSHKeyPairResourceWriter.INSTANCE.writePrivateKey(existing, "test", null, out);
                }
                onEDT(() -> {
                    panel.importKeyFile(keyFile);
                    this.<JTextField>find(panel, NSAppUtil.SshLoginEditor.LOGIN_FIELD.getName()).setText("ops");
                    panel.saveEditor();
                    return null;
                });
                await(() -> panel.loginCount() == 3, "the imported key is listed");
                await(() -> panel.selectedRow() != null && keyFile.getName().equals(panel.selectedRow().label()), "under its file name");
                assertEquals("EC:secp256r1", panel.selectedRow().algorithm());
                assertEquals(PublicKeyEntry.toString(existing.getPublic()), OPSecUtil.singleton().toSSHPublicKeyLine(panel.selectedRow().login(), null));

                // Connect: the password login to one host
                onEDT(() -> {
                    panel.selectByLabel("lab router");
                    panel.connectSelected();
                    return null;
                });
                assertTrue(panel.statusText().contains("host"), "no host typed: " + panel.statusText());
                assertTrue(controller.connects.isEmpty());
                onEDT(() -> {
                    host.setText("10.0.0.5");
                    panel.connectSelected();
                    return null;
                });
                await(() -> panel.statusText().equals("Connected to admin@10.0.0.5:22."), "the connection is reported");
                assertEquals(List.of("password admin@10.0.0.5:22 r0uter-pass"), controller.connects);

                // the same login to another host and port: nothing ties a login to a host
                controller.connects.clear();
                onEDT(() -> {
                    host.setText("192.168.1.9");
                    port.setText("2222");
                    panel.connectSelected();
                    return null;
                });
                await(() -> panel.statusText().equals("Connected to admin@192.168.1.9:2222."), "the second host");
                assertEquals(List.of("password admin@192.168.1.9:2222 r0uter-pass"), controller.connects);

                // the key login: JSSH is handed a private key it reads as this very key; a refusal is shown as it came
                controller.connects.clear();
                controller.refuse = "root";
                onEDT(() -> {
                    panel.selectByLabel("deploy key");
                    panel.connectSelected();
                    return null;
                });
                await(() -> panel.statusText().equals("root@192.168.1.9:2222: Login failed: Permission denied"), "the refusal is reported");
                assertEquals(List.of("key root@192.168.1.9:2222 " + keyLine), controller.connects, "one try, no second login");

                // Publish key to an open session: one confirmation, one line, the key's own
                controller.calls.clear();
                assertTrue(publish.isEnabled(), "a key login and an open session");
                onEDT(() -> {
                    panel.publishSelected();
                    return null;
                });
                await(() -> panel.statusText().startsWith("Public key of \"deploy key\" sent to"), "the publish is reported");
                assertEquals(1, asked.size());
                assertTrue(asked.getFirst().startsWith(NSAppUtil.SshLoginsPage.PUBLISH_DIALOG.getDisplayName() + "|Add the public key of \"deploy key\""), asked.getFirst());
                assertEquals(1, controller.calls.size());
                JComboBox<?> sessions = find(panel, NSAppUtil.SshLoginsPage.SESSION.getName());
                String sessionId = ((org.zoxweb.shared.session.SessionInfo) sessions.getSelectedItem()).sessionId();
                assertEquals("run " + sessionId + " " + SshLoginModel.publishScript(keyLine + " nosneak-deploy-key"), controller.calls.getFirst());
                render(panel, "logins-published-" + tag + ".png");
                onEDT(() -> {
                    panel.selectByLabel("lab router");
                    return null;
                });
                assertFalse(publish.isEnabled(), "a password login has no key to publish");

                // an edit keeps the secret: label and login change, the stored password is the same
                onEDT(() -> {
                    panel.openEditor("EDIT", panel.selectedRow());
                    this.<JTextField>find(panel, NSAppUtil.SshLoginEditor.LABEL_FIELD.getName()).setText("core router");
                    panel.saveEditor();
                    return null;
                });
                await(() -> panel.selectedRow() != null && "core router".equals(panel.selectedRow().label()), "the label changed");
                assertEquals(3, ctx.session().getAllSubjectCredentials().size(), "an edit does not duplicate the row");
                assertEquals("r0uter-pass", new String(ctx.session().getSubjectCredential(panel.selectedRow().login().getGUID()).getSecret(), StandardCharsets.UTF_8));

                // Open SSH on a scanned host: the logins are offered; the pick connects, "by hand" opens the dialog
                controller.connects.clear();
                controller.refuse = null;
                List<String> offered = new ArrayList<>();
                launcher.chooser = (endpoint, rows) -> {
                    offered.add(endpoint + " " + rows.stream().map(SshLoginModel.Row::label).toList());
                    return rows.getFirst();
                };
                onEDT(() -> {
                    launcher.open(panel, "10.9.9.9", 22);
                    return null;
                });
                await(() -> controller.connects.size() == 1, "the picked login connects");
                assertEquals(List.of("10.9.9.9:22 [core router, deploy key, " + keyFile.getName() + "]"), offered);
                assertEquals("password admin@10.9.9.9:22 r0uter-pass", controller.connects.getFirst());
                launcher.chooser = (endpoint, rows) -> SshLauncher.BY_HAND;
                onEDT(() -> {
                    launcher.open(panel, "10.9.9.9", 22);
                    return null;
                });
                await(() -> controller.dialogs == 1, "by hand: the Connect dialog");
                launcher.chooser = (endpoint, rows) -> null;
                onEDT(() -> {
                    launcher.open(panel, "10.9.9.9", 22);
                    return null;
                });
                Thread.sleep(300);
                assertEquals(2, controller.connects.size(), "cancelled: nothing more");
            }

            // sign out: nothing of the subject stays on the page
            LoginController controller = new LoginController();
            SshLoginsPanel panel = onEDT(() -> {
                ctx.session().removeListeners();
                SshLoginsPanel p = new SshLoginsPanel(ctx, controller, new SshLauncher(ctx.session(), controller));
                p.showPage();
                return p;
            });
            await(() -> panel.loginCount() == 3, "the logins are loaded");
            ctx.session().logout();
            await(() -> panel.loginCount() == 0, "signed out: the table is empty");
            assertEquals("", panel.statusText());

            // a subject with no login: Open SSH is the Connect dialog, as before
            SshLauncher launcher = new SshLauncher(ctx.session(), controller);
            onEDT(() -> {
                launcher.open(panel, "10.0.0.7", 22);
                return null;
            });
            await(() -> controller.dialogs == 1, "no login: the dialog");
        } finally {
            if (ctx.session().isAuthenticated()) ctx.session().logout();
        }
    }

    private static SubjectCredential fresh(CryptoConst.PKInfo type) throws Exception {
        SubjectCredential sc = new SubjectCredential();
        OPSecUtil.singleton().generateKeyPairInto(sc, type);
        return sc;
    }

    private static void render(JComponent c, String file) throws Exception {
        String out = System.getProperty("render.dir", System.getenv("RENDER_DIR"));
        if (out == null) return;
        onEDT(() -> {
            c.setSize(Integer.getInteger("render.width", 1100), 700);
            layoutAll(c);
            layoutAll(c);
            BufferedImage img = new BufferedImage(c.getWidth(), c.getHeight(), BufferedImage.TYPE_INT_RGB);
            Graphics2D g = img.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            c.paint(g);
            g.dispose();
            ImageIO.write(img, "png", new File(out, file));
            return null;
        });
    }

    private static void layoutAll(Component c) {
        c.invalidate();
        if (c instanceof Container k) {
            for (Component child : k.getComponents()) layoutAll(child);
            k.doLayout();
            for (Component child : k.getComponents()) layoutAll(child);
        }
    }

    private static void await(Callable<Boolean> condition, String what) throws Exception {
        long deadline = System.currentTimeMillis() + 15_000;
        while (System.currentTimeMillis() < deadline) {
            if (Boolean.TRUE.equals(onEDT(condition))) return;
            Thread.sleep(50);
        }
        fail("timed out: " + what);
    }

    @SuppressWarnings("unchecked")
    private <T extends Component> T find(Container root, String name) {
        for (Component c : root.getComponents()) {
            if (name.equals(c.getName())) return (T) c;
            if (c instanceof Container k) {
                T hit = find(k, name);
                if (hit != null) return hit;
            }
        }
        return null;
    }

    private static <T> T onEDT(Callable<T> work) throws Exception {
        AtomicReference<T> out = new AtomicReference<>();
        AtomicReference<Exception> failure = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            try {
                out.set(work.call());
            } catch (Exception e) {
                failure.set(e);
            }
        });
        if (failure.get() != null) throw failure.get();
        return out.get();
    }
}
