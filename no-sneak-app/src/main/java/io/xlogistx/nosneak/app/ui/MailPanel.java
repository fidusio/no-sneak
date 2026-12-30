package io.xlogistx.nosneak.app.ui;

import io.xlogistx.gui.BackgroundTask;
import io.xlogistx.gui.CardStack;
import io.xlogistx.gui.GUIUtil;
import io.xlogistx.gui.IconUtil;
import io.xlogistx.gui.InlineMessage;
import io.xlogistx.gui.KeyValuePanel;
import io.xlogistx.gui.PagePanel;
import io.xlogistx.gui.Tables;
import io.xlogistx.gui.UITokens;
import io.xlogistx.gui.WrapLabel;
import io.xlogistx.nosneak.app.NSAppUtil;
import io.xlogistx.nosneak.app.NSAppUtil.MailEditor;
import io.xlogistx.nosneak.app.NSAppUtil.MailPage;
import io.xlogistx.nosneak.app.NSAppUtil.MailText;
import io.xlogistx.nosneak.app.ui.mail.MailHistory;
import io.xlogistx.nosneak.app.ui.mail.MailModel;
import io.xlogistx.nosneak.app.ui.mail.MailModel.Row;
import io.xlogistx.nosneak.app.ui.mail.MailSendForm;
import io.xlogistx.nosneak.app.ui.mail.MailSender;
import io.xlogistx.nosneak.app.ui.utility.AppContext;
import io.xlogistx.nosneak.app.ui.utility.AppPrefs;
import io.xlogistx.shared.data.SMTPConfig;
import net.miginfocom.swing.MigLayout;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.TableRowSorter;
import java.awt.*;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.function.BiFunction;
import java.util.function.BiPredicate;
import java.util.function.Consumer;

/**
 * The Email page (2026-12-14; the maintainer: "add email client to send reports from the chat …
 * we can store them inside the database with username and password, and the SMTP server as
 * well", then "just make it simple with password"). A table of the mail servers the subject
 * keeps (io-xlogistx's {@link SMTPConfig} rows: a label, a host, a port, a user, a password the
 * store seals) with an editor and a <b>Send test message</b> button.
 * <p>
 * The page is also where the chat's <i>Send by email</i> lands: {@link #mail} opens the
 * {@link MailSendForm} on a PDF the assistant builds. <b>Nothing is sent by itself</b>: a
 * message goes out only from that form, or as the test message, each after the subject's own
 * confirmation that names the recipients, once, with the server's answer shown as it came.
 * <p>
 * A list on screen holds no password: the rows are a projected read, and the whole row is read
 * only to save an edit and to send.
 */
public class MailPanel extends JPanel {

    private static final String CARD_LIST = "list", CARD_EDIT = "edit", DETAIL_HOWTO = "howto", DETAIL_SERVER = "server";

    private final AppContext ctx;
    private final MailSender sender;
    private final CardStack cards = new CardStack();
    private final CardStack detailCards = new CardStack();

    private final MailModel model = new MailModel();
    private final JTable table = new JTable(model);
    private final TableRowSorter<MailModel> sorter = new TableRowSorter<>(model);
    private final JTextField search = new JTextField();
    private final JLabel count = new JLabel();
    private final InlineMessage status = new InlineMessage();
    private String lastStatus = "";
    private boolean busy;

    private final JLabel serverTitle = new JLabel();
    private final JButton edit = new JButton(new IconUtil.EditIcon(16));
    private final JButton delete = new JButton(new IconUtil.DeleteIcon(16));
    private final JButton test = new JButton(IconUtil.svgIcon("io/xlogistx/gui/icons/mail.svg", 16));
    private final KeyValuePanel facts = new KeyValuePanel(96);

    private final JLabel editorTitle = new JLabel();
    private final JTextField labelField = new JTextField();
    private final JCheckBox trustBox = new JCheckBox();
    private final JTextField hostField = new JTextField();
    private final JTextField portField = new JTextField();
    private final JTextField userField = new JTextField();
    private final JPasswordField passwordField = new JPasswordField();
    private final InlineMessage editorMessage = new InlineMessage();
    private final JButton save = new JButton(IconUtil.svgIcon("io/xlogistx/gui/icons/save.svg", 16, Color.WHITE));
    /** The row the editor is changing; null for a new server. */
    private Row editing;

    // the Sent and Recipients tabs (2026-12-18)
    private static final int TAB_SERVERS = 0, TAB_SENT = 1, TAB_RECIPIENTS = 2;
    private static final String SENT_HOWTO = "howto", SENT_MESSAGE = "message";
    private final JTabbedPane tabs = new JTabbedPane();
    private final MailHistory sentModel = new MailHistory();
    private final JTable sentTable = new JTable(sentModel);
    private final TableRowSorter<MailHistory> sentSorter = new TableRowSorter<>(sentModel);
    private final JTextField sentSearch = new JTextField();
    private final JLabel sentCount = new JLabel();
    private final JButton sentDelete = new JButton(new IconUtil.DeleteIcon(16));
    private final JButton sentDeleteAll = new JButton();
    private final CardStack sentDetail = new CardStack();
    private final JLabel sentTitle = new JLabel();
    private final KeyValuePanel sentFacts = new KeyValuePanel(96);
    private final JEditorPane sentText = io.xlogistx.gui.RichTextEditor.viewer("");
    private final DefaultListModel<String> recipientModel = new DefaultListModel<>();
    private final JList<String> recipientList = new JList<>(recipientModel);
    private final JLabel recipientCount = new JLabel();
    private final JButton recipientDelete = new JButton(new IconUtil.DeleteIcon(16));

    /** Asks before a server is deleted: (dialog title, question) → go. A field so a test can answer. */
    BiPredicate<String, String> confirm = (title, question) -> JOptionPane.showConfirmDialog(this, question, title,
            JOptionPane.OK_CANCEL_OPTION, JOptionPane.QUESTION_MESSAGE) == JOptionPane.OK_OPTION;
    /** Asks where a test message goes: (question, the address offered) → the address, or null to give up. A field so a test can answer. */
    BiFunction<String, String, String> askAddress = (question, offered) -> (String) JOptionPane.showInputDialog(this, question,
            MailPage.TEST_DIALOG.getDisplayName(), JOptionPane.QUESTION_MESSAGE, null, null, offered);
    /** Shows the Send by email form; a field so a test takes the form without a window. */
    Consumer<MailSendForm> showForm = this::showFormDialog;
    /** Says that no mail server is saved yet; a field so a test hears it without a dialog. */
    Consumer<String> noServer = text -> JOptionPane.showMessageDialog(this, text,
            NSAppUtil.MailSendForm.NO_SERVER_DIALOG.getDisplayName(), JOptionPane.INFORMATION_MESSAGE);

    public MailPanel(AppContext ctx, MailSender sender) {
        super(new BorderLayout());
        this.ctx = ctx;
        this.sender = sender;
        setName(MailPage.PAGE.getName());
        cards.add(buildListPage(), CARD_LIST);
        cards.add(buildEditorPage(), CARD_EDIT);
        add(cards.view(), BorderLayout.CENTER);
        cards.show(CARD_LIST);

        ctx.session().onAuthChange(e -> SwingUtilities.invokeLater(() -> {
            // nothing is read at sign-in (2026-12-14): showPage() reads when the page is opened
            if (!(boolean) e.getNewValue()) resetPanel();
        }));
        updateActions();
    }

    /** The sidebar's way in: the list, with the servers read again. */
    public void showPage() {
        cards.show(CARD_LIST);
        reload();
        reloadTab();
    }

    /** Reads what the tab in front shows: the Sent list or the addresses; the servers are read by {@link #reload}. */
    private void reloadTab() {
        if (tabs.getSelectedIndex() == TAB_SENT) reloadSent();
        else if (tabs.getSelectedIndex() == TAB_RECIPIENTS) reloadRecipients();
    }

    // ── the list page ───────────────────────────────────────────────────────────────────────

    private JPanel buildListPage() {
        PagePanel page = new PagePanel(NSAppUtil.Screen.EMAIL.getDisplayName(), MailPage.PAGE.getDescription());
        JButton newServer = UITokens.primary(GUIUtil.applyProp(new JButton(IconUtil.svgIcon("io/xlogistx/gui/icons/plus.svg", 14, Color.WHITE)), MailPage.NEW));
        newServer.addActionListener(_ -> openEditor(null));
        // New message (2026-12-28): an email written here, with no chat and no PDF
        JButton compose = GUIUtil.applyProp(new JButton(IconUtil.svgIcon("io/xlogistx/gui/icons/mail.svg", 14, UITokens.text())), MailPage.COMPOSE);
        compose.addActionListener(_ -> compose());
        page.action(newServer);
        page.action(compose);

        JPanel bar = new JPanel(new MigLayout("insets 0, gapx 8", "[260!][]push"));
        bar.setOpaque(false);
        GUIUtil.applyProp(search, MailPage.SEARCH);
        search.putClientProperty("JTextField.leadingIcon", new IconUtil.SearchIcon(14));
        bar.add(search, "growx");
        GUIUtil.applyProp(count, MailPage.COUNT);
        count.setForeground(UITokens.muted());
        count.setFont(UITokens.font(Font.PLAIN, -1f));
        bar.add(count);
        status.setName(MailPage.STATUS.getName());
        page.add(status, "growx, hidemode 3");

        Tables.style(GUIUtil.applyProp(table, MailPage.TABLE));
        Tables.width(table, MailModel.COL_LABEL, 180);
        Tables.width(table, MailModel.COL_HOST, 220);
        Tables.width(table, MailModel.COL_PORT, 70);
        Tables.width(table, MailModel.COL_USER, 220);
        Tables.width(table, MailModel.COL_SECURITY, 160);
        table.setRowSorter(sorter);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) showDetail();
        });
        table.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                Row row = selectedRow();
                if (e.getClickCount() == 2 && row != null) openEditor(row);
            }
        });
        search.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) {
                filter();
            }

            public void removeUpdate(DocumentEvent e) {
                filter();
            }

            public void changedUpdate(DocumentEvent e) {
                filter();
            }
        });

        JScrollPane tableScroll = new JScrollPane(table);
        tableScroll.setBorder(BorderFactory.createEmptyBorder());
        tableScroll.getViewport().setBackground(UITokens.surface());
        tableScroll.setMinimumSize(new Dimension(0, 0));

        detailCards.add(buildHowTo(), DETAIL_HOWTO);
        detailCards.add(buildServerCard(), DETAIL_SERVER);
        JComponent detail = detailCards.view();
        detail.setBackground(UITokens.surfaceAlt());
        detail.setOpaque(true);
        detail.setBorder(BorderFactory.createMatteBorder(0, 1, 0, 0, UITokens.border()));
        detail.setMinimumSize(new Dimension(0, 0));
        detailCards.show(DETAIL_HOWTO);

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, tableScroll, detail);
        split.setResizeWeight(0.6);
        split.setBorder(BorderFactory.createLineBorder(UITokens.border()));
        split.setDividerSize(6);
        split.setMinimumSize(new Dimension(0, 0));
        JPanel servers = tabPanel();
        servers.add(bar, "growx");
        servers.add(split, "grow, push");
        GUIUtil.applyProp(tabs, MailPage.TABS);
        tabs.addTab(MailPage.TAB_SERVERS.getDisplayName(), null, servers, MailPage.TAB_SERVERS.getDescription());
        tabs.addTab(MailPage.TAB_SENT.getDisplayName(), null, buildSentTab(), MailPage.TAB_SENT.getDescription());
        tabs.addTab(MailPage.TAB_RECIPIENTS.getDisplayName(), null, buildRecipientsTab(), MailPage.TAB_RECIPIENTS.getDescription());
        tabs.setMinimumSize(new Dimension(0, 0));
        // a tab reads its list when it comes to the front, off the event thread
        tabs.addChangeListener(_ -> reloadTab());
        page.add(tabs, "grow, push");
        filter();
        return page;
    }

    private static JPanel tabPanel() {
        JPanel p = new JPanel(new MigLayout("insets 10 0 0 0, wrap 1, gapy 8, fill", "[grow,fill]", "[][grow,fill]"));
        p.setOpaque(false);
        return p;
    }

    // ── the Sent tab ────────────────────────────────────────────────────────────────────────

    /** The messages sent from the chat: search, count, Delete and Delete all over a table, the selected message beside it. */
    private JPanel buildSentTab() {
        JPanel bar = new JPanel(new io.xlogistx.gui.WrapLayout(FlowLayout.LEFT, 8, 2));
        bar.setOpaque(false);
        GUIUtil.applyProp(sentSearch, MailPage.SENT_SEARCH);
        sentSearch.setColumns(22);
        sentSearch.putClientProperty("JTextField.leadingIcon", new IconUtil.SearchIcon(14));
        bar.add(sentSearch);
        GUIUtil.applyProp(sentCount, MailPage.SENT_COUNT);
        sentCount.setForeground(UITokens.muted());
        sentCount.setFont(UITokens.font(Font.PLAIN, -1f));
        bar.add(sentCount);
        GUIUtil.applyProp(sentDelete, MailPage.SENT_DELETE);
        sentDelete.addActionListener(_ -> deleteSent(false));
        bar.add(sentDelete);
        GUIUtil.applyProp(sentDeleteAll, MailPage.SENT_DELETE_ALL);
        sentDeleteAll.addActionListener(_ -> deleteSent(true));
        bar.add(sentDeleteAll);

        Tables.style(GUIUtil.applyProp(sentTable, MailPage.SENT_TABLE));
        Tables.width(sentTable, MailHistory.COL_WHEN, 130);
        // a date is read whole; the other columns give way and the message is beside the table
        sentTable.getColumnModel().getColumn(MailHistory.COL_WHEN).setMinWidth(125);
        Tables.width(sentTable, MailHistory.COL_TO, 220);
        Tables.width(sentTable, MailHistory.COL_SUBJECT, 240);
        Tables.width(sentTable, MailHistory.COL_SERVER, 180);
        Tables.width(sentTable, MailHistory.COL_ATTACHMENT, 180);
        sentTable.setRowSorter(sentSorter);
        sentTable.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);
        sentTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) showSent();
        });
        sentSearch.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) {
                filterSent();
            }

            public void removeUpdate(DocumentEvent e) {
                filterSent();
            }

            public void changedUpdate(DocumentEvent e) {
                filterSent();
            }
        });
        JScrollPane tableScroll = new JScrollPane(sentTable);
        tableScroll.setBorder(BorderFactory.createEmptyBorder());
        tableScroll.getViewport().setBackground(UITokens.surface());
        tableScroll.setMinimumSize(new Dimension(0, 0));

        JPanel howTo = new JPanel(new MigLayout("insets 20, wrap 1", "[grow,fill]"));
        howTo.setOpaque(false);
        WrapLabel what = GUIUtil.applyProp(new WrapLabel(""), MailPage.SENT_HOWTO);
        what.setWrapWidth(300);
        what.setForeground(UITokens.muted());
        howTo.add(what);

        JPanel message = new JPanel(new MigLayout("insets 16, wrap 1, gapy 8, fill", "[grow,fill]", "[][][grow,fill]"));
        message.setOpaque(false);
        GUIUtil.applyProp(sentTitle, MailPage.SENT_TITLE);
        sentTitle.setFont(UITokens.font(Font.BOLD, 2f));
        message.add(sentTitle, "wmin 0");
        message.add(sentFacts);
        sentText.setName(MailPage.SENT_TEXT.getName());
        sentText.setToolTipText(MailPage.SENT_TEXT.getDescription());
        JScrollPane textScroll = new JScrollPane(sentText);
        textScroll.setMinimumSize(new Dimension(0, 60));
        message.add(textScroll, "grow, wmin 0, hmin 60");

        sentDetail.add(howTo, SENT_HOWTO);
        sentDetail.add(message, SENT_MESSAGE);
        JComponent detail = sentDetail.view();
        detail.setBackground(UITokens.surfaceAlt());
        detail.setOpaque(true);
        detail.setBorder(BorderFactory.createMatteBorder(0, 1, 0, 0, UITokens.border()));
        detail.setMinimumSize(new Dimension(0, 0));
        sentDetail.show(SENT_HOWTO);

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, tableScroll, detail);
        split.setResizeWeight(0.6);
        split.setBorder(BorderFactory.createLineBorder(UITokens.border()));
        split.setDividerSize(6);
        split.setMinimumSize(new Dimension(0, 0));

        JPanel tab = tabPanel();
        tab.add(bar, "growx, wmin 0");
        tab.add(split, "grow, push");
        filterSent();
        return tab;
    }

    /** The selected sent messages, in the table's order. */
    List<MailHistory.Sent> selectedSent() {
        List<MailHistory.Sent> out = new java.util.ArrayList<>();
        for (int row : sentTable.getSelectedRows()) out.add(sentModel.at(sentTable.convertRowIndexToModel(row)));
        return out;
    }

    private void showSent() {
        List<MailHistory.Sent> picked = selectedSent();
        sentDelete.setEnabled(!picked.isEmpty());
        sentDeleteAll.setEnabled(sentModel.getRowCount() > 0);
        if (picked.size() != 1) {
            sentDetail.show(SENT_HOWTO);
            return;
        }
        MailHistory.Sent m = picked.getFirst();
        sentTitle.setText(m.subject());
        sentFacts.clear();
        sentFacts.put(MailPage.FACT_SENT_WHEN.getDisplayName(), m.whenText());
        sentFacts.put(MailPage.FACT_SENT_SERVER.getDisplayName(), m.server());
        if (!m.from().isEmpty()) sentFacts.putMono(MailPage.FACT_SENT_FROM.getDisplayName(), m.from());
        sentFacts.putMono(MailPage.FACT_SENT_TO.getDisplayName(), String.join(", ", m.to()));
        if (!m.cc().isEmpty()) sentFacts.putMono(MailPage.FACT_SENT_CC.getDisplayName(), String.join(", ", m.cc()));
        if (!m.attachment().isEmpty()) sentFacts.put(MailPage.FACT_SENT_ATTACHMENT.getDisplayName(), m.attachment());
        sentFacts.revalidate();
        sentFacts.repaint();
        // formatted as its recipients read it; a message from before 2026-12-20 is plain text
        io.xlogistx.gui.RichTextEditor.show(sentText, m.text());
        sentDetail.show(SENT_MESSAGE);
    }

    private void filterSent() {
        String q = sentSearch.getText();
        sentSorter.setRowFilter(new RowFilter<>() {
            @Override
            public boolean include(Entry<? extends MailHistory, ? extends Integer> entry) {
                return entry.getModel().at(entry.getIdentifier()).matches(q);
            }
        });
        sentCount.setText(MailHistory.countText(sentTable.getRowCount(), sentModel.getRowCount()));
        showSent();
    }

    /** Reads the subject's sent messages again, off the event thread. */
    void reloadSent() {
        BackgroundTask.run(this, null, () -> MailHistory.rows(ctx.session().getAllSentMails()), rows -> {
            sentModel.setRows(rows);
            filterSent();
        });
    }

    /** Deletes the selected sent messages, or every one, after one question; the addresses stay. */
    void deleteSent(boolean all) {
        List<MailHistory.Sent> gone = all ? sentModel.all() : selectedSent();
        if (gone.isEmpty()) return;
        if (!confirm.test(MailPage.SENT_DELETE_DIALOG.getDisplayName(),
                NSAppUtil.text(all ? MailText.SENT_DELETE_ALL_QUESTION : MailText.SENT_DELETE_QUESTION, gone.size()))) return;
        BackgroundTask.run(this, all ? sentDeleteAll : sentDelete, () -> {
            List<io.xlogistx.common.smtp.SMTPMessage> rows = new java.util.ArrayList<>();
            for (MailHistory.Sent s : gone) rows.add(s.message());
            ctx.session().deleteSentMails(rows);
            return rows.size();
        }, n -> {
            say(true, NSAppUtil.text(MailText.SENT_DELETED, n));
            reloadSent();
        });
    }

    void selectSent(int... viewRows) {
        sentTable.clearSelection();
        for (int r : viewRows) sentTable.addRowSelectionInterval(r, r);
    }

    List<MailHistory.Sent> sentRows() {
        return sentModel.all();
    }

    // ── the Recipients tab ──────────────────────────────────────────────────────────────────

    /** The addresses the subject sent to: a note, the count and Delete over the list. */
    private JPanel buildRecipientsTab() {
        JPanel bar = new JPanel(new io.xlogistx.gui.WrapLayout(FlowLayout.LEFT, 8, 2));
        bar.setOpaque(false);
        GUIUtil.applyProp(recipientCount, MailPage.RECIPIENTS_COUNT);
        recipientCount.setForeground(UITokens.muted());
        recipientCount.setFont(UITokens.font(Font.PLAIN, -1f));
        bar.add(recipientCount);
        GUIUtil.applyProp(recipientDelete, MailPage.RECIPIENTS_DELETE);
        recipientDelete.addActionListener(_ -> deleteRecipients());
        bar.add(recipientDelete);

        recipientList.setName(MailPage.RECIPIENTS_LIST.getName());
        recipientList.setToolTipText(MailPage.RECIPIENTS_LIST.getDescription());
        recipientList.setFont(UITokens.mono(0));
        recipientList.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);
        recipientList.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) recipientDelete.setEnabled(!recipientList.isSelectionEmpty());
        });
        JScrollPane scroll = new JScrollPane(recipientList);
        scroll.setBorder(BorderFactory.createLineBorder(UITokens.border()));
        scroll.setMinimumSize(new Dimension(0, 0));

        WrapLabel note = GUIUtil.applyProp(new WrapLabel(""), MailPage.RECIPIENTS_NOTE);
        note.setWrapWidth(560);
        note.setForeground(UITokens.muted());

        JPanel tab = new JPanel(new MigLayout("insets 10 0 0 0, wrap 1, gapy 8, fill", "[grow,fill]", "[][][grow,fill]"));
        tab.setOpaque(false);
        tab.add(note, "wmin 0");
        tab.add(bar, "growx, wmin 0");
        tab.add(scroll, "grow, push");
        showRecipients(List.of());
        return tab;
    }

    private void showRecipients(List<String> addresses) {
        recipientModel.clear();
        for (String a : addresses) recipientModel.addElement(a);
        recipientCount.setText(MailHistory.recipientCountText(addresses.size()));
        recipientDelete.setEnabled(false);
    }

    /** Reads the subject's remembered addresses again, off the event thread. */
    void reloadRecipients() {
        BackgroundTask.run(this, null, () -> ctx.session().getMailRecipients(), this::showRecipients);
    }

    /** Forgets the selected addresses after one question; the Sent list is not touched. */
    void deleteRecipients() {
        List<String> gone = recipientList.getSelectedValuesList();
        if (gone.isEmpty()) return;
        if (!confirm.test(MailPage.RECIPIENTS_DELETE_DIALOG.getDisplayName(), NSAppUtil.text(MailText.RECIPIENTS_DELETE_QUESTION, gone.size()))) return;
        BackgroundTask.run(this, recipientDelete, () -> {
            List<String> left = MailHistory.without(ctx.session().getMailRecipients(), gone);
            ctx.session().saveMailRecipients(left);
            return left;
        }, left -> {
            say(true, NSAppUtil.text(MailText.RECIPIENTS_DELETED, gone.size()));
            showRecipients(left);
        });
    }

    void selectRecipients(String... addresses) {
        recipientList.clearSelection();
        for (String a : addresses) {
            int at = recipientModel.indexOf(a);
            if (at >= 0) recipientList.addSelectionInterval(at, at);
        }
    }

    List<String> recipientAddresses() {
        return java.util.Collections.list(recipientModel.elements());
    }

    /** Brings a tab to the front: 0 the servers, 1 Sent, 2 Recipients. For a test and a render. */
    void showTab(int index) {
        tabs.setSelectedIndex(index);
    }

    private JPanel buildHowTo() {
        JPanel p = new JPanel(new MigLayout("insets 20, wrap 1, gapy 6", "[grow,fill]"));
        p.setOpaque(false);
        JLabel t = GUIUtil.applyProp(new JLabel(), MailPage.HOWTO_TITLE);
        t.setFont(UITokens.font(Font.BOLD, 2f));
        p.add(t, "gapbottom 4");
        WrapLabel what = GUIUtil.applyProp(new WrapLabel(""), MailPage.HOWTO_TEXT);
        what.setWrapWidth(300);
        what.setForeground(UITokens.muted());
        p.add(what, "gapbottom 8");
        JButton add = UITokens.link(GUIUtil.applyProp(new JButton(), MailPage.HOWTO_NEW));
        add.addActionListener(_ -> openEditor(null));
        p.add(add, "growx 0");
        WrapLabel note = new WrapLabel(MailPage.HOWTO_NEW.getDescription());
        note.setWrapWidth(290);
        note.setForeground(UITokens.muted());
        note.setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 0));
        p.add(note);
        return p;
    }

    /** The detail pane for a server: the label with Edit / Delete / Send test message, then its facts. */
    private JPanel buildServerCard() {
        JPanel p = new JPanel(new MigLayout("insets 16, wrap 1, gapy 8, fill", "[grow,fill]", "[][]push"));
        p.setOpaque(false);
        GUIUtil.applyProp(serverTitle, MailPage.SERVER_TITLE);
        serverTitle.setFont(UITokens.font(Font.BOLD, 2f));
        JPanel header = new JPanel(new io.xlogistx.gui.WrapLayout(FlowLayout.LEFT, 8, 2));
        header.setOpaque(false);
        header.add(serverTitle);
        GUIUtil.applyProp(edit, MailPage.EDIT);
        edit.addActionListener(_ -> {
            Row row = selectedRow();
            if (row != null) openEditor(row);
        });
        GUIUtil.applyProp(delete, MailPage.DELETE);
        delete.setForeground(UITokens.danger());
        delete.addActionListener(_ -> onDelete());
        GUIUtil.applyProp(test, MailPage.TEST);
        test.addActionListener(_ -> sendTest());
        for (JButton b : new JButton[]{edit, delete, test}) {
            b.putClientProperty("JButton.buttonType", "toolBarButton");
            header.add(b);
        }
        p.add(header, "wmin 0");
        p.add(facts);
        return p;
    }

    private void showDetail() {
        Row row = selectedRow();
        updateActions();
        if (row == null) {
            detailCards.show(DETAIL_HOWTO);
            return;
        }
        serverTitle.setText(row.label());
        facts.clear();
        facts.putMono(MailPage.FACT_HOST.getDisplayName(), row.host());
        facts.putMono(MailPage.FACT_PORT.getDisplayName(), String.valueOf(row.port()));
        facts.putMono(MailPage.FACT_USER.getDisplayName(), row.user());
        facts.put(MailPage.FACT_SECURITY.getDisplayName(), MailModel.security(row.port()));
        facts.put(MailPage.FACT_TRUST.getDisplayName(), (row.server().isTrusted() ? MailPage.TRUST_ACCEPTED : MailPage.TRUST_CHECKED).getDisplayName());
        facts.put(MailPage.FACT_PASSWORD.getDisplayName(), MailPage.PASSWORD_HIDDEN.getDisplayName());
        facts.revalidate();
        facts.repaint();
        detailCards.show(DETAIL_SERVER);
    }

    private void filter() {
        String q = search.getText();
        sorter.setRowFilter(new RowFilter<>() {
            @Override
            public boolean include(Entry<? extends MailModel, ? extends Integer> entry) {
                return entry.getModel().at(entry.getIdentifier()).matches(q);
            }
        });
        count.setText(MailModel.countText(table.getRowCount(), model.getRowCount(), MailPage.EMPTY.getDisplayName()));
    }

    private void updateActions() {
        Row row = selectedRow();
        edit.setEnabled(row != null);
        delete.setEnabled(row != null);
        test.setEnabled(!busy && row != null);
    }

    Row selectedRow() {
        int viewRow = table.getSelectedRow();
        return viewRow < 0 ? null : model.at(table.convertRowIndexToModel(viewRow));
    }

    /** Selects the server of this label, or none; for a reload, a save, a test. */
    void selectByLabel(String label) {
        table.clearSelection();
        for (int i = 0; label != null && i < table.getRowCount(); i++) {
            if (model.at(table.convertRowIndexToModel(i)).label().equalsIgnoreCase(label)) {
                table.setRowSelectionInterval(i, i);
                break;
            }
        }
        showDetail();
    }

    int serverCount() {
        return model.getRowCount();
    }

    String statusText() {
        return status.hasMessage() ? lastStatus : "";
    }

    String editorMessageText() {
        return editorMessage.hasMessage() ? editorMessage.getText() : "";
    }

    boolean isBusy() {
        return busy;
    }

    private void say(boolean ok, String text) {
        lastStatus = text;
        if (ok) status.ok(text);
        else status.error(text);
    }

    /** Reads the subject's servers again off the event thread; the selection survives by label. */
    public void reload() {
        Row before = selectedRow();
        reloadThen(before == null ? null : before.label());
    }

    private void reloadThen(String select) {
        BackgroundTask.run(this, null,
                () -> MailModel.rows(ctx.session().getAllMailServers()),
                rows -> {
                    model.setRows(rows);
                    filter();
                    selectByLabel(select);
                });
    }

    /** Sign out: no server, no draft and no message of the subject who left. */
    private void resetPanel() {
        model.setRows(List.of());
        search.setText("");
        filter();
        sentModel.setRows(List.of());
        sentSearch.setText("");
        filterSent();
        showRecipients(List.of());
        tabs.setSelectedIndex(TAB_SERVERS);
        status.clear();
        lastStatus = "";
        clearEditor();
        cards.show(CARD_LIST);
        showDetail();
    }

    // ── the test message ────────────────────────────────────────────────────────────────────

    /** Sends a short message through the selected server to an address the subject gives; one try, the answer as it came. */
    void sendTest() {
        Row row = selectedRow();
        if (busy || row == null) return;
        String offered = AppPrefs.mailFrom() != null ? AppPrefs.mailFrom() : row.user();
        String typed = askAddress.apply(NSAppUtil.text(MailText.TEST_ASK, row.label()), offered);
        if (typed == null || typed.isBlank()) return;
        String to;
        try {
            to = MailModel.address(typed);
        } catch (IllegalArgumentException e) {
            say(false, e.getMessage());
            return;
        }
        busy = true;
        updateActions();
        lastStatus = NSAppUtil.text(MailText.TEST_SENDING, to);
        status.info(lastStatus);
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws Exception {
                sender.send(row, MailModel.testMessage(row, to));
                return null;
            }

            @Override
            protected void done() {
                busy = false;
                updateActions();
                try {
                    get();
                    say(true, NSAppUtil.text(MailText.TEST_SENT, to, row.summary()));
                } catch (Exception e) {
                    Throwable cause = e instanceof ExecutionException && e.getCause() != null ? e.getCause() : e;
                    say(false, cause instanceof IllegalStateException ? cause.getMessage() : MailModel.failureText(cause, row));
                }
            }
        }.execute();
    }

    // ── Send by email, from the chat ────────────────────────────────────────────────────────

    /**
     * The chat's Send by email: reads the subject's servers off the event thread, then shows the
     * form on the PDF {@code pdf} builds. With no server saved it says so and goes to this page,
     * where one is added. Nothing is sent here; the form asks before it sends.
     */
    /**
     * New message (2026-12-28; the maintainer: "create an email from the email window … a
     * standalone email"): the send form with no chat behind it, so no PDF. Files from disk,
     * scan results and probes can be attached; the form asks once before it sends.
     */
    public void compose() {
        mail(this, "", null);
    }

    public void mail(Component owner, String title, Callable<byte[]> pdf) {
        record Loaded(List<Row> rows, List<String> recipients) {
        }
        BackgroundTask.run(owner != null ? owner : this, null,
                () -> new Loaded(MailModel.rows(ctx.session().getAllMailServers()), ctx.session().getMailRecipients()),
                loaded -> {
                    List<Row> rows = loaded.rows();
                    if (rows.isEmpty()) {
                        noServer.accept(MailText.NO_SERVER.getDisplayName());
                        if (ctx.nav() != null) ctx.nav().show(NSAppUtil.Screen.EMAIL);
                        return;
                    }
                    MailSendForm form = new MailSendForm(rows, title, pdf, sender, AppPrefs.mailFrom(), AppPrefs::mailFrom, ctx.session());
                    // the form closes itself after a send; what was sent stays on this page's status line
                    form.setKnownRecipients(loaded.recipients());
                    form.setOnSent(text -> {
                        say(true, text);
                        // the message is in the Sent list and its addresses among the recipients now
                        reloadTab();
                    });
                    showForm.accept(form);
                });
    }

    private void showFormDialog(MailSendForm form) {
        Window parent = SwingUtilities.getWindowAncestor(this);
        JDialog dialog = new JDialog(parent, NSAppUtil.MailSendForm.DIALOG.getDisplayName(), Dialog.ModalityType.MODELESS);
        dialog.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        dialog.setContentPane(form);
        form.setOnClose(dialog::dispose);
        dialog.pack();
        dialog.setSize(Math.max(640, dialog.getWidth()), Math.max(560, dialog.getHeight()));
        dialog.setLocationRelativeTo(parent);
        dialog.setVisible(true);
    }

    // ── delete ──────────────────────────────────────────────────────────────────────────────

    private void onDelete() {
        Row row = selectedRow();
        if (row == null) return;
        if (!confirm.test(MailPage.DELETE_DIALOG.getDisplayName(), NSAppUtil.text(MailText.DELETE_QUESTION, row.label()))) return;
        BackgroundTask.run(this, delete, () -> {
            ctx.session().deleteMailServer(row.server());
            return row.label();
        }, label -> {
            say(true, NSAppUtil.text(MailText.DELETED, label));
            table.clearSelection();
            reload();
        });
    }

    /** Deletes the selected server after the question; for a test. */
    void deleteSelected() {
        onDelete();
    }

    // ── the editor ──────────────────────────────────────────────────────────────────────────

    private JPanel buildEditorPage() {
        PagePanel page = new PagePanel("", null);
        page.setName(MailEditor.EDITOR.getName());
        page.remove(0); // the editor's title changes with its mode
        JPanel head = new JPanel(new MigLayout("insets 0, gapx 12", "[][]push"));
        head.setOpaque(false);
        JButton back = UITokens.link(GUIUtil.applyProp(new JButton(new IconUtil.BackIcon(16)), MailEditor.BACK));
        back.addActionListener(_ -> closeEditor());
        head.add(back, "wmin pref");
        editorTitle.setFont(UITokens.font(Font.BOLD, 8f));
        head.add(editorTitle);
        page.add(head, "growx", 0);

        JPanel form = new JPanel(new MigLayout("insets 16, gapx 10, gapy 8, wrap 2, hidemode 3", "[][320!]"));
        form.setOpaque(false);
        form.add(GUIUtil.applyProp(new JLabel(), MailEditor.HOST));
        form.add(GUIUtil.applyProp(hostField, MailEditor.HOST_FIELD), "growx");
        form.add(GUIUtil.applyProp(new JLabel(), MailEditor.PORT));
        form.add(GUIUtil.applyProp(portField, MailEditor.PORT_FIELD), "w 80!");
        portField.putClientProperty("JTextField.placeholderText", String.valueOf(MailModel.DEFAULT_PORT));
        form.add(GUIUtil.applyProp(new JLabel(), MailEditor.USER));
        form.add(GUIUtil.applyProp(userField, MailEditor.USER_FIELD), "growx");
        form.add(GUIUtil.applyProp(new JLabel(), MailEditor.PASSWORD));
        passwordField.setName(MailEditor.PASSWORD_FIELD.getName());
        passwordField.setToolTipText(MailEditor.PASSWORD_FIELD.getDescription());
        passwordField.putClientProperty("FlatLaf.style", "showRevealButton: true");
        form.add(passwordField, "growx");
        form.add(GUIUtil.applyProp(new JLabel(), MailEditor.TRUST));
        trustBox.setOpaque(false);
        form.add(GUIUtil.applyProp(trustBox, MailEditor.TRUST_BOX));
        form.add(GUIUtil.applyProp(new JLabel(), MailEditor.LABEL));
        form.add(GUIUtil.applyProp(labelField, MailEditor.LABEL_FIELD), "growx");
        GUIUtil.limitLength(labelField, MailModel.LABEL_MAX);
        for (JTextField f : new JTextField[]{hostField, portField, userField, passwordField, labelField}) f.addActionListener(_ -> saveEditor());
        WrapLabel note = GUIUtil.applyProp(new WrapLabel(""), MailEditor.NOTE);
        note.setWrapWidth(400);
        note.setForeground(UITokens.muted());
        form.add(note, "span 2, growx, gaptop 4");
        editorMessage.setName(MailEditor.MESSAGE.getName());
        form.add(editorMessage, "span 2, growx");
        JPanel buttons = new JPanel(new MigLayout("insets 0, gapx 8", "[][]push"));
        buttons.setOpaque(false);
        UITokens.primary(GUIUtil.applyProp(save, MailEditor.SAVE));
        save.addActionListener(_ -> saveEditor());
        buttons.add(save, "wmin pref");
        JButton cancel = GUIUtil.applyProp(new JButton(), MailEditor.CANCEL);
        cancel.addActionListener(_ -> closeEditor());
        buttons.add(cancel, "wmin pref");
        form.add(buttons, "span 2, growx, gaptop 6");
        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(form, BorderLayout.NORTH);
        page.card(top);
        return page;
    }

    /** Opens the editor on {@code row}, or on a new server for null. The password field is always empty: a stored one is never shown. */
    void openEditor(Row row) {
        clearEditor();
        editing = row;
        editorTitle.setText((row == null ? MailEditor.TITLE_NEW : MailEditor.TITLE_EDIT).getDisplayName());
        if (row != null) {
            labelField.setText(row.label());
            hostField.setText(row.host());
            portField.setText(String.valueOf(row.port()));
            userField.setText(row.user());
            trustBox.setSelected(row.server().isTrusted());
        }
        cards.show(CARD_EDIT);
        hostField.requestFocusInWindow();
    }

    /** Types into the editor; a null leaves the field as it is. For a test. */
    void fillEditor(String label, String host, String port, String user, String password) {
        if (label != null) labelField.setText(label);
        if (host != null) hostField.setText(host);
        if (port != null) portField.setText(port);
        if (user != null) userField.setText(user);
        if (password != null) passwordField.setText(password);
    }

    /** Selects or unselects the editor's Trust this host box. For a test. */
    void trustInEditor(boolean trust) {
        trustBox.setSelected(trust);
    }

    private void clearEditor() {
        editing = null;
        trustBox.setSelected(false);
        for (JTextField f : new JTextField[]{labelField, hostField, portField, userField, passwordField}) f.setText("");
        editorMessage.clear();
    }

    private void closeEditor() {
        clearEditor();
        cards.show(CARD_LIST);
    }

    /**
     * Checks the fields, then stores the server off the event thread and returns to the list
     * with it selected. An edit reads the stored row whole first, so a password left empty
     * keeps the stored one.
     */
    void saveEditor() {
        String host = hostField.getText().trim();
        String user = userField.getText().trim();
        char[] typed = passwordField.getPassword();
        String selfGuid = editing == null ? null : editing.server().getGUID();
        String why = MailModel.validate(labelField.getText(), host, portField.getText(), user, typed.length > 0, model.all(), selfGuid);
        if (why != null) {
            java.util.Arrays.fill(typed, '\0');
            editorMessage.error(why);
            return;
        }
        editorMessage.clear();
        String label = MailModel.labelFor(labelField.getText(), host);
        int port = MailModel.parsePort(portField.getText());
        boolean trust = trustBox.isSelected();
        String password = typed.length > 0 ? new String(typed) : null;
        java.util.Arrays.fill(typed, '\0');
        BackgroundTask.run(this, save, () -> {
            SMTPConfig target = selfGuid == null ? new SMTPConfig() : ctx.session().getMailServer(selfGuid);
            if (target == null) throw new IllegalStateException(NSAppUtil.text(MailText.GONE, label));
            target.setName(label);
            target.setHost(host);
            target.setPort(port);
            target.setUser(user);
            target.setTrusted(trust);
            if (password != null) target.setPassword(password);
            ctx.session().saveMailServer(target);
            return label;
        }, saved -> {
            say(true, NSAppUtil.text(MailText.SAVED, saved));
            closeEditor();
            reloadThen(saved);
        });
    }
}
