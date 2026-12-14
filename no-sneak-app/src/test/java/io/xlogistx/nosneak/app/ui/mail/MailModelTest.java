package io.xlogistx.nosneak.app.ui.mail;

import io.xlogistx.common.smtp.SMTPMessage;
import io.xlogistx.common.smtp.SMTPSender;
import io.xlogistx.shared.data.SMTPConfig;
import jakarta.mail.AuthenticationFailedException;
import jakarta.mail.MessagingException;
import jakarta.mail.SendFailedException;
import jakarta.mail.internet.MimeMessage;
import jakarta.mail.internet.MimeMultipart;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The pure rules of the Email page and of the Send by email form (2026-12-14): what makes a mail
 * server saveable, how typed addresses are read, the PDF's file name, the message that is handed
 * to the sender (and the mail the sender composes from it), the question before a send, and a
 * failure said as a plain sentence. No store, no window, no network.
 */
class MailModelTest {

    private static SMTPConfig server(String guid, String label, String host, int port, String user) {
        SMTPConfig s = new SMTPConfig();
        s.setGUID(guid);
        s.setName(label);
        s.setHost(host);
        s.setPort(port);
        s.setUser(user);
        return s;
    }

    @Test
    void theRulesOfAMailServer() {
        assertNotNull(MailModel.validate("", "", "587", "u", true, List.of(), null), "no host");
        assertNotNull(MailModel.validate("", "smtp host", "587", "u", true, List.of(), null), "a host with a space");
        assertNotNull(MailModel.validate("", "smtp.example.org", "70000", "u", true, List.of(), null), "not a port");
        assertNotNull(MailModel.validate("", "smtp.example.org", "", " ", true, List.of(), null), "no user");
        assertEquals("Give the server's password.", MailModel.validate("", "smtp.example.org", "", "u", false, List.of(), null),
                "a new server needs its password");
        assertNull(MailModel.validate("", "smtp.example.org", "", "u", true, List.of(), null), "the label and the port are optional");
        assertEquals(587, MailModel.parsePort(" "), "an empty port is the submission port");
        assertEquals(-1, MailModel.parsePort("smtp"));

        List<MailModel.Row> rows = MailModel.rows(List.of(
                server("g1", "Mailgun", "smtp.mailgun.org", 465, "postmaster@mg.example.org"),
                server("g2", null, "mail.example.org", 0, "ops"),
                new SMTPConfig()));
        assertEquals(2, rows.size(), "a row with no host is left out");
        assertEquals("mail.example.org", rows.getFirst().label(), "no label: the host");
        assertEquals("mail.example.org:587", rows.getFirst().endpoint(), "no port: 587");
        assertEquals("mail.example.org:587", rows.getFirst().summary(), "the host is not said twice");
        assertEquals("Mailgun (smtp.mailgun.org:465)", rows.get(1).summary());
        assertNotNull(MailModel.validate("mailgun", "other.example.org", "", "u", true, rows, null), "a taken label");
        assertNull(MailModel.validate("mailgun", "other.example.org", "", "u", false, rows, "g1"),
                "its own label while edited, and the stored password kept");
        assertTrue(rows.get(1).matches("465") && rows.get(1).matches("POSTMASTER") && !rows.get(1).matches("ops"));
        assertEquals("1 of 2 mail servers", MailModel.countText(1, 2, "none"));
        assertEquals("1 mail server", MailModel.countText(1, 1, "none"));
        assertEquals("none", MailModel.countText(0, 0, "none"));
        assertEquals("TLS from the start", MailModel.security(465));
        assertEquals("STARTTLS required", MailModel.security(587));
        assertEquals("STARTTLS required", MailModel.security(25));
    }

    @Test
    void addressesAreReadAsTyped() {
        assertEquals(List.of("a@example.org", "b@example.org", "c@example.org"),
                MailModel.addresses(" A@Example.org, b@example.org;\n c@example.org  a@example.org "),
                "commas, semicolons and spaces separate; each address once, lower-cased");
        assertTrue(MailModel.addresses("  ").isEmpty());
        IllegalArgumentException bad = assertThrows(IllegalArgumentException.class, () -> MailModel.addresses("a@example.org, nobody"));
        assertEquals("\"nobody\" is not an email address.", bad.getMessage());
    }

    @Test
    void thePdfGetsAFileNameARecipientCanOpen() {
        assertEquals("TLS-review-of-10.0.0.5.pdf", MailModel.attachmentName("TLS review of 10.0.0.5"));
        assertEquals("a-b-c.pdf", MailModel.attachmentName(" a/b\\c?.pdf "));
        assertEquals("chat-selection.pdf", MailModel.attachmentName("chat (selection)"));
        assertEquals(MailModel.DEFAULT_ATTACHMENT, MailModel.attachmentName("???"));
        assertEquals(MailModel.DEFAULT_ATTACHMENT, MailModel.attachmentName(null));
        String cut = MailModel.attachmentName("x".repeat(300));
        assertTrue(cut.length() <= 84 && cut.endsWith(".pdf"), cut);
    }

    @Test
    void aSendIsRefusedUntilItIsComplete() {
        MailModel.Row row = MailModel.rows(List.of(server("g1", "Mailgun", "smtp.mailgun.org", 587, "postmaster@mg.example.org"))).getFirst();
        assertEquals("Pick the mail server to send through.", MailModel.validateSend(null, "", "a@example.org", "", "s", "r.pdf"));
        assertEquals("Give at least one recipient in To.", MailModel.validateSend(row, "", " ", "", "s", "r.pdf"));
        assertEquals("\"me\" is not an email address.", MailModel.validateSend(row, "me", "a@example.org", "", "s", "r.pdf"));
        assertEquals("\"x\" is not an email address.", MailModel.validateSend(row, "", "a@example.org", "x", "s", "r.pdf"));
        assertEquals("Give the message a subject.", MailModel.validateSend(row, "", "a@example.org", "", " ", "r.pdf"));
        assertEquals("Give the PDF a file name.", MailModel.validateSend(row, "", "a@example.org", "", "s", " "));
        assertNull(MailModel.validateSend(row, "", "a@example.org", "", "s", "r.pdf"), "From and Cc are optional");
    }

    @Test
    void theMessageCarriesThePdfAndTheSenderComposesItAsAnAttachment() throws Exception {
        byte[] pdf = "%PDF-1.7 sample".getBytes();
        SMTPMessage message = MailModel.message("Reports@Example.org", "a@example.org b@example.org", "c@example.org",
                "Scan review", "See the attachment.", "Scan review", pdf);
        assertEquals("reports@example.org", message.getFrom());
        assertArrayEquals(new String[]{"a@example.org", "b@example.org"}, message.getTo());
        assertArrayEquals(new String[]{"c@example.org"}, message.getCC());
        assertEquals("Scan review", message.getSubject());
        assertEquals(1, message.getAttachments().length);
        assertEquals("Scan-review.pdf", message.getAttachments()[0].getName());
        assertArrayEquals(pdf, message.getAttachments()[0].getData());

        // what the sender puts on the wire from it
        SMTPConfig cfg = new SMTPConfig("smtp.mailgun.org", 587, "postmaster@mg.example.org", "secret");
        MimeMessage mail = SMTPSender.toMimeMessage(null, cfg, message);
        assertTrue(mail.isMimeType("multipart/mixed"), mail.getContentType());
        MimeMultipart parts = (MimeMultipart) mail.getContent();
        assertEquals(2, parts.getCount());
        assertEquals("Scan-review.pdf", parts.getBodyPart(1).getFileName());
        assertTrue(parts.getBodyPart(1).isMimeType("application/pdf"));

        // no From typed: the server's user is the sender
        SMTPMessage bare = MailModel.message(" ", "a@example.org", "", "s", "t", "r", pdf);
        assertNull(bare.getFrom());
        assertEquals("postmaster@mg.example.org", SMTPSender.toMimeMessage(null, cfg, bare).getFrom()[0].toString());
    }

    @Test
    void theTestMessageHasNoAttachment() {
        MailModel.Row row = MailModel.rows(List.of(server("g1", "Mailgun", "smtp.mailgun.org", 587, "postmaster@mg.example.org"))).getFirst();
        SMTPMessage test = MailModel.testMessage(row, "Me@Example.org");
        assertArrayEquals(new String[]{"me@example.org"}, test.getTo());
        assertEquals("NoSneak test message", test.getSubject());
        assertTrue(test.getContent().contains("Mailgun") && test.getContent().contains("smtp.mailgun.org:587"), test.getContent());
        assertEquals(0, test.getAttachments().length);
    }

    @Test
    void theQuestionNamesTheServerTheSenderAndEveryRecipient() {
        MailModel.Row row = MailModel.rows(List.of(server("g1", "Mailgun", "smtp.mailgun.org", 587, "postmaster@mg.example.org"))).getFirst();
        String q = MailModel.confirmText(row, "", "a@example.org, b@example.org", "c@example.org", "Scan review", 34 * 1024);
        assertEquals("""
                Send "Scan-review.pdf" (34 KB) by email?

                Through: Mailgun (smtp.mailgun.org:587)
                From: postmaster@mg.example.org
                To: a@example.org, b@example.org
                Cc: c@example.org

                The PDF leaves this computer and your encrypted store.""", q);
        String noCc = MailModel.confirmText(row, "reports@example.org", "a@example.org", "", "r", 100);
        assertTrue(noCc.contains("From: reports@example.org") && !noCc.contains("Cc:") && noCc.contains("(100 B)"), noCc);
        assertEquals("1.5 MB", MailModel.sizeText(1024 * 1024 * 3 / 2));
    }

    @Test
    void aFailureIsSaidInAPlainSentence() {
        MailModel.Row row = MailModel.rows(List.of(server("g1", "Mailgun", "smtp.mailgun.org", 587, "postmaster@mg.example.org"))).getFirst();
        assertEquals("The mail server refused the user name or the password.",
                MailModel.failureText(new AuthenticationFailedException("535 5.7.0 Mailgun is not loving your login or password"), row));
        assertEquals("The host smtp.mailgun.org was not found. Check the host name.",
                MailModel.failureText(new MessagingException("Unknown SMTP host", new java.net.UnknownHostException("smtp.mailgun.org")), row));
        assertEquals("No connection to smtp.mailgun.org. Check the host, the port and the network.",
                MailModel.failureText(new MessagingException("Could not connect", new java.net.ConnectException("refused")), row));
        assertEquals("smtp.mailgun.org did not answer in time.",
                MailModel.failureText(new MessagingException("x", new java.net.SocketTimeoutException("Read timed out")), row));
        assertEquals("The encrypted connection to smtp.mailgun.org could not be set up: PKIX path building failed",
                MailModel.failureText(new MessagingException("x", new javax.net.ssl.SSLHandshakeException("PKIX path building failed")), row));
        assertEquals("The encrypted connection to smtp.mailgun.org could not be set up: STARTTLS is required but host does not support STARTTLS",
                MailModel.failureText(new MessagingException("STARTTLS is required but host does not support STARTTLS"), row));
        assertEquals("The mail server refused the message: 550 5.1.1 no such user",
                MailModel.failureText(new SendFailedException("Invalid Addresses", new MessagingException("550 5.1.1 no such user")), row));
        assertEquals("The message was not sent: something else", MailModel.failureText(new RuntimeException("something else"), row));
    }
}
