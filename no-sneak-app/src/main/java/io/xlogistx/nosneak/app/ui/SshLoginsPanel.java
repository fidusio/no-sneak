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
import io.xlogistx.nosneak.app.NSAppUtil.SshLoginEditor;
import io.xlogistx.nosneak.app.NSAppUtil.SshLoginsPage;
import io.xlogistx.nosneak.app.NSAppUtil.SshLoginsText;
import io.xlogistx.nosneak.app.ui.ssh.ScriptModel;
import io.xlogistx.opsec.OPSecUtil;
import io.xlogistx.nosneak.app.ui.ssh.SshLauncher;
import io.xlogistx.nosneak.app.ui.ssh.SshLoginModel;
import io.xlogistx.nosneak.app.ui.ssh.SshLoginModel.Row;
import io.xlogistx.nosneak.app.ui.utility.AppContext;
import io.xlogistx.nosneak.app.ui.utility.AppPrefs;
import net.miginfocom.swing.MigLayout;
import org.zoxweb.shared.crypto.CryptoConst;
import org.zoxweb.shared.security.AccessSecurityException;
import org.zoxweb.shared.security.CredentialInfo;
import org.zoxweb.shared.security.SubjectCredential;
import org.zoxweb.shared.session.SessionInfo;
import org.zoxweb.shared.session.SessionListener;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.TableRowSorter;
import java.awt.*;
import java.io.File;
import java.nio.ByteBuffer;
import java.nio.CharBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.security.GeneralSecurityException;
import java.util.Arrays;
import java.util.List;
import java.util.function.BiPredicate;
import java.util.function.Function;

/**
 * The SSH Logins page (2026-12-02, step 3 of the SSH control plan). A table of the subject's
 * remote logins — {@link SubjectCredential} rows, a login name with a password or a key pair,
 * the secret sealed by the store — with three ways to add one (a password, a key pair generated
 * here, an existing private key file), a <b>Connect</b> bar and <b>Publish key</b>.
 * <p>
 * <b>A login is tied to no host</b> (the maintainer: "I pick a subject and I pick a host. The
 * login succeeds or fails … we should not tie remote host to a subject"). To connect, the
 * subject selects one login, types a host and presses Connect; JSSH opens the session and the
 * host's answer is shown as it came. Nothing is tried by itself and no pairing is remembered.
 * <p>
 * The table's rows carry no secret ({@code Session.getAllSubjectCredentials} leaves it out);
 * the whole row is read only at a connection or an edit, and the copies made here are wiped.
 * Publish key types one line into a session the subject opened, after a confirmation: it adds
 * the public key to that account's {@code authorized_keys} and replaces nothing.
 */
public class SshLoginsPanel extends JPanel {

    private static final String CARD_LIST = "list", CARD_EDIT = "edit", DETAIL_HOWTO = "howto", DETAIL_LOGIN = "login";

    private enum Mode {PASSWORD, KEY, IMPORT, EDIT}

    private final AppContext ctx;
    private final SSHClientController controller;
    private final SshLauncher launcher;
    private final CardStack cards = new CardStack();
    private final CardStack detailCards = new CardStack();

    private final SshLoginModel model = new SshLoginModel();
    private final JTable table = new JTable(model);
    private final TableRowSorter<SshLoginModel> sorter = new TableRowSorter<>(model);
    private final JTextField search = new JTextField();
    private final JLabel count = new JLabel();
    private final JTextField host = new JTextField();
    private final JTextField port = new JTextField();
    private final JButton connect = new JButton(new IconUtil.RunIcon(16));
    private final JComboBox<SessionInfo> sessions = new JComboBox<>();
    private final JButton publish = new JButton(IconUtil.svgIcon("io/xlogistx/gui/icons/key.svg", 16, UITokens.text()));
    private final InlineMessage status = new InlineMessage();
    private String lastStatus = "";
    private boolean busy;

    private final JLabel loginTitle = new JLabel();
    private final JButton edit = new JButton(new IconUtil.EditIcon(16));
    private final JButton delete = new JButton(new IconUtil.DeleteIcon(16));
    private final KeyValuePanel facts = new KeyValuePanel(96);
    private final JLabel publicKeyLabel = new JLabel();
    private final JTextArea publicKey = new JTextArea();
    private final JScrollPane publicKeyScroll = new JScrollPane(publicKey);
    private final JButton copyPublic = new JButton(new IconUtil.CopyIcon(16));

    private final JLabel editorTitle = new JLabel();
    private final JTextField labelField = new JTextField();
    private final JTextField loginField = new JTextField();
    private final JTextField descriptionField = new JTextField();
    private final JLabel passwordLabel = new JLabel();
    private final JPasswordField passwordField = new JPasswordField();
    private final JLabel keyTypeLabel = new JLabel();
    private final JComboBox<CryptoConst.PKInfo> keyType = new JComboBox<>(SshLoginModel.KEY_TYPES.toArray(new CryptoConst.PKInfo[0]));
    private final WrapLabel editorNote = new WrapLabel("");
    private final InlineMessage editorMessage = new InlineMessage();
    private final JButton save = new JButton(IconUtil.svgIcon("io/xlogistx/gui/icons/save.svg", 16, Color.WHITE));
    private Mode mode = Mode.PASSWORD;
    /** The row the editor is changing (EDIT). */
    private Row editing;
    /** The key read from a file, waiting for its label and login name (IMPORT). */
    private SubjectCredential imported;

    /** Asks before a key is published or a login deleted: (dialog title, question) → go. A field so a test can answer. */
    BiPredicate<String, String> confirm = (title, question) -> JOptionPane.showConfirmDialog(this, question, title,
            JOptionPane.OK_CANCEL_OPTION, JOptionPane.QUESTION_MESSAGE) == JOptionPane.OK_OPTION;
    /** Asks for the passphrase of an encrypted key file: the file's name → the passphrase, null to give up. */
    Function<String, char[]> passphrase = name -> {
        JPasswordField field = new JPasswordField(24);
        int ok = JOptionPane.showConfirmDialog(this, new Object[]{NSAppUtil.text(SshLoginsText.PASSPHRASE_OF, name), field},
                SshLoginsPage.PASSPHRASE_DIALOG.getDisplayName(), JOptionPane.OK_CANCEL_OPTION, JOptionPane.QUESTION_MESSAGE);
        return ok == JOptionPane.OK_OPTION ? field.getPassword() : null;
    };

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

    public SshLoginsPanel(AppContext ctx, SSHClientController controller, SshLauncher launcher) {
        super(new BorderLayout());
        this.ctx = ctx;
        this.controller = controller;
        this.launcher = launcher;
        setName(SshLoginsPage.PAGE.getName());
        cards.add(buildListPage(), CARD_LIST);
        cards.add(buildEditorPage(), CARD_EDIT);
        add(cards.view(), BorderLayout.CENTER);
        cards.show(CARD_LIST);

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

    /** The sidebar's way in: the list, with the logins and the sessions read again. */
    public void showPage() {
        cards.show(CARD_LIST);
        reload();
        refreshSessions();
    }

    // ── the list page ───────────────────────────────────────────────────────────────────────

    private JPanel buildListPage() {
        PagePanel page = new PagePanel(NSAppUtil.Screen.SSH_LOGINS.getDisplayName(), SshLoginsPage.PAGE.getDescription());
        JButton newKey = UITokens.primary(GUIUtil.applyProp(new JButton(IconUtil.svgIcon("io/xlogistx/gui/icons/plus.svg", 14, Color.WHITE)), SshLoginsPage.NEW_KEY));
        newKey.addActionListener(_ -> openEditor(Mode.KEY, null));
        page.action(newKey);
        JButton newPassword = GUIUtil.applyProp(new JButton(IconUtil.svgIcon("io/xlogistx/gui/icons/lock.svg", 16, UITokens.text())), SshLoginsPage.NEW_PASSWORD);
        newPassword.addActionListener(_ -> openEditor(Mode.PASSWORD, null));
        page.action(newPassword);
        JButton importKey = GUIUtil.applyProp(new JButton(IconUtil.svgIcon("io/xlogistx/gui/icons/folder.svg", 16, UITokens.text())), SshLoginsPage.IMPORT_KEY);
        importKey.addActionListener(_ -> onImport());
        page.action(importKey);

        JPanel bar = new JPanel(new MigLayout("insets 0, gapx 8", "[260!][]push"));
        bar.setOpaque(false);
        GUIUtil.applyProp(search, SshLoginsPage.SEARCH);
        search.putClientProperty("JTextField.leadingIcon", new IconUtil.SearchIcon(14));
        bar.add(search, "growx");
        GUIUtil.applyProp(count, SshLoginsPage.COUNT);
        count.setForeground(UITokens.muted());
        count.setFont(UITokens.font(Font.PLAIN, -1f));
        bar.add(count);
        page.add(bar, "growx");

        // pick a login in the table, type a host here: the two are never stored together
        JPanel connectBar = new JPanel(new MigLayout("insets 0, gapx 8", "[][220!][][60!][]push"));
        connectBar.setOpaque(false);
        connectBar.add(GUIUtil.applyProp(new JLabel(), SshLoginsPage.HOST_LABEL));
        connectBar.add(GUIUtil.applyProp(host, SshLoginsPage.HOST), "growx");
        connectBar.add(GUIUtil.applyProp(new JLabel(), SshLoginsPage.PORT_LABEL));
        connectBar.add(GUIUtil.applyProp(port, SshLoginsPage.PORT), "growx");
        GUIUtil.applyProp(connect, SshLoginsPage.CONNECT);
        connect.addActionListener(_ -> connectSelected());
        host.addActionListener(_ -> connectSelected());
        port.addActionListener(_ -> connectSelected());
        connectBar.add(connect, "wmin pref");
        page.add(connectBar, "growx");

        JPanel publishBar = new JPanel(new MigLayout("insets 0, gapx 8", "[][260!][]push"));
        publishBar.setOpaque(false);
        publishBar.add(GUIUtil.applyProp(new JLabel(), SshLoginsPage.SESSION_LABEL));
        GUIUtil.applyProp(sessions, SshLoginsPage.SESSION);
        sessions.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus) {
                super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                setText(value instanceof SessionInfo s ? ScriptModel.sessionLabel(s) : SshLoginsPage.NO_SESSION.getDisplayName());
                return this;
            }
        });
        sessions.addActionListener(_ -> updateActions());
        publishBar.add(sessions, "growx");
        GUIUtil.applyProp(publish, SshLoginsPage.PUBLISH);
        publish.addActionListener(_ -> publishSelected());
        publishBar.add(publish, "wmin pref");
        page.add(publishBar, "growx");

        status.setName(SshLoginsPage.STATUS.getName());
        page.add(status, "growx, hidemode 3");

        Tables.style(GUIUtil.applyProp(table, SshLoginsPage.TABLE));
        Tables.width(table, SshLoginModel.COL_LABEL, 170);
        Tables.width(table, SshLoginModel.COL_LOGIN, 130);
        Tables.width(table, SshLoginModel.COL_KIND, 90);
        Tables.width(table, SshLoginModel.COL_ALGORITHM, 130);
        Tables.width(table, SshLoginModel.COL_DESCRIPTION, 200);
        table.setRowSorter(sorter);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) showDetail();
        });
        table.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                Row row = selectedRow();
                if (e.getClickCount() == 2 && row != null) openEditor(Mode.EDIT, row);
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
        detailCards.add(buildLoginCard(), DETAIL_LOGIN);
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
        JLabel t = GUIUtil.applyProp(new JLabel(), SshLoginsPage.HOWTO_TITLE);
        t.setFont(UITokens.font(Font.BOLD, 2f));
        p.add(t, "gapbottom 4");
        WrapLabel what = GUIUtil.applyProp(new WrapLabel(""), SshLoginsPage.HOWTO_TEXT);
        what.setWrapWidth(300);
        what.setForeground(UITokens.muted());
        p.add(what, "gapbottom 8");

        JButton key = UITokens.link(GUIUtil.applyProp(new JButton(), SshLoginsPage.HOWTO_KEY));
        key.addActionListener(_ -> openEditor(Mode.KEY, null));
        p.add(key, "growx 0");
        p.add(howToNote(SshLoginsPage.HOWTO_KEY.getDescription()));
        JButton password = UITokens.link(GUIUtil.applyProp(new JButton(), SshLoginsPage.HOWTO_PASSWORD));
        password.addActionListener(_ -> openEditor(Mode.PASSWORD, null));
        p.add(password, "growx 0, gaptop 8");
        p.add(howToNote(SshLoginsPage.HOWTO_PASSWORD.getDescription()));
        JLabel publishTitle = GUIUtil.applyProp(new JLabel(), SshLoginsPage.HOWTO_PUBLISH);
        publishTitle.setFont(UITokens.font(Font.BOLD, 0f));
        p.add(publishTitle, "gaptop 8");
        p.add(howToNote(SshLoginsPage.HOWTO_PUBLISH.getDescription()));
        return p;
    }

    private static WrapLabel howToNote(String text) {
        WrapLabel l = new WrapLabel(text);
        l.setWrapWidth(290);
        l.setForeground(UITokens.muted());
        l.setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 0));
        return l;
    }

    /** The detail pane for a login: the label with Edit / Delete, the facts, and a key's public line with Copy. */
    private JPanel buildLoginCard() {
        JPanel p = new JPanel(new MigLayout("insets 16, wrap 1, gapy 8, fill", "[grow,fill]", "[][][][]push"));
        p.setOpaque(false);
        GUIUtil.applyProp(loginTitle, SshLoginsPage.LOGIN_TITLE);
        loginTitle.setFont(UITokens.font(Font.BOLD, 2f));
        JPanel header = new JPanel(new MigLayout("insets 0, gapx 8", "[][][]push"));
        header.setOpaque(false);
        header.add(loginTitle, "wmin 0");
        GUIUtil.applyProp(edit, SshLoginsPage.EDIT);
        edit.addActionListener(_ -> {
            Row row = selectedRow();
            if (row != null) openEditor(Mode.EDIT, row);
        });
        GUIUtil.applyProp(delete, SshLoginsPage.DELETE);
        delete.setForeground(UITokens.danger());
        delete.addActionListener(_ -> onDelete());
        for (JButton b : new JButton[]{edit, delete}) {
            b.putClientProperty("JButton.buttonType", "toolBarButton");
            header.add(b, "wmin pref");
        }
        p.add(header);
        p.add(facts);

        JPanel keyHead = new JPanel(new MigLayout("insets 0, gapx 8", "[][]push"));
        keyHead.setOpaque(false);
        keyHead.add(GUIUtil.applyProp(publicKeyLabel, SshLoginsPage.PUBLIC_KEY_LABEL));
        GUIUtil.applyProp(copyPublic, SshLoginsPage.COPY_PUBLIC);
        copyPublic.putClientProperty("JButton.buttonType", "toolBarButton");
        copyPublic.addActionListener(_ -> GUIUtil.copyToClipboard(publicKey.getText()));
        keyHead.add(copyPublic, "wmin pref");
        keyHead.setName(SshLoginsPage.PUBLIC_KEY_LABEL.getName() + ".head");
        p.add(keyHead, "hidemode 3");
        publicKey.setName(SshLoginsPage.PUBLIC_KEY.getName());
        publicKey.setToolTipText(SshLoginsPage.PUBLIC_KEY.getDescription());
        publicKey.setEditable(false);
        publicKey.setLineWrap(true);
        publicKey.setFont(UITokens.mono(-1.5f));
        publicKey.setRows(5);
        publicKeyScroll.setBorder(BorderFactory.createLineBorder(UITokens.border()));
        publicKeyScroll.setMinimumSize(new Dimension(0, 0));
        p.add(publicKeyScroll, "growx, hidemode 3");
        return p;
    }

    private void showDetail() {
        Row row = selectedRow();
        updateActions();
        if (row == null) {
            detailCards.show(DETAIL_HOWTO);
            return;
        }
        loginTitle.setText(row.label());
        facts.clear();
        facts.putMono(SshLoginsPage.FACT_LOGIN.getDisplayName(), row.loginName());
        facts.put(SshLoginsPage.FACT_KIND.getDisplayName(), row.kind());
        if (row.key()) facts.putMono(SshLoginsPage.FACT_ALGORITHM.getDisplayName(), row.algorithm());
        WrapLabel d = facts.put(SshLoginsPage.FACT_DESCRIPTION.getDisplayName(), row.description().isEmpty() ? "—" : row.description());
        if (d != null) d.setWrapWidth(260);
        facts.put(SshLoginsPage.FACT_SECRET.getDisplayName(), SshLoginsPage.FACT_SECRET.getDescription());
        String line = row.key() ? publicLine(row) : null;
        publicKey.setText(line == null ? "" : line);
        publicKey.setCaretPosition(0);
        publicKeyScroll.setVisible(line != null);
        publicKeyLabel.getParent().setVisible(line != null);
        facts.revalidate();
        facts.repaint();
        detailCards.show(DETAIL_LOGIN);
    }

    /** The row's public key line with its comment; null when it cannot be written (and the page says why). */
    private String publicLine(Row row) {
        try {
            return OPSecUtil.singleton().toSSHPublicKeyLine(row.login(), SshLoginModel.keyComment(row.label()));
        } catch (GeneralSecurityException | RuntimeException e) {
            say(false, NSAppUtil.text(SshLoginsText.KEY_UNREADABLE, row.label(), e.getMessage()));
            return null;
        }
    }

    private void filter() {
        String q = search.getText();
        sorter.setRowFilter(new RowFilter<>() {
            @Override
            public boolean include(Entry<? extends SshLoginModel, ? extends Integer> entry) {
                return entry.getModel().at(entry.getIdentifier()).matches(q);
            }
        });
        count.setText(SshLoginModel.countText(table.getRowCount(), model.getRowCount(), SshLoginsPage.EMPTY.getDisplayName()));
    }

    private void updateActions() {
        Row row = selectedRow();
        connect.setEnabled(!busy && row != null);
        publish.setEnabled(!busy && row != null && row.key() && sessions.getSelectedItem() instanceof SessionInfo);
        edit.setEnabled(row != null);
        delete.setEnabled(row != null);
    }

    Row selectedRow() {
        int viewRow = table.getSelectedRow();
        return viewRow < 0 ? null : model.at(table.convertRowIndexToModel(viewRow));
    }

    /** Selects the login of this label, or none; for a reload, a save, a test. */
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

    int loginCount() {
        return model.getRowCount();
    }

    String statusText() {
        return status.hasMessage() ? lastStatus : "";
    }

    private void say(boolean ok, String text) {
        lastStatus = text;
        if (ok) status.ok(text);
        else status.error(text);
    }

    /** Reads the subject's logins again off the event thread; the selection survives by label. */
    public void reload() {
        Row before = selectedRow();
        reloadThen(before == null ? null : before.label());
    }

    private void reloadThen(String select) {
        BackgroundTask.run(this, null,
                () -> SshLoginModel.rows(ctx.session().getAllSubjectCredentials()),
                rows -> {
                    model.setRows(rows);
                    filter();
                    selectByLabel(select);
                });
    }

    /** Sign out: no login, no draft, no host and no message of the subject who left. */
    private void resetPanel() {
        model.setRows(List.of());
        search.setText("");
        host.setText("");
        port.setText("");
        filter();
        status.clear();
        lastStatus = "";
        clearEditor();
        cards.show(CARD_LIST);
        showDetail();
    }

    void refreshSessions() {
        SessionInfo before = sessions.getSelectedItem() instanceof SessionInfo s ? s : null;
        List<SessionInfo> open = controller.sessions();
        DefaultComboBoxModel<SessionInfo> fresh = new DefaultComboBoxModel<>();
        SessionInfo pick = null;
        SessionInfo current = controller.currentSession();
        for (SessionInfo s : open) {
            fresh.addElement(s);
            if (before != null && before.sessionId().equals(s.sessionId())) pick = s;
        }
        if (pick == null && current != null) {
            for (SessionInfo s : open) if (s.sessionId().equals(current.sessionId())) pick = s;
        }
        sessions.setModel(fresh);
        sessions.setEnabled(!open.isEmpty());
        if (pick != null) sessions.setSelectedItem(pick);
        else if (!open.isEmpty()) sessions.setSelectedIndex(0);
        updateActions();
    }

    // ── Connect ─────────────────────────────────────────────────────────────────────────────

    /** Connects to the typed host with the selected login: one login, one host, the host's own answer. */
    void connectSelected() {
        Row row = selectedRow();
        if (busy || row == null) return;
        String why = SshLoginModel.validateEndpoint(host.getText(), port.getText());
        if (why != null) {
            say(false, why);
            return;
        }
        String h = host.getText().trim();
        int p = SshLoginModel.parsePort(port.getText());
        String where = SshLoginModel.endpoint(row.loginName(), h, p);
        busy = true;
        updateActions();
        lastStatus = NSAppUtil.text(SshLoginsText.CONNECTING, where);
        status.info(lastStatus);
        String guid = row.login().getGUID();
        SwingWorker<org.zoxweb.shared.session.SessionActionResult, Void> worker = new SwingWorker<>() {
            @Override
            protected org.zoxweb.shared.session.SessionActionResult doInBackground() {
                return launcher.connect(guid, h, p);
            }

            @Override
            protected void done() {
                busy = false;
                updateActions();
                try {
                    org.zoxweb.shared.session.SessionActionResult result = get();
                    if (result.success()) say(true, NSAppUtil.text(SshLoginsText.CONNECTED, where));
                    else say(false, SshLauncher.failure(row.loginName(), h, p, result));
                } catch (Exception e) {
                    say(false, NSAppUtil.text(SshLoginsText.FAILURE, where, e.getMessage()));
                }
                refreshSessions();
            }
        };
        worker.execute();
    }

    // ── Publish key ─────────────────────────────────────────────────────────────────────────

    /** Types the line that adds the selected login's public key to the picked session's account, after a confirmation. */
    void publishSelected() {
        Row row = selectedRow();
        if (busy || row == null || !row.key() || !(sessions.getSelectedItem() instanceof SessionInfo session)) return;
        String line = publicLine(row);
        if (line == null) return;
        String where = ScriptModel.sessionLabel(session);
        if (!confirm.test(SshLoginsPage.PUBLISH_DIALOG.getDisplayName(),
                NSAppUtil.text(SshLoginsText.PUBLISH_QUESTION, row.label(), where))) return;
        busy = true;
        updateActions();
        controller.run(session.sessionId(), SshLoginModel.publishScript(line))
                .whenComplete((r, failure) -> SwingUtilities.invokeLater(() -> {
                    busy = false;
                    updateActions();
                    if (failure != null || r == null || !r.success())
                        say(false, NSAppUtil.text(SshLoginsText.NOT_PUBLISHED, where,
                                failure != null ? failure.getMessage() : r == null ? SshLoginsText.NO_REASON.getDisplayName() : r.message()));
                    else say(true, NSAppUtil.text(SshLoginsText.PUBLISHED, row.label(), where));
                }));
    }

    // ── delete ──────────────────────────────────────────────────────────────────────────────

    private void onDelete() {
        Row row = selectedRow();
        if (row == null) return;
        if (!confirm.test(SshLoginsPage.DELETE_DIALOG.getDisplayName(), NSAppUtil.text(SshLoginsText.DELETE_QUESTION, row.label())
                + (row.key() ? SshLoginsText.DELETE_KEY_NOTE.getDisplayName() : ""))) return;
        BackgroundTask.run(this, delete, () -> {
            ctx.session().deleteSubjectCredential(row.login());
            return row.label();
        }, label -> {
            say(true, NSAppUtil.text(SshLoginsText.DELETED, label));
            table.clearSelection();
            reload();
        });
    }

    // ── import a private key file ───────────────────────────────────────────────────────────

    private void onImport() {
        JFileChooser chooser = new JFileChooser(new File(System.getProperty("user.home"), ".ssh"));
        if (!chooser.getCurrentDirectory().isDirectory()) chooser.setCurrentDirectory(AppPrefs.fileDirectory());
        chooser.setDialogTitle(SshLoginsPage.IMPORT_DIALOG.getDisplayName());
        chooser.setFileHidingEnabled(false);
        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) return;
        importKeyFile(chooser.getSelectedFile());
    }

    /**
     * Reads a private key file and opens the editor on it, for its label and login name; nothing
     * is stored until Save. An encrypted file asks for its passphrase once.
     */
    void importKeyFile(File file) {
        byte[] content;
        try {
            if (file.length() > 64 * 1024) throw new java.io.IOException(SshLoginsText.FILE_TOO_LARGE.getDisplayName());
            content = Files.readAllBytes(file.toPath());
        } catch (java.io.IOException e) {
            say(false, NSAppUtil.text(SshLoginsText.FILE_UNREADABLE, file.getName(), e.getMessage()));
            return;
        }
        SubjectCredential draft = new SubjectCredential();
        try {
            try {
                OPSecUtil.singleton().importSSHPrivateKeyInto(draft, content, null);
            } catch (GeneralSecurityException | java.io.IOException | RuntimeException firstTry) {
                // an encrypted file fails without its passphrase: ask once, then report what the second try says
                if (!looksEncrypted(content)) throw firstTry;
                char[] typed = passphrase.apply(file.getName());
                if (typed == null) return;
                try {
                    OPSecUtil.singleton().importSSHPrivateKeyInto(draft, content, new String(typed));
                } finally {
                    Arrays.fill(typed, '\0');
                }
            }
        } catch (GeneralSecurityException | java.io.IOException | RuntimeException e) {
            say(false, NSAppUtil.text(SshLoginsText.FILE_NOT_KEY, file.getName(), e.getMessage()));
            return;
        } finally {
            Arrays.fill(content, (byte) 0);
        }
        if (!SshLoginModel.sshAlgorithm(draft.getAlgorithm())) {
            say(false, NSAppUtil.text(SshLoginsText.FILE_KEY_KIND, file.getName(), draft.getAlgorithm()));
            return;
        }
        openEditor(Mode.IMPORT, null);
        imported = draft;
        labelField.setText(file.getName());
        editorNote.setText(SshLoginEditor.KEY_IMPORTED.getDisplayName() + " " + file.getName() + " · " + draft.getAlgorithm());
        editorNote.setVisible(true);
    }

    private static boolean looksEncrypted(byte[] keyFile) {
        String text = new String(keyFile, StandardCharsets.ISO_8859_1);
        // a PuTTY file names its cipher on its second line: "Encryption: none" when it has no passphrase
        if (OPSecUtil.singleton().isPuttyKeyFile(keyFile)) return !text.contains("Encryption: none");
        if (text.contains("ENCRYPTED")) return true;
        // an OpenSSH file names its cipher inside the base64 body: "none" when it is not encrypted
        int begin = text.indexOf("-----BEGIN OPENSSH PRIVATE KEY-----");
        if (begin < 0) return false;
        try {
            String body = text.substring(begin + 35, text.indexOf("-----END")).replaceAll("\\s", "");
            String head = new String(java.util.Base64.getDecoder().decode(body.substring(0, Math.min(body.length(), 64))), StandardCharsets.ISO_8859_1);
            return !head.contains("none");
        } catch (RuntimeException e) {
            return false;
        }
    }

    // ── the editor ──────────────────────────────────────────────────────────────────────────

    private JPanel buildEditorPage() {
        PagePanel page = new PagePanel("", null);
        page.setName(SshLoginEditor.EDITOR.getName());
        page.remove(0); // the editor's title changes with its mode
        JPanel head = new JPanel(new MigLayout("insets 0, gapx 12", "[][]push"));
        head.setOpaque(false);
        JButton back = UITokens.link(GUIUtil.applyProp(new JButton(new IconUtil.BackIcon(16)), SshLoginEditor.BACK));
        back.addActionListener(_ -> closeEditor());
        head.add(back, "wmin pref");
        editorTitle.setFont(UITokens.font(Font.BOLD, 8f));
        head.add(editorTitle);
        page.add(head, "growx", 0);

        JPanel form = new JPanel(new MigLayout("insets 16, gapx 10, gapy 8, wrap 2, hidemode 3", "[][320!]"));
        form.setOpaque(false);
        form.add(GUIUtil.applyProp(new JLabel(), SshLoginEditor.LABEL));
        form.add(GUIUtil.applyProp(labelField, SshLoginEditor.LABEL_FIELD), "growx");
        GUIUtil.limitLength(labelField, SshLoginModel.LABEL_MAX);
        form.add(GUIUtil.applyProp(new JLabel(), SshLoginEditor.LOGIN));
        form.add(GUIUtil.applyProp(loginField, SshLoginEditor.LOGIN_FIELD), "growx");
        form.add(GUIUtil.applyProp(new JLabel(), SshLoginEditor.DESCRIPTION));
        form.add(GUIUtil.applyProp(descriptionField, SshLoginEditor.DESCRIPTION_FIELD), "growx");
        form.add(GUIUtil.applyProp(passwordLabel, SshLoginEditor.PASSWORD));
        passwordField.setName(SshLoginEditor.PASSWORD_FIELD.getName());
        passwordField.setToolTipText(SshLoginEditor.PASSWORD_FIELD.getDescription());
        passwordField.putClientProperty("JPasswordField.showRevealButton", true);
        form.add(passwordField, "growx");
        form.add(GUIUtil.applyProp(keyTypeLabel, SshLoginEditor.KEY_TYPE));
        keyType.setName(SshLoginEditor.KEY_TYPE_FIELD.getName());
        keyType.setToolTipText(SshLoginEditor.KEY_TYPE_FIELD.getDescription());
        keyType.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus) {
                super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                if (value instanceof CryptoConst.PKInfo pk) setText(pk.getName() + "  (" + pk.getType() + ")");
                return this;
            }
        });
        form.add(keyType, "growx");
        editorNote.setWrapWidth(420);
        editorNote.setForeground(UITokens.muted());
        form.add(editorNote, "span 2");
        editorMessage.setName(SshLoginEditor.MESSAGE.getName());
        form.add(editorMessage, "span 2, growx");
        JPanel buttons = new JPanel(new MigLayout("insets 0, gapx 8", "[][]push"));
        buttons.setOpaque(false);
        UITokens.primary(GUIUtil.applyProp(save, SshLoginEditor.SAVE));
        save.addActionListener(_ -> saveEditor());
        buttons.add(save, "wmin pref");
        JButton cancel = GUIUtil.applyProp(new JButton(), SshLoginEditor.CANCEL);
        cancel.addActionListener(_ -> closeEditor());
        buttons.add(cancel, "wmin pref");
        form.add(buttons, "span 2, growx, gaptop 6");
        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(form, BorderLayout.NORTH);
        page.card(top);
        return page;
    }

    /** Opens the editor: a new password login, a key pair to generate, or {@code row} to change. */
    void openEditor(String modeName, Row row) {
        openEditor(Mode.valueOf(modeName), row);
    }

    private void openEditor(Mode m, Row row) {
        clearEditor();
        mode = m;
        editing = m == Mode.EDIT ? row : null;
        boolean keyRow = row != null && row.key();
        editorTitle.setText((switch (m) {
            case PASSWORD -> SshLoginEditor.TITLE_PASSWORD;
            case KEY -> SshLoginEditor.TITLE_KEY;
            case IMPORT -> SshLoginEditor.TITLE_IMPORT;
            case EDIT -> SshLoginEditor.TITLE_EDIT;
        }).getDisplayName());
        boolean password = m == Mode.PASSWORD || (m == Mode.EDIT && !keyRow);
        passwordLabel.setVisible(password);
        passwordField.setVisible(password);
        keyTypeLabel.setVisible(m == Mode.KEY);
        keyType.setVisible(m == Mode.KEY);
        keyType.setSelectedIndex(0);
        String note = m != Mode.EDIT ? null : (keyRow ? SshLoginEditor.KEY_KEPT : SshLoginEditor.PASSWORD_KEEP).getDisplayName();
        editorNote.setText(note == null ? "" : note);
        editorNote.setVisible(note != null);
        if (m == Mode.EDIT && row != null) {
            labelField.setText(row.label());
            loginField.setText(row.loginName());
            descriptionField.setText(row.description());
        }
        cards.show(CARD_EDIT);
        labelField.requestFocusInWindow();
    }

    private void clearEditor() {
        editing = null;
        if (imported != null && imported.getSecret() != null) Arrays.fill(imported.getSecret(), (byte) 0);
        imported = null;
        for (JTextField f : new JTextField[]{labelField, loginField, descriptionField}) f.setText("");
        passwordField.setText("");
        editorMessage.clear();
    }

    private void closeEditor() {
        clearEditor();
        cards.show(CARD_LIST);
    }

    /** Checks the fields, then stores the login off the event thread and returns to the list with it selected. */
    void saveEditor() {
        String label = labelField.getText().trim(), loginName = loginField.getText().trim(), description = descriptionField.getText().trim();
        String selfGuid = editing == null ? null : editing.login().getGUID();
        String why = SshLoginModel.validate(label, loginName, model.all(), selfGuid);
        char[] typed = passwordField.getPassword();
        if (why == null && mode == Mode.PASSWORD && typed.length == 0) why = SshLoginsText.NO_PASSWORD.getDisplayName();
        if (why != null) {
            Arrays.fill(typed, '\0');
            editorMessage.error(why);
            return;
        }
        editorMessage.clear();
        Mode m = mode;
        CryptoConst.PKInfo type = (CryptoConst.PKInfo) keyType.getSelectedItem();
        SubjectCredential draft = imported;
        imported = null; // the save owns it now
        BackgroundTask.run(this, save, () -> {
            byte[] secret = null;
            try {
                SubjectCredential sc;
                switch (m) {
                    case PASSWORD -> {
                        sc = new SubjectCredential();
                        sc.setCredentialType(CredentialInfo.Type.PASSWORD);
                        sc.setSecret(secret = utf8(typed));
                    }
                    case KEY -> {
                        sc = new SubjectCredential();
                        OPSecUtil.singleton().generateKeyPairInto(sc, type);
                        secret = sc.getSecret();
                    }
                    case IMPORT -> {
                        if (draft == null) throw new AccessSecurityException(SshLoginsText.CHOOSE_AGAIN.getDisplayName());
                        sc = draft;
                        secret = sc.getSecret();
                    }
                    default -> {
                        // the list's row has no secret: read the whole row, change it, write it back
                        sc = ctx.session().getSubjectCredential(selfGuid);
                        if (sc == null) throw new AccessSecurityException(SshLoginsText.LOGIN_GONE.getDisplayName());
                        if (typed.length > 0 && sc.getCredentialType() == CredentialInfo.Type.PASSWORD) {
                            Arrays.fill(sc.getSecret(), (byte) 0);
                            sc.setSecret(utf8(typed));
                        }
                        secret = sc.getSecret();
                    }
                }
                sc.setName(label);
                sc.setSubjectID(loginName);
                sc.setDescription(description.isEmpty() ? null : description);
                return ctx.session().saveSubjectCredential(sc).getName();
            } catch (GeneralSecurityException e) {
                throw new AccessSecurityException(NSAppUtil.text(SshLoginsText.KEYGEN_FAILED, e.getMessage()));
            } finally {
                Arrays.fill(typed, '\0');
                if (secret != null) Arrays.fill(secret, (byte) 0);
            }
        }, saved -> {
            say(true, NSAppUtil.text(SshLoginsText.SAVED, saved));
            closeEditor();
            reloadThen(saved);
        });
    }

    private static byte[] utf8(char[] chars) {
        ByteBuffer encoded = StandardCharsets.UTF_8.encode(CharBuffer.wrap(chars));
        byte[] out = new byte[encoded.remaining()];
        encoded.get(out);
        if (encoded.hasArray()) Arrays.fill(encoded.array(), (byte) 0);
        return out;
    }
}
