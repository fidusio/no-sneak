package io.xlogistx.nosneak.app.ui.mail;

import io.xlogistx.common.smtp.EmailRecipient;
import io.xlogistx.common.smtp.SMTPMessage;
import io.xlogistx.common.smtp.SMTPSender;
import io.xlogistx.nosneak.app.NSAppUtil;
import io.xlogistx.nosneak.app.NSAppUtil.MailText;
import io.xlogistx.shared.data.SMTPConfig;
import org.zoxweb.shared.filters.FilterType;

import javax.swing.table.AbstractTableModel;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * The pure rules of the Email page and of the Send by email form (2026-12-14; the maintainer:
 * "add email client to send reports from the chat … the content as PDF … store them inside the
 * database with username and password, and the SMTP server as well", then "just make it simple
 * with password"). No Swing component, no store, no network.
 * <p>
 * A mail server is io-xlogistx's {@link SMTPConfig}, an existing entity kept per subject:
 * {@code name} is its label (unique among the subject's servers), {@code host}, {@code port},
 * {@code user}, and {@code password} under {@code FilterType.ENCRYPT}, which the store seals.
 * <b>The server is only the server</b> (the maintainer: "SMTP config is just to configure the
 * mail server"): who the mail is from, who it goes to and what it carries is an
 * {@link SMTPMessage}, built by {@link #message} and sent by {@link SMTPSender}.
 * <p>
 * The connection is always encrypted, by the port: {@link SMTPSender#IMPLICIT_TLS_PORT} speaks
 * TLS from the first byte, any other port must upgrade with STARTTLS. That is the sender's rule;
 * {@link #security} only says it.
 */
public final class MailModel extends AbstractTableModel {

    public static final int LABEL_MAX = 60;
    /** The submission port, used when the Port field is left empty. */
    public static final int DEFAULT_PORT = 587;
    /** What a PDF made from a chat is called when its title gives no usable file name. */
    public static final String DEFAULT_ATTACHMENT = "report.pdf";
    private static final int ATTACHMENT_NAME_MAX = 80;

    public static final int COL_LABEL = NSAppUtil.MailColumn.LABEL.ordinal(),
            COL_HOST = NSAppUtil.MailColumn.HOST.ordinal(),
            COL_PORT = NSAppUtil.MailColumn.PORT.ordinal(),
            COL_USER = NSAppUtil.MailColumn.USER.ordinal(),
            COL_SECURITY = NSAppUtil.MailColumn.SECURITY.ordinal();

    /** A mail server as the page shows it. {@code server} comes from a list read without the password. */
    public record Row(SMTPConfig server, String label, String host, int port, String user) {
        public boolean matches(String query) {
            String q = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
            if (q.isEmpty()) return true;
            return label.toLowerCase(Locale.ROOT).contains(q) || host.toLowerCase(Locale.ROOT).contains(q)
                    || String.valueOf(port).contains(q) || user.toLowerCase(Locale.ROOT).contains(q);
        }

        /** {@code smtp.example.org:587}. */
        public String endpoint() {
            return host + ":" + port;
        }

        /** What a box or a question calls the server: {@code Label (smtp.example.org:587)}, or the endpoint alone. */
        public String summary() {
            return label.equalsIgnoreCase(host) ? endpoint() : label + " (" + endpoint() + ")";
        }

        @Override
        public String toString() {
            return summary();
        }
    }

    private final List<Row> rows = new ArrayList<>();

    public void setRows(List<Row> fresh) {
        rows.clear();
        rows.addAll(fresh);
        fireTableDataChanged();
    }

    public Row at(int modelRow) {
        return rows.get(modelRow);
    }

    public List<Row> all() {
        return List.copyOf(rows);
    }

    @Override
    public int getRowCount() {
        return rows.size();
    }

    @Override
    public int getColumnCount() {
        return NSAppUtil.MailColumn.values().length;
    }

    @Override
    public String getColumnName(int column) {
        return NSAppUtil.MailColumn.values()[column].getDisplayName();
    }

    @Override
    public boolean isCellEditable(int rowIndex, int columnIndex) {
        return false;
    }

    @Override
    public Object getValueAt(int rowIndex, int columnIndex) {
        Row r = rows.get(rowIndex);
        return switch (NSAppUtil.MailColumn.values()[columnIndex]) {
            case LABEL -> r.label();
            case HOST -> r.host();
            case PORT -> String.valueOf(r.port());
            case USER -> r.user();
            case SECURITY -> security(r.port());
        };
    }

    // ── the servers ─────────────────────────────────────────────────────────────────────────

    /** The stored servers sorted by label; a row with no host is left out. */
    public static List<Row> rows(List<SMTPConfig> servers) {
        List<Row> out = new ArrayList<>();
        if (servers != null) {
            for (SMTPConfig s : servers) {
                String host = str(s.getHost());
                if (host.isEmpty()) continue;
                String label = str(s.getName());
                out.add(new Row(s, label.isEmpty() ? host : label, host, s.getPort() > 0 ? s.getPort() : DEFAULT_PORT, str(s.getUser())));
            }
        }
        out.sort(Comparator.comparing(Row::label, String.CASE_INSENSITIVE_ORDER));
        return out;
    }

    /** The label a server is saved under: the one typed, or the host when none was. */
    public static String labelFor(String label, String host) {
        String l = str(label);
        return l.isEmpty() ? str(host) : l;
    }

    /** The port typed, {@link #DEFAULT_PORT} for a blank field, -1 when it is not a port. */
    public static int parsePort(String port) {
        String p = str(port);
        if (p.isEmpty()) return DEFAULT_PORT;
        try {
            int n = Integer.parseInt(p);
            return n >= 1 && n <= 65535 ? n : -1;
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    /** How the connection to this port is encrypted, in the page's words. */
    public static String security(int port) {
        return (port == SMTPSender.IMPLICIT_TLS_PORT ? MailText.SECURITY_TLS : MailText.SECURITY_STARTTLS).getDisplayName();
    }

    /**
     * Why this server cannot be saved, or null: a host without spaces, a port, a user, a free
     * label, and a password unless the row being edited ({@code selfGuid}) keeps its stored one.
     */
    public static String validate(String label, String host, String port, String user, boolean passwordTyped,
                                  List<Row> existing, String selfGuid) {
        String h = str(host);
        if (h.isEmpty() || h.chars().anyMatch(c -> Character.isWhitespace(c) || Character.isISOControl(c)))
            return MailText.NO_HOST.getDisplayName();
        if (parsePort(port) < 0) return MailText.BAD_PORT.getDisplayName();
        if (str(user).isEmpty()) return MailText.NO_USER.getDisplayName();
        if (!passwordTyped && selfGuid == null) return MailText.NO_PASSWORD.getDisplayName();
        String l = labelFor(label, h);
        if (l.length() > LABEL_MAX) return NSAppUtil.text(MailText.LABEL_TOO_LONG, LABEL_MAX);
        if (existing != null) {
            for (Row r : existing) {
                if (r.label().equalsIgnoreCase(l) && (selfGuid == null || !selfGuid.equals(r.server().getGUID())))
                    return NSAppUtil.text(MailText.LABEL_TAKEN, l);
            }
        }
        return null;
    }

    /** {@code 2 mail servers}, {@code 1 of 2 mail servers}, or {@code empty} when there is none. */
    public static String countText(int shown, int total, String empty) {
        if (total == 0) return empty;
        if (shown != total) return NSAppUtil.text(MailText.SHOWN, shown, total);
        return total == 1 ? MailText.ONE.getDisplayName() : NSAppUtil.text(MailText.MANY, total);
    }

    // ── a message ───────────────────────────────────────────────────────────────────────────

    /**
     * The addresses typed in a To or Cc field: separated by commas, semicolons or white space,
     * each once, lower-cased by the email filter, in the order typed.
     *
     * @throws IllegalArgumentException with the page's sentence, naming the first text that is not an address
     */
    public static List<String> addresses(String typed) {
        Set<String> out = new LinkedHashSet<>();
        for (String piece : str(typed).split("[,;\\s]+")) {
            if (piece.isEmpty()) continue;
            out.add(address(piece));
        }
        return new ArrayList<>(out);
    }

    /** One address through the email filter; the page's sentence when it is not one. */
    public static String address(String typed) {
        try {
            return FilterType.EMAIL.validate(typed);
        } catch (RuntimeException e) {
            throw new IllegalArgumentException(NSAppUtil.text(MailText.BAD_ADDRESS, str(typed)));
        }
    }

    /**
     * Why this message cannot be sent, or null: a server, a sender that is an address when one
     * is typed, at least one recipient, every address valid, a subject and a file name.
     */
    public static String validateSend(Row server, String from, String to, String cc, String subject, String attachment) {
        return validateSend(server, from, to, cc, subject, attachment, true);
    }

    /** @param withPdf false when no PDF goes with the message: its file name is then not asked for */
    public static String validateSend(Row server, String from, String to, String cc, String subject, String attachment, boolean withPdf) {
        if (server == null) return MailText.PICK_SERVER.getDisplayName();
        try {
            if (!str(from).isEmpty()) address(from);
            if (addresses(to).isEmpty()) return MailText.NO_TO.getDisplayName();
            addresses(cc);
        } catch (IllegalArgumentException e) {
            return e.getMessage();
        }
        if (str(subject).isEmpty()) return MailText.NO_SUBJECT.getDisplayName();
        if (withPdf && str(attachment).isEmpty()) return MailText.NO_ATTACHMENT_NAME.getDisplayName();
        return null;
    }

    /**
     * A PDF's file name from a title or from what was typed: characters a file system or a mail
     * client may refuse become a dash, the name is cut to a sane length and ends with
     * {@code .pdf}; {@link #DEFAULT_ATTACHMENT} when nothing usable is left.
     */
    public static String attachmentName(String title) {
        String t = str(title);
        if (t.toLowerCase(Locale.ROOT).endsWith(".pdf")) t = t.substring(0, t.length() - 4);
        StringBuilder sb = new StringBuilder();
        boolean dash = false;
        for (int i = 0; i < t.length(); i++) {
            char c = t.charAt(i);
            boolean keep = Character.isLetterOrDigit(c) || c == '.' || c == '_' || c == '-';
            if (keep) {
                sb.append(c);
                dash = false;
            } else if (!dash && sb.length() > 0) {
                sb.append('-');
                dash = true;
            }
        }
        String name = sb.toString().replaceAll("^[-.]+|[-.]+$", "");
        if (name.length() > ATTACHMENT_NAME_MAX) name = name.substring(0, ATTACHMENT_NAME_MAX).replaceAll("[-.]+$", "");
        return name.isEmpty() ? DEFAULT_ATTACHMENT : name + ".pdf";
    }

    /**
     * The message to hand to {@link SMTPSender}: the sender (left unset when blank, so the
     * server's user is used), the recipients, the subject, the text and one attachment.
     * The fields must have passed {@link #validateSend}.
     */
    public static SMTPMessage message(String from, String to, String cc, String subject, String text,
                                      String attachment, byte[] pdf) {
        SMTPMessage message = new SMTPMessage(str(subject), text == null ? "" : text);
        if (!str(from).isEmpty()) message.setFrom(address(from));
        for (String a : addresses(to)) message.addRecipient(EmailRecipient.Type.TO, a);
        for (String a : addresses(cc)) message.addRecipient(EmailRecipient.Type.CC, a);
        if (pdf != null) message.addAttachment(attachmentName(attachment), pdf);
        return message;
    }

    /** An extra attachment of a send (2026-12-28): the file name the recipient sees and its bytes. */
    public record Extra(String name, byte[] data) {
        public long size() {
            return data == null ? 0 : data.length;
        }

        /** {@code report.json (34 KB)}. */
        @Override
        public String toString() {
            return NSAppUtil.text(MailText.EXTRA_LINE, name, sizeText(size()));
        }
    }

    /** The extra attachments of one message may not be larger than this together. */
    public static final long EXTRAS_MAX_BYTES = 20L * 1024 * 1024;

    /**
     * A file name no attachment of the message has yet: {@code wanted}, else {@code name-2.ext},
     * {@code name-3.ext}. Characters a mail client may refuse become {@code _}.
     */
    public static String extraName(java.util.Collection<String> taken, String wanted) {
        String clean = str(wanted).replaceAll("[\\\\/:*?\"<>|\\p{Cntrl}]", "_");
        if (clean.isEmpty()) clean = "attachment";
        int dot = clean.lastIndexOf('.');
        String base = dot > 0 ? clean.substring(0, dot) : clean, ext = dot > 0 ? clean.substring(dot) : "";
        String name = clean;
        for (int n = 2; containsIgnoreCase(taken, name); n++) name = base + "-" + n + ext;
        return name;
    }

    private static boolean containsIgnoreCase(java.util.Collection<String> names, String name) {
        for (String n : names) if (n.equalsIgnoreCase(name)) return true;
        return false;
    }

    public static long totalSize(List<Extra> extras) {
        long total = 0;
        for (Extra e : extras) total += e.size();
        return total;
    }

    /** {@link #message(String, String, String, String, String, String, byte[])} with the extra attachments after the PDF. */
    public static SMTPMessage message(String from, String to, String cc, String subject, String text,
                                      String attachment, byte[] pdf, List<Extra> extras) {
        SMTPMessage message = message(from, to, cc, subject, text, attachment, pdf);
        if (extras != null) for (Extra e : extras) message.addAttachment(e.name(), e.data());
        return message;
    }

    /** The send question with the extra attachments listed, each by name and size. */
    public static String confirmText(Row server, String from, String to, String cc, String attachment, long bytes, List<Extra> extras) {
        return confirmText(server, from, to, cc, attachment, bytes, extras, true);
    }

    /**
     * The send question for any message (2026-12-28): with or without the PDF, with or without
     * extra files. What leaves is always named: the PDF and its size, each extra file and its
     * size, the server, the sender, every recipient.
     */
    public static String confirmText(Row server, String from, String to, String cc, String attachment, long bytes,
                                     List<Extra> extras, boolean withPdf) {
        boolean files = extras != null && !extras.isEmpty();
        String sender = str(from).isEmpty() ? server.user() : address(from);
        String recipients = String.join(", ", addresses(to));
        StringBuilder sb = new StringBuilder(withPdf
                ? NSAppUtil.text(MailText.CONFIRM, attachmentName(attachment), sizeText(bytes), server.summary(), sender, recipients)
                : NSAppUtil.text(MailText.CONFIRM_NO_PDF, server.summary(), sender, recipients));
        List<String> copies = addresses(cc);
        if (!copies.isEmpty()) sb.append(NSAppUtil.text(MailText.CONFIRM_CC, String.join(", ", copies)));
        if (files) {
            StringBuilder lines = new StringBuilder();
            for (Extra e : extras) lines.append(lines.length() == 0 ? "" : "\n").append("  ").append(e);
            sb.append(NSAppUtil.text(MailText.CONFIRM_EXTRAS, lines));
        }
        MailText note = withPdf ? (files ? MailText.CONFIRM_NOTE_EXTRAS : MailText.CONFIRM_NOTE)
                : (files ? MailText.CONFIRM_NOTE_FILES : MailText.CONFIRM_NOTE_MESSAGE);
        return sb.append(note.getDisplayName()).toString();
    }

    /** The short message Send test message sends: no attachment, to the one address given. */
    public static SMTPMessage testMessage(Row server, String to) {
        SMTPMessage message = new SMTPMessage(MailText.TEST_SUBJECT.getDisplayName(),
                NSAppUtil.text(MailText.TEST_BODY, server.label(), server.endpoint()));
        message.addRecipient(EmailRecipient.Type.TO, address(to));
        return message;
    }

    /** The question before a send: the attachment and its size, the server, the sender, every recipient. */
    public static String confirmText(Row server, String from, String to, String cc, String attachment, long bytes) {
        String sender = str(from).isEmpty() ? server.user() : address(from);
        StringBuilder sb = new StringBuilder(NSAppUtil.text(MailText.CONFIRM, attachmentName(attachment), sizeText(bytes),
                server.summary(), sender, String.join(", ", addresses(to))));
        List<String> copies = addresses(cc);
        if (!copies.isEmpty()) sb.append(NSAppUtil.text(MailText.CONFIRM_CC, String.join(", ", copies)));
        return sb.append(MailText.CONFIRM_NOTE.getDisplayName()).toString();
    }

    /** {@code 512 B}, {@code 34 KB}, {@code 1.4 MB}. */
    public static String sizeText(long bytes) {
        if (bytes < 1024) return bytes + " B";
        if (bytes < 1024 * 1024) return (bytes + 512) / 1024 + " KB";
        return String.format(Locale.ROOT, "%.1f MB", bytes / (1024.0 * 1024.0));
    }

    /**
     * A failed send in a plain sentence. The mail library wraps the cause, so the chain is
     * walked: a refused login, a host that does not resolve, no connection, a timeout, a TLS
     * failure, an address the server refused; anything else is shown with its own reason.
     */
    public static String failureText(Throwable failure, Row server) {
        String host = server == null ? "" : server.host();
        Throwable deepest = failure;
        for (Throwable t = failure; t != null; t = cause(t)) {
            deepest = t;
            String type = t.getClass().getName();
            if (type.endsWith("AuthenticationFailedException")) return MailText.FAIL_AUTH.getDisplayName();
            if (t instanceof java.net.UnknownHostException) return NSAppUtil.text(MailText.FAIL_HOST, host);
            if (t instanceof java.net.SocketTimeoutException) return NSAppUtil.text(MailText.FAIL_TIMEOUT, host);
            if (t instanceof java.net.ConnectException || t instanceof java.net.NoRouteToHostException)
                return NSAppUtil.text(MailText.FAIL_CONNECT, host);
            if (t instanceof javax.net.ssl.SSLException) return NSAppUtil.text(MailText.FAIL_TLS, host, reason(t));
            if (type.endsWith("SendFailedException") || type.endsWith("SMTPAddressFailedException")
                    || type.endsWith("SMTPSenderFailedException"))
                return NSAppUtil.text(MailText.FAIL_RECIPIENT, reason(deepestOf(t)));
            String m = t.getMessage();
            if (m != null && m.contains("STARTTLS")) return NSAppUtil.text(MailText.FAIL_TLS, host, reason(t));
        }
        return NSAppUtil.text(MailText.FAIL_OTHER, reason(deepest));
    }

    /** The next exception down: a mail exception keeps it as its "next exception", not always as its cause. */
    private static Throwable cause(Throwable t) {
        Throwable next = t.getCause();
        if (next == null && t instanceof jakarta.mail.MessagingException m) next = m.getNextException();
        return next == t ? null : next;
    }

    private static Throwable deepestOf(Throwable t) {
        Throwable d = t;
        for (Throwable n = cause(t); n != null; n = cause(n)) d = n;
        return d;
    }

    private static String reason(Throwable t) {
        String m = t == null ? null : t.getMessage();
        return str(m).isEmpty() ? (t == null ? "" : t.getClass().getSimpleName()) : m.trim();
    }

    private static String str(String s) {
        return s == null ? "" : s.trim();
    }
}
