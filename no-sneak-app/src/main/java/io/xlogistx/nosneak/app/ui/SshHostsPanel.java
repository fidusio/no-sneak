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
import io.xlogistx.nosneak.app.NSAppUtil.SshHostEditor;
import io.xlogistx.nosneak.app.NSAppUtil.SshHostGroupEditor;
import io.xlogistx.nosneak.app.NSAppUtil.SshHostsPage;
import io.xlogistx.nosneak.app.NSAppUtil.SshHostsText;
import io.xlogistx.nosneak.app.NSAppUtil.SshLoginsText;
import io.xlogistx.nosneak.app.ui.ssh.SshHostModel;
import io.xlogistx.nosneak.app.ui.ssh.SshHostModel.Group;
import io.xlogistx.nosneak.app.ui.ssh.SshHostModel.Row;
import io.xlogistx.nosneak.app.ui.ssh.SshLauncher;
import io.xlogistx.nosneak.app.ui.ssh.SshLoginModel;
import io.xlogistx.nosneak.app.ui.utility.AppContext;
import net.miginfocom.swing.MigLayout;
import org.zoxweb.shared.net.IPAddress;
import org.zoxweb.shared.session.SessionActionResult;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.TableRowSorter;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiPredicate;

/**
 * The SSH Hosts page (2026-12-02; the maintainer: "have a list of hosts to connect to, like the
 * host port … so we can build one or save ones and then we use them"). A table of the hosts the
 * subject keeps — zoxweb-core's {@link IPAddress} rows: a label, a host, a port — with an editor
 * and a <b>Connect</b> bar.
 * <p>
 * <b>A host is tied to no login</b>, as a login is tied to no host: to connect, the subject
 * selects one host, picks one of their logins (or types the login in the SSH client) and presses
 * Connect. One host, one login, one connection; the host's answer is shown as it came. Nothing
 * here goes over the list by itself.
 * <p>
 * <b>Groups</b> (2026-12-04): a group is a name over hosts the subject ticked, kept like a probe
 * group; a host can be in several. The Group box filters the table, <i>New group</i> / <i>Edit
 * group</i> open a name and a checklist of the hosts, and <b>Connect group</b> signs in to every
 * host of the picked group with the picked login, at the same time, after one confirmation that
 * names each host. Each host is tried once, with that login only; a refusal is reported and not
 * retried.
 */
public class SshHostsPanel extends JPanel {

    private static final String CARD_LIST = "list", CARD_EDIT = "edit", CARD_GROUP = "group", DETAIL_HOWTO = "howto", DETAIL_HOST = "host";

    private final AppContext ctx;
    private final SSHClientController controller;
    private final SshLauncher launcher;
    private final CardStack cards = new CardStack();
    private final CardStack detailCards = new CardStack();

    private final SshHostModel model = new SshHostModel();
    private final JTable table = new JTable(model);
    private final TableRowSorter<SshHostModel> sorter = new TableRowSorter<>(model);
    private final JTextField search = new JTextField();
    private final JLabel count = new JLabel();
    private final JComboBox<SshLoginModel.Row> logins = new JComboBox<>();
    private final JButton connect = new JButton(new IconUtil.RunIcon(16));
    /** Index 0 is "All hosts" (a null group); the rest are the subject's groups. */
    private final JComboBox<Group> groupBox = new JComboBox<>();
    private List<Group> groups = List.of();
    /** The group to pick in the Group box after the next load: the one just saved. */
    private String groupToPick;
    private final JButton editGroup = new JButton();
    private final JButton deleteGroup = new JButton();
    private final JButton connectGroup = new JButton(new IconUtil.RunIcon(16));
    private final InlineMessage status = new InlineMessage();
    private String lastStatus = "";
    private boolean busy;

    private final JLabel hostTitle = new JLabel();
    private final JButton edit = new JButton(new IconUtil.EditIcon(16));
    private final JButton delete = new JButton(new IconUtil.DeleteIcon(16));
    private final KeyValuePanel facts = new KeyValuePanel(96);

    private final JLabel editorTitle = new JLabel();
    private final JTextField labelField = new JTextField();
    private final JTextField hostField = new JTextField();
    private final JTextField portField = new JTextField();

    private final JLabel groupEditorTitle = new JLabel();
    private final JTextField groupNameField = new JTextField();
    private final JPanel groupChecks = new JPanel(new MigLayout("insets 6, wrap 1, gapy 2"));
    private final InlineMessage groupMessage = new InlineMessage();
    private final JButton saveGroup = new JButton(IconUtil.svgIcon("io/xlogistx/gui/icons/save.svg", 16, Color.WHITE));
    /** The group the group editor is changing; null for a new one. */
    private Group groupEditing;
    private final InlineMessage editorMessage = new InlineMessage();
    private final JButton save = new JButton(IconUtil.svgIcon("io/xlogistx/gui/icons/save.svg", 16, Color.WHITE));
    /** The row the editor is changing; null for a new host. */
    private Row editing;

    /** Asks before a host or a group is deleted, or a group is connected: (dialog title, question) → go. A field so a test can answer. */
    BiPredicate<String, String> confirm = (title, question) -> JOptionPane.showConfirmDialog(this, question, title,
            JOptionPane.OK_CANCEL_OPTION, JOptionPane.QUESTION_MESSAGE) == JOptionPane.OK_OPTION;

    public SshHostsPanel(AppContext ctx, SSHClientController controller, SshLauncher launcher) {
        super(new BorderLayout());
        this.ctx = ctx;
        this.controller = controller;
        this.launcher = launcher;
        setName(SshHostsPage.PAGE.getName());
        cards.add(buildListPage(), CARD_LIST);
        cards.add(buildEditorPage(), CARD_EDIT);
        cards.add(buildGroupEditorPage(), CARD_GROUP);
        add(cards.view(), BorderLayout.CENTER);
        cards.show(CARD_LIST);
        setLogins(List.of());

        ctx.session().onAuthChange(e -> SwingUtilities.invokeLater(() -> {
            // nothing is read at sign-in (2026-12-14): showPage() reads when the page is opened
            if (!(boolean) e.getNewValue()) resetPanel();
        }));
        updateActions();
    }

    /** The sidebar's way in: the list, with the hosts and the logins read again. */
    public void showPage() {
        cards.show(CARD_LIST);
        reload();
    }

    // ── the list page ───────────────────────────────────────────────────────────────────────

    private JPanel buildListPage() {
        PagePanel page = new PagePanel(NSAppUtil.Screen.SSH_HOSTS.getDisplayName(), SshHostsPage.PAGE.getDescription());
        JButton newHost = UITokens.primary(GUIUtil.applyProp(new JButton(IconUtil.svgIcon("io/xlogistx/gui/icons/plus.svg", 14, Color.WHITE)), SshHostsPage.NEW));
        newHost.addActionListener(_ -> openEditor(null));
        page.action(newHost);

        JPanel bar = new JPanel(new MigLayout("insets 0, gapx 8", "[260!][200!][][][][]push"));
        bar.setOpaque(false);
        GUIUtil.applyProp(search, SshHostsPage.SEARCH);
        search.putClientProperty("JTextField.leadingIcon", new IconUtil.SearchIcon(14));
        bar.add(search, "growx");
        groupBox.setName(SshHostsPage.GROUP.getName());
        groupBox.setToolTipText(SshHostsPage.GROUP.getDescription());
        groupBox.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus) {
                super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                setText(value instanceof Group g ? g.name() : SshHostsPage.ALL_GROUPS.getDisplayName());
                return this;
            }
        });
        groupBox.addActionListener(_ -> {
            filter();
            updateActions();
        });
        bar.add(groupBox, "growx");
        JButton newGroup = GUIUtil.applyProp(new JButton(), SshHostsPage.NEW_GROUP);
        newGroup.addActionListener(_ -> openGroupEditor(null));
        GUIUtil.applyProp(editGroup, SshHostsPage.EDIT_GROUP);
        editGroup.addActionListener(_ -> {
            if (pickedGroup() != null) openGroupEditor(pickedGroup());
        });
        GUIUtil.applyProp(deleteGroup, SshHostsPage.DELETE_GROUP);
        deleteGroup.setForeground(UITokens.danger());
        deleteGroup.addActionListener(_ -> onDeleteGroup());
        for (JButton b : new JButton[]{newGroup, editGroup, deleteGroup}) {
            b.putClientProperty("JButton.buttonType", "toolBarButton");
            bar.add(b, "wmin pref");
        }
        GUIUtil.applyProp(count, SshHostsPage.COUNT);
        count.setForeground(UITokens.muted());
        count.setFont(UITokens.font(Font.PLAIN, -1f));
        bar.add(count);
        page.add(bar, "growx");

        // pick a host in the table, pick a login here: the two are never stored together
        JPanel connectBar = new JPanel(new MigLayout("insets 0, gapx 8", "[][320!][][]push"));
        connectBar.setOpaque(false);
        connectBar.add(GUIUtil.applyProp(new JLabel(), SshHostsPage.LOGIN_LABEL));
        logins.setName(SshHostsPage.LOGIN.getName());
        logins.setToolTipText(SshHostsPage.LOGIN.getDescription());
        logins.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus) {
                super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                if (value == SshLauncher.BY_HAND) setText(SshHostsPage.BY_HAND.getDisplayName());
                else if (value instanceof SshLoginModel.Row r) setText(r.summary());
                return this;
            }
        });
        connectBar.add(logins, "growx");
        GUIUtil.applyProp(connect, SshHostsPage.CONNECT);
        connect.addActionListener(_ -> connectSelected());
        connectBar.add(connect, "wmin pref");
        logins.addActionListener(_ -> updateActions());
        GUIUtil.applyProp(connectGroup, SshHostsPage.CONNECT_GROUP);
        connectGroup.addActionListener(_ -> connectGroup());
        connectBar.add(connectGroup, "wmin pref");
        page.add(connectBar, "growx");

        status.setName(SshHostsPage.STATUS.getName());
        page.add(status, "growx, hidemode 3");

        Tables.style(GUIUtil.applyProp(table, SshHostsPage.TABLE));
        Tables.width(table, SshHostModel.COL_LABEL, 200);
        Tables.width(table, SshHostModel.COL_HOST, 220);
        Tables.width(table, SshHostModel.COL_PORT, 70);
        Tables.width(table, SshHostModel.COL_GROUPS, 200);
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
        detailCards.add(buildHostCard(), DETAIL_HOST);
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

    private JPanel buildHowTo() {
        JPanel p = new JPanel(new MigLayout("insets 20, wrap 1, gapy 6", "[grow,fill]"));
        p.setOpaque(false);
        JLabel t = GUIUtil.applyProp(new JLabel(), SshHostsPage.HOWTO_TITLE);
        t.setFont(UITokens.font(Font.BOLD, 2f));
        p.add(t, "gapbottom 4");
        WrapLabel what = GUIUtil.applyProp(new WrapLabel(""), SshHostsPage.HOWTO_TEXT);
        what.setWrapWidth(300);
        what.setForeground(UITokens.muted());
        p.add(what, "gapbottom 8");
        JButton add = UITokens.link(GUIUtil.applyProp(new JButton(), SshHostsPage.HOWTO_NEW));
        add.addActionListener(_ -> openEditor(null));
        p.add(add, "growx 0");
        WrapLabel note = new WrapLabel(SshHostsPage.HOWTO_NEW.getDescription());
        note.setWrapWidth(290);
        note.setForeground(UITokens.muted());
        note.setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 0));
        p.add(note);
        return p;
    }

    /** The detail pane for a host: the label with Edit / Delete, then the host and the port. */
    private JPanel buildHostCard() {
        JPanel p = new JPanel(new MigLayout("insets 16, wrap 1, gapy 8, fill", "[grow,fill]", "[][]push"));
        p.setOpaque(false);
        GUIUtil.applyProp(hostTitle, SshHostsPage.HOST_TITLE);
        hostTitle.setFont(UITokens.font(Font.BOLD, 2f));
        JPanel header = new JPanel(new MigLayout("insets 0, gapx 8", "[][][]push"));
        header.setOpaque(false);
        header.add(hostTitle, "wmin 0");
        GUIUtil.applyProp(edit, SshHostsPage.EDIT);
        edit.addActionListener(_ -> {
            Row row = selectedRow();
            if (row != null) openEditor(row);
        });
        GUIUtil.applyProp(delete, SshHostsPage.DELETE);
        delete.setForeground(UITokens.danger());
        delete.addActionListener(_ -> onDelete());
        for (JButton b : new JButton[]{edit, delete}) {
            b.putClientProperty("JButton.buttonType", "toolBarButton");
            header.add(b, "wmin pref");
        }
        p.add(header);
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
        hostTitle.setText(row.label());
        facts.clear();
        facts.putMono(SshHostsPage.FACT_HOST.getDisplayName(), row.address());
        facts.putMono(SshHostsPage.FACT_PORT.getDisplayName(), String.valueOf(row.port()));
        facts.put(SshHostsPage.FACT_GROUPS.getDisplayName(), row.groups().isEmpty() ? SshHostsPage.NO_GROUP.getDisplayName() : row.groups());
        facts.revalidate();
        facts.repaint();
        detailCards.show(DETAIL_HOST);
    }

    private void filter() {
        String q = search.getText();
        Group group = pickedGroup();
        sorter.setRowFilter(new RowFilter<>() {
            @Override
            public boolean include(Entry<? extends SshHostModel, ? extends Integer> entry) {
                Row row = entry.getModel().at(entry.getIdentifier());
                return row.matches(q) && (group == null || group.has(row.label()));
            }
        });
        count.setText(SshHostModel.countText(table.getRowCount(), model.getRowCount(), SshHostsPage.EMPTY.getDisplayName()));
    }

    private void updateActions() {
        Row row = selectedRow();
        connect.setEnabled(!busy && row != null);
        Object login = logins.getSelectedItem();
        Group group = pickedGroup();
        editGroup.setEnabled(group != null);
        deleteGroup.setEnabled(group != null);
        connectGroup.setEnabled(!busy && group != null && login != null && login != SshLauncher.BY_HAND
                && !SshHostModel.hostsOf(group, model.all()).isEmpty());
        edit.setEnabled(row != null);
        delete.setEnabled(row != null);
    }

    Row selectedRow() {
        int viewRow = table.getSelectedRow();
        return viewRow < 0 ? null : model.at(table.convertRowIndexToModel(viewRow));
    }

    /** Selects the host of this label, or none; for a reload, a save, a test. */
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

    /** Picks the login of this label in the Login box, or "type the login" for null; for a test. */
    void pickLogin(String label) {
        for (int i = 0; i < logins.getItemCount(); i++) {
            SshLoginModel.Row r = logins.getItemAt(i);
            if (label == null ? r == SshLauncher.BY_HAND : r != SshLauncher.BY_HAND && r.label().equalsIgnoreCase(label)) {
                logins.setSelectedIndex(i);
                return;
            }
        }
    }

    /** The group picked in the Group box, or null for "All hosts". */
    Group pickedGroup() {
        return groupBox.getSelectedIndex() <= 0 ? null : (Group) groupBox.getSelectedItem();
    }

    /** Picks the group of this name in the Group box, or "All hosts" for null; for a test. */
    void pickGroup(String name) {
        groupBox.setSelectedIndex(0);
        for (int i = 1; name != null && i < groupBox.getItemCount(); i++) {
            if (groupBox.getItemAt(i).name().equalsIgnoreCase(name)) groupBox.setSelectedIndex(i);
        }
    }

    int shownHosts() {
        return table.getRowCount();
    }

    int groupCount() {
        return groups.size();
    }

    /** The Group box: "All hosts" then the groups; the pick survives by name, or goes to the group just saved. */
    private void setGroups(List<Group> fresh) {
        Group before = pickedGroup();
        String keep = groupToPick != null ? groupToPick : before == null ? null : before.name();
        groupToPick = null;
        groups = fresh;
        DefaultComboBoxModel<Group> boxModel = new DefaultComboBoxModel<>();
        boxModel.addElement(null);
        int pick = 0;
        for (Group g : fresh) {
            boxModel.addElement(g);
            if (g.name().equalsIgnoreCase(keep)) pick = boxModel.getSize() - 1;
        }
        groupBox.setModel(boxModel);
        groupBox.setSelectedIndex(pick);
    }

    int hostCount() {
        return model.getRowCount();
    }

    int loginChoices() {
        return logins.getItemCount();
    }

    String statusText() {
        return status.hasMessage() ? lastStatus : "";
    }

    private void say(boolean ok, String text) {
        lastStatus = text;
        if (ok) status.ok(text);
        else status.error(text);
    }

    /** The Login box: the subject's logins, then "type the login in the SSH client"; the pick survives by label. */
    private void setLogins(List<SshLoginModel.Row> rows) {
        // "type the login" counts as the subject's pick only when there was a login to pick instead
        SshLoginModel.Row before = logins.getItemCount() > 1 ? (SshLoginModel.Row) logins.getSelectedItem() : null;
        DefaultComboBoxModel<SshLoginModel.Row> fresh = new DefaultComboBoxModel<>();
        SshLoginModel.Row pick = null;
        for (SshLoginModel.Row r : rows) {
            fresh.addElement(r);
            if (before != null && before != SshLauncher.BY_HAND && before.label().equalsIgnoreCase(r.label())) pick = r;
        }
        fresh.addElement(SshLauncher.BY_HAND);
        logins.setModel(fresh);
        logins.setSelectedItem(pick != null ? pick : before == SshLauncher.BY_HAND || rows.isEmpty() ? SshLauncher.BY_HAND : rows.getFirst());
    }

    private record Loaded(List<Row> hosts, List<Group> groups, List<SshLoginModel.Row> logins) {
    }

    /** Reads the subject's hosts and logins again off the event thread; the selection survives by label. */
    public void reload() {
        Row before = selectedRow();
        reloadThen(before == null ? null : before.label());
    }

    private void reloadThen(String select) {
        BackgroundTask.run(this, null,
                () -> {
                    List<Group> stored = SshHostModel.groups(ctx.session().getAllSshHostGroups());
                    return new Loaded(SshHostModel.rows(ctx.session().getAllSshHosts(), stored), stored,
                            SshLoginModel.rows(ctx.session().getAllSubjectCredentials()));
                },
                loaded -> {
                    model.setRows(loaded.hosts());
                    setGroups(loaded.groups());
                    setLogins(loaded.logins());
                    filter();
                    selectByLabel(select);
                });
    }

    /** Sign out: no host, no login, no draft and no message of the subject who left. */
    private void resetPanel() {
        model.setRows(List.of());
        setGroups(List.of());
        setLogins(List.of());
        search.setText("");
        filter();
        status.clear();
        lastStatus = "";
        clearEditor();
        clearGroupEditor();
        cards.show(CARD_LIST);
        showDetail();
    }

    // ── Connect ─────────────────────────────────────────────────────────────────────────────

    /** Connects to the selected host with the picked login: one host, one login, the host's own answer. */
    void connectSelected() {
        Row row = selectedRow();
        if (busy || row == null) return;
        SshLoginModel.Row login = (SshLoginModel.Row) logins.getSelectedItem();
        String h = row.address();
        int p = row.port();
        if (login == null || login == SshLauncher.BY_HAND) {
            controller.open(h, p, null);
            say(true, NSAppUtil.text(SshHostsText.ASKING_LOGIN, row.endpoint()));
            return;
        }
        String where = SshLoginModel.endpoint(login.loginName(), h, p);
        busy = true;
        updateActions();
        lastStatus = NSAppUtil.text(SshHostsText.CONNECTING, where);
        status.info(lastStatus);
        String guid = login.login().getGUID();
        SwingWorker<SessionActionResult, Void> worker = new SwingWorker<>() {
            @Override
            protected SessionActionResult doInBackground() {
                return launcher.connect(guid, h, p);
            }

            @Override
            protected void done() {
                busy = false;
                updateActions();
                try {
                    SessionActionResult result = get();
                    if (result.success()) say(true, NSAppUtil.text(SshHostsText.CONNECTED, where));
                    else say(false, SshLauncher.failure(login.loginName(), h, p, result));
                } catch (Exception e) {
                    say(false, NSAppUtil.text(SshLoginsText.FAILURE, where, e.getMessage()));
                }
            }
        };
        worker.execute();
    }

    /**
     * Connects to every host of the picked group with the picked login, at the same time, after
     * one confirmation that names each host. Each host is tried once with that login; a refusal is
     * reported with its reason and nothing is tried again.
     */
    void connectGroup() {
        Group group = pickedGroup();
        SshLoginModel.Row login = (SshLoginModel.Row) logins.getSelectedItem();
        if (busy || group == null || login == null || login == SshLauncher.BY_HAND) return;
        List<Row> hosts = SshHostModel.hostsOf(group, model.all());
        if (hosts.isEmpty()) return;
        String groupName = group.name();
        if (!confirm.test(SshHostsPage.CONNECT_GROUP_DIALOG.getDisplayName(),
                SshHostModel.confirmConnect(login.summary(), groupName, hosts))) return;
        busy = true;
        updateActions();
        lastStatus = NSAppUtil.text(SshHostsText.GROUP_CONNECTING, SshHostModel.hostsText(hosts.size()), groupName);
        status.info(lastStatus);
        String guid = login.login().getGUID();
        String loginName = login.loginName();
        List<String> failures = new ArrayList<>();
        int[] pending = {hosts.size()};
        for (Row host : hosts) {
            String h = host.address();
            int p = host.port();
            new SwingWorker<SessionActionResult, Void>() {
                @Override
                protected SessionActionResult doInBackground() {
                    return launcher.connect(guid, h, p);
                }

                @Override
                protected void done() {
                    try {
                        SessionActionResult result = get();
                        if (!result.success()) failures.add(SshLauncher.failure(loginName, h, p, result));
                    } catch (Exception e) {
                        failures.add(NSAppUtil.text(SshLoginsText.FAILURE, SshLoginModel.endpoint(loginName, h, p), e.getMessage()));
                    }
                    if (--pending[0] > 0) return;
                    busy = false;
                    updateActions();
                    failures.sort(String.CASE_INSENSITIVE_ORDER);
                    say(failures.isEmpty(), SshHostModel.groupResult(groupName, loginName, hosts.size(), failures));
                }
            }.execute();
        }
    }

    // ── delete ──────────────────────────────────────────────────────────────────────────────

    private void onDelete() {
        Row row = selectedRow();
        if (row == null) return;
        if (!confirm.test(SshHostsPage.DELETE_DIALOG.getDisplayName(), NSAppUtil.text(SshHostsText.HOST_DELETE_QUESTION, row.label()))) return;
        List<Group> current = groups;
        BackgroundTask.run(this, delete, () -> {
            ctx.session().deleteSshHost(row.host());
            relabelInGroups(current, row.label(), null);
            return row.label();
        }, label -> {
            say(true, NSAppUtil.text(SshHostsText.HOST_DELETED, label));
            table.clearSelection();
            reload();
        });
    }

    /** A host renamed ({@code newLabel}) or deleted (null) is renamed in, or dropped from, the groups that hold it. Off the event thread. */
    private void relabelInGroups(List<Group> current, String oldLabel, String newLabel) {
        for (Group g : current) {
            List<String> members = SshHostModel.membersAfter(g, oldLabel, newLabel);
            if (members != null) ctx.session().saveSshHostGroup(SshHostModel.fillGroup(g.row(), g.name(), members));
        }
    }

    // ── the groups ──────────────────────────────────────────────────────────────────────────

    private void onDeleteGroup() {
        Group group = pickedGroup();
        if (group == null) return;
        if (!confirm.test(SshHostsPage.DELETE_GROUP_DIALOG.getDisplayName(),
                NSAppUtil.text(SshHostsText.GROUP_DELETE_QUESTION, group.name()))) return;
        BackgroundTask.run(this, deleteGroup, () -> {
            ctx.session().deleteSshHostGroup(group.row());
            return group.name();
        }, name -> {
            say(true, NSAppUtil.text(SshHostsText.GROUP_DELETED, name));
            groupBox.setSelectedIndex(0);
            reload();
        });
    }

    private JPanel buildGroupEditorPage() {
        PagePanel page = new PagePanel("", null);
        page.setName(SshHostGroupEditor.EDITOR.getName());
        page.remove(0); // the editor's title changes with its mode
        JPanel head = new JPanel(new MigLayout("insets 0, gapx 12", "[][]push"));
        head.setOpaque(false);
        JButton back = UITokens.link(GUIUtil.applyProp(new JButton(new IconUtil.BackIcon(16)), SshHostGroupEditor.BACK));
        back.addActionListener(_ -> closeGroupEditor());
        head.add(back, "wmin pref");
        groupEditorTitle.setFont(UITokens.font(Font.BOLD, 8f));
        head.add(groupEditorTitle);
        page.add(head, "growx", 0);

        JPanel form = new JPanel(new MigLayout("insets 16, gapx 10, gapy 8, wrap 2, hidemode 3", "[][320!]"));
        form.setOpaque(false);
        form.add(GUIUtil.applyProp(new JLabel(), SshHostGroupEditor.NAME));
        form.add(GUIUtil.applyProp(groupNameField, SshHostGroupEditor.NAME_FIELD), "growx");
        GUIUtil.limitLength(groupNameField, SshHostModel.GROUP_NAME_MAX);
        groupNameField.addActionListener(_ -> saveGroupEditor());
        form.add(GUIUtil.applyProp(new JLabel(), SshHostGroupEditor.HOSTS), "aligny top, gaptop 6");
        groupChecks.setBackground(UITokens.surface());
        JScrollPane checks = new JScrollPane(groupChecks);
        checks.setName(SshHostGroupEditor.LIST.getName());
        checks.setToolTipText(SshHostGroupEditor.LIST.getDescription());
        checks.setBorder(BorderFactory.createLineBorder(UITokens.border()));
        checks.getVerticalScrollBar().setUnitIncrement(16);
        form.add(checks, "growx, h 240!");
        groupMessage.setName(SshHostGroupEditor.MESSAGE.getName());
        form.add(groupMessage, "span 2, growx");
        JPanel buttons = new JPanel(new MigLayout("insets 0, gapx 8", "[][]push"));
        buttons.setOpaque(false);
        UITokens.primary(GUIUtil.applyProp(saveGroup, SshHostGroupEditor.SAVE));
        saveGroup.addActionListener(_ -> saveGroupEditor());
        buttons.add(saveGroup, "wmin pref");
        JButton cancel = GUIUtil.applyProp(new JButton(), SshHostGroupEditor.CANCEL);
        cancel.addActionListener(_ -> closeGroupEditor());
        buttons.add(cancel, "wmin pref");
        form.add(buttons, "span 2, growx, gaptop 6");
        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(form, BorderLayout.NORTH);
        page.card(top);
        return page;
    }

    /** Opens the group editor on {@code group}, or on a new group for null: the name and every host as a box. */
    void openGroupEditor(Group group) {
        clearGroupEditor();
        groupEditing = group;
        groupEditorTitle.setText((group == null ? SshHostGroupEditor.TITLE_NEW : SshHostGroupEditor.TITLE_EDIT).getDisplayName());
        if (group != null) groupNameField.setText(group.name());
        for (Row row : model.all()) {
            JCheckBox box = new JCheckBox(row.label() + "   " + row.endpoint(), group != null && group.has(row.label()));
            box.setName(row.label());
            box.setOpaque(false);
            box.addActionListener(_ -> groupMessage.clear()); // a stale refusal goes once a host is selected
            groupChecks.add(box);
        }
        groupChecks.revalidate();
        groupChecks.repaint();
        cards.show(CARD_GROUP);
        groupNameField.requestFocusInWindow();
    }

    /** Ticks or unticks the host of this label in the group editor; for a test. */
    void tickGroupHost(String label, boolean ticked) {
        for (Component c : groupChecks.getComponents()) {
            if (c instanceof JCheckBox box && box.getName().equalsIgnoreCase(label)) box.setSelected(ticked);
        }
    }

    private void clearGroupEditor() {
        groupEditing = null;
        groupNameField.setText("");
        groupChecks.removeAll();
        groupMessage.clear();
    }

    private void closeGroupEditor() {
        clearGroupEditor();
        cards.show(CARD_LIST);
    }

    /** Checks the name and the ticks, then stores the group off the event thread and returns to the list with it picked. */
    void saveGroupEditor() {
        List<String> members = new ArrayList<>();
        for (Component c : groupChecks.getComponents()) {
            if (c instanceof JCheckBox box && box.isSelected()) members.add(box.getName());
        }
        String why = SshHostModel.validateGroup(groupNameField.getText(), members.size(), groups,
                groupEditing == null ? null : groupEditing.row().getGUID());
        if (why != null) {
            groupMessage.error(why);
            return;
        }
        groupMessage.clear();
        String name = groupNameField.getText().trim();
        Group target = groupEditing;
        BackgroundTask.run(this, saveGroup, () -> {
            ctx.session().saveSshHostGroup(SshHostModel.fillGroup(target == null ? null : target.row(), name, members));
            return name;
        }, saved -> {
            say(true, NSAppUtil.text(SshHostsText.GROUP_SAVED, saved));
            closeGroupEditor();
            groupToPick = saved;
            reload();
        });
    }

    // ── the editor ──────────────────────────────────────────────────────────────────────────

    private JPanel buildEditorPage() {
        PagePanel page = new PagePanel("", null);
        page.setName(SshHostEditor.EDITOR.getName());
        page.remove(0); // the editor's title changes with its mode
        JPanel head = new JPanel(new MigLayout("insets 0, gapx 12", "[][]push"));
        head.setOpaque(false);
        JButton back = UITokens.link(GUIUtil.applyProp(new JButton(new IconUtil.BackIcon(16)), SshHostEditor.BACK));
        back.addActionListener(_ -> closeEditor());
        head.add(back, "wmin pref");
        editorTitle.setFont(UITokens.font(Font.BOLD, 8f));
        head.add(editorTitle);
        page.add(head, "growx", 0);

        JPanel form = new JPanel(new MigLayout("insets 16, gapx 10, gapy 8, wrap 2, hidemode 3", "[][320!]"));
        form.setOpaque(false);
        form.add(GUIUtil.applyProp(new JLabel(), SshHostEditor.HOST));
        form.add(GUIUtil.applyProp(hostField, SshHostEditor.HOST_FIELD), "growx");
        form.add(GUIUtil.applyProp(new JLabel(), SshHostEditor.PORT));
        form.add(GUIUtil.applyProp(portField, SshHostEditor.PORT_FIELD), "w 80!");
        portField.putClientProperty("JTextField.placeholderText", String.valueOf(SshLoginModel.DEFAULT_PORT));
        form.add(GUIUtil.applyProp(new JLabel(), SshHostEditor.LABEL));
        form.add(GUIUtil.applyProp(labelField, SshHostEditor.LABEL_FIELD), "growx");
        GUIUtil.limitLength(labelField, SshHostModel.LABEL_MAX);
        for (JTextField f : new JTextField[]{hostField, portField, labelField}) f.addActionListener(_ -> saveEditor());
        editorMessage.setName(SshHostEditor.MESSAGE.getName());
        form.add(editorMessage, "span 2, growx");
        JPanel buttons = new JPanel(new MigLayout("insets 0, gapx 8", "[][]push"));
        buttons.setOpaque(false);
        UITokens.primary(GUIUtil.applyProp(save, SshHostEditor.SAVE));
        save.addActionListener(_ -> saveEditor());
        buttons.add(save, "wmin pref");
        JButton cancel = GUIUtil.applyProp(new JButton(), SshHostEditor.CANCEL);
        cancel.addActionListener(_ -> closeEditor());
        buttons.add(cancel, "wmin pref");
        form.add(buttons, "span 2, growx, gaptop 6");
        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(form, BorderLayout.NORTH);
        page.card(top);
        return page;
    }

    /** Opens the editor on {@code row}, or on a new host for null. */
    void openEditor(Row row) {
        clearEditor();
        editing = row;
        editorTitle.setText((row == null ? SshHostEditor.TITLE_NEW : SshHostEditor.TITLE_EDIT).getDisplayName());
        if (row != null) {
            labelField.setText(row.label());
            hostField.setText(row.address());
            portField.setText(String.valueOf(row.port()));
        }
        cards.show(CARD_EDIT);
        hostField.requestFocusInWindow();
    }

    private void clearEditor() {
        editing = null;
        for (JTextField f : new JTextField[]{labelField, hostField, portField}) f.setText("");
        editorMessage.clear();
    }

    private void closeEditor() {
        clearEditor();
        cards.show(CARD_LIST);
    }

    /** Checks the fields, then stores the host off the event thread and returns to the list with it selected. */
    void saveEditor() {
        String address = hostField.getText().trim();
        String selfGuid = editing == null ? null : editing.host().getGUID();
        String why = SshHostModel.validate(labelField.getText(), address, portField.getText(), model.all(), selfGuid);
        if (why != null) {
            editorMessage.error(why);
            return;
        }
        editorMessage.clear();
        String label = SshHostModel.labelFor(labelField.getText(), address);
        int port = SshLoginModel.parsePort(portField.getText());
        IPAddress target = editing == null ? new IPAddress() : editing.host();
        String before = editing == null ? null : editing.label();
        List<Group> current = groups;
        BackgroundTask.run(this, save, () -> {
            target.setName(label);
            target.setInetAddress(address);
            target.setPort(port);
            ctx.session().saveSshHost(target);
            if (before != null && !before.equals(label)) relabelInGroups(current, before, label);
            return label;
        }, saved -> {
            say(true, NSAppUtil.text(SshHostsText.HOST_SAVED, saved));
            closeEditor();
            reloadThen(saved);
        });
    }
}
