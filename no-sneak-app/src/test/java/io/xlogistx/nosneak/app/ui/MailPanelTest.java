package io.xlogistx.nosneak.app.ui;

import com.formdev.flatlaf.FlatLaf;
import io.xlogistx.common.smtp.SMTPMessage;
import io.xlogistx.nosneak.app.NSAppUtil;
import io.xlogistx.nosneak.app.NoSneakMain;
import io.xlogistx.nosneak.app.NoSneakStore;
import io.xlogistx.nosneak.app.ui.mail.MailSendForm;
import io.xlogistx.nosneak.app.ui.mail.MailSender;
import io.xlogistx.nosneak.app.ui.utility.AppContext;
import io.xlogistx.nosneak.app.ui.utility.Session;
import io.xlogistx.shared.data.SMTPConfig;
import io.xlogistx.shiro.ds.ShiroDSDomainSecurityManager;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.zoxweb.shared.security.AccessSecurityException;

import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

/**
 * <b>The Email page</b> (2026-12-14), on a real encrypted store and a recording transport, so no
 * connection is opened and nothing leaves the machine. A mail server is stored per subject, its
 * password read back by its owner and left out of the list; the editor refuses an incomplete
 * server and saves a good one; an edit with the password left empty keeps the stored one;
 * <b>Send test message</b> sends one short message to the address given; the chat's Send by
 * email says so when no server is saved and shows the form when one is; a sign out empties the
 * page. With {@code -Drender.dir} (or {@code RENDER_DIR}) the page is painted in each theme.
 */
class MailPanelTest {

    private static final String OPERATOR = "operator.local", OPERATOR_PWD = "Operat0r-pass!";
    private static final String OTHER = "other.local", OTHER_PWD = "0ther-Pass!!";
    private static ShiroDSDomainSecurityManager dsm;

    @BeforeAll
    static void createStore() throws Exception {
        System.setProperty("java.awt.headless", "true");
        FlatLaf.registerCustomDefaultsSource("themes");
        File dir = new File("target/no-sneak-setup-test/" + UUID.randomUUID().toString().substring(0, 8)).getAbsoluteFile();
        assertTrue(dir.mkdirs() || dir.isDirectory(), "cannot create " + dir);
        dsm = NoSneakStore.create(dir.getPath(), "V4ult-pass!".toCharArray(),
                new NoSneakStore.FirstRun(OPERATOR, OPERATOR_PWD.toCharArray(), "", null, null));
        new Session(dsm).registerUsernamePassword(OTHER, OTHER_PWD.toCharArray());
    }

    @AfterAll
    static void closeStore() {
        if (dsm != null) dsm.getDataStore().close();
    }

    @Test
    void aMailServerIsKeptPerSubjectAndTheListCarriesNoPassword() {
        Session s = new Session(dsm);
        assertTrue(s.getAllMailServers().isEmpty(), "signed out: nothing");
        s.loginUsernamePassword(OTHER, OTHER_PWD.toCharArray());
        String guid;
        try {
            SMTPConfig server = new SMTPConfig("smtp.their.example.org", 465, "them@their.example.org", "their-secret");
            server.setName("theirs");
            SMTPConfig saved = s.saveMailServer(server);
            guid = saved.getGUID();
            assertNotNull(guid);
            assertEquals(s.getSubjectGUID(), saved.getSubjectGUID());

            List<SMTPConfig> list = s.getAllMailServers();
            assertEquals(1, list.size());
            assertEquals("theirs", list.getFirst().getName());
            assertEquals("smtp.their.example.org", list.getFirst().getHost());
            assertEquals(465, list.getFirst().getPort());
            assertEquals("them@their.example.org", list.getFirst().getUser());
            assertNull(list.getFirst().getPassword(), "the list is read without the password");
            assertThrows(AccessSecurityException.class, () -> s.saveMailServer(list.getFirst()),
                    "a listed row is not saveable: it would erase the stored password");

            SMTPConfig whole = s.getMailServer(guid);
            assertEquals("their-secret", whole.getPassword(), "its owner reads the password back");
            whole.setPort(587);
            s.saveMailServer(whole);
            assertEquals(587, s.getMailServer(guid).getPort());
            assertEquals("their-secret", s.getMailServer(guid).getPassword(), "an update keeps the password");
        } finally {
            s.logout();
        }
        Session operator = new Session(dsm);
        operator.loginUsernamePassword(OPERATOR, OPERATOR_PWD.toCharArray());
        try {
            for (SMTPConfig m : operator.getAllMailServers()) assertNotEquals("theirs", m.getName(), "another subject's server");
            assertNull(operator.getMailServer(guid), "another subject's server is not read by its id either");
        } finally {
            operator.logout();
        }
    }

    @Test
    void thePageKeepsServersSendsATestMessageAndOpensTheSendForm() throws Exception {
        AppContext ctx = new AppContext(dsm);
        ctx.session().loginUsernamePassword(OPERATOR, OPERATOR_PWD.toCharArray());
        try {
            for (NSAppUtil.Theme theme : NSAppUtil.Theme.values()) {
                String tag = theme.name().toLowerCase();
                for (SMTPConfig old : ctx.session().getAllMailServers()) ctx.session().deleteMailServer(ctx.session().getMailServer(old.getGUID()));
                List<String> wire = new ArrayList<>();
                AtomicReference<Exception> refuse = new AtomicReference<>();
                MailSender sender = new MailSender(ctx.session(), (server, message) -> {
                    if (refuse.get() != null) throw refuse.get();
                    wire.add(describe(server, message));
                });
                List<String> said = new ArrayList<>();
                List<MailSendForm> forms = new ArrayList<>();
                String[] address = {null};
                MailPanel panel = onEDT(() -> {
                    NoSneakMain.installLookAndFeel(theme);
                    ctx.session().removeListeners();
                    MailPanel p = new MailPanel(ctx, sender);
                    p.confirm = (title, question) -> true;
                    p.askAddress = (question, offered) -> address[0];
                    p.noServer = said::add;
                    p.showForm = forms::add;
                    p.showPage();
                    return p;
                });
                JLabel count = find(panel, NSAppUtil.MailPage.COUNT.getName());
                JButton test = find(panel, NSAppUtil.MailPage.TEST.getName());
                await(() -> NSAppUtil.MailPage.EMPTY.getDisplayName().equals(count.getText()), "the empty list");
                assertFalse(test.isEnabled(), "no server selected");
                render(panel, "mail-empty-" + tag + ".png");

                // Send by email with no server: said, no form
                onEDT(() -> {
                    panel.mail(panel, "a chat", () -> new byte[]{1});
                    return null;
                });
                await(() -> said.size() == 1, "the missing server is said");
                assertTrue(said.getFirst().startsWith("You have no mail server yet."), said.getFirst());
                assertTrue(forms.isEmpty());

                // the editor: refused while incomplete, then saved; the label is the host when none is typed
                onEDT(() -> {
                    panel.openEditor(null);
                    panel.saveEditor();
                    return null;
                });
                assertEquals("Give the mail server's host name.", panel.editorMessageText());
                onEDT(() -> {
                    panel.fillEditor(null, "smtp.mailgun.org", "", "postmaster@mg.example.org", null);
                    panel.saveEditor();
                    return null;
                });
                assertEquals("Give the server's password.", panel.editorMessageText());
                assertEquals(0, ctx.session().getAllMailServers().size(), "incomplete: no save");
                render(panel, "mail-editor-" + tag + ".png");
                onEDT(() -> {
                    panel.fillEditor(null, null, null, null, "mg-secret");
                    panel.saveEditor();
                    return null;
                });
                await(() -> panel.serverCount() == 1, "the server is listed");
                await(() -> panel.selectedRow() != null && "smtp.mailgun.org".equals(panel.selectedRow().label()), "and selected");
                assertEquals("smtp.mailgun.org:587", panel.selectedRow().endpoint(), "an empty port is 587");
                assertNull(panel.selectedRow().server().getPassword(), "the row on screen holds no password");
                String guid = panel.selectedRow().server().getGUID();
                assertEquals("mg-secret", ctx.session().getMailServer(guid).getPassword());
                assertFalse(ctx.session().getMailServer(guid).isTrusted(), "a new server's certificate is checked unless the box is selected");
                render(panel, "mail-selected-" + tag + ".png");

                // Trust this host: selected and saved, it is stored, shown again in the editor, and handed to the sender
                onEDT(() -> {
                    panel.openEditor(panel.selectedRow());
                    panel.trustInEditor(true);
                    panel.saveEditor();
                    return null;
                });
                await(() -> ctx.session().getMailServer(guid).isTrusted(), "the trust choice is stored");
                await(() -> panel.selectedRow() != null && !panel.isBusy() && panel.selectedRow().server().isTrusted(), "and listed");
                assertEquals("smtp.mailgun.org", io.xlogistx.common.smtp.SMTPSender.sessionProperties(ctx.session().getMailServer(guid)).get("mail.smtp.ssl.trust"),
                        "the sender accepts this host's certificate");
                JCheckBox trustBox = find(panel, NSAppUtil.MailEditor.TRUST_BOX.getName());
                onEDT(() -> {
                    panel.openEditor(panel.selectedRow());
                    return null;
                });
                assertTrue(onEDT(trustBox::isSelected), "the editor opens with the stored choice");
                render(panel, "mail-editor-trust-" + tag + ".png");
                onEDT(() -> {
                    panel.trustInEditor(false);
                    panel.saveEditor();
                    return null;
                });
                await(() -> !ctx.session().getMailServer(guid).isTrusted(), "unselected, the certificate is checked again");
                assertNull(io.xlogistx.common.smtp.SMTPSender.sessionProperties(ctx.session().getMailServer(guid)).get("mail.smtp.ssl.trust"));
                assertEquals("mg-secret", ctx.session().getMailServer(guid).getPassword(), "the password is kept through both edits");
                await(() -> panel.selectedRow() != null && !panel.isBusy(), "back on the list");
                onEDT(() -> {
                    panel.openEditor(null);
                    return null;
                });
                assertFalse(onEDT(trustBox::isSelected), "a new server starts unselected");

                // an edit with the password left empty keeps the stored one
                onEDT(() -> {
                    panel.openEditor(panel.selectedRow());
                    panel.fillEditor("Mailgun", null, "465", null, null);
                    panel.saveEditor();
                    return null;
                });
                await(() -> panel.selectedRow() != null && "Mailgun".equals(panel.selectedRow().label()), "the label changed");
                assertEquals("smtp.mailgun.org:465", panel.selectedRow().endpoint());
                assertEquals(1, ctx.session().getAllMailServers().size(), "an edit does not duplicate the row");
                assertEquals("mg-secret", ctx.session().getMailServer(guid).getPassword(), "the stored password is kept");
                // and a typed one replaces it
                onEDT(() -> {
                    panel.openEditor(panel.selectedRow());
                    panel.fillEditor(null, null, null, null, "mg-rotated");
                    panel.saveEditor();
                    return null;
                });
                await(() -> "mg-rotated".equals(ctx.session().getMailServer(guid).getPassword()), "the new password is stored");
                await(() -> panel.selectedRow() != null && !panel.isBusy(), "back on the list");

                // Send test message: no address given, nothing sent; an address given, one short message
                onEDT(() -> {
                    panel.sendTest();
                    return null;
                });
                assertTrue(wire.isEmpty(), "no address: no message");
                address[0] = "not an address";
                onEDT(() -> {
                    panel.sendTest();
                    return null;
                });
                assertEquals("\"not an address\" is not an email address.", panel.statusText());
                address[0] = "Me@Example.org";
                onEDT(() -> {
                    panel.sendTest();
                    return null;
                });
                await(() -> panel.statusText().equals("Test message sent to me@example.org through Mailgun (smtp.mailgun.org:465). Check that mailbox."),
                        "the test message is reported");
                assertEquals(List.of("smtp.mailgun.org:465 postmaster@mg.example.org/mg-rotated to=me@example.org attachments=0"), wire);
                // a refusal is shown as a sentence, once
                refuse.set(new jakarta.mail.MessagingException("x", new java.net.ConnectException("Connection refused")));
                onEDT(() -> {
                    panel.sendTest();
                    return null;
                });
                await(() -> panel.statusText().equals("No connection to smtp.mailgun.org. Check the host, the port and the network."),
                        "the refusal is reported");
                assertEquals(1, wire.size());
                render(panel, "mail-test-refused-" + tag + ".png");

                // Send by email with a server: the form, on the chat's title; nothing sent by opening it
                onEDT(() -> {
                    panel.mail(panel, "TLS review", () -> new byte[]{1, 2, 3});
                    return null;
                });
                await(() -> forms.size() == 1, "the form is shown");
                assertEquals(1, said.size());
                assertEquals(1, wire.size(), "opening the form sends nothing");

                // New message (2026-12-28): the same form with no chat behind it; nothing sent by opening it
                onEDT(() -> {
                    panel.compose();
                    return null;
                });
                await(() -> forms.size() == 2, "the standalone form is shown");
                assertEquals(1, wire.size(), "opening the form sends nothing");

                // delete, after the question
                onEDT(() -> {
                    panel.deleteSelected();
                    return null;
                });
                await(() -> panel.serverCount() == 0, "the server is gone");
                assertNull(ctx.session().getMailServer(guid));
            }

            // sign out: nothing of the subject stays on the page
            SMTPConfig keep = new SMTPConfig("smtp.example.org", 587, "ops@example.org", "pw");
            ctx.session().saveMailServer(keep);
            MailPanel panel = onEDT(() -> {
                ctx.session().removeListeners();
                MailPanel p = new MailPanel(ctx, new MailSender(ctx.session(), (server, message) -> {
                }));
                p.showPage();
                return p;
            });
            await(() -> panel.serverCount() == 1, "the server is listed");
            onEDT(() -> {
                panel.selectByLabel("smtp.example.org");
                panel.openEditor(panel.selectedRow());
                return null;
            });
            ctx.session().logout();
            await(() -> panel.serverCount() == 0 && panel.selectedRow() == null && panel.statusText().isEmpty(), "the page is empty");
            JTextField host = find(panel, NSAppUtil.MailEditor.HOST_FIELD.getName());
            assertEquals("", onEDT(host::getText), "the editor's draft is gone");
        } finally {
            if (ctx.session().isAuthenticated()) ctx.session().logout();
        }
    }

    private static String describe(SMTPConfig server, SMTPMessage message) {
        return server.getHost() + ":" + server.getPort() + " " + server.getUser() + "/" + server.getPassword()
                + " to=" + String.join(",", message.getTo()) + " attachments=" + message.getAttachments().length;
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
