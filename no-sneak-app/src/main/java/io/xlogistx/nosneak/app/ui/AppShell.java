package io.xlogistx.nosneak.app.ui;

import io.xlogistx.nosneak.ai.assistant.AIAssistantUtil;

import io.xlogistx.gui.BackgroundTask;
import io.xlogistx.gui.GUIUtil;
import io.xlogistx.gui.HeaderBar;
import io.xlogistx.gui.IconUtil;
import io.xlogistx.gui.SideNavPanel;
import io.xlogistx.gui.UITokens;
import io.xlogistx.nosneak.ai.assistant.AssistantContext;
import io.xlogistx.nosneak.ai.assistant.AssistantPanel;
import io.xlogistx.nosneak.app.NoSneakMain;
import io.xlogistx.nosneak.app.ui.assistant.AssistantStorage;
import io.xlogistx.nosneak.app.ui.assistant.SessionAICredentialSource;
import io.xlogistx.nosneak.app.ui.utility.AppContext;
import io.xlogistx.nosneak.app.ui.utility.AppPrefs;
import io.xlogistx.nosneak.app.ui.utility.Navigator;
import io.xlogistx.nosneak.app.NSAppUtil;
import io.xlogistx.nosneak.app.NSAppUtil.Screen;
import io.xlogistx.scan.model.ProbeDefinitionLoader;

import javax.swing.*;
import java.awt.*;
import java.io.File;

/**
 * The signed-in application (2026-10-24, Phase 2 of the UI redesign): a {@link HeaderBar}
 * (brand, the open store, the subject, Sign out), one {@link SideNavPanel} for every page,
 * a {@code CardLayout} host with one card per screen panel, and a footer. The sidebar replaces
 * both the old menu-bar navigation and each screen's own toggle column: the panels keep their
 * internal {@code CardStack}s and expose {@code show(section)}, and {@link Navigator} routes a
 * {@link Screen} to a card plus a section. Every panel is constructed here, when the store
 * opens and before anyone signs in — the navigator controls visibility only, never construction.
 * Signing in happens outside this shell: {@code NoSneakMain.AppFrame} shows the
 * {@link UnlockPanel} until the session authenticates, then swaps this shell in, and swaps it
 * back out on logout.
 * <p>
 * This is also where the scanner and the assistant are joined, and <b>the order is load-bearing</b>:
 * the assistant is built first so {@code ScanPanel} can take its {@code sendToChat} hook, then the
 * assistant is handed {@code scanPanel::saveProbeFromEditor} for the reverse direction. Both
 * directions are plain callbacks, which is what keeps the module dependency one-way
 * ({@code no-sneak-app → ai-assistant}) even though data flows both ways.
 */
public class AppShell extends JPanel {

    private final CardLayout cards = new CardLayout();
    private final JPanel content = new JPanel(cards);
    private final AppContext ctx;
    private final Navigator navigator;
    private final HeaderBar header;
    private final SideNavPanel nav = new SideNavPanel();
    private final MenuBarFactory menus;

    // import assistant panel from ai-assistant gui
    private final AssistantPanel assistantPanel;
    private final ScanPanel scanPanel;
    private final SubjectPanel subjectPanel;
    private final SubjectSecManagerPanel managerPanel;
    private final ScriptsPanel scriptsPanel;
    private final SshLoginsPanel sshLoginsPanel;
    private final SshHostsPanel sshHostsPanel;
    private final MailPanel mailPanel;

    public AppShell(AppContext ctx) {
        setLayout(new BorderLayout());
        setName(NSAppUtil.Shell.PANEL.getName());
        this.ctx = ctx;

        AssistantContext assistantContext = new AssistantContext(new SessionAICredentialSource(ctx.session()), new AssistantStorage(ctx.session()));
        // the reply timeout of the Settings page, kept per installation (2026-10-31)
        assistantContext.setCallTimeoutSeconds(AppPrefs.aiTimeoutSeconds());
        // the chat's microphone (2026-11-27): the application's one speech engine, on the model the
        // Settings page stored; nothing is downloaded here, a model not on disk leaves it unset
        assistantContext.setSpeech(ctx.speech());
        ctx.speech().use(AppPrefs.speechModel());
        ctx.speech().setLanguage(AppPrefs.speechLanguage());
        assistantPanel = new AssistantPanel(assistantContext);
        subjectPanel = new SubjectPanel(ctx);
        subjectPanel.setOnAssistantTimeoutChange(assistantContext::setCallTimeoutSeconds);
        scanPanel = new ScanPanel(ctx, assistantPanel::sendToChat);
        // a theme chosen on the Settings page (2026-11-02): the frame rebuilds the pages, not while a scan runs
        subjectPanel.setOnThemeChange(ctx::switchTheme);
        subjectPanel.setThemeSwitchBlocked(scanPanel::isScanning);
        assistantPanel.addSaveTarget("probe", scanPanel::saveProbeFromEditor);
        // the probe definition as a built-in skill in the composer's + popup (2026-10-30): selected, it
        // goes with the message, so a probe can be asked for from any chat, not only from the library
        assistantPanel.addBuiltInSkill(NSAppUtil.ShellText.SKILL_PROBE_DEFINITION.getDisplayName(),
                NSAppUtil.ShellText.SKILL_PROBE_DEFINITION_NOTE.getDisplayName(),
                ProbeDefinitionLoader::probeDefinition);
        managerPanel = new SubjectSecManagerPanel(ctx);
        // the SSH scripts (2026-12-02): sent to a session the subject opened in JSSH, through its controller
        scriptsPanel = new ScriptsPanel(ctx, io.xlogistx.jssh.JSSHMain.controller());
        // the SSH logins (2026-12-02): the subject's remote credentials, and connecting with one
        // a reply of the assistant becomes a new script (2026-12-04): Save as script opens the editor on its code
        assistantPanel.addSaveTarget(NSAppUtil.ScriptsText.CHAT_TARGET.getDisplayName(), scriptsPanel::newScriptFromChat);
        scriptsPanel.setAskAssistant(assistantPanel::askInChat);
        sshLoginsPanel = new SshLoginsPanel(ctx, io.xlogistx.jssh.JSSHMain.controller(),
                new io.xlogistx.nosneak.app.ui.ssh.SshLauncher(ctx.session(), io.xlogistx.jssh.JSSHMain.controller()));
        // the SSH hosts (2026-12-02): the hosts the subject keeps, and connecting to one with a picked login
        sshHostsPanel = new SshHostsPanel(ctx, io.xlogistx.jssh.JSSHMain.controller(),
                new io.xlogistx.nosneak.app.ui.ssh.SshLauncher(ctx.session(), io.xlogistx.jssh.JSSHMain.controller()));

        // the mail servers (2026-12-14), and the chat's Send by email: the assistant hands over a PDF
        // to build, the Email page shows the form that addresses it and asks before it sends
        mailPanel = new MailPanel(ctx, new io.xlogistx.nosneak.app.ui.mail.MailSender(ctx.session()));
        assistantContext.setReportMailer(mailPanel::mail);

        // the navigator adds each panel to the content host as a card the first time a screen
        // names it (2026-10-27); a route is a ComponentRef over that panel keyed by the Screen
        navigator = new Navigator(cards, content);
        navigator.register(Screen.SCAN, scanPanel, () -> scanPanel.show(ScanPanel.SECTION_SCAN));
        navigator.register(Screen.SCAN_HISTORY, scanPanel, () -> scanPanel.show(ScanPanel.SECTION_HISTORY));
        navigator.register(Screen.PROBES, scanPanel, () -> scanPanel.show(ScanPanel.SECTION_PROBES));
        navigator.register(Screen.SCRIPTS, scriptsPanel, scriptsPanel::showPage);
        navigator.register(Screen.SSH_LOGINS, sshLoginsPanel, sshLoginsPanel::showPage);
        navigator.register(Screen.SSH_HOSTS, sshHostsPanel, sshHostsPanel::showPage);
        navigator.register(Screen.CHAT, assistantPanel, () -> assistantPanel.showPage(AIAssistantUtil.Page.CHAT));
        navigator.register(Screen.CAPTURE, assistantPanel, () -> assistantPanel.showPage(AIAssistantUtil.Page.CAPTURE));
        navigator.register(Screen.SKILLS, assistantPanel, () -> assistantPanel.showPage(AIAssistantUtil.Page.SKILLS));
        navigator.register(Screen.PROVIDERS, assistantPanel, () -> assistantPanel.showPage(AIAssistantUtil.Page.PROVIDERS));
        navigator.register(Screen.PROFILE, subjectPanel, () -> subjectPanel.show(SubjectPanel.SECTION_PROFILE));
        navigator.register(Screen.API_KEYS, subjectPanel, () -> subjectPanel.show(SubjectPanel.SECTION_CREDENTIALS));
        navigator.register(Screen.EMAIL, mailPanel, mailPanel::showPage);
        navigator.register(Screen.SETTINGS, subjectPanel, () -> subjectPanel.show(SubjectPanel.SECTION_SETTINGS));
        navigator.register(Screen.ACL, managerPanel, null);
        ctx.setNavigator(navigator);

        // the assistant moves itself (a chat opened from history, a report sent from the scanner):
        // the card is already the assistant's or about to be, so only the sidebar needs telling
        assistantPanel.setOnPageShown(page -> {
            Screen s = screenFor(page);
            if (s != null && navigator.isShowing(assistantPanel)) navigator.sync(s);
        });
        navigator.onShow(nav::select); // by the Screen itself: the item's ref carries it

        menus = new MenuBarFactory(ctx);
        menus.runningScan = scanPanel::runningScanName;
        header = buildHeader();
        buildSidebar();

        add(header, BorderLayout.NORTH);
        add(nav, BorderLayout.WEST);
        add(content, BorderLayout.CENTER);
        add(buildFooter(), BorderLayout.SOUTH);

        // a login fires on the worker that ran it: the header, the sidebar and the cards are
        // touched on the event thread (2026-12-06)
        ctx.session().onAuthChange(e -> AppContext.onEventThread(() -> {
            if ((boolean) e.getNewValue()) {
                String principal = ctx.session().getPrincipalID();
                boolean admin = isSuperAdmin();
                header.setSubject(principal, admin ? NSAppUtil.ShellText.SUPER_ADMIN.getDisplayName() : null);
                nav.setSectionVisible(NSAppUtil.Shell.SECTION_ADMIN.getName(), admin);
                assistantPanel.reloadProviders();
                assistantPanel.refreshHistory();
                assistantPanel.refreshSkills();
                navigator.show(Screen.SCAN);
            } else {
                // the frame swaps this shell out for the unlock screen; the next subject must
                // not see anything of the previous one when it is swapped back in
                header.clearSubject();
                assistantPanel.refreshHistory();
                assistantPanel.refreshSkills();
                assistantPanel.clearProviders();
                assistantPanel.resetPanel();
                navigator.show(Screen.SCAN);
            }
        }));

        navigator.show(Screen.SCAN);
    }

    /**
     * The sidebar's width follows this installation (2026-12-14): the width it was last dragged
     * to is applied, and every later drag is remembered. The frame calls it for the shell it
     * shows; a shell built by a test keeps the usual width and never touches the preferences.
     */
    public void rememberSidebarWidth() {
        int stored = AppPrefs.sidebarWidth();
        if (stored > 0) nav.setColumnWidth(stored);
        nav.onWidthChange(AppPrefs::sidebarWidth);
    }

    /** The menu bar that goes with this shell (File / View / Help); the frame installs it while signed in. */
    public JMenuBar menuBar() {
        return menus.buildMenu();
    }

    /** The scanner pages; for hosts that feed it a report (renders, tests). */
    public ScanPanel scanPanel() {
        return scanPanel;
    }

    private boolean isSuperAdmin() {
        try {
            String guid = ctx.session().getSubjectGUID();
            return guid != null && ctx.session().getDomainSecurityManager().isSuperAdminSubject(guid);
        } catch (RuntimeException e) {
            return false;
        }
    }

    /** The sidebar screen of an assistant page, null for the job queue (not offered); package-private for {@code ScreenLabelsTest}. */
    static Screen screenFor(AIAssistantUtil.Page page) {
        return switch (page) {
            case CHAT -> Screen.CHAT;
            case CAPTURE -> Screen.CAPTURE;
            case SKILLS -> Screen.SKILLS;
            case PROVIDERS -> Screen.PROVIDERS;
            case QUEUE -> null;
        };
    }

    private HeaderBar buildHeader() {
        HeaderBar h = new HeaderBar(IconUtil.svgIcon("io/xlogistx/gui/icons/shield.svg", 20, UITokens.accent()), NSAppUtil.Shell.BRAND.getDisplayName());
        // The chip names the vault directory; the tooltip says what is inside it, in the About
        // card's words (2026-10-27), since the chip itself has room for one line.
        File store = AppPrefs.storeLocation();
        h.setStatus(IconUtil.svgIcon("io/xlogistx/gui/icons/lock.svg", 14, UITokens.muted()),
                (store != null ? store.getAbsolutePath() : NSAppUtil.Shell.STORE_UNKNOWN.getDisplayName()) + " · " + NSAppUtil.Shell.STORE_CHIP.getDisplayName(),
                MenuBarFactory.STORE_NOTE + " " + NSAppUtil.Shell.STORE_CHIP.getDescription());
        JButton signOut = GUIUtil.applyProp(new JButton(IconUtil.svgIcon("io/xlogistx/gui/icons/logout.svg", 16, UITokens.text())), NSAppUtil.Shell.SIGN_OUT);
        signOut.putClientProperty("JButton.buttonType", "toolBarButton");
        signOut.addActionListener(_ -> {
            int ok = JOptionPane.showConfirmDialog(this, NSAppUtil.ShellText.SIGN_OUT_QUESTION.getDisplayName(), NSAppUtil.Shell.SIGN_OUT_DIALOG.getDisplayName(),
                    JOptionPane.OK_CANCEL_OPTION, JOptionPane.QUESTION_MESSAGE);
            if (ok == JOptionPane.OK_OPTION) ctx.session().logout();
        });
        h.addAction(signOut);
        return h;
    }

    private void buildSidebar() {
        section(NSAppUtil.Shell.SECTION_SCAN);
        item(Screen.SCAN, "scan");
        item(Screen.SCAN_HISTORY, "clock");
        item(Screen.PROBES, "flask");

        section(NSAppUtil.Shell.SECTION_SSH);
        item(Screen.SCRIPTS, "file");
        item(Screen.SSH_LOGINS, "lock");
        item(Screen.SSH_HOSTS, "list");

        section(NSAppUtil.Shell.SECTION_ASSISTANT);
        item(Screen.CHAT, "chat");
        item(Screen.CAPTURE, "capture");
        item(Screen.SKILLS, "book");
        item(Screen.PROVIDERS, "plug");

        section(NSAppUtil.Shell.SECTION_ACCOUNT);
        item(Screen.PROFILE, "user");
        item(Screen.API_KEYS, "key");
        item(Screen.EMAIL, "mail");
        item(Screen.SETTINGS, "settings");

        section(NSAppUtil.Shell.SECTION_ADMIN);
        item(Screen.ACL, "shield");
        nav.setSectionVisible(NSAppUtil.Shell.SECTION_ADMIN.getName(), false);

        nav.onSelect(key -> navigator.show(Screen.byName(key)));
        GUIUtil.applyProp(nav.getResizeHandle(), NSAppUtil.Shell.SIDEBAR_RESIZE);

        // Help opens the page-by-page description; the version line is the About entry (2026-10-27),
        // so the Java / platform / store facts live in the About card instead of the sidebar.
        GUIUtil.applyProp(nav.footerAction(icon("help"), NSAppUtil.Shell.HELP.getDisplayName(), menus::showDescription), NSAppUtil.Shell.HELP);
        JButton version = UITokens.link(new JButton(NoSneakMain.VERSION.getName() + " " + NoSneakMain.VERSION.version()));
        version.setName(NSAppUtil.Shell.VERSION.getName());
        version.setFont(UITokens.mono(-2f));
        version.setForeground(UITokens.muted());
        version.setHorizontalAlignment(SwingConstants.LEFT);
        version.setBorder(BorderFactory.createEmptyBorder(6, 12, 2, 12));
        version.setToolTipText(NSAppUtil.text(NSAppUtil.ShellText.ABOUT_TOOLTIP, NoSneakMain.VERSION.getName(), NSAppUtil.Shell.VERSION.getDescription()));
        version.addActionListener(_ -> menus.showAbout());
        nav.footer(version);
    }

    /** A sidebar section header: the constant's name is the section's key, its display name the title. */
    private void section(NSAppUtil.Shell section) {
        nav.section(section.getName(), section.getDisplayName());
    }

    /**
     * A sidebar item for a screen (2026-10-27): a {@code ComponentRef} over the constant, so its
     * name is the key, its display name the text and its description the tooltip.
     */
    private void item(Screen screen, String iconName) {
        nav.item(screen, icon(iconName));
    }

    private static Icon icon(String name) {
        return IconUtil.svgIcon("io/xlogistx/gui/icons/" + name + ".svg", 16, UITokens.text());
    }

    /**
     * The status bar (2026-10-27): who is signed in on the left, the MAC vendor list's state on
     * the right in the Settings page's own words ({@link SubjectPanel#syncStatusText}) — the one
     * piece of session state the header and the pages do not already show. It reads "loading…"
     * from sign-in until {@link Session#onMacVendorsChange} says the table is filled (the login
     * screen loads it before the shell appears, so the subject rarely sees that), and follows
     * every sync from Settings. The old static "Ready" said nothing.
     */
    private JPanel buildFooter() {
        JPanel footer = new JPanel(new BorderLayout());
        footer.setName(NSAppUtil.StatusBar.BAR.getName());
        footer.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, UITokens.border()),
                BorderFactory.createEmptyBorder(4, 12, 4, 12)));
        footer.setBackground(UITokens.surface());

        JLabel session = GUIUtil.applyProp(new JLabel(), NSAppUtil.StatusBar.SESSION);
        JLabel vendors = GUIUtil.applyProp(new JLabel(" "), NSAppUtil.StatusBar.VENDORS);
        session.setForeground(UITokens.muted());
        vendors.setForeground(UITokens.muted());
        session.setFont(UITokens.font(Font.PLAIN, -1f));
        vendors.setFont(UITokens.font(Font.PLAIN, -1f));

        Runnable refreshVendors = () -> {
            if (!ctx.session().isAuthenticated()) {
                vendors.setText(" ");
                return;
            }
            if (!ctx.session().macVendorsLoaded()) {
                vendors.setText(NSAppUtil.StatusBar.VENDORS_LOADING.getDisplayName());
                return;
            }
            BackgroundTask.run(this, null, () -> ctx.session().macVendorStatus(),
                    status -> vendors.setText(NSAppUtil.StatusBar.VENDORS_PREFIX.getDisplayName() + " " + SubjectPanel.syncStatusText(status)));
        };
        ctx.session().onAuthChange(e -> AppContext.onEventThread(() -> {
            if ((boolean) e.getNewValue()) {
                session.setText(NSAppUtil.StatusBar.SIGNED_IN.getDisplayName() + " " + ctx.session().getPrincipalID());
            } else {
                session.setText(NSAppUtil.StatusBar.SESSION.getDisplayName());
            }
            refreshVendors.run();
        }));
        ctx.session().onMacVendorsChange(_ -> SwingUtilities.invokeLater(refreshVendors));

        // Statistics (2026-12-04): shows the window, or brings it back from behind the application
        JButton statistics = UITokens.link(GUIUtil.applyProp(new JButton(), NSAppUtil.StatusBar.STATISTICS));
        statistics.setFont(UITokens.font(Font.PLAIN, -1f));
        statistics.addActionListener(_ -> menus.showStatistics());
        JPanel right = new JPanel(new net.miginfocom.swing.MigLayout("insets 0, gapx 16", "[][]"));
        right.setOpaque(false);
        right.add(vendors, "wmin 0");
        right.add(statistics, "wmin pref");

        footer.add(session, BorderLayout.WEST);
        footer.add(right, BorderLayout.EAST);

        return footer;
    }
}
