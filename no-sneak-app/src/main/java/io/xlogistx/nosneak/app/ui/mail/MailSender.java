package io.xlogistx.nosneak.app.ui.mail;

import io.xlogistx.common.smtp.SMTPMessage;
import io.xlogistx.common.smtp.SMTPSender;
import io.xlogistx.nosneak.app.NSAppUtil;
import io.xlogistx.nosneak.app.NSAppUtil.MailText;
import io.xlogistx.nosneak.app.ui.utility.Session;
import io.xlogistx.shared.data.SMTPConfig;

/**
 * Sends one message through one of the subject's mail servers (2026-12-14). The one place the
 * app reads a mail server whole, password included: {@link #send} reads the row for its owner,
 * hands it to the transport and keeps nothing. One message, one try: a refusal is thrown to the
 * caller as it came and nothing is sent again.
 */
public final class MailSender {

    /** What puts a message on the wire; {@link SMTPSender#sendEmail} in the application, a recorder in a test. */
    @FunctionalInterface
    public interface Transport {
        void send(SMTPConfig server, SMTPMessage message) throws Exception;
    }

    private final Session session;
    private final Transport transport;

    public MailSender(Session session) {
        this(session, SMTPSender::sendEmail);
    }

    public MailSender(Session session, Transport transport) {
        this.session = session;
        this.transport = transport;
    }

    /**
     * Blocking, never on the event thread: opens a connection to the server, signs in and sends.
     *
     * @param server the server as the list shows it; its stored row is read again, with the password
     * @throws IllegalStateException when the server is no longer in the subject's store
     * @throws Exception             the mail library's failure, for {@link MailModel#failureText}
     */
    public void send(MailModel.Row server, SMTPMessage message) throws Exception {
        SMTPConfig whole = session.getMailServer(server.server().getGUID());
        if (whole == null) throw new IllegalStateException(NSAppUtil.text(MailText.GONE, server.label()));
        transport.send(whole, message);
    }

    /**
     * Keeps a message the server accepted (2026-12-18): a row in the subject's Sent list,
     * without the attachment's bytes, and its To and Cc addresses among the remembered
     * recipients. Blocking, never on the event thread. The test message is not recorded.
     */
    public void record(MailModel.Row server, SMTPMessage message) {
        session.saveSentMail(MailHistory.record(server, message, System.currentTimeMillis()));
        session.saveMailRecipients(MailHistory.withRecipientsOf(session.getMailRecipients(), message));
    }
}
