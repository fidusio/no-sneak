package io.xlogistx.nosneak.app.ui.mail;

import io.xlogistx.common.smtp.SMTPMessage;
import io.xlogistx.gui.GUIUtil;
import io.xlogistx.gui.IconUtil;
import io.xlogistx.gui.InlineMessage;
import io.xlogistx.gui.RichTextEditor;
import io.xlogistx.gui.UITokens;
import io.xlogistx.nosneak.ai.assistant.AssistantUtil;
import io.xlogistx.nosneak.app.NSAppUtil;
import io.xlogistx.nosneak.app.NSAppUtil.MailText;
import io.xlogistx.nosneak.app.ui.mail.MailModel.Extra;
import io.xlogistx.nosneak.app.ui.mail.MailModel.Row;
import io.xlogistx.nosneak.app.ui.utility.AppPrefs;
import io.xlogistx.nosneak.app.ui.utility.Session;
import io.xlogistx.scan.data.ProbeType;
import io.xlogistx.scan.data.ReportContent;
import net.miginfocom.swing.MigLayout;

import javax.swing.*;
import java.awt.*;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiFunction;
import java.util.function.Supplier;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.function.BiPredicate;
import java.util.function.Consumer;

/**
 * The Send by email form (2026-12-14): a PDF made from a chat, attached to a message the subject
 * addresses. The mail server box lists the subject's servers; From starts as the last sender
 * used; To, Cc, the subject, the message's text and the PDF's file name are typed here.
 * <p>
 * <b>The message is written formatted</b> (2026-12-20): gui-audio's {@link RichTextEditor}, a
 * toolbar over the text (bold, italic, underline, headings, lists, link, colour). What is sent
 * is the HTML document the editor writes out; the mail sender finds out by itself that it is
 * HTML and adds the plain text copy. The confirmation shows the message as it will arrive.
 * <p>
 * <b>Nothing is sent without the confirmation</b>, which names the attachment and its size, the
 * server, the sender and every recipient. The PDF is built once, off the event thread, the
 * first time Preview or Send needs it. A send is one message, tried once: the server's refusal
 * is shown as a plain sentence and nothing is sent again by itself.
 * <p>
 * <b>Extra attachments</b> (2026-12-28): files from this computer, scan results of the
 * subject's history and probe definitions of their library go with the PDF, each a file of its
 * own; the confirmation lists every one by name and size.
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
    private final RichTextEditor note = new RichTextEditor();
    /** The message of the send being confirmed, shown formatted in the question. */
    private String confirmContent = "";
    private final JTextField attachment = new JTextField();
    private final InlineMessage message = new InlineMessage();
    private final JButton preview = new JButton(new IconUtil.PDFIcon(16));
    private final JButton send = new JButton(IconUtil.svgIcon("io/xlogistx/gui/icons/mail.svg", 16, Color.WHITE));
    private final JButton cancel = new JButton();
    /** Selected = the chat's PDF goes with the message (2026-12-28: the PDF is optional). */
    private final JCheckBox includePdf = new JCheckBox();

    /** The subject's session, for the scan results and probes offered as attachments; null = files only. */
    private final Session session;
    private final DefaultListModel<Extra> extras = new DefaultListModel<>();
    private final JList<Extra> extrasList = new JList<>(extras);
    private final JScrollPane extrasScroll = new JScrollPane(extrasList);
    private final JButton removeExtras = new JButton();

    /** Picks rows of a list: (dialog title, the rows) → the picked indexes. A field so a test can answer. */
    BiFunction<String, List<String>, int[]> pick = (dialogTitle, rows) -> {
        JList<String> list = new JList<>(rows.toArray(new String[0]));
        list.setVisibleRowCount(Math.min(14, Math.max(4, rows.size())));
        JScrollPane scroll = new JScrollPane(list);
        scroll.setPreferredSize(new Dimension(460, scroll.getPreferredSize().height));
        return JOptionPane.showConfirmDialog(this, scroll, dialogTitle, JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION
                ? list.getSelectedIndices() : new int[0];
    };

    /** Asks for files on this computer. A field so a test can answer. */
    Supplier<List<File>> chooseFiles = () -> {
        JFileChooser chooser = new JFileChooser(AppPrefs.fileDirectory());
        chooser.setDialogTitle(NSAppUtil.MailSendForm.EXTRAS_FILES_DIALOG.getDisplayName());
        chooser.setMultiSelectionEnabled(true);
        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) return List.of();
        File[] picked = chooser.getSelectedFiles();
        if (picked.length > 0) AppPrefs.fileDirectory(picked[0].getParentFile());
        return List.of(picked);
    };

    /** The addresses the subject sent to before, offered while To and Cc are typed (2026-12-18). */
    private List<String> knownRecipients = List.of();
    private byte[] pdf;
    private boolean busy;
    private String lastMessage = "";
    private Runnable onClose = () -> {
    };
    private Consumer<String> onSent = _ -> {
    };

    /** Asks before a send: (dialog title, question) → go. A field so a test can answer. */
    BiPredicate<String, String> confirm = (dialogTitle, question) -> JOptionPane.showConfirmDialog(this, confirmBody(question), dialogTitle,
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
        this(servers, title, pdf, sender, from, rememberFrom, null);
    }

    /** @param session the subject's session: its scan results and probes can be added as attachments; null = files from disk only */
    public MailSendForm(List<Row> servers, String title, Callable<byte[]> pdf, MailSender sender,
                        String from, Consumer<String> rememberFrom, Session session) {
        super(new MigLayout("insets 18, gapx 10, gapy 8, wrap 2, hidemode 3", "[][grow,fill]", "[][][][][][grow,fill][][][][]"));
        this.session = session;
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
        toSuggest = io.xlogistx.gui.TokenSuggest.install(to, () -> knownRecipients);
        io.xlogistx.gui.TokenSuggest.install(cc, () -> knownRecipients);
        add(GUIUtil.applyProp(new JLabel(), NSAppUtil.MailSendForm.SUBJECT));
        add(GUIUtil.applyProp(subject, NSAppUtil.MailSendForm.SUBJECT_FIELD), "wmin 0");
        subject.setText(this.title);

        JLabel noteLabel = GUIUtil.applyProp(new JLabel(), NSAppUtil.MailSendForm.NOTE);
        noteLabel.setVerticalAlignment(SwingConstants.TOP);
        add(noteLabel, "aligny top, gaptop 6");
        note.getTextPane().setName(NSAppUtil.MailSendForm.NOTE_AREA.getName());
        note.getTextPane().setToolTipText(NSAppUtil.MailSendForm.NOTE_AREA.getDescription());
        RichTextEditor.Tool[] tools = RichTextEditor.Tool.values();
        NSAppUtil.MailSendForm[] toolTexts = {NSAppUtil.MailSendForm.TOOL_BOLD, NSAppUtil.MailSendForm.TOOL_ITALIC,
                NSAppUtil.MailSendForm.TOOL_UNDERLINE, NSAppUtil.MailSendForm.TOOL_HEADING1, NSAppUtil.MailSendForm.TOOL_HEADING2,
                NSAppUtil.MailSendForm.TOOL_BULLETS, NSAppUtil.MailSendForm.TOOL_NUMBERS, NSAppUtil.MailSendForm.TOOL_LINK,
                NSAppUtil.MailSendForm.TOOL_COLOR, NSAppUtil.MailSendForm.TOOL_CLEAR};
        for (int i = 0; i < tools.length; i++) GUIUtil.applyProp(note.button(tools[i]), toolTexts[i]);
        note.setLinkPrompt(NSAppUtil.MailSendForm.LINK_DIALOG.getDisplayName(), MailText.LINK_PROMPT.getDisplayName());
        // a message written on the Email page has no PDF to announce: it starts empty
        note.setText(pdf == null ? "" : MailText.DEFAULT_NOTE.getDisplayName());
        note.setMinimumSize(new Dimension(0, 110));
        add(note, "wmin 0, hmin 110");

        JLabel attachmentLabel = GUIUtil.applyProp(new JLabel(), NSAppUtil.MailSendForm.ATTACHMENT);
        add(attachmentLabel);
        JPanel file = new JPanel(new MigLayout("insets 0, gapx 8", "[][grow,fill][]"));
        file.setOpaque(false);
        // the PDF is optional (2026-12-28): unselected, the message goes without it
        GUIUtil.applyProp(includePdf, NSAppUtil.MailSendForm.PDF_INCLUDE);
        includePdf.setOpaque(false);
        includePdf.setSelected(pdf != null);
        includePdf.addActionListener(_ -> {
            attachment.setEnabled(includePdf.isSelected());
            preview.setEnabled(includePdf.isSelected() && !busy);
        });
        file.add(includePdf, "wmin pref");
        GUIUtil.applyProp(attachment, NSAppUtil.MailSendForm.ATTACHMENT_FIELD);
        attachment.setText(MailModel.attachmentName(this.title));
        file.add(attachment, "wmin 0");
        UITokens.link(GUIUtil.applyProp(preview, NSAppUtil.MailSendForm.PREVIEW));
        preview.addActionListener(_ -> previewPDF());
        file.add(preview, "wmin pref");
        add(file, "wmin 0");
        // no PDF to offer (a message written on the Email page): the row is not shown
        attachmentLabel.setVisible(pdf != null);
        file.setVisible(pdf != null);

        JLabel extrasLabel = GUIUtil.applyProp(new JLabel(), NSAppUtil.MailSendForm.EXTRAS);
        add(extrasLabel, "aligny top, gaptop 2");
        JPanel more = new JPanel(new MigLayout("insets 0, gapx 12, gapy 4, wrap 1, hidemode 3", "[grow,fill]"));
        more.setOpaque(false);
        JPanel links = new JPanel(new io.xlogistx.gui.WrapLayout(FlowLayout.LEFT, 12, 0));
        links.setOpaque(false);
        JButton addFiles = UITokens.link(GUIUtil.applyProp(new JButton(), NSAppUtil.MailSendForm.EXTRAS_FILES));
        addFiles.addActionListener(_ -> addFiles());
        links.add(addFiles);
        if (session != null) {
            JButton addScans = UITokens.link(GUIUtil.applyProp(new JButton(), NSAppUtil.MailSendForm.EXTRAS_SCANS));
            addScans.addActionListener(_ -> addScans());
            links.add(addScans);
            JButton addProbes = UITokens.link(GUIUtil.applyProp(new JButton(), NSAppUtil.MailSendForm.EXTRAS_PROBES));
            addProbes.addActionListener(_ -> addProbes());
            links.add(addProbes);
        }
        UITokens.link(GUIUtil.applyProp(removeExtras, NSAppUtil.MailSendForm.EXTRAS_REMOVE));
        removeExtras.addActionListener(_ -> removeSelectedExtras());
        removeExtras.setVisible(false);
        links.add(removeExtras);
        more.add(links, "wmin 0");
        extrasList.setName(NSAppUtil.MailSendForm.EXTRAS_LIST.getName());
        extrasList.setToolTipText(NSAppUtil.MailSendForm.EXTRAS_LIST.getDescription());
        extrasList.setVisibleRowCount(3);
        extrasScroll.setVisible(false);
        more.add(extrasScroll, "wmin 0, hmax 84");
        add(more, "wmin 0");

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

    private final io.xlogistx.gui.TokenSuggest toSuggest;

    /** The addresses offered while To and Cc are typed: the ones the subject sent to before. */
    public void setKnownRecipients(List<String> addresses) {
        knownRecipients = addresses == null ? List.of() : List.copyOf(addresses);
    }

    /** What To offers as it stands; for a test. */
    List<String> offeredForTo() {
        return toSuggest.offered();
    }

    /** Picks one of the addresses To offers; for a test. */
    void acceptForTo(String address) {
        toSuggest.accept(address);
    }

    String toText() {
        return to.getText();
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
        preview.setEnabled(!on && includePdf.isSelected());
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

    // ── extra attachments ───────────────────────────────────────────────────────────────────

    /** Runs {@code work} off the event thread, then {@code then} on it; a failure is said on the form. */
    private <T> void off(Callable<T> work, Consumer<T> then) {
        if (busy) return;
        setBusy(true);
        say('i', MailText.EXTRA_READING.getDisplayName());
        new SwingWorker<T, Void>() {
            @Override
            protected T doInBackground() throws Exception {
                return work.call();
            }

            @Override
            protected void done() {
                setBusy(false);
                T out;
                try {
                    out = get();
                } catch (Exception e) {
                    say('e', NSAppUtil.text(MailText.EXTRA_FAILED, reason(e)));
                    return;
                }
                message.clear();
                lastMessage = "";
                then.accept(out);
            }
        }.execute();
    }

    /** What reading files gave: the attachments, and the first reason one was left out. */
    private record Read(List<Extra> extras, String problem) {
    }

    /** Add files: every picked file of this computer, read off the event thread. */
    void addFiles() {
        List<File> files = chooseFiles.get();
        if (files == null || files.isEmpty()) return;
        off(() -> {
            List<Extra> read = new ArrayList<>();
            String problem = null;
            for (File f : files) {
                try {
                    byte[] data = Files.readAllBytes(f.toPath());
                    if (data.length == 0) {
                        if (problem == null) problem = NSAppUtil.text(MailText.EXTRA_EMPTY, f.getName());
                    } else {
                        read.add(new Extra(f.getName(), data));
                    }
                } catch (java.io.IOException | RuntimeException e) {
                    if (problem == null) problem = NSAppUtil.text(MailText.EXTRA_UNREADABLE, f.getName(), e.getMessage());
                }
            }
            return new Read(read, problem);
        }, read -> {
            addExtras(read.extras());
            if (read.problem() != null) say('e', read.problem());
        });
    }

    /** Add scan results: the history is listed, the picked reports are read whole and attached as JSON files. */
    void addScans() {
        if (session == null) return;
        off(session::getAllScanResults, rows -> {
            if (rows.isEmpty()) {
                say('i', MailText.EXTRA_NO_SCANS.getDisplayName());
                return;
            }
            List<String> labels = new ArrayList<>();
            for (ReportContent r : rows) labels.add(r.getDescription() == null || r.getDescription().isBlank() ? r.getName() : r.getName() + "  \u00b7  " + r.getDescription());
            int[] picked = pick.apply(NSAppUtil.MailSendForm.EXTRAS_SCANS_DIALOG.getDisplayName(), labels);
            if (picked == null || picked.length == 0) return;
            off(() -> {
                List<Extra> read = new ArrayList<>();
                for (int i : picked) {
                    ReportContent whole = session.getScanResult(rows.get(i).getGUID()); // a listed row carries no content
                    if (whole == null || whole.getContent() == null || whole.getContent().isBlank()) continue;
                    read.add(new Extra(io.xlogistx.nosneak.app.ui.scan.ScanTransfer.safeName(whole.getName()) + ".json",
                            whole.getContent().getBytes(StandardCharsets.UTF_8)));
                }
                return read;
            }, this::addExtras);
        });
    }

    /** Add probes: the library is listed, the picked definitions are attached as JSON files. */
    void addProbes() {
        if (session == null) return;
        off(session::getAllProbes, rows -> {
            if (rows.isEmpty()) {
                say('i', MailText.EXTRA_NO_PROBES.getDisplayName());
                return;
            }
            List<ProbeType> sorted = new ArrayList<>(rows);
            sorted.sort((a, b) -> String.valueOf(a.getName()).compareToIgnoreCase(String.valueOf(b.getName())));
            List<String> labels = new ArrayList<>();
            for (ProbeType p : sorted) labels.add(p.getName());
            int[] picked = pick.apply(NSAppUtil.MailSendForm.EXTRAS_PROBES_DIALOG.getDisplayName(), labels);
            if (picked == null || picked.length == 0) return;
            List<Extra> read = new ArrayList<>();
            for (int i : picked) {
                ProbeType p = sorted.get(i);
                if (p.getDefinition() == null || p.getDefinition().isBlank()) continue;
                read.add(new Extra(p.getName() + ".json", p.getDefinition().getBytes(StandardCharsets.UTF_8)));
            }
            addExtras(read);
        });
    }

    /**
     * Adds the attachments, each under a file name no other attachment has. All or none: a
     * batch that would take the extra files past {@link MailModel#EXTRAS_MAX_BYTES} is refused.
     */
    void addExtras(List<Extra> more) {
        if (more == null || more.isEmpty()) return;
        List<Extra> now = extras();
        if (MailModel.totalSize(now) + MailModel.totalSize(more) > MailModel.EXTRAS_MAX_BYTES) {
            say('e', NSAppUtil.text(MailText.EXTRA_TOO_BIG, MailModel.sizeText(MailModel.EXTRAS_MAX_BYTES)));
            return;
        }
        List<String> taken = new ArrayList<>();
        taken.add(MailModel.attachmentName(attachment.getText()));
        for (Extra e : now) taken.add(e.name());
        List<String> added = new ArrayList<>();
        for (Extra e : more) {
            String name = MailModel.extraName(taken, e.name());
            taken.add(name);
            added.add(name);
            extras.addElement(new Extra(name, e.data()));
        }
        say('i', NSAppUtil.text(MailText.EXTRA_ADDED, String.join(", ", added)));
        showExtras();
    }

    private void removeSelectedExtras() {
        int[] rows = extrasList.getSelectedIndices();
        for (int i = rows.length - 1; i >= 0; i--) extras.remove(rows[i]);
        showExtras();
    }

    private void showExtras() {
        boolean some = !extras.isEmpty();
        extrasScroll.setVisible(some);
        removeExtras.setVisible(some);
        revalidate();
        repaint();
    }

    /** The extra attachments as they stand, in the order they were added. */
    List<Extra> extras() {
        List<Extra> out = new ArrayList<>();
        for (int i = 0; i < extras.size(); i++) out.add(extras.get(i));
        return out;
    }

    /** Selects rows of the extras list and presses Remove; for a test. */
    void removeExtras(int... rows) {
        extrasList.setSelectedIndices(rows);
        removeSelectedExtras();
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
        boolean withPdf = withPdf();
        String why = MailModel.validateSend(server, from.getText(), to.getText(), cc.getText(), subject.getText(), attachment.getText(), withPdf);
        if (why != null) {
            say('e', why);
            return;
        }
        String sender0 = from.getText(), to0 = to.getText(), cc0 = cc.getText(), subject0 = subject.getText(),
                note0 = note.getHTML(), file0 = attachment.getText();
        List<Extra> extras0 = extras();
        Consumer<byte[]> go = bytes -> {
            confirmContent = note0;
            if (!confirm.test(NSAppUtil.MailSendForm.CONFIRM_DIALOG.getDisplayName(),
                    MailModel.confirmText(server, sender0, to0, cc0, file0, bytes == null ? 0 : bytes.length, extras0, withPdf))) return;
            SMTPMessage mail = MailModel.message(sender0, to0, cc0, subject0, note0, file0, bytes, extras0);
            String recipients = String.join(", ", MailModel.addresses(to0 + " " + cc0));
            setBusy(true);
            say('i', NSAppUtil.text(MailText.SENDING, recipients));
            new SwingWorker<String, Void>() {
                /** Sends, then keeps the message in the Sent list; returns why it was not kept, or null. */
                @Override
                protected String doInBackground() throws Exception {
                    sender.send(server, mail);
                    try {
                        sender.record(server, mail);
                        return null;
                    } catch (Exception e) {
                        // the message left: a history that could not be written is said, not thrown
                        return reason(e);
                    }
                }

                @Override
                protected void done() {
                    setBusy(false);
                    String notRecorded;
                    try {
                        notRecorded = get();
                    } catch (Exception e) {
                        Throwable cause = e instanceof ExecutionException && e.getCause() != null ? e.getCause() : e;
                        say('e', cause instanceof IllegalStateException ? cause.getMessage() : MailModel.failureText(cause, server));
                        return;
                    }
                    String sentText = NSAppUtil.text(MailText.SENT, recipients, server.summary());
                    say('k', notRecorded == null ? sentText : NSAppUtil.text(MailText.NOT_RECORDED, sentText, notRecorded));
                    if (rememberFrom != null && !sender0.isBlank()) rememberFrom.accept(sender0.trim());
                    // sent: the window has nothing left to do and closes; its owner is told what was sent
                    onSent.accept(lastMessage);
                    onClose.run();
                }
            }.execute();
        };
        if (withPdf) withPDF(go);
        else go.accept(null); // no PDF: nothing to build, the message and the extra files only
    }

    /** True when the chat's PDF goes with the message: there is one and its box is selected. */
    boolean withPdf() {
        return pdfSource != null && includePdf.isSelected();
    }

    /** Selects or unselects Attach the PDF; for a test. */
    void includePdf(boolean on) {
        if (includePdf.isSelected() != on) includePdf.doClick();
    }

    /** What the question shows: the sentence that names the recipients, then the message as it will arrive. */
    Object confirmBody(String question) {
        if (confirmContent.isEmpty()) return question;
        JEditorPane view = RichTextEditor.viewer(confirmContent);
        view.setName(NSAppUtil.MailSendForm.CONFIRM_PREVIEW.getName());
        view.setToolTipText(NSAppUtil.MailSendForm.CONFIRM_PREVIEW.getDescription());
        JScrollPane scroll = new JScrollPane(view);
        scroll.setPreferredSize(new Dimension(520, 220));
        JLabel caption = new JLabel(NSAppUtil.MailSendForm.CONFIRM_PREVIEW.getDisplayName());
        caption.setBorder(BorderFactory.createEmptyBorder(8, 0, 2, 0));
        return new Object[]{question, caption, scroll};
    }

    /** The message editor; for a test. */
    RichTextEditor noteEditor() {
        return note;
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

    void subject(String text) {
        subject.setText(text);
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
