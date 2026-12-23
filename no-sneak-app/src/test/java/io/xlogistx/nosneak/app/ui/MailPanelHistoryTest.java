package io.xlogistx.nosneak.app.ui;

import com.formdev.flatlaf.FlatLaf;
import io.xlogistx.common.smtp.SMTPMessage;
import io.xlogistx.nosneak.app.NSAppUtil;
import io.xlogistx.nosneak.app.NoSneakMain;
import io.xlogistx.nosneak.app.NoSneakStore;
import io.xlogistx.nosneak.app.ui.mail.MailModel;
import io.xlogistx.nosneak.app.ui.mail.MailSender;
import io.xlogistx.nosneak.app.ui.utility.AppContext;
import io.xlogistx.shared.data.SMTPConfig;
import io.xlogistx.shiro.ds.ShiroDSDomainSecurityManager;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

/**
 * <b>The Sent and Recipients tabs of the Email page</b> (2026-12-18), on a real encrypted store
 * and a transport that sends nothing: the sent messages are listed newest first and one is read
 * beside the table; Delete takes the selection and Delete all the list, each after one question,
 * and the addresses stay; an address is forgotten on the Recipients tab and the messages stay;
 * a sign out empties both. With {@code -Drender.dir} (or {@code RENDER_DIR}) both tabs are
 * painted in each theme.
 */
class MailPanelHistoryTest {

    private static final String OPERATOR = "operator.local", OPERATOR_PWD = "Operat0r-pass!";
    private static ShiroDSDomainSecurityManager dsm;

    @BeforeAll
    static void createStore() throws Exception {
        System.setProperty("java.awt.headless", "true");
        FlatLaf.registerCustomDefaultsSource("themes");
        File dir = new File("target/no-sneak-setup-test/" + UUID.randomUUID().toString().substring(0, 8)).getAbsoluteFile();
        assertTrue(dir.mkdirs() || dir.isDirectory(), "cannot create " + dir);
        dsm = NoSneakStore.create(dir.getPath(), "V4ult-pass!".toCharArray(),
                new NoSneakStore.FirstRun(OPERATOR, OPERATOR_PWD.toCharArray(), "", null, null));
    }

    @AfterAll
    static void closeStore() {
        if (dsm != null) dsm.getDataStore().close();
    }

    @Test
    void theSentListAndTheRecipientsAreShownAndDeletedApart() throws Exception {
        AppContext ctx = new AppContext(dsm);
        ctx.session().loginUsernamePassword(OPERATOR, OPERATOR_PWD.toCharArray());
        try {
            SMTPConfig stored = new SMTPConfig("smtp.mailgun.org", 587, "postmaster@mg.example.org", "mg-secret");
            stored.setName("Mailgun");
            ctx.session().saveMailServer(stored);
            MailModel.Row server = MailModel.rows(ctx.session().getAllMailServers()).getFirst();
            MailSender sender = new MailSender(ctx.session(), (s, m) -> {
            });

            for (NSAppUtil.Theme theme : NSAppUtil.Theme.values()) {
                String tag = theme.name().toLowerCase();
                ctx.session().deleteSentMails(ctx.session().getAllSentMails());
                ctx.session().saveMailRecipients(List.of());
                String[][] mails = {
                        {"alice@example.org", "", "TLS review of 10.0.0.5", "The report is attached as a PDF."},
                        {"bob@example.org dana@example.org", "alice@example.org", "Weekly scan summary", "Three hosts changed since last week.\n\nDetails in the PDF."},
                        {"carl@example.org", "", "Certificate expiring on mail.example.org", "It expires in 12 days."}};
                for (String[] m : mails) {
                    SMTPMessage mail = MailModel.message("", m[0], m[1], m[2], m[3], m[2], new byte[40_000]);
                    sender.send(server, mail);
                    sender.record(server, mail);
                    Thread.sleep(5); // each its own time, so the order is the order sent
                }

                boolean[] answer = {false};
                MailPanel panel = onEDT(() -> {
                    NoSneakMain.installLookAndFeel(theme);
                    ctx.session().removeListeners();
                    MailPanel p = new MailPanel(ctx, sender);
                    p.confirm = (title, question) -> answer[0];
                    p.showPage();
                    p.showTab(1);
                    return p;
                });
                JLabel count = find(panel, NSAppUtil.MailPage.SENT_COUNT.getName());
                JButton delete = find(panel, NSAppUtil.MailPage.SENT_DELETE.getName());
                await(() -> "3 sent messages".equals(count.getText()), "the sent messages are listed");
                assertEquals("Certificate expiring on mail.example.org", panel.sentRows().getFirst().subject(), "the newest first");
                assertFalse(delete.isEnabled(), "nothing selected");
                render(panel, "mail-sent-" + tag + ".png");

                // one selected: read beside the table
                onEDT(() -> {
                    panel.selectSent(1);
                    return null;
                });
                JLabel title = find(panel, NSAppUtil.MailPage.SENT_TITLE.getName());
                JEditorPane text = find(panel, NSAppUtil.MailPage.SENT_TEXT.getName());
                assertEquals("Weekly scan summary", onEDT(title::getText));
                // shown formatted: the text itself, with no tag of the HTML it is drawn from
                String shown = onEDT(() -> text.getDocument().getText(0, text.getDocument().getLength())).trim();
                assertTrue(shown.startsWith("Three hosts changed"), shown);
                assertFalse(shown.contains("<"), shown);
                assertFalse(text.isEditable());
                assertTrue(delete.isEnabled());
                render(panel, "mail-sent-selected-" + tag + ".png");

                // Delete: declined, nothing goes; accepted, the selection goes and the addresses stay
                onEDT(() -> {
                    panel.selectSent(0, 1);
                    panel.deleteSent(false);
                    return null;
                });
                assertEquals(3, ctx.session().getAllSentMails().size(), "declined");
                answer[0] = true;
                onEDT(() -> {
                    panel.deleteSent(false);
                    return null;
                });
                await(() -> "1 sent message".equals(count.getText()), "two are gone");
                assertEquals("TLS review of 10.0.0.5", panel.sentRows().getFirst().subject());
                assertEquals("Deleted from the Sent list: 2.", panel.statusText());
                assertEquals(4, ctx.session().getMailRecipients().size(), "deleting a message forgets no address");

                // the Recipients tab: the addresses, one forgotten, the message stays
                onEDT(() -> {
                    panel.showTab(2);
                    return null;
                });
                await(() -> panel.recipientAddresses().size() == 4, "the addresses are listed");
                assertEquals(List.of("alice@example.org", "bob@example.org", "carl@example.org", "dana@example.org"), panel.recipientAddresses());
                onEDT(() -> {
                    panel.selectRecipients("bob@example.org");
                    return null;
                });
                render(panel, "mail-recipients-" + tag + ".png");
                onEDT(() -> {
                    panel.deleteRecipients();
                    return null;
                });
                await(() -> panel.recipientAddresses().size() == 3, "one address is forgotten");
                assertEquals(List.of("alice@example.org", "carl@example.org", "dana@example.org"), ctx.session().getMailRecipients());
                assertEquals(1, ctx.session().getAllSentMails().size(), "forgetting an address deletes no message");

                // Delete all
                onEDT(() -> {
                    panel.showTab(1);
                    return null;
                });
                await(() -> "1 sent message".equals(count.getText()), "back on the Sent tab");
                onEDT(() -> {
                    panel.deleteSent(true);
                    return null;
                });
                await(() -> "No sent message yet".equals(count.getText()), "the list is empty");
                assertTrue(ctx.session().getAllSentMails().isEmpty());
            }

            // sign out: neither list keeps anything of the subject who left
            SMTPMessage mail = MailModel.message("", "alice@example.org", "", "Kept", "t", "f", new byte[10]);
            sender.record(server, mail);
            MailPanel panel = onEDT(() -> {
                ctx.session().removeListeners();
                MailPanel p = new MailPanel(ctx, sender);
                p.showPage();
                p.showTab(1);
                return p;
            });
            await(() -> panel.sentRows().size() == 1, "the message is listed");
            onEDT(() -> {
                panel.showTab(2);
                return null;
            });
            await(() -> !panel.recipientAddresses().isEmpty(), "the addresses are listed");
            ctx.session().logout();
            await(() -> panel.sentRows().isEmpty() && panel.recipientAddresses().isEmpty(), "both lists are empty");
        } finally {
            if (ctx.session().isAuthenticated()) ctx.session().logout();
        }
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
