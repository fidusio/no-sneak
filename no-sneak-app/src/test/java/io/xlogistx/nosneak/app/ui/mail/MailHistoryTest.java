package io.xlogistx.nosneak.app.ui.mail;

import io.xlogistx.common.smtp.SMTPMessage;
import io.xlogistx.nosneak.app.NoSneakStore;
import io.xlogistx.nosneak.app.ui.utility.Session;
import io.xlogistx.shared.data.SMTPConfig;
import io.xlogistx.shiro.ds.ShiroDSDomainSecurityManager;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import javax.swing.SwingUtilities;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

/**
 * <b>The Sent list and the remembered recipients</b> (the maintainer, 2026-12-18: "keep history
 * of the sent emails so we can delete them later on … keep a history of the people we send email
 * to, so … don't have to enter it every time"), on a real encrypted store and a recording
 * transport, so nothing leaves the machine. A message the form sends is kept without its
 * attachment's bytes and its addresses are remembered; a refused or declined send keeps nothing;
 * the next form offers the addresses while To is typed; deleting a sent message forgets no
 * address; another subject sees neither list.
 */
class MailHistoryTest {

    private static final String OPERATOR = "operator.local", OPERATOR_PWD = "Operat0r-pass!";
    private static final String OTHER = "other.local", OTHER_PWD = "0ther-Pass!!";
    private static ShiroDSDomainSecurityManager dsm;

    @BeforeAll
    static void createStore() throws Exception {
        System.setProperty("java.awt.headless", "true");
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
    void theRowKeptForASentMessageHasNoAttachmentBytes() {
        SMTPConfig config = new SMTPConfig("smtp.example.org", 587, "ops@example.org", "pw");
        config.setName("Office");
        MailModel.Row server = MailModel.rows(List.of(config)).getFirst();
        SMTPMessage mail = MailModel.message("", "Alice@Example.org bob@example.org", "carl@example.org", "TLS review", "See attached.", "review", new byte[2048]);

        SMTPMessage row = MailHistory.record(server, mail, 1_700_000_000_000L);
        assertEquals(0, row.getAttachments().length, "the PDF is not kept");
        assertEquals("review.pdf (2 KB)", row.getDescription(), "its name and size are");
        assertEquals("ops@example.org", row.getFrom(), "no From typed: the server's user sent it");
        assertEquals("Office (smtp.example.org:587)", row.getCanonicalID());
        assertEquals(1_700_000_000_000L, row.getCreationTime());

        MailHistory.Sent shown = MailHistory.rows(List.of(row)).getFirst();
        assertEquals(List.of("alice@example.org", "bob@example.org"), shown.to());
        assertEquals(List.of("carl@example.org"), shown.cc());
        assertEquals("TLS review", shown.subject());
        assertEquals("See attached.", shown.text());
        assertTrue(shown.matches("CARL") && shown.matches("office") && shown.matches("review.pdf") && !shown.matches("zed"));

        // a server user that is no address: the row names no sender and is still made
        SMTPConfig keyUser = new SMTPConfig("smtp.example.org", 587, "apikey", "pw");
        assertNull(MailHistory.record(MailModel.rows(List.of(keyUser)).getFirst(), mail, 1).getFrom());

        SMTPMessage older = MailHistory.record(server, mail, 5);
        assertEquals(1_700_000_000_000L, MailHistory.rows(List.of(older, row)).getFirst().when(), "the newest first");
        assertEquals("No sent message yet", MailHistory.countText(0, 0));
        assertEquals("1 sent message", MailHistory.countText(1, 1));
        assertEquals("1 of 3 sent messages", MailHistory.countText(1, 3));
    }

    @Test
    void theRecipientsAreAListOfAddressesEachOnce() {
        SMTPMessage mail = MailModel.message("", "bob@example.org alice@example.org", "carl@example.org", "s", "t", "f", null);
        List<String> known = MailHistory.withRecipientsOf(List.of("Alice@example.org", "zoe@example.org"), mail);
        assertEquals(List.of("Alice@example.org", "bob@example.org", "carl@example.org", "zoe@example.org"), known, "sorted, case ignored, each once");
        assertEquals(known, MailHistory.recipients(MailHistory.fillRecipients(null, known)), "stored one per line and read back");
        assertEquals(MailHistory.RECIPIENTS_ID, MailHistory.fillRecipients(null, known).getCanonicalID());
        assertEquals(List.of("Alice@example.org", "zoe@example.org"), MailHistory.without(known, List.of("BOB@example.org", "carl@example.org")));
        assertEquals(List.of(), MailHistory.recipients(null));
        assertEquals("No address yet", MailHistory.recipientCountText(0));
        assertEquals("1 address", MailHistory.recipientCountText(1));
        assertEquals("4 addresses", MailHistory.recipientCountText(4));
    }

    @Test
    void aSentMessageIsKeptItsAddressesAreOfferedAndAnotherSubjectSeesNeither() throws Exception {
        Session session = new Session(dsm);
        session.loginUsernamePassword(OPERATOR, OPERATOR_PWD.toCharArray());
        try {
            SMTPConfig stored = new SMTPConfig("smtp.mailgun.org", 587, "postmaster@mg.example.org", "mg-secret");
            stored.setName("Mailgun");
            session.saveMailServer(stored);
            List<MailModel.Row> rows = MailModel.rows(session.getAllMailServers());
            byte[] pdf = "%PDF-1.7 the chat".getBytes();
            List<SMTPMessage> wire = new ArrayList<>();
            AtomicReference<Exception> refuse = new AtomicReference<>();
            MailSender sender = new MailSender(session, (server, message) -> {
                if (refuse.get() != null) throw refuse.get();
                wire.add(message);
            });
            boolean[] answer = {false};
            MailSendForm form = onEDT(() -> {
                MailSendForm f = new MailSendForm(rows, "TLS review", () -> pdf, sender, null, null);
                f.confirm = (title, question) -> answer[0];
                f.fill("", "alice@example.org", "bob@example.org");
                return f;
            });

            // declined, then refused by the server: nothing is kept
            onEDT(() -> {
                form.send();
                return null;
            });
            await(() -> !form.isBusy(), "the question was answered");
            answer[0] = true;
            refuse.set(new jakarta.mail.MessagingException("x", new java.net.ConnectException("Connection refused")));
            onEDT(() -> {
                form.send();
                return null;
            });
            await(() -> form.messageText().startsWith("No connection to smtp.mailgun.org"), "the refusal is said");
            assertTrue(session.getAllSentMails().isEmpty(), "a message that did not leave is not in the Sent list");
            assertTrue(session.getMailRecipients().isEmpty(), "and its addresses are not remembered");

            // sent: one row without the PDF, both addresses remembered
            refuse.set(null);
            onEDT(() -> {
                form.send();
                return null;
            });
            await(() -> form.messageText().equals("Sent to alice@example.org, bob@example.org through Mailgun (smtp.mailgun.org:587)."), "the send is reported");
            assertEquals(1, wire.size());
            assertArrayEquals(pdf, wire.getFirst().getAttachments()[0].getData(), "the message that left carries the PDF");
            List<MailHistory.Sent> kept = MailHistory.rows(session.getAllSentMails());
            assertEquals(1, kept.size());
            MailHistory.Sent one = kept.getFirst();
            assertEquals(List.of("alice@example.org"), one.to());
            assertEquals(List.of("bob@example.org"), one.cc());
            assertEquals("TLS review", one.subject());
            assertEquals("postmaster@mg.example.org", one.from());
            assertEquals("Mailgun (smtp.mailgun.org:587)", one.server());
            assertEquals("TLS-review.pdf (17 B)", one.attachment());
            assertEquals(0, one.message().getAttachments().length, "the stored row has no attachment");
            assertTrue(Math.abs(System.currentTimeMillis() - one.when()) < 60_000, "sent now");
            assertEquals(List.of("alice@example.org", "bob@example.org"), session.getMailRecipients());

            // the next form offers them while To is typed, and not the one already there
            MailSendForm next = onEDT(() -> {
                MailSendForm f = new MailSendForm(rows, "Second", () -> pdf, sender, null, null);
                f.setKnownRecipients(session.getMailRecipients());
                f.confirm = (title, question) -> true;
                f.fill("", "ali", "");
                return f;
            });
            assertEquals(List.of("alice@example.org"), onEDT(next::offeredForTo));
            onEDT(() -> {
                next.acceptForTo("alice@example.org");
                return null;
            });
            assertEquals("alice@example.org, ", onEDT(next::toText));
            onEDT(() -> {
                next.fill("", "alice@example.org, example", "");
                return null;
            });
            assertEquals(List.of("bob@example.org"), onEDT(next::offeredForTo), "an address already in the field is not offered again");
            onEDT(() -> {
                next.fill("", "alice@example.org, dana@example.org", "");
                next.send();
                return null;
            });
            await(() -> next.messageText().startsWith("Sent to alice@example.org, dana@example.org"), "the second send is reported");
            assertEquals(2, session.getAllSentMails().size());
            assertEquals(List.of("alice@example.org", "bob@example.org", "dana@example.org"), session.getMailRecipients(), "one row, each address once");

            // deleting a sent message forgets no address; forgetting an address deletes no message
            session.deleteSentMails(List.of(one.message()));
            assertEquals(1, session.getAllSentMails().size());
            assertEquals(3, session.getMailRecipients().size());
            session.saveMailRecipients(MailHistory.without(session.getMailRecipients(), List.of("bob@example.org")));
            assertEquals(List.of("alice@example.org", "dana@example.org"), session.getMailRecipients());
            assertEquals(1, session.getAllSentMails().size());
        } finally {
            session.logout();
        }
        assertTrue(session.getAllSentMails().isEmpty() && session.getMailRecipients().isEmpty(), "signed out: nothing");
        Session other = new Session(dsm);
        other.loginUsernamePassword(OTHER, OTHER_PWD.toCharArray());
        try {
            assertTrue(other.getAllSentMails().isEmpty(), "another subject's Sent list");
            assertTrue(other.getMailRecipients().isEmpty(), "another subject's addresses");
        } finally {
            other.logout();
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
