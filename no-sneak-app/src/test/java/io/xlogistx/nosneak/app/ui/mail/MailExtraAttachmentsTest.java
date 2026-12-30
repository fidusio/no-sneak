package io.xlogistx.nosneak.app.ui.mail;

import io.xlogistx.common.smtp.SMTPMessage;
import io.xlogistx.nosneak.app.NoSneakStore;
import io.xlogistx.nosneak.app.ui.mail.MailModel.Extra;
import io.xlogistx.nosneak.app.ui.utility.Session;
import io.xlogistx.scan.data.ProbeType;
import io.xlogistx.scan.data.ReportContent;
import io.xlogistx.shared.data.SMTPConfig;
import io.xlogistx.shiro.ds.ShiroDSDomainSecurityManager;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.zoxweb.shared.data.DataContent;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

/**
 * <b>Extra attachments on the Send by email form</b> (2026-12-28; the maintainer: "add extra
 * files from disk to the email form … attach scan results … attach probes definition"). On a
 * real store with a recording transport, so nothing leaves the machine: files from disk, scan
 * results of the history and probes of the library are added, each a file of its own with a
 * name no other attachment has; the question lists every one; the message carries the PDF
 * first, then each of them whole; the Sent list keeps their names and sizes, not their bytes.
 */
class MailExtraAttachmentsTest {

    private static final String OPERATOR = "operator.local", OPERATOR_PWD = "Operat0r-pass!";
    private static final String REPORT = "{\"command\": \"10.0.0.5\", \"durationMs\": 10, \"targets\": 1, \"up\": 1, \"hosts\": ["
            + "{\"host\": \"10.0.0.5\", \"up\": true, \"ports\": []}]}";
    private static ShiroDSDomainSecurityManager dsm;
    private static File dir;

    @BeforeAll
    static void createStore() throws Exception {
        System.setProperty("java.awt.headless", "true");
        com.formdev.flatlaf.FlatLaf.registerCustomDefaultsSource("themes");
        dir = new File("target/no-sneak-setup-test/" + UUID.randomUUID().toString().substring(0, 8)).getAbsoluteFile();
        assertTrue(dir.mkdirs() || dir.isDirectory(), "cannot create " + dir);
        dsm = NoSneakStore.create(dir.getPath(), "V4ult-pass!".toCharArray(),
                new NoSneakStore.FirstRun(OPERATOR, OPERATOR_PWD.toCharArray(), "", null, null));
    }

    @AfterAll
    static void closeStore() {
        if (dsm != null) dsm.getDataStore().close();
    }

    @Test
    void theRulesOfAnExtraAttachment() {
        assertEquals("notes.txt", MailModel.extraName(List.of("chat.pdf"), "notes.txt"));
        assertEquals("notes-2.txt", MailModel.extraName(List.of("chat.pdf", "Notes.txt"), "notes.txt"));
        assertEquals("notes-3.txt", MailModel.extraName(List.of("notes.txt", "notes-2.txt"), "notes.txt"));
        assertEquals("a_b.json", MailModel.extraName(List.of(), "a/b.json"));
        assertEquals("attachment", MailModel.extraName(List.of(), " "));
        assertEquals("notes.txt (5 B)", new Extra("notes.txt", new byte[5]).toString());
        assertEquals(7, MailModel.totalSize(List.of(new Extra("a", new byte[3]), new Extra("b", new byte[4]))));
    }

    @Test
    void filesScansAndProbesGoWithThePdfAndTheQuestionNamesEachOne() throws Exception {
        Session session = new Session(dsm);
        session.loginUsernamePassword(OPERATOR, OPERATOR_PWD.toCharArray());
        try {
            SMTPConfig stored = new SMTPConfig("smtp.mailgun.org", 587, "postmaster@mg.example.org", "mg-secret");
            stored.setName("Mailgun");
            session.saveMailServer(stored);
            ReportContent scan = new ReportContent();
            scan.setName("Office segment");
            scan.setDescription("10.0.0.5");
            scan.setContent(REPORT);
            session.saveScanResult(scan);
            List<ProbeType> probes = new ArrayList<>(session.getAllProbes());
            probes.sort((a, b) -> a.getName().compareToIgnoreCase(b.getName()));
            assertTrue(probes.size() >= 10, "the seeded probes");
            ProbeType firstProbe = probes.get(0);

            File notes = new File(dir, "notes.txt"), blank = new File(dir, "blank.txt");
            Files.writeString(notes.toPath(), "read me", StandardCharsets.UTF_8);
            Files.writeString(blank.toPath(), "", StandardCharsets.UTF_8);

            List<MailModel.Row> rows = MailModel.rows(session.getAllMailServers());
            byte[] pdf = "%PDF-1.7 the chat".getBytes();
            List<SMTPMessage> wire = new ArrayList<>();
            List<String> questions = new ArrayList<>(), pickers = new ArrayList<>();
            MailSender sender = new MailSender(session, (server, message) -> wire.add(message));
            MailSendForm form = onEDT(() -> {
                MailSendForm f = new MailSendForm(rows, "TLS review", () -> pdf, sender, null, null, session);
                f.confirm = (title, question) -> {
                    questions.add(question);
                    return true;
                };
                f.chooseFiles = () -> List.of(notes, blank, notes);
                f.pick = (title, labels) -> {
                    pickers.add(title + ": " + labels.get(0));
                    return new int[]{0};
                };
                f.fill("", "alice@example.org", "");
                return f;
            });

            // files from disk: the empty one is left out and said, the same file twice gets a second name
            onEDT(() -> { form.addFiles(); return null; });
            await(() -> !form.isBusy() && form.extras().size() == 2, "two files attached");
            assertEquals("blank.txt is empty and was not attached.", onEDT(form::messageText));
            // a scan of the history, then a probe of the library
            onEDT(() -> { form.addScans(); return null; });
            await(() -> !form.isBusy() && form.extras().size() == 3, "the scan attached");
            onEDT(() -> { form.addProbes(); return null; });
            await(() -> !form.isBusy() && form.extras().size() == 4, "the probe attached");
            assertEquals(List.of("Attach scan results: Office segment  \u00b7  10.0.0.5", "Attach probes: " + firstProbe.getName()), pickers);

            List<String> names = new ArrayList<>();
            for (Extra e : onEDT(form::extras)) names.add(e.name());
            assertEquals(List.of("notes.txt", "notes-2.txt", "Office segment.json", firstProbe.getName() + ".json"), names);

            // past the limit: the batch is refused whole
            onEDT(() -> { form.addExtras(List.of(new Extra("huge.bin", new byte[(int) MailModel.EXTRAS_MAX_BYTES]))); return null; });
            assertEquals(4, onEDT(form::extras).size());
            assertEquals("Not attached: the extra files would be over 20.0 MB together.", onEDT(form::messageText));

            // the form as it looks with four extra files, in each theme (only with RENDER_DIR)
            for (io.xlogistx.nosneak.app.NSAppUtil.Theme theme : io.xlogistx.nosneak.app.NSAppUtil.Theme.values()) {
                List<Extra> shown = onEDT(form::extras);
                render(onEDT(() -> {
                    io.xlogistx.nosneak.app.NoSneakMain.installLookAndFeel(theme);
                    MailSendForm f = new MailSendForm(rows, "TLS review", () -> pdf, sender, null, null, session);
                    f.fill("", "alice@example.org", "");
                    f.addExtras(shown);
                    return f;
                }), "mail-send-extras-" + theme.name().toLowerCase() + ".png");
            }

            // Remove takes the selected one off
            onEDT(() -> { form.removeExtras(1); return null; });
            assertEquals(3, onEDT(form::extras).size());

            onEDT(() -> { form.send(); return null; });
            await(() -> wire.size() == 1 && !form.isBusy(), "the message is handed to the transport");
            String question = questions.get(0);
            assertTrue(question.contains("Also attached:\n  notes.txt (7 B)\n  Office segment.json ("), question);
            assertTrue(question.contains("  " + firstProbe.getName() + ".json ("), question);
            assertTrue(question.endsWith("The PDF and these files leave this computer and your encrypted store."), question);

            List<DataContent> sent = new ArrayList<>();
            for (DataContent a : wire.get(0).getAttachments()) sent.add(a);
            assertEquals(4, sent.size());
            assertEquals("TLS-review.pdf", sent.get(0).getName());
            assertArrayEquals(pdf, sent.get(0).getData());
            assertEquals("notes.txt", sent.get(1).getName());
            assertEquals("read me", new String(sent.get(1).getData(), StandardCharsets.UTF_8));
            assertEquals("Office segment.json", sent.get(2).getName());
            assertEquals(REPORT, new String(sent.get(2).getData(), StandardCharsets.UTF_8), "the whole stored report");
            assertEquals(firstProbe.getName() + ".json", sent.get(3).getName());
            assertEquals(firstProbe.getDefinition(), new String(sent.get(3).getData(), StandardCharsets.UTF_8));

            // the Sent list names every attachment and keeps no bytes
            SMTPMessage kept = session.getAllSentMails().get(0);
            assertTrue(kept.getDescription().contains("notes.txt (7 B)"), kept.getDescription());
            assertTrue(kept.getDescription().contains("Office segment.json ("), kept.getDescription());
            assertEquals(0, kept.getAttachments().length, "no attachment bytes are kept");
        } finally {
            session.logout();
        }
    }

    /**
     * The PDF is optional and a message can be written with no chat behind it (2026-12-28; the
     * maintainer: "make the PDF optional in the email form also allow to create an email from
     * the email window").
     */
    @Test
    void aMessageGoesWithoutThePdfAndAStandaloneOneHasNone() throws Exception {
        Session session = new Session(dsm);
        session.loginUsernamePassword(OPERATOR, OPERATOR_PWD.toCharArray());
        try {
            SMTPConfig stored = new SMTPConfig("smtp.example.net", 587, "me@example.net", "secret");
            stored.setName("Standalone");
            session.saveMailServer(stored);
            List<MailModel.Row> rows = new ArrayList<>();
            for (MailModel.Row r : MailModel.rows(session.getAllMailServers())) if (r.label().equals("Standalone")) rows.add(r);
            List<SMTPMessage> wire = new ArrayList<>();
            List<String> questions = new ArrayList<>();
            MailSender sender = new MailSender(session, (server, message) -> wire.add(message));
            int[] built = {0};

            // from a chat, the box unselected: the PDF is never built and does not go
            MailSendForm chat = onEDT(() -> {
                MailSendForm f = new MailSendForm(rows, "TLS review", () -> {
                    built[0]++;
                    return new byte[]{1};
                }, sender, null, null, session);
                f.confirm = (title, question) -> {
                    questions.add(question);
                    return true;
                };
                f.fill("", "alice@example.org", "");
                return f;
            });
            assertTrue(onEDT(chat::withPdf), "selected to start with");
            onEDT(() -> { chat.includePdf(false); chat.addExtras(List.of(new Extra("notes.txt", new byte[7]))); chat.send(); return null; });
            await(() -> wire.size() == 1 && !chat.isBusy(), "sent without the PDF");
            assertEquals(0, built[0], "the PDF was not built");
            assertEquals(1, wire.get(0).getAttachments().length);
            assertEquals("notes.txt", wire.get(0).getAttachments()[0].getName());
            assertEquals("Send this message by email?\n\nThrough: Standalone (smtp.example.net:587)\nFrom: me@example.net\nTo: alice@example.org"
                    + "\n\nAlso attached:\n  notes.txt (7 B)\n\nThese files leave this computer and your encrypted store.", questions.get(0));

            // written on the Email page: no PDF at all, the text starts empty, no file name asked for
            MailSendForm alone = onEDT(() -> {
                MailSendForm f = new MailSendForm(rows, "", null, sender, null, null, session);
                f.confirm = (title, question) -> {
                    questions.add(question);
                    return true;
                };
                return f;
            });
            assertFalse(onEDT(alone::withPdf));
            assertEquals("", onEDT(alone::subjectText));
            onEDT(() -> { alone.fill("", "bob@example.org", ""); alone.send(); return null; });
            assertEquals("Give the message a subject.", onEDT(alone::messageText));
            assertEquals(1, wire.size(), "nothing sent without a subject");
            onEDT(() -> { alone.subject("Hello"); alone.send(); return null; });
            await(() -> wire.size() == 2 && !alone.isBusy(), "the standalone message is sent");
            assertEquals(0, wire.get(1).getAttachments().length, "no attachment");
            assertEquals("Hello", wire.get(1).getSubject());
            assertTrue(questions.get(1).startsWith("Send this message by email?"), questions.get(1));
            assertTrue(questions.get(1).endsWith("The message leaves this computer."), questions.get(1));
            render(onEDT(() -> {
                MailSendForm f = new MailSendForm(rows, "", null, sender, null, null, session);
                f.fill("", "bob@example.org", "");
                return f;
            }), "mail-send-standalone.png");
        } finally {
            session.logout();
        }
    }

    private static void render(javax.swing.JComponent c, String file) throws Exception {
        String out = System.getProperty("render.dir", System.getenv("RENDER_DIR"));
        if (out == null) return;
        onEDT(() -> {
            c.setSize(640, 620);
            c.setBackground(UIManager.getColor("Panel.background"));
            layoutAll(c);
            layoutAll(c);
            java.awt.image.BufferedImage img = new java.awt.image.BufferedImage(c.getWidth(), c.getHeight(), java.awt.image.BufferedImage.TYPE_INT_RGB);
            java.awt.Graphics2D g = img.createGraphics();
            g.setRenderingHint(java.awt.RenderingHints.KEY_TEXT_ANTIALIASING, java.awt.RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            c.paint(g);
            g.dispose();
            javax.imageio.ImageIO.write(img, "png", new File(out, file));
            return null;
        });
    }

    private static void layoutAll(java.awt.Component c) {
        c.invalidate();
        if (c instanceof java.awt.Container k) {
            for (java.awt.Component child : k.getComponents()) layoutAll(child);
            k.doLayout();
            for (java.awt.Component child : k.getComponents()) layoutAll(child);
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
