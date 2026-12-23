package io.xlogistx.nosneak.app.ui.mail;

import com.formdev.flatlaf.FlatLaf;
import io.xlogistx.common.smtp.SMTPMessage;
import io.xlogistx.nosneak.app.NSAppUtil;
import io.xlogistx.nosneak.app.NoSneakMain;
import io.xlogistx.nosneak.app.NoSneakStore;
import io.xlogistx.nosneak.app.ui.utility.Session;
import io.xlogistx.shared.data.SMTPConfig;
import io.xlogistx.shiro.ds.ShiroDSDomainSecurityManager;
import jakarta.mail.AuthenticationFailedException;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

/**
 * <b>The Send by email form</b> (2026-12-14), on a real encrypted store and a recording
 * transport, so no connection is opened and nothing leaves the machine. The form starts on the
 * chat's title; it refuses an incomplete message; <b>nothing is sent without the
 * confirmation</b>; a confirmed send hands the transport the stored server whole (its password
 * read for that send only) and one message with the PDF attached; the PDF is built once; a
 * refusal is said as a sentence and not tried again; the sender's address is handed on to be
 * remembered only after a send. With {@code -Drender.dir} (or {@code RENDER_DIR}) the form is
 * painted in each theme.
 */
class MailSendFormTest {

    private static final String OPERATOR = "operator.local", OPERATOR_PWD = "Operat0r-pass!";
    private static ShiroDSDomainSecurityManager dsm;

    /** What the transport was handed: the server as read for the send, and the message. */
    private record Sent(SMTPConfig server, SMTPMessage message) {
    }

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
    void aMessageIsSentOnlyAfterTheConfirmationAndOnlyOnce() throws Exception {
        Session session = new Session(dsm);
        session.loginUsernamePassword(OPERATOR, OPERATOR_PWD.toCharArray());
        try {
            SMTPConfig stored = new SMTPConfig("smtp.mailgun.org", 587, "postmaster@mg.example.org", "mg-secret");
            stored.setName("Mailgun");
            session.saveMailServer(stored);
            List<MailModel.Row> rows = MailModel.rows(session.getAllMailServers());
            assertEquals(1, rows.size());
            assertNull(rows.getFirst().server().getPassword(), "the list the form is given holds no password");

            byte[] pdf = "%PDF-1.7 the chat".getBytes();
            for (NSAppUtil.Theme theme : NSAppUtil.Theme.values()) {
                String tag = theme.name().toLowerCase();
                List<Sent> sent = new ArrayList<>();
                AtomicReference<Exception> refuse = new AtomicReference<>();
                MailSender sender = new MailSender(session, (server, message) -> {
                    if (refuse.get() != null) throw refuse.get();
                    sent.add(new Sent(server, message));
                });
                AtomicInteger built = new AtomicInteger();
                AtomicInteger closed = new AtomicInteger();
                List<String> reported = new ArrayList<>();
                List<String> remembered = new ArrayList<>();
                List<String> questions = new ArrayList<>();
                boolean[] answer = {false};
                MailSendForm form = onEDT(() -> {
                    NoSneakMain.installLookAndFeel(theme);
                    MailSendForm f = new MailSendForm(rows, "TLS review of 10.0.0.5", () -> {
                        built.incrementAndGet();
                        return pdf;
                    }, sender, null, remembered::add);
                    f.setOnClose(closed::incrementAndGet);
                    f.setOnSent(reported::add);
                    f.confirm = (title, question) -> {
                        questions.add(question);
                        return answer[0];
                    };
                    return f;
                });
                assertEquals("TLS review of 10.0.0.5", form.subjectText(), "the subject starts as the chat's title");
                assertEquals("TLS-review-of-10.0.0.5.pdf", form.attachmentText());
                assertEquals("", form.fromText(), "no sender remembered: the field is empty and the server's user is used");
                // the message is written formatted (2026-12-20): a heading, a bold word, a list
                onEDT(() -> {
                    io.xlogistx.gui.RichTextEditor note = form.noteEditor();
                    assertEquals("The report is attached as a PDF.", note.getPlainText(), "the text the form starts with");
                    note.setText("Review\nThe report is attached as a PDF.\nopen ports\ncertificates");
                    note.getTextPane().select(0, 6);
                    note.toggleBlock(io.xlogistx.gui.RichTextEditor.Block.HEADING1);
                    note.getTextPane().select(11, 17);
                    note.toggle(javax.swing.text.StyleConstants.Bold);
                    note.getTextPane().select(41, 63);
                    note.toggleBlock(io.xlogistx.gui.RichTextEditor.Block.BULLET);
                    note.getTextPane().setCaretPosition(0);
                    return null;
                });
                render(form, "mail-send-empty-" + tag + ".png");

                // incomplete: refused on the form, the PDF not even built
                onEDT(() -> {
                    form.send();
                    return null;
                });
                assertEquals("Give at least one recipient in To.", form.messageText());
                onEDT(() -> {
                    form.fill("", "alice@example.org, nobody", "");
                    form.send();
                    return null;
                });
                assertEquals("\"nobody\" is not an email address.", form.messageText());
                assertEquals(0, built.get());
                render(form, "mail-send-refused-" + tag + ".png");

                // declined at the question: nothing leaves
                onEDT(() -> {
                    form.fill("", "alice@example.org", "bob@example.org");
                    form.send();
                    return null;
                });
                await(() -> questions.size() == 1 && !form.isBusy(), "the question is asked once the PDF is built");
                assertTrue(questions.getFirst().contains("To: alice@example.org") && questions.getFirst().contains("Cc: bob@example.org")
                        && questions.getFirst().contains("Through: Mailgun (smtp.mailgun.org:587)")
                        && questions.getFirst().contains("From: postmaster@mg.example.org"), questions.getFirst());
                assertTrue(sent.isEmpty(), "declined: nothing is sent");
                // the question shows the message as it will arrive, under the sentence that names the recipients
                JOptionPane asked = onEDT(() -> {
                    Object[] body = (Object[]) form.confirmBody(questions.getFirst());
                    assertEquals(questions.getFirst(), body[0]);
                    JEditorPane arrives = (JEditorPane) ((JScrollPane) body[2]).getViewport().getView();
                    String shown = arrives.getDocument().getText(0, arrives.getDocument().getLength());
                    assertTrue(shown.contains("Review") && shown.contains("open ports") && !shown.contains("<"), shown);
                    assertFalse(arrives.isEditable());
                    JOptionPane p = new JOptionPane(body, JOptionPane.QUESTION_MESSAGE, JOptionPane.OK_CANCEL_OPTION);
                    p.setSize(p.getPreferredSize());
                    return p;
                });
                renderAsIs(asked, "mail-send-confirm-" + tag + ".png");
                assertEquals(0, closed.get(), "refused or declined: the window stays open");

                // confirmed: one message, the PDF attached, through the stored server read whole
                answer[0] = true;
                onEDT(() -> {
                    form.send();
                    return null;
                });
                await(() -> form.messageText().equals("Sent to alice@example.org, bob@example.org through Mailgun (smtp.mailgun.org:587)."),
                        "the send is reported");
                assertEquals(1, sent.size(), "one message");
                assertEquals("mg-secret", sent.getFirst().server().getPassword(), "the password is read for the send");
                assertEquals("smtp.mailgun.org", sent.getFirst().server().getHost());
                SMTPMessage mail = sent.getFirst().message();
                assertNull(mail.getFrom(), "no From typed: left to the server's user");
                assertArrayEquals(new String[]{"alice@example.org"}, mail.getTo());
                assertArrayEquals(new String[]{"bob@example.org"}, mail.getCC());
                assertEquals("TLS review of 10.0.0.5", mail.getSubject());
                // the content is the HTML the editor wrote; the sender finds out by itself and adds the plain text
                assertTrue(io.xlogistx.common.smtp.SMTPSender.isHTML(mail.getContent()), mail.getContent());
                assertTrue(mail.getContent().contains("<h1 style=\"font-size:22px;margin:0\">Review</h1>")
                        && mail.getContent().contains("The <b>report</b> is attached as a PDF.")
                        && mail.getContent().contains("<li>open ports</li>\n<li>certificates</li>"), mail.getContent());
                assertEquals("Review\nThe report is attached as a PDF.\n- open ports\n- certificates",
                        io.xlogistx.common.smtp.SMTPSender.htmlToText(mail.getContent()));
                jakarta.mail.internet.MimeMessage wire = io.xlogistx.common.smtp.SMTPSender.toMimeMessage(null, sent.getFirst().server(), mail);
                jakarta.mail.internet.MimeMultipart parts = (jakarta.mail.internet.MimeMultipart) wire.getContent();
                assertTrue(parts.getBodyPart(0).isMimeType("multipart/alternative"), parts.getBodyPart(0).getContentType());
                assertEquals(1, mail.getAttachments().length);
                assertEquals("TLS-review-of-10.0.0.5.pdf", mail.getAttachments()[0].getName());
                assertArrayEquals(pdf, mail.getAttachments()[0].getData());
                assertEquals(1, built.get(), "the PDF is built once");
                assertEquals(1, closed.get(), "sent: the window closes by itself");
                assertEquals(List.of("Sent to alice@example.org, bob@example.org through Mailgun (smtp.mailgun.org:587)."), reported,
                        "and its owner is told what was sent");
                assertTrue(remembered.isEmpty(), "no From typed: nothing to remember");
                render(form, "mail-send-sent-" + tag + ".png");

                // a typed sender goes on the message and is remembered after the send
                onEDT(() -> {
                    form.fill("reports@example.org", "alice@example.org", "");
                    form.send();
                    return null;
                });
                await(() -> sent.size() == 2 && !form.isBusy(), "the second message");
                assertEquals("reports@example.org", sent.get(1).message().getFrom());
                assertEquals(List.of("reports@example.org"), remembered);

                // a refusal is said as a sentence; nothing is sent again by itself
                refuse.set(new AuthenticationFailedException("535 authentication failed"));
                onEDT(() -> {
                    form.send();
                    return null;
                });
                await(() -> form.messageText().equals("The mail server refused the user name or the password."), "the refusal is reported");
                assertEquals(2, sent.size());
                assertEquals(1, remembered.size(), "a refused send remembers nothing");
                assertEquals(2, closed.get(), "a refused send leaves the window open, with the reason on it");
                assertEquals(2, reported.size());
            }

            // the server deleted while the form is open: said, not sent
            List<Sent> sent = new ArrayList<>();
            MailSender sender = new MailSender(session, (server, message) -> sent.add(new Sent(server, message)));
            MailSendForm form = onEDT(() -> {
                MailSendForm f = new MailSendForm(rows, "t", () -> pdf, sender, "me@example.org", null);
                f.confirm = (title, question) -> true;
                return f;
            });
            assertEquals("me@example.org", form.fromText(), "the form starts on the remembered sender");
            session.deleteMailServer(session.getMailServer(rows.getFirst().server().getGUID()));
            onEDT(() -> {
                form.fill("me@example.org", "alice@example.org", "");
                form.send();
                return null;
            });
            await(() -> form.messageText().equals("The mail server \"Mailgun\" is no longer in your store."), "the missing server is said");
            assertTrue(sent.isEmpty());
        } finally {
            session.logout();
        }
    }

    private static void render(JComponent c, String file) throws Exception {
        String out = System.getProperty("render.dir", System.getenv("RENDER_DIR"));
        if (out == null) return;
        onEDT(() -> {
            c.setSize(640, 560);
            c.setBackground(UIManager.getColor("Panel.background"));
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

    private static void renderAsIs(JComponent c, String file) throws Exception {
        String out = System.getProperty("render.dir", System.getenv("RENDER_DIR"));
        if (out == null) return;
        onEDT(() -> {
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
