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
import io.xlogistx.jssh.control.SSHClientController;
import io.xlogistx.nosneak.app.NSAppUtil;
import io.xlogistx.nosneak.app.NSAppUtil.ScriptEditor;
import io.xlogistx.nosneak.app.NSAppUtil.ScriptsPage;
import io.xlogistx.nosneak.app.NSAppUtil.ScriptsText;
import io.xlogistx.nosneak.app.ui.ssh.ScriptModel;
import io.xlogistx.nosneak.app.ui.ssh.ScriptModel.Row;
import io.xlogistx.nosneak.app.ui.utility.AppContext;
import io.xlogistx.nosneak.app.ui.utility.AppPrefs;
import net.miginfocom.swing.MigLayout;
import org.zoxweb.shared.data.DataContent;
import org.zoxweb.shared.session.SessionActionResult;
import org.zoxweb.shared.session.SessionInfo;
import org.zoxweb.shared.session.SessionListener;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.TableRowSorter;
import java.awt.*;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.BiPredicate;

/**
 * The Scripts page (2026-12-02, step 2 of the SSH control plan; the maintainer: "copy the script
 * from the file system into the no sneak DB, so we can select 1 or 2 or 3 scripts to inject into
 * the SSH session"). A table of the subject's scripts ({@link ScriptModel}: {@code DataContent}
 * rows marked {@code ssh-script}), written in the editor or imported from files; the open JSSH
 * sessions in a combo; <b>Run</b> types the selected scripts into the picked session's terminal
 * and <b>Install</b> writes them as files on its server, both through JSSH's
 * {@link SSHClientController} and only after a confirmation that names the scripts and the
 * session.
 * <p>
 * NoSneak opens no connection here and holds no credential: the session is one the subject
 * opened and signed in to in JSSH. What a script prints stays in that terminal; the page learns
 * only whether the text or the file was delivered.
 */
public class ScriptsPanel extends JPanel {

    private static final String CARD_LIST = "list", CARD_EDIT = "edit", DETAIL_HOWTO = "howto", DETAIL_SCRIPT = "script";

    private final AppContext ctx;
    private final SSHClientController controller;
    private final CardStack cards = new CardStack();
    private final CardStack detailCards = new CardStack();

    private final ScriptModel model = new ScriptModel();
    private final JTable table = new JTable(model);
    private final TableRowSorter<ScriptModel> sorter = new TableRowSorter<>(model);
    private final JTextField search = new JTextField();
    private final JLabel count = new JLabel();
    /** The open JSSH sessions; one or several are picked (Ctrl or Shift click) and a send goes to all of them. */
    private final JList<SessionInfo> sessions = new JList<>(new DefaultListModel<>());
    private final JButton run = new JButton(new IconUtil.RunIcon(16));
    private final JButton install = new JButton(IconUtil.svgIcon("io/xlogistx/gui/icons/insert.svg", 16, UITokens.text()));
    private final JButton installIn = new JButton(IconUtil.svgIcon("io/xlogistx/gui/icons/folder.svg", 16, UITokens.text()));
    private final InlineMessage status = new InlineMessage();

    private final JLabel scriptTitle = new JLabel();
    private final JButton edit = new JButton(new IconUtil.EditIcon(16));
    private final JButton delete = new JButton(new IconUtil.DeleteIcon(16));
    private final KeyValuePanel facts = new KeyValuePanel(96);
    private final JTextArea scriptText = new JTextArea();
    private final JScrollPane scriptTextScroll = new JScrollPane(scriptText);

    private final JLabel editorTitle = new JLabel();
    private final JTextField nameField = new JTextField();
    private final JTextField descriptionField = new JTextField();
    private final JTextField pathField = new JTextField();
    private final JTextField permissionsField = new JTextField();
    private final JTextArea textArea = new JTextArea();
    private final InlineMessage editorMessage = new InlineMessage();
    private final JButton save = new JButton(IconUtil.svgIcon("io/xlogistx/gui/icons/save.svg", 16, Color.WHITE));
    /** The row the editor is changing; null for a new script. */
    private Row editing;
    /** Where the script in the editor came from; kept across an edit. */
    private String editingSource;
    private boolean sending;
    private String lastStatus = "";

    /** Asks before anything is sent or deleted: (dialog title, question) → go. A field so a test can answer. */
    BiPredicate<String, String> confirm = (title, question) -> JOptionPane.showConfirmDialog(this, question, title,
            JOptionPane.OK_CANCEL_OPTION, JOptionPane.QUESTION_MESSAGE) == JOptionPane.OK_OPTION;

    /** Types a request into the open chat and shows it; set by the shell. Throws when no chat is open. */
    private java.util.function.Consumer<String> askAssistant;
    /** Asks what the script should do; null = cancelled. A field so a test can answer. */
    java.util.function.Supplier<String> askWhat = this::askWhatDialog;

    /** Follows JSSH's sessions while the page is in a window; JSSH calls it on the event thread. */
    private final SessionListener sessionListener = new SessionListener() {
        @Override
        public void sessionOpened(SessionInfo session) {
            refreshSessions();
        }

        @Override
        public void sessionClosed(SessionInfo session) {
            refreshSessions();
        }
    };

    public ScriptsPanel(AppContext ctx, SSHClientController controller) {
        super(new BorderLayout());
        this.ctx = ctx;
        this.controller = controller;
        setName(ScriptsPage.PAGE.getName());
        cards.add(buildListPage(), CARD_LIST);
        cards.add(buildEditorPage(), CARD_EDIT);
        add(cards.view(), BorderLayout.CENTER);
        cards.show(CARD_LIST);

        // nothing of a subject stays on the page after they sign out
        ctx.session().onAuthChange(e -> SwingUtilities.invokeLater(() -> {
            // nothing is read at sign-in (2026-12-14): showPage() reads when the page is opened
            if (!(boolean) e.getNewValue()) resetPanel();
        }));
        refreshSessions();
        updateActions();
    }

    @Override
    public void addNotify() {
        super.addNotify();
        controller.addSessionListener(sessionListener);
        refreshSessions();
    }

    @Override
    public void removeNotify() {
        controller.removeSessionListener(sessionListener);
        super.removeNotify();
    }

    /** The sidebar's way in: the list, with the scripts and the sessions read again. */
    public void showPage() {
        cards.show(CARD_LIST);
        reload();
        refreshSessions();
    }

    // ── the list page ───────────────────────────────────────────────────────────────────────

    private JPanel buildListPage() {
        PagePanel page = new PagePanel(NSAppUtil.Screen.SCRIPTS.getDisplayName(), ScriptsPage.PAGE.getDescription());
        JButton add = UITokens.primary(GUIUtil.applyProp(new JButton(IconUtil.svgIcon("io/xlogistx/gui/icons/plus.svg", 14, Color.WHITE)), ScriptsPage.NEW));
        add.addActionListener(_ -> openEditor(null));
        page.action(add);
        JButton importFiles = GUIUtil.applyProp(new JButton(IconUtil.svgIcon("io/xlogistx/gui/icons/folder.svg", 16, UITokens.text())), ScriptsPage.IMPORT);
        importFiles.addActionListener(_ -> onImport());
        page.action(importFiles);
        JButton withAssistant = GUIUtil.applyProp(new JButton(IconUtil.svgIcon("io/xlogistx/gui/icons/chat.svg", 16, UITokens.text())), ScriptsPage.WRITE_WITH_ASSISTANT);
        withAssistant.addActionListener(_ -> onWriteWithAssistant());
        page.action(withAssistant);

        JPanel bar = new JPanel(new MigLayout("insets 0, gapx 8", "[260!][]push"));
        bar.setOpaque(false);
        GUIUtil.applyProp(search, ScriptsPage.SEARCH);
        search.putClientProperty("JTextField.leadingIcon", new IconUtil.SearchIcon(14));
        bar.add(search, "growx");
        GUIUtil.applyProp(count, ScriptsPage.COUNT);
        count.setForeground(UITokens.muted());
        count.setFont(UITokens.font(Font.PLAIN, -1f));
        bar.add(count);
        page.add(bar, "growx");

        // the session the selection is sent to, and the two ways to send it
        JPanel sendBar = new JPanel(new MigLayout("insets 0, gapx 8", "[][260!][][][][]push"));
        sendBar.setOpaque(false);
        sendBar.add(GUIUtil.applyProp(new JLabel(), ScriptsPage.SESSION_LABEL), "aligny top, gaptop 4");
        GUIUtil.applyProp(sessions, ScriptsPage.SESSION);
        sessions.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);
        sessions.setVisibleRowCount(3);
        sessions.setCellRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus) {
                super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                setText(value instanceof SessionInfo s ? ScriptModel.sessionLabel(s) : ScriptsPage.NO_SESSION.getDisplayName());
                return this;
            }
        });
        sessions.addListSelectionListener(_ -> updateActions());
        JScrollPane sessionsScroll = new JScrollPane(sessions);
        sessionsScroll.setBorder(BorderFactory.createLineBorder(UITokens.border()));
        sendBar.add(sessionsScroll, "growx");
        GUIUtil.applyProp(run, ScriptsPage.RUN);
        run.addActionListener(_ -> send(false));
        sendBar.add(run, "wmin pref, aligny top");
        GUIUtil.applyProp(install, ScriptsPage.INSTALL);
        install.addActionListener(_ -> send(true));
        sendBar.add(install, "wmin pref, aligny top");
        GUIUtil.applyProp(installIn, ScriptsPage.INSTALL_IN);
        installIn.addActionListener(_ -> installInFolder());
        sendBar.add(installIn, "wmin pref, aligny top");
        JButton openSsh = UITokens.link(GUIUtil.applyProp(new JButton(), ScriptsPage.OPEN_SSH));
        openSsh.addActionListener(_ -> controller.open());
        sendBar.add(openSsh, "wmin pref, aligny top");
        page.add(sendBar, "growx");

        status.setName(ScriptsPage.STATUS.getName());
        page.add(status, "growx, hidemode 3");

        Tables.style(GUIUtil.applyProp(table, ScriptsPage.TABLE));
        Tables.width(table, ScriptModel.COL_NAME, 170);
        Tables.width(table, ScriptModel.COL_PATH, 220);
        Tables.width(table, ScriptModel.COL_PERMISSIONS, 60);
        Tables.width(table, ScriptModel.COL_SIZE, 70);
        Tables.width(table, ScriptModel.COL_DESCRIPTION, 220);
        table.setRowSorter(sorter);
        table.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) showDetail();
        });
        table.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                List<Row> picked = selectedRows();
                if (e.getClickCount() == 2 && picked.size() == 1) openEditor(picked.getFirst());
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
        detailCards.add(buildScriptCard(), DETAIL_SCRIPT);
        JComponent detail = detailCards.view();
        detail.setBackground(UITokens.surfaceAlt());
        detail.setOpaque(true);
        detail.setBorder(BorderFactory.createMatteBorder(0, 1, 0, 0, UITokens.border()));
        detail.setMinimumSize(new Dimension(0, 0));
        detailCards.show(DETAIL_HOWTO);

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, tableScroll, detail);
        split.setResizeWeight(0.55);
        split.setBorder(BorderFactory.createLineBorder(UITokens.border()));
        split.setDividerSize(6);
        split.setMinimumSize(new Dimension(0, 0));
        page.add(split, "grow, push");
        filter();
        return page;
    }

    /** The detail pane with nothing selected: what a script is and the three steps. */
    private JPanel buildHowTo() {
        JPanel p = new JPanel(new MigLayout("insets 20, wrap 1, gapy 6", "[grow,fill]"));
        p.setOpaque(false);
        JLabel t = GUIUtil.applyProp(new JLabel(), ScriptsPage.HOWTO_TITLE);
        t.setFont(UITokens.font(Font.BOLD, 2f));
        p.add(t, "gapbottom 4");
        WrapLabel what = GUIUtil.applyProp(new WrapLabel(""), ScriptsPage.HOWTO_TEXT);
        what.setWrapWidth(300);
        what.setForeground(UITokens.muted());
        p.add(what, "gapbottom 8");

        JButton add = UITokens.link(GUIUtil.applyProp(new JButton(), ScriptsPage.HOWTO_NEW));
        add.addActionListener(_ -> openEditor(null));
        p.add(add, "growx 0");
        p.add(howToNote(ScriptsPage.HOWTO_NEW.getDescription()));
        JButton imp = UITokens.link(GUIUtil.applyProp(new JButton(), ScriptsPage.HOWTO_IMPORT));
        imp.addActionListener(_ -> onImport());
        p.add(imp, "growx 0, gaptop 8");
        p.add(howToNote(ScriptsPage.HOWTO_IMPORT.getDescription()));
        JButton ssh = UITokens.link(GUIUtil.applyProp(new JButton(), ScriptsPage.HOWTO_SEND));
        ssh.addActionListener(_ -> controller.open());
        p.add(ssh, "growx 0, gaptop 8");
        p.add(howToNote(ScriptsPage.HOWTO_SEND.getDescription()));
        return p;
    }

    private static WrapLabel howToNote(String text) {
        WrapLabel l = new WrapLabel(text);
        l.setWrapWidth(290);
        l.setForeground(UITokens.muted());
        l.setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 0));
        return l;
    }

    /** The detail pane for a selection: the name with Edit / Delete, the facts, the text read-only. */
    private JPanel buildScriptCard() {
        JPanel p = new JPanel(new MigLayout("insets 16, wrap 1, gapy 8, fill", "[grow,fill]", "[][][grow,fill]"));
        p.setOpaque(false);
        GUIUtil.applyProp(scriptTitle, ScriptsPage.SCRIPT_TITLE);
        scriptTitle.setFont(UITokens.font(Font.BOLD, 2f));
        JPanel header = new JPanel(new MigLayout("insets 0, gapx 8", "[][][]push"));
        header.setOpaque(false);
        header.add(scriptTitle, "wmin 0");
        GUIUtil.applyProp(edit, ScriptsPage.EDIT);
        edit.addActionListener(_ -> {
            List<Row> picked = selectedRows();
            if (picked.size() == 1) openEditor(picked.getFirst());
        });
        GUIUtil.applyProp(delete, ScriptsPage.DELETE);
        delete.setForeground(UITokens.danger());
        delete.addActionListener(_ -> onDelete());
        for (JButton b : new JButton[]{edit, delete}) {
            b.putClientProperty("JButton.buttonType", "toolBarButton");
            header.add(b, "wmin pref");
        }
        p.add(header);
        p.add(facts);
        scriptText.setName(ScriptsPage.TEXT.getName());
        scriptText.setToolTipText(ScriptsPage.TEXT.getDescription());
        scriptText.setEditable(false);
        scriptText.setFont(UITokens.mono(-1f));
        scriptTextScroll.setBorder(BorderFactory.createLineBorder(UITokens.border()));
        scriptTextScroll.setMinimumSize(new Dimension(0, 0));
        p.add(scriptTextScroll, "grow, hmin 60");
        return p;
    }

    private void showDetail() {
        List<Row> picked = selectedRows();
        updateActions();
        if (picked.isEmpty()) {
            detailCards.show(DETAIL_HOWTO);
            return;
        }
        facts.clear();
        if (picked.size() == 1) {
            Row row = picked.getFirst();
            scriptTitle.setText(row.name());
            WrapLabel d = facts.put(ScriptsPage.FACT_DESCRIPTION.getDisplayName(), row.description().isEmpty() ? "—" : row.description());
            if (d != null) d.setWrapWidth(260);
            facts.putMono(ScriptsPage.FACT_PATH.getDisplayName(), row.path());
            facts.putMono(ScriptsPage.FACT_PERMISSIONS.getDisplayName(), row.permissions());
            facts.put(ScriptsPage.FACT_SOURCE.getDisplayName(), ScriptModel.SOURCE_EDITOR.equals(row.source()) || row.source().isEmpty()
                    ? ScriptsPage.SOURCE_EDITOR.getDisplayName() : ScriptsPage.SOURCE_FILE.getDisplayName() + " " + row.source());
            facts.put(ScriptsPage.FACT_SIZE.getDisplayName(), ScriptModel.sizeText(row.size()));
            scriptText.setText(row.text());
            scriptText.setCaretPosition(0);
            scriptTextScroll.setVisible(true);
        } else {
            scriptTitle.setText(picked.size() + " " + ScriptsPage.SEVERAL_TITLE.getDisplayName());
            for (Row row : picked) facts.putMono(row.name(), row.path());
            scriptText.setText("");
            scriptTextScroll.setVisible(false);
        }
        facts.revalidate();
        facts.repaint();
        detailCards.show(DETAIL_SCRIPT);
    }

    private void filter() {
        String q = search.getText();
        sorter.setRowFilter(new RowFilter<>() {
            @Override
            public boolean include(Entry<? extends ScriptModel, ? extends Integer> entry) {
                return entry.getModel().at(entry.getIdentifier()).matches(q);
            }
        });
        count.setText(ScriptModel.countText(table.getRowCount(), model.getRowCount(), ScriptsPage.EMPTY.getDisplayName()));
    }

    private void updateActions() {
        int picked = table.getSelectedRowCount();
        boolean session = !sessions.isSelectionEmpty();
        run.setEnabled(!sending && picked > 0 && session);
        install.setEnabled(!sending && picked > 0 && session);
        installIn.setEnabled(!sending && picked > 0 && session);
        edit.setEnabled(picked == 1);
        delete.setEnabled(picked > 0);
    }

    /** The selected scripts, in the table's order. */
    List<Row> selectedRows() {
        List<Row> out = new ArrayList<>();
        for (int viewRow : table.getSelectedRows()) out.add(model.at(table.convertRowIndexToModel(viewRow)));
        return out;
    }

    /** Selects the scripts of these names (the rest unselected); for a reload, an import, a test. */
    void selectByName(List<String> names) {
        table.clearSelection();
        for (int i = 0; i < table.getRowCount(); i++) {
            Row r = model.at(table.convertRowIndexToModel(i));
            for (String n : names) {
                if (r.name().equalsIgnoreCase(n)) table.addRowSelectionInterval(i, i);
            }
        }
        showDetail();
    }

    int scriptCount() {
        return model.getRowCount();
    }

    /** Reads the subject's scripts again off the event thread; the selection survives by name. */
    public void reload() {
        reloadThen(null);
    }

    private void reloadThen(List<String> select) {
        List<String> keep = new ArrayList<>();
        if (select != null) keep.addAll(select);
        else for (Row r : selectedRows()) keep.add(r.name());
        BackgroundTask.run(this, null,
                () -> ScriptModel.rows(ctx.session().getAllScripts()),
                rows -> {
                    model.setRows(rows);
                    filter();
                    selectByName(keep);
                });
    }

    /** Sign out: no script, no draft and no message of the subject who left. */
    private void resetPanel() {
        model.setRows(List.of());
        search.setText("");
        filter();
        status.clear();
        clearEditor();
        cards.show(CARD_LIST);
        showDetail();
    }

    // ── sessions ────────────────────────────────────────────────────────────────────────────

    /** Fills the list from JSSH's open sessions; the picks survive by id, else the session last looked at is picked. */
    void refreshSessions() {
        List<String> before = new ArrayList<>();
        for (SessionInfo s : sessions.getSelectedValuesList()) before.add(s.sessionId());
        List<SessionInfo> open = controller.sessions();
        DefaultListModel<SessionInfo> fresh = new DefaultListModel<>();
        List<Integer> picks = new ArrayList<>();
        SessionInfo current = controller.currentSession();
        for (SessionInfo s : open) {
            if (before.contains(s.sessionId())) picks.add(fresh.size());
            fresh.addElement(s);
        }
        if (picks.isEmpty() && current != null) {
            for (int i = 0; i < open.size(); i++) if (open.get(i).sessionId().equals(current.sessionId())) picks.add(i);
        }
        if (picks.isEmpty() && !open.isEmpty()) picks.add(0);
        sessions.setModel(fresh);
        sessions.setEnabled(!open.isEmpty());
        sessions.setSelectedIndices(picks.stream().mapToInt(Integer::intValue).toArray());
        updateActions();
    }

    /** Picks the sessions of these ids, and only them; for a test. */
    void pickSessions(List<String> ids) {
        List<Integer> picks = new ArrayList<>();
        for (int i = 0; i < sessions.getModel().getSize(); i++) {
            if (ids.contains(sessions.getModel().getElementAt(i).sessionId())) picks.add(i);
        }
        sessions.setSelectedIndices(picks.stream().mapToInt(Integer::intValue).toArray());
        updateActions();
    }

    /** One Run or Install over the picked sessions: what is still going and what each session answered. */
    private static final class Batch {
        final List<SessionInfo> targets;
        final List<String> failures = new ArrayList<>();
        int pending, doneOnFirst;

        Batch(List<SessionInfo> targets) {
            this.targets = targets;
            this.pending = targets.size();
        }
    }

    // ── Run and Install ─────────────────────────────────────────────────────────────────────

    /**
     * Sends the selected scripts to every picked session after one confirmation that names the
     * scripts and each session: {@code install} writes each as a file at its path, otherwise
     * each is typed into the terminal. The sessions are served at the same time (2026-12-04;
     * the maintainer: "select multi-SSH session, not one. So it will send simultaneously"); on
     * one session the scripts go one after the other, and its first failure stops the rest for
     * that session only.
     */
    void send(boolean install) {
        send(install, selectedRows());
    }

    /**
     * Install in folder (2026-12-04; the maintainer: "pop up like a file window where the user
     * could use the GUI to select where to install the script"): JSSH's remote folder window
     * opens on the first picked session, and the selected scripts are then installed in the
     * picked folder under their own file names, on every picked session, after the same
     * confirmation as Install (it names each new path). The folder holds for this one install:
     * the stored paths are not changed. Only folder names are listed, on the subject's own
     * session; nothing of it is kept.
     */
    void installInFolder() {
        List<SessionInfo> targets = sessions.getSelectedValuesList();
        if (sending || selectedRows().isEmpty() || targets.isEmpty()) return;
        String where = ScriptModel.sessionLabel(targets.getFirst());
        sending = true;
        updateActions();
        lastStatus = NSAppUtil.text(ScriptsText.BROWSING, where);
        status.info(lastStatus);
        CompletableFuture<String> folder;
        try {
            folder = controller.chooseDirectory(targets.getFirst().sessionId(), null, SwingUtilities.getWindowAncestor(this));
        } catch (RuntimeException e) {
            folder = CompletableFuture.failedFuture(e);
        }
        folder.whenComplete((path, failure) -> SwingUtilities.invokeLater(() -> {
            sending = false;
            updateActions();
            if (failure != null) {
                say(false, NSAppUtil.text(ScriptsText.BROWSE_FAILED, where, failure.getMessage() == null ? ScriptsText.NO_REASON.getDisplayName() : failure.getMessage()));
            } else {
                status.clear();
                // the selection is read again: the folder window was open for a while
                if (path != null && !path.isBlank()) send(true, ScriptModel.inFolder(selectedRows(), path));
            }
        }));
    }

    private void send(boolean install, List<Row> picked) {
        List<SessionInfo> targets = sessions.getSelectedValuesList();
        if (sending || picked.isEmpty() || targets.isEmpty()) return;
        String title = (install ? ScriptsPage.INSTALL_DIALOG : ScriptsPage.RUN_DIALOG).getDisplayName();
        if (!confirm.test(title, ScriptModel.confirmText(install, picked, targets))) return;
        sending = true;
        updateActions();
        lastStatus = NSAppUtil.text(install ? ScriptsText.INSTALLING : ScriptsText.SENDING, ScriptModel.sessionsLabel(targets));
        status.info(lastStatus);
        Batch batch = new Batch(targets);
        for (SessionInfo session : targets) sendNext(install, picked, 0, session, batch);
    }

    private void sendNext(boolean install, List<Row> picked, int index, SessionInfo session, Batch batch) {
        if (index == picked.size()) {
            finishSend(install, picked.size(), session, null, batch);
            return;
        }
        Row row = picked.get(index);
        CompletableFuture<SessionActionResult> result;
        try {
            // the text form of install stores line breaks as LF on a non-Windows server, so a
            // script imported from a Windows file still runs there
            result = install
                    ? controller.install(session.sessionId(), row.text(), row.path(), ScriptModel.parsePermissions(row.permissions()))
                    : controller.run(session.sessionId(), row.text());
        } catch (RuntimeException e) {
            finishSend(install, index, session, NSAppUtil.text(ScriptsText.FAILED_AT, row.name(), e.getMessage()), batch);
            return;
        }
        result.whenComplete((r, failure) -> SwingUtilities.invokeLater(() -> {
            if (failure != null || r == null || !r.success()) {
                String why = failure != null ? String.valueOf(failure.getMessage())
                        : r == null || r.message() == null ? ScriptsText.NO_REASON.getDisplayName() : r.message();
                finishSend(install, index, session, NSAppUtil.text(ScriptsText.FAILED_AT, row.name(), why), batch);
            } else {
                sendNext(install, picked, index + 1, session, batch);
            }
        }));
    }

    /** One session is through, well or not; the status line speaks when the last one is. */
    private void finishSend(boolean install, int done, SessionInfo session, String failure, Batch batch) {
        if (session == batch.targets.getFirst()) batch.doneOnFirst = done;
        if (failure != null) batch.failures.add(batch.targets.size() == 1 ? failure : NSAppUtil.text(ScriptsText.SESSION_FAILED, ScriptModel.sessionLabel(session), failure));
        if (--batch.pending > 0) return;
        sending = false;
        updateActions();
        int all = batch.targets.size();
        if (all == 1) {
            int n = batch.doneOnFirst;
            String scripts = ScriptModel.scriptsText(n), where = ScriptModel.sessionLabel(session), at = batch.failures.isEmpty() ? null : batch.failures.getFirst();
            if (at == null) say(true, NSAppUtil.text(install ? ScriptsText.INSTALLED_ONE : ScriptsText.SENT_ONE, scripts, where));
            else if (n == 0) say(false, NSAppUtil.text(ScriptsText.STOPPED, at));
            else say(false, NSAppUtil.text(install ? ScriptsText.STOPPED_AFTER_INSTALLED : ScriptsText.STOPPED_AFTER_SENT, at, scripts, where));
            return;
        }
        if (batch.failures.isEmpty()) say(true, NSAppUtil.text(install ? ScriptsText.INSTALLED_MANY : ScriptsText.SENT_MANY, ScriptModel.scriptsText(done), all));
        else say(false, NSAppUtil.text(install ? ScriptsText.INSTALLED_PARTLY : ScriptsText.SENT_PARTLY,
                all - batch.failures.size(), all, String.join("; ", batch.failures)));
    }

    /** The last thing the status line said; empty when it says nothing. */
    String statusText() {
        return status.hasMessage() ? lastStatus : "";
    }

    private void say(boolean ok, String text) {
        lastStatus = text;
        if (ok) status.ok(text);
        else status.error(text);
    }

    // ── delete ──────────────────────────────────────────────────────────────────────────────

    private void onDelete() {
        List<Row> picked = selectedRows();
        if (picked.isEmpty()) return;
        String question = picked.size() == 1 ? NSAppUtil.text(ScriptsText.DELETE_ONE, picked.getFirst().name())
                : NSAppUtil.text(ScriptsText.DELETE_MANY, picked.size());
        if (!confirm.test(ScriptsPage.DELETE_DIALOG.getDisplayName(), question)) return;
        BackgroundTask.run(this, delete, () -> {
            for (Row r : picked) ctx.session().deleteScript(r.script());
            return picked.size();
        }, n -> {
            say(true, n == 1 ? ScriptsText.DELETED_ONE.getDisplayName() : NSAppUtil.text(ScriptsText.DELETED_MANY, n));
            table.clearSelection();
            reload();
        });
    }

    // ── import ──────────────────────────────────────────────────────────────────────────────

    private void onImport() {
        JFileChooser chooser = new JFileChooser(AppPrefs.fileDirectory());
        chooser.setDialogTitle(ScriptsPage.IMPORT_DIALOG.getDisplayName());
        chooser.setMultiSelectionEnabled(true);
        chooser.setFileSelectionMode(JFileChooser.FILES_ONLY);
        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) return;
        File[] files = chooser.getSelectedFiles();
        if (files.length == 0) return;
        AppPrefs.fileDirectory(files[0].getParentFile());
        importFiles(List.of(files));
    }

    /**
     * Copies each file into the store as a script named after the file. A file is skipped, with
     * the reason, when a script of that name exists, when it is empty or over 1 MB, or when it
     * is not text; nothing is overwritten.
     */
    void importFiles(List<File> files) {
        List<Row> existing = model.all();
        BackgroundTask.run(this, null, () -> {
            List<String> imported = new ArrayList<>(), skipped = new ArrayList<>();
            List<Row> known = new ArrayList<>(existing);
            for (File f : files) {
                String name = f.getName();
                try {
                    if (f.length() > ScriptModel.MAX_BYTES) {
                        skipped.add(NSAppUtil.text(ScriptsText.SKIP_TOO_BIG, name));
                        continue;
                    }
                    byte[] bytes = Files.readAllBytes(f.toPath());
                    if (!isText(bytes)) {
                        skipped.add(NSAppUtil.text(ScriptsText.SKIP_NOT_TEXT, name));
                        continue;
                    }
                    String text = new String(bytes, StandardCharsets.UTF_8);
                    String why = ScriptModel.validate(name, null, null, text, known, null);
                    if (why != null) {
                        skipped.add(NSAppUtil.text(ScriptsText.SKIP_REFUSED, name, why));
                        continue;
                    }
                    DataContent saved = ctx.session().saveScript(
                            ScriptModel.fill(null, name, null, null, null, name, text));
                    known.add(ScriptModel.row(saved));
                    imported.add(name);
                } catch (java.io.IOException e) {
                    skipped.add(NSAppUtil.text(ScriptsText.SKIP_UNREADABLE, name, e.getMessage()));
                }
            }
            return List.of(imported, skipped);
        }, outcome -> {
            List<String> imported = outcome.get(0), skipped = outcome.get(1);
            String text = imported.size() == 1 ? ScriptsText.IMPORTED_ONE.getDisplayName() : NSAppUtil.text(ScriptsText.IMPORTED_MANY, imported.size());
            if (skipped.isEmpty()) say(true, text);
            else say(false, NSAppUtil.text(ScriptsText.IMPORTED_SKIPPED, text, String.join("; ", skipped)));
            reloadThen(imported);
        });
    }

    /** Text has no NUL byte; enough to keep a binary out of the script table. */
    private static boolean isText(byte[] bytes) {
        for (byte b : bytes) if (b == 0) return false;
        return true;
    }

    // ── the editor ──────────────────────────────────────────────────────────────────────────

    private JPanel buildEditorPage() {
        PagePanel page = new PagePanel("", null);
        page.setName(ScriptEditor.EDITOR.getName());
        // the PagePanel's own title is blank: the editor's title changes between New and Edit
        page.remove(0);
        JPanel head = new JPanel(new MigLayout("insets 0, gapx 12", "[][]push"));
        head.setOpaque(false);
        JButton back = UITokens.link(GUIUtil.applyProp(new JButton(new IconUtil.BackIcon(16)), ScriptEditor.BACK));
        back.addActionListener(_ -> closeEditor());
        head.add(back, "wmin pref");
        editorTitle.setFont(UITokens.font(Font.BOLD, 8f));
        head.add(editorTitle);
        page.add(head, "growx", 0);

        JPanel form = new JPanel(new MigLayout("insets 16, gapx 10, gapy 8, fill", "[][260!][][grow,fill]", "[][][][grow,fill][][]"));
        form.setOpaque(false);
        form.add(GUIUtil.applyProp(new JLabel(), ScriptEditor.NAME));
        form.add(GUIUtil.applyProp(nameField, ScriptEditor.NAME_FIELD), "growx");
        GUIUtil.limitLength(nameField, ScriptModel.NAME_MAX);
        form.add(GUIUtil.applyProp(new JLabel(), ScriptEditor.DESCRIPTION));
        form.add(GUIUtil.applyProp(descriptionField, ScriptEditor.DESCRIPTION_FIELD), "growx, wmin 0, wrap");
        form.add(GUIUtil.applyProp(new JLabel(), ScriptEditor.PATH));
        form.add(GUIUtil.applyProp(pathField, ScriptEditor.PATH_FIELD), "growx");
        pathField.setFont(UITokens.mono(-1f));
        form.add(GUIUtil.applyProp(new JLabel(), ScriptEditor.PERMISSIONS));
        form.add(GUIUtil.applyProp(permissionsField, ScriptEditor.PERMISSIONS_FIELD), "w 80!, growx 0, wrap");
        permissionsField.setFont(UITokens.mono(-1f));
        form.add(GUIUtil.applyProp(new JLabel(), ScriptEditor.TEXT_LABEL), "span, wrap");
        textArea.setName(ScriptEditor.TEXT.getName());
        textArea.setToolTipText(ScriptEditor.TEXT.getDescription());
        textArea.setFont(UITokens.mono(0f));
        textArea.setTabSize(4);
        JScrollPane textScroll = new JScrollPane(textArea);
        textScroll.setMinimumSize(new Dimension(0, 0));
        form.add(textScroll, "span, grow, hmin 80, wrap");
        editorMessage.setName(ScriptEditor.MESSAGE.getName());
        form.add(editorMessage, "span, growx, hidemode 3, wrap");
        JPanel buttons = new JPanel(new MigLayout("insets 0, gapx 8", "[][]push"));
        buttons.setOpaque(false);
        UITokens.primary(GUIUtil.applyProp(save, ScriptEditor.SAVE));
        save.addActionListener(_ -> saveEditor());
        buttons.add(save, "wmin pref");
        JButton cancel = GUIUtil.applyProp(new JButton(), ScriptEditor.CANCEL);
        cancel.addActionListener(_ -> closeEditor());
        buttons.add(cancel, "wmin pref");
        form.add(buttons, "span, growx");
        page.card(form);
        return page;
    }

    /**
     * The assistant's way in (2026-12-04; the maintainer: "I can ask the AI assistant, I need a
     * script for XYZ … move it to the script page as a new script"): the <i>Save as script</i>
     * button of a reply. The reply's code ({@link ScriptModel#fromReply}) is put in the editor as
     * a new script and the app goes to the Scripts page. Nothing is stored until the subject
     * names it and presses Save, and nothing is sent anywhere.
     *
     * @throws IllegalArgumentException when the reply holds no text; the chat shows the message
     */
    public void newScriptFromChat(String name, String reply) {
        String text = ScriptModel.fromReply(reply);
        if (text.isEmpty()) throw new IllegalArgumentException(ScriptsText.CHAT_EMPTY.getDisplayName());
        if (ctx.nav() != null) ctx.nav().show(NSAppUtil.Screen.SCRIPTS);
        openEditor(null);
        if (name != null) nameField.setText(name.trim());
        textArea.setText(text);
        textArea.setCaretPosition(0);
        editorMessage.info(ScriptsText.CHAT_REVIEW.getDisplayName());
    }

    /** The shell's hook for <i>Write with the assistant</i>: the request goes into the open chat's prompt. */
    public void setAskAssistant(java.util.function.Consumer<String> askAssistant) {
        this.askAssistant = askAssistant;
    }

    private String askWhatDialog() {
        JTextField what = GUIUtil.applyProp(new JTextField(32), ScriptsPage.ASK_FIELD);
        JPanel ask = new JPanel(new MigLayout("insets 0, wrap 1, gapy 6", "[grow,fill]"));
        ask.add(GUIUtil.applyProp(new JLabel(), ScriptsPage.ASK_LABEL));
        ask.add(what);
        WrapLabel hint = GUIUtil.applyProp(new WrapLabel(""), ScriptsPage.ASK_HINT);
        hint.setWrapWidth(360);
        hint.setForeground(UITokens.muted());
        ask.add(hint, "gaptop 6");
        int ok = JOptionPane.showConfirmDialog(this, ask, ScriptsPage.ASK_DIALOG.getDisplayName(),
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        return ok == JOptionPane.OK_OPTION ? what.getText() : null;
    }

    /**
     * Write with the assistant (2026-12-04): asks what the script should do, types the request
     * into the open chat and goes there; the subject presses Send, and the reply's
     * <i>Save as script</i> button brings the script back ({@link #newScriptFromChat}). With no
     * chat open the assistant's own message shows and the app goes to Chat, where one is made.
     */
    void onWriteWithAssistant() {
        String prompt = ScriptModel.assistantPrompt(askWhat.get());
        if (prompt == null || askAssistant == null) return;
        try {
            askAssistant.accept(prompt);
        } catch (RuntimeException e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), ScriptsPage.ASK_FAILED_DIALOG.getDisplayName(), JOptionPane.WARNING_MESSAGE);
        }
        if (ctx.nav() != null) ctx.nav().show(NSAppUtil.Screen.CHAT);
    }

    /** Opens the editor on {@code row}, or blank for a new script. */
    void openEditor(Row row) {
        clearEditor();
        editing = row;
        editorTitle.setText((row == null ? ScriptEditor.TITLE_NEW : ScriptEditor.TITLE_EDIT).getDisplayName());
        if (row != null) {
            editingSource = row.source();
            nameField.setText(row.name());
            descriptionField.setText(row.description());
            pathField.setText(row.path());
            permissionsField.setText(row.permissions());
            textArea.setText(row.text());
            textArea.setCaretPosition(0);
        } else {
            permissionsField.setText(ScriptModel.DEFAULT_PERMISSIONS);
        }
        cards.show(CARD_EDIT);
        nameField.requestFocusInWindow();
    }

    private void clearEditor() {
        editing = null;
        editingSource = null;
        for (JTextField f : new JTextField[]{nameField, descriptionField, pathField, permissionsField}) f.setText("");
        textArea.setText("");
        editorMessage.clear();
    }

    private void closeEditor() {
        clearEditor();
        cards.show(CARD_LIST);
    }

    /** Checks the fields, then stores the script off the event thread and returns to the list with it selected. */
    void saveEditor() {
        String name = nameField.getText(), path = pathField.getText(), permissions = permissionsField.getText(), text = textArea.getText();
        String selfGuid = editing == null ? null : editing.script().getGUID();
        String why = ScriptModel.validate(name, path, permissions, text, model.all(), selfGuid);
        if (why != null) {
            editorMessage.error(why);
            return;
        }
        editorMessage.clear();
        DataContent target = editing == null ? null : editing.script();
        String description = descriptionField.getText(), source = editingSource;
        BackgroundTask.run(this, save,
                () -> ctx.session().saveScript(ScriptModel.fill(target, name, description, path, permissions, source, text)),
                saved -> {
                    say(true, NSAppUtil.text(ScriptsText.SAVED, saved.getName()));
                    closeEditor();
                    reloadThen(List.of(saved.getName()));
                });
    }
}
