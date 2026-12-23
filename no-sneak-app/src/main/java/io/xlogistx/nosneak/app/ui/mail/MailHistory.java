package io.xlogistx.nosneak.app.ui.mail;

import io.xlogistx.common.smtp.EmailRecipient;
import io.xlogistx.common.smtp.SMTPMessage;
import io.xlogistx.nosneak.app.NSAppUtil;
import io.xlogistx.nosneak.app.NSAppUtil.MailText;
import org.zoxweb.shared.data.DataContent;

import javax.swing.table.AbstractTableModel;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.TreeSet;

/**
 * The pure rules of the Email page's <b>Sent</b> and <b>Recipients</b> lists (2026-12-18; the
 * maintainer: "keep history of the sent emails so we can delete them later on … keep a history
 * of the people we send email to, so … don't have to enter it every time"). No Swing component,
 * no store, no network; the table model of the Sent list is this class.
 * <p>
 * <b>A sent message</b> is kept as an {@link SMTPMessage} row, the existing entity the message
 * was sent as, per subject: the sender, To, Cc, the subject and the text as they left, the
 * creation time = when it was sent, {@code canonical_id} = the mail server it went through and
 * {@code description} = the attachment's file name and size. <b>The attachment's bytes are not
 * kept</b> (the maintainer's pick): a PDF made from a chat may carry scan results and would make
 * the store grow. Only a message the server accepted is recorded; a test message is not.
 * <p>
 * <b>The recipients</b> are one {@link DataContent} row marked {@link #RECIPIENTS_ID}, one
 * address per line, kept apart from the history: deleting a sent message forgets no address.
 */
public final class MailHistory extends AbstractTableModel {

    /** {@code canonical_id} of the one {@link DataContent} row that holds a subject's remembered addresses. */
    public static final String RECIPIENTS_ID = "mail-recipients";

    public static final int COL_WHEN = NSAppUtil.MailSentColumn.WHEN.ordinal(),
            COL_TO = NSAppUtil.MailSentColumn.TO.ordinal(),
            COL_SUBJECT = NSAppUtil.MailSentColumn.SUBJECT.ordinal(),
            COL_SERVER = NSAppUtil.MailSentColumn.SERVER.ordinal(),
            COL_ATTACHMENT = NSAppUtil.MailSentColumn.ATTACHMENT.ordinal();

    /** A sent message as the page shows it. */
    public record Sent(SMTPMessage message, long when, String server, String from, List<String> to, List<String> cc,
                       String subject, String text, String attachment) {
        public String whenText() {
            return when <= 0 ? "" : new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.ROOT).format(new Date(when));
        }

        public boolean matches(String query) {
            String q = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
            if (q.isEmpty()) return true;
            return (whenText() + "\n" + server + "\n" + from + "\n" + String.join(" ", to) + "\n" + String.join(" ", cc) + "\n"
                    + subject + "\n" + attachment).toLowerCase(Locale.ROOT).contains(q);
        }
    }

    private final List<Sent> rows = new ArrayList<>();

    public void setRows(List<Sent> fresh) {
        rows.clear();
        rows.addAll(fresh);
        fireTableDataChanged();
    }

    public Sent at(int modelRow) {
        return rows.get(modelRow);
    }

    public List<Sent> all() {
        return List.copyOf(rows);
    }

    @Override
    public int getRowCount() {
        return rows.size();
    }

    @Override
    public int getColumnCount() {
        return NSAppUtil.MailSentColumn.values().length;
    }

    @Override
    public String getColumnName(int column) {
        return NSAppUtil.MailSentColumn.values()[column].getDisplayName();
    }

    @Override
    public boolean isCellEditable(int rowIndex, int columnIndex) {
        return false;
    }

    @Override
    public Object getValueAt(int rowIndex, int columnIndex) {
        Sent s = rows.get(rowIndex);
        return switch (NSAppUtil.MailSentColumn.values()[columnIndex]) {
            case WHEN -> s.whenText();
            case TO -> String.join(", ", s.to());
            case SUBJECT -> s.subject();
            case SERVER -> s.server();
            case ATTACHMENT -> s.attachment();
        };
    }

    // ── the sent messages ───────────────────────────────────────────────────────────────────

    /**
     * The row to keep for a message the server accepted: a copy without the attachment's bytes.
     * The sender is the one typed, else the server's user when that is an address.
     *
     * @param when the time it was sent, in milliseconds
     */
    public static SMTPMessage record(MailModel.Row server, SMTPMessage sent, long when) {
        SMTPMessage row = new SMTPMessage(str(sent.getSubject()), sent.getContent() == null ? "" : sent.getContent());
        String from = str(sent.getFrom());
        if (from.isEmpty() && server != null) from = server.user();
        try {
            if (!from.isEmpty()) row.setFrom(from);
        } catch (RuntimeException notAnAddress) {
            // a server user that is no address: the row then names no sender
        }
        for (String a : sent.getTo()) row.addRecipient(EmailRecipient.Type.TO, a);
        for (String a : sent.getCC()) row.addRecipient(EmailRecipient.Type.CC, a);
        row.setCanonicalID(server == null ? "" : server.summary());
        List<String> files = new ArrayList<>();
        for (DataContent a : sent.getAttachments()) {
            files.add(NSAppUtil.text(MailText.SENT_ATTACHMENT, a.getName(), MailModel.sizeText(a.getData() == null ? 0 : a.getData().length)));
        }
        row.setDescription(String.join(", ", files));
        row.setName(str(sent.getSubject()));
        row.setCreationTime(when);
        return row;
    }

    /** The stored messages, the newest first. */
    public static List<Sent> rows(List<SMTPMessage> stored) {
        List<Sent> out = new ArrayList<>();
        if (stored != null) {
            for (SMTPMessage m : stored) {
                out.add(new Sent(m, m.getCreationTime(), str(m.getCanonicalID()), str(m.getFrom()), List.of(m.getTo()), List.of(m.getCC()),
                        str(m.getSubject()), m.getContent() == null ? "" : m.getContent(), str(m.getDescription())));
            }
        }
        out.sort(Comparator.comparingLong(Sent::when).reversed());
        return out;
    }

    /** {@code 2 sent messages}, {@code 1 of 2 sent messages}, or the empty text. */
    public static String countText(int shown, int total) {
        if (total == 0) return MailText.SENT_EMPTY.getDisplayName();
        if (shown != total) return NSAppUtil.text(MailText.SENT_SHOWN, shown, total);
        return total == 1 ? MailText.SENT_ONE.getDisplayName() : NSAppUtil.text(MailText.SENT_MANY, total);
    }

    // ── the recipients ──────────────────────────────────────────────────────────────────────

    /** The addresses a stored recipients row holds, sorted, each once; empty for null. */
    public static List<String> recipients(DataContent row) {
        TreeSet<String> out = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        if (row != null && row.getData() != null) {
            for (String line : new String(row.getData(), StandardCharsets.UTF_8).split("\\R")) {
                if (!line.isBlank()) out.add(line.trim());
            }
        }
        return new ArrayList<>(out);
    }

    /** {@code known} with the To and Cc addresses of {@code sent} added, sorted, each once. */
    public static List<String> withRecipientsOf(Collection<String> known, SMTPMessage sent) {
        TreeSet<String> out = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        if (known != null) out.addAll(known);
        for (String a : sent.getTo()) out.add(a);
        for (String a : sent.getCC()) out.add(a);
        return new ArrayList<>(out);
    }

    /** {@code known} without {@code gone}, case ignored. */
    public static List<String> without(Collection<String> known, Collection<String> gone) {
        TreeSet<String> out = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        if (known != null) out.addAll(known);
        if (gone != null) out.removeAll(new ArrayList<>(gone));
        return new ArrayList<>(out);
    }

    /** The recipients row to store: {@code target} (or a new row) holding {@code addresses}, one per line. */
    public static DataContent fillRecipients(DataContent target, Collection<String> addresses) {
        DataContent dc = target != null ? target : new DataContent();
        dc.setCanonicalID(RECIPIENTS_ID);
        dc.setName(RECIPIENTS_ID);
        StringBuilder sb = new StringBuilder();
        for (String a : addresses) if (!str(a).isEmpty()) sb.append(a.trim()).append('\n');
        dc.setData(sb.toString().getBytes(StandardCharsets.UTF_8));
        return dc;
    }

    /** {@code 3 addresses}, or the empty text. */
    public static String recipientCountText(int total) {
        if (total == 0) return MailText.RECIPIENTS_EMPTY.getDisplayName();
        return total == 1 ? MailText.RECIPIENTS_ONE.getDisplayName() : NSAppUtil.text(MailText.RECIPIENTS_MANY, total);
    }

    private static String str(String s) {
        return s == null ? "" : s.trim();
    }
}
