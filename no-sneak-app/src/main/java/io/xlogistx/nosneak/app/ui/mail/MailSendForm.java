package io.xlogistx.nosneak.app.ui.mail;

import io.xlogistx.common.smtp.SMTPMessage;
import io.xlogistx.gui.GUIUtil;
import io.xlogistx.gui.IconUtil;
import io.xlogistx.gui.InlineMessage;
import io.xlogistx.gui.UITokens;
import io.xlogistx.nosneak.ai.assistant.AssistantUtil;
import io.xlogistx.nosneak.app.NSAppUtil;
import io.xlogistx.nosneak.app.NSAppUtil.MailText;
import io.xlogistx.nosneak.app.ui.mail.MailModel.Row;
import net.miginfocom.swing.MigLayout;

import javax.swing.*;
import java.awt.*;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.function.BiPredicate;
import java.util.function.Consumer;

/**
 * The Send by email form (2026-12-14): a PDF made from a chat, attached to a message the subject
 * addresses. The mail server box lists the subject's servers; From starts as the last sender
 * used; To, Cc, the subject, the message's text and the PDF's file name are typed here.
 * <p>
 * <b>Nothing is sent without the confirmation</b>, which names the attachment and its size, the
 * server, the sender and every recipient. The PDF is built once, off the event thread, the
 * first time Preview or Send needs it. A send is one message, tried once: the server's refusal
 * is shown as a plain sentence and nothing is sent again by itself.
 */
public class MailSendForm extends JPanel {

    private final String title;
    private final Callable<byte[]> pdfSource;
    private final MailSender sender;
    private final Consumer<String> rememberFrom;

    private final JComboBox<Row> serverBox = new JComboBox<>();
    private final JTextField from = new JTextField();
    private final JTextField to = new JTextField();
    private final JTextField cc = new JTextField();
    private final JTextField subject = new JTextField();
    private final JTextArea note = new JTextArea(4, 20);
    private final JTextField attachment = new JTextField();
    private final InlineMessage message = new InlineMessage();
    private final JButton preview = new JButton(new IconUtil.PDFIcon(16));
    private final JButton send = new JButton(IconUtil.svgIcon("io/xlogistx/gui/icons/mail.svg", 16, Color.WHITE));
    private final JButton cancel = new JButton();

    private byte[] pdf;
    private boolean busy;
    private String lastMessage = "";
    private Runnable onClose = () -> {
    };
    private Consumer<String> onSent = _ -> {
    };

    /** Asks before a send: (dialog title, question) → go. A field so a test can answer. */
    BiPredicate<String, String> confirm = (dialogTitle, question) -> JOptionPane.showConfirmDialog(this, question, dialogTitle,
            JOptionPane.OK_CANCEL_OPTION, JOptionPane.QUESTION_MESSAGE) == JOptionPane.OK_OPTION;

    /**
     * @param servers      the subject's mail servers, at least one
     * @param title        what the PDF is: the subject and the file name the form starts with
     * @param pdf          builds the PDF; called once, off the event thread
     * @param from         the sender the form starts with, or null for the server's user
     * @param rememberFrom told the sender's address of a message that was sent
     */
    public MailSendForm(List<Row> servers, String title, Callable<byte[]> pdf, MailSender sender,
                        String from, Consumer<String> rememberFrom) {
        super(new MigLayout("insets 18, gapx 10, gapy 8, wrap 2, hidemode 3", "[][grow,fill]", "[][][][][][grow,fill][][][]"));
        this.title = title == null ? "" : title;
        this.pdfSource = pdf;
        this.sender = sender;
        this.rememberFrom = rememberFrom;
        setName(NSAppUtil.MailSendForm.DIALOG.getName());

        for (Row r : servers) serverBox.addItem(r);
        serverBox.setName(NSAppUtil.MailSendForm.SERVER_BOX.getName());
        serverBox.setToolTipText(NSAppUtil.MailSendForm.SERVER_BOX.getDescription());
        add(GUIUtil.applyProp(new JLabel(), NSAppUtil.MailSendForm.SERVER));
        add(serverBox, "wmin 0");

        add(GUIUtil.applyProp(new JLabel(), NSAppUtil.MailSendForm.FROM));
        add(GUIUtil.applyProp(this.from, NSAppUtil.MailSendForm.FROM_FIELD), "wmin 0");
        if (from != null) this.from.setText(from);
        serverBox.addActionListener(_ -> senderPlaceholder());
        senderPlaceholder();

        add(GUIUtil.applyProp(new JLabel(), NSAppUtil.MailSendForm.TO));
        add(GUIUtil.applyProp(to, NSAppUtil.MailSendForm.TO_FIELD), "wmin 0");
        add(GUIUtil.applyProp(new JLabel(), NSAppUtil.MailSendForm.CC));
        add(GUIUtil.applyProp(cc, NSAppUtil.MailSendForm.CC_FIELD), "wmin 0");
        add(GUIUtil.applyProp(new JLabel(), NSAppUtil.MailSendForm.SUBJECT));
        add(GUIUtil.applyProp(subject, NSAppUtil.MailSendForm.SUBJECT_FIELD), "wmin 0");
        subject.setText(this.title);

        JLabel noteLabel = GUIUtil.applyProp(new JLabel(), NSAppUtil.MailSendForm.NOTE);
        noteLabel.setVerticalAlignment(SwingConstants.TOP);
        add(noteLabel, "aligny top, gaptop 6");
        note.setName(NSAppUtil.MailSendForm.NOTE_AREA.getName());
        note.setToolTipText(NSAppUtil.MailSendForm.NOTE_AREA.getDescription());
        note.setLineWrap(true);
        note.setWrapStyleWord(true);
        note.setText(MailText.DEFAULT_NOTE.getDisplayName());
        JScrollPane noteScroll = new JScrollPane(note);
        noteScroll.setMinimumSize(new Dimension(0, 60));
        add(noteScroll, "wmin 0, hmin 60");

        add(GUIUtil.applyProp(new JLabel(), NSAppUtil.MailSendForm.ATTACHMENT));
        JPanel file = new JPanel(new MigLayout("insets 0, gapx 8", "[grow,fill][]"));
        file.setOpaque(false);
        GUIUtil.applyProp(attachment, NSAppUtil.MailSendForm.ATTACHMENT_FIELD);
        attachment.setText(MailModel.attachmentName(this.title));
        file.add(attachment, "wmin 0");
        UITokens.link(GUIUtil.applyProp(preview, NSAppUtil.MailSendForm.PREVIEW));
        preview.addActionListener(_ -> previewPDF());
        file.add(preview, "wmin pref");
        add(file, "wmin 0");

        message.setName(NSAppUtil.MailSendForm.MESSAGE.getName());
        add(message, "span 2, growx, wmin 0");

        JPanel buttons = new JPanel(new MigLayout("insets 0, gapx 8", "[][]push"));
        buttons.setOpaque(false);
        UITokens.primary(GUIUtil.applyProp(send, NSAppUtil.MailSendForm.SEND));
        send.addActionListener(_ -> send());
        buttons.add(send, "wmin pref");
        GUIUtil.applyProp(cancel, NSAppUtil.MailSendForm.CANCEL);
        cancel.addActionListener(_ -> onClose.run());
        buttons.add(cancel, "wmin pref");
        add(buttons, "span 2, growx, gaptop 6");
    }

    /** Told the sentence that reports a message the server accepted, just before the form closes. */
    public void setOnSent(Consumer<String> onSent) {
        if (onSent != null) this.onSent = onSent;
    }

    /** What Cancel and a successful send do: the dialog that holds the form closes itself. */
    public void setOnClose(Runnable onClose) {
        if (onClose != null) this.onClose = onClose;
    }

    /** An empty From means the picked server's user: the field says so. */
    private void senderPlaceholder() {
        Row server = (Row) serverBox.getSelectedItem();
        from.putClientProperty("JTextField.placeholderText", server == null ? "" : server.user());
    }

    private void setBusy(boolean on) {
        busy = on;
        send.setEnabled(!on);
        preview.setEnabled(!on);
    }

    private void say(char kind, String text) {
        lastMessage = text;
        switch (kind) {
            case 'e' -> message.error(text);
            case 'k' -> message.ok(text);
            default -> message.info(text);
        }
    }

    /** Builds the PDF once, off the event thread, then hands it on; a failure is said on the form. */
    private void withPDF(Consumer<byte[]> then) {
        if (pdf != null) {
            then.accept(pdf);
            return;
        }
        setBusy(true);
        say('i', MailText.BUILDING.getDisplayName());
        new SwingWorker<byte[], Void>() {
            @Override
            protected byte[] doInBackground() throws Exception {
                return pdfSource.call();
            }

            @Override
            protected void done() {
                setBusy(false);
                try {
                    pdf = get();
                } catch (Exception e) {
                    say('e', NSAppUtil.text(MailText.PDF_FAILED, reason(e)));
                    return;
                }
                message.clear();
                lastMessage = "";
                then.accept(pdf);
            }
        }.execute();
    }

    private void previewPDF() {
        if (busy) return;
        withPDF(bytes -> AssistantUtil.showPDF(preview, NSAppUtil.MailSendForm.PREVIEW_DIALOG.getDisplayName(), () -> bytes));
    }

    /**
     * Checks the fields, builds the PDF, asks once with every recipient named, then sends off the
     * event thread. Declined, nothing leaves; refused by the server, the reason is said and
     * nothing is sent again.
     */
    void send() {
        if (busy) return;
        Row server = (Row) serverBox.getSelectedItem();
        String why = MailModel.validateSend(server, from.getText(), to.getText(), cc.getText(), subject.getText(), attachment.getText());
        if (why != null) {
            say('e', why);
            return;
        }
        String sender0 = from.getText(), to0 = to.getText(), cc0 = cc.getText(), subject0 = subject.getText(),
                note0 = note.getText(), file0 = attachment.getText();
        withPDF(bytes -> {
            if (!confirm.test(NSAppUtil.MailSendForm.CONFIRM_DIALOG.getDisplayName(),
                    MailModel.confirmText(server, sender0, to0, cc0, file0, bytes.length))) return;
            SMTPMessage mail = MailModel.message(sender0, to0, cc0, subject0, note0, file0, bytes);
            String recipients = String.join(", ", MailModel.addresses(to0 + " " + cc0));
            setBusy(true);
            say('i', NSAppUtil.text(MailText.SENDING, recipients));
            new SwingWorker<Void, Void>() {
                @Override
                protected Void doInBackground() throws Exception {
                    sender.send(server, mail);
                    return null;
                }

                @Override
                protected void done() {
                    setBusy(false);
                    try {
                        get();
                    } catch (Exception e) {
                        Throwable cause = e instanceof ExecutionException && e.getCause() != null ? e.getCause() : e;
                        say('e', cause instanceof IllegalStateException ? cause.getMessage() : MailModel.failureText(cause, server));
                        return;
                    }
                    say('k', NSAppUtil.text(MailText.SENT, recipients, server.summary()));
                    if (rememberFrom != null && !sender0.isBlank()) rememberFrom.accept(sender0.trim());
                    // sent: the window has nothing left to do and closes; its owner is told what was sent
                    onSent.accept(lastMessage);
                    onClose.run();
                }
            }.execute();
        });
    }

    private static String reason(Exception e) {
        Throwable cause = e instanceof ExecutionException && e.getCause() != null ? e.getCause() : e;
        return cause.getMessage() != null ? cause.getMessage() : cause.getClass().getSimpleName();
    }

    // ── for a test ──────────────────────────────────────────────────────────────────────────

    void fill(String fromText, String toText, String ccText) {
        from.setText(fromText);
        to.setText(toText);
        cc.setText(ccText);
    }

    void pickServer(String label) {
        for (int i = 0; i < serverBox.getItemCount(); i++) {
            if (serverBox.getItemAt(i).label().equalsIgnoreCase(label)) serverBox.setSelectedIndex(i);
        }
    }

    String messageText() {
        return message.hasMessage() ? lastMessage : "";
    }

    boolean isBusy() {
        return busy;
    }

    String subjectText() {
        return subject.getText();
    }

    String attachmentText() {
        return attachment.getText();
    }

    String fromText() {
        return from.getText();
    }
}
