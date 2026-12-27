package io.xlogistx.nosneak.app.ui;

import io.xlogistx.nosneak.app.NSAppUtil;
import io.xlogistx.nosneak.app.NSAppUtil.AccountText;
import io.xlogistx.datastore.h2p.H2PDataStore;
import io.xlogistx.gui.GUIUtil;
import io.xlogistx.gui.IconUtil;
import io.xlogistx.gui.WrapLabel;
import io.xlogistx.gui.*;
import io.xlogistx.nosneak.ai.assistant.SpeechInput;
import io.xlogistx.nosneak.app.NoSneakMain;
import io.xlogistx.nosneak.app.ui.utility.*;
import net.miginfocom.swing.MigLayout;
import org.zoxweb.server.util.AppStatistics;
import org.zoxweb.server.util.RuntimeUtil;
import org.zoxweb.shared.security.AccessSecurityException;
import org.zoxweb.shared.crypto.CIPassword;
import org.zoxweb.shared.data.DataConst;
import org.zoxweb.shared.filters.FilterType;
import org.zoxweb.shared.security.APIKey;
import org.zoxweb.shared.security.CredentialInfo;
import org.zoxweb.shared.security.PrincipalIdentifier;
import org.zoxweb.shared.security.SubjectAPIKey;
import org.zoxweb.shared.util.Const;
import org.zoxweb.shared.util.GetNameDescriptionDisplay;
import org.zoxweb.shared.util.PercentConverter;
import org.zoxweb.shared.util.NVGenericMap;
import org.zoxweb.shared.util.NVPair;

import javax.swing.*;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.TableRowSorter;
import javax.swing.text.DefaultFormatter;
import java.awt.*;
import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.text.NumberFormat;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.*;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

import static io.xlogistx.gui.PanelBuilder.*;

public class SubjectPanel extends JPanel {

    /** A copied API-key secret is wiped from the clipboard after this long, if it is still there. */
    static final int SECRET_CLIPBOARD_MILLIS = 60_000;
    private static final String COPIED_TIP = NSAppUtil.ApiKeysPage.COPIED.getDescription();

    // ---- Services ----
    private final CardStack cardStack = new CardStack();
    private final AppContext ctx;

    // ---- Profile fields ----
    private final JTextField firstName = new JTextField(20);
    private final JTextField lastName = new JTextField(20);
    private final JTextField dob = new JTextField(20);

    private static final String[] PROFILE_KEYS = {"firstName", "lastName", "dob"};
    private final JButton saveProfile = GUIUtil.applyProp(new JButton(IconUtil.svgIcon("io/xlogistx/gui/icons/save.svg", 16, Color.WHITE)), NSAppUtil.ProfilePage.SAVE);

    // ---- Change-password fields ----
    private final JPasswordField currentPwd = new JPasswordField(35);
    private final JPasswordField newPwd = new JPasswordField(35);
    private final JPasswordField confirmPwd = new JPasswordField(35);

    // ---- Edit-API-key fields (populated from whichever key the user clicks in the list) ----
    private final JPasswordField editKeySecret = new JPasswordField(30);
    private final JTextField editKeyLabel = new JTextField(20);
    private final JTextField editKeyDescription = new JTextField(20);
    private final JTextField keyAppID = new JTextField(20);
    private final JTextField keyDomainID = new JTextField(20);
    private final JComboBox<String> keyProvider = new JComboBox<>(PROVIDER_DISPLAY);
    private final JTextField keyURI = new JTextField(20);
    private final JTextField authScheme = new JTextField(20);
    private final JTextField headerName = new JTextField(20);
    private SubjectAPIKey selectedKey;
    private boolean isKeyShown = false;
    private final char defaultEcho = editKeySecret.getEchoChar();
    private final JButton showKey = GUIUtil.applyProp(GUIUtil.iconButton(new IconUtil.VisibleIcon(16)), NSAppUtil.ApiKeysPage.SHOW_KEY);
    private final JButton rotateKey = GUIUtil.applyProp(GUIUtil.iconButton(new IconUtil.RefreshIcon(16)), NSAppUtil.ApiKeysPage.ROTATE);

    // ---- Edit-address fields (populated from the clicked address; null selection = new address) ----
    private final JTextField addrLabel = new JTextField(35);
    private final JTextField addrStreet = new JTextField(35);
    private final JTextField addrCity = new JTextField(35);
    private final JTextField addrRegion = new JTextField(35);
    private final JTextField addrPostCode = new JTextField(35);
    private final String[] countries = DataConst.COUNTRIES.getValue().stream()
            .map(NVPair::getValue)
            .toArray(String[]::new);
    private final JComboBox<String> addrCountry = new JComboBox<>(countries);
    private NVGenericMap selectedAddress;

    // Field keys for an address map (stored inline in the subject's property bag)
    private static final String A_LABEL = "label", A_STREET = "street", A_CITY = "city",
            A_STATE = "state", A_POSTAL = "postal", A_COUNTRY = "country";

    private static final String[] PROVIDER_DISPLAY = {"OpenAI", "Anthropic (Claude)", "Google (Gemini)", "Grok (xAI)"};
    private final JComboBox<String> inProvider = new JComboBox<>(PROVIDER_DISPLAY);

    // ---- Data-driven sections (refreshed on auth) + detail card switching ----
    private ListSection<PrincipalIdentifier> identifiers;
    private ListSection<NVGenericMap> addressSection;
    private ListSection<CIPassword> passwordSection;
    private final CardStack profileCards = new CardStack();

    // ---- API keys page (a table page since 2026-11-04): the table, its bar and the detail pane ----
    private final ApiKeyTableModel apiKeyModel = new ApiKeyTableModel();
    private final JTable apiKeyTable = new JTable(apiKeyModel);
    private final TableRowSorter<ApiKeyTableModel> apiKeySorter = new TableRowSorter<>(apiKeyModel);
    private final JTextField apiKeySearch = new JTextField();
    private final JLabel apiKeyCount = new JLabel();
    private final JLabel apiKeyTitle = new JLabel();
    private final KeyValuePanel apiKeyFacts = new KeyValuePanel(100);
    private final CardStack credentialCards = new CardStack();

    public SubjectPanel(AppContext ctx) {
        setLayout(new BorderLayout());
        this.ctx = ctx;

        // Phase 5 of the redesign (2026-10-24): Profile and Settings sit in the shared page frame;
        // Credentials already has its own two-card layout (Phase 4). Backup and Restore are
        // blocks of the Settings page since 2026-10-26 (they had a page of their own before).
        PagePanel profilePage = new PagePanel(NSAppUtil.Screen.PROFILE.getDisplayName(), NSAppUtil.ProfilePage.PAGE.getDescription());
        profilePage.setName(NSAppUtil.ProfilePage.PAGE.getName());
        profilePage.card(scroll(buildProfileArea()));
        cardStack.add(profilePage, "Profile");
        cardStack.add(buildCredentials(), "Credentials");
        PagePanel settingsPage = new PagePanel(NSAppUtil.Screen.SETTINGS.getDisplayName(), NSAppUtil.SettingsPage.PAGE.getDescription());
        settingsPage.setName(NSAppUtil.SettingsPage.PAGE.getName());
        settingsPage.card(scroll(buildSettingsArea()));
        cardStack.add(settingsPage, SECTION_SETTINGS);
        cardStack.show(SECTION_PROFILE);

        // Panels are built once (before login). Refresh on both login and logout: the Session
        // getters return empty once logged out, so this also clears the previous subject's rows
        // instead of leaving them stale, and resets the credential view.
        // A login fires on the worker that ran it, so the lists and fields are touched on the
        // event thread (2026-12-06); a sign-out fires there already and runs at once.
        ctx.session().onAuthChange(e -> io.xlogistx.nosneak.app.ui.utility.AppContext.onEventThread(() -> {
            identifiers.refresh();
            addressSection.refresh();
            passwordSection.refresh();
            reloadApiKeys();
            populateProfile();
            if (!(boolean) e.getNewValue()) {
                cardStack.show(SECTION_PROFILE);
                apiKeySearch.setText("");
                credentialCards.show("howto");
                currentPwd.setText("");
                newPwd.setText("");
                confirmPwd.setText("");
                firstName.setText("");
                lastName.setText("");
                dob.setText("");
                editKeySecret.setText("");
                editKeyLabel.setText("");
                editKeyDescription.setText("");
                keyAppID.setText("");
                keyDomainID.setText("");
                keyProvider.setSelectedItem(null);
                keyURI.setText("");
                authScheme.setText("");
                headerName.setText("");
                selectedKey = null;
                setKeyMasked(true);
                profileCards.show("profile");
                addrLabel.setText("");
                addrStreet.setText("");
                addrCity.setText("");
                addrRegion.setText("");
                addrPostCode.setText("");
                selectedAddress = null;
                addrCountry.setSelectedIndex(-1);
            }
        }));

        // API keys can also be created and deleted from the AI assistant's Providers page, so the
        // credential rows refresh on the session's credentials event, not only on this panel's
        // own mutations. Fired off the EDT — hop before touching Swing.
        ctx.session().onMacVendorsChange(_ -> SwingUtilities.invokeLater(this::refreshSyncStatus));
        ctx.session().onCredentialsChange(_ -> SwingUtilities.invokeLater(() -> {
            passwordSection.refresh();
            reloadApiKeys();
        }));

        add(cardStack.view(), BorderLayout.CENTER);
    }

    /**
     * A borderless scroll pane on the surface colour, for a card's content. Every panel inside
     * the content paints no background (2026-11-14, "the profile look and feel is not
     * consistent"): the blocks were built opaque, so they showed as a grey slab on the white
     * card where every other page is white.
     */
    private static JScrollPane scroll(JComponent content) {
        clear(content);
        content.setOpaque(true);
        content.setBackground(UITokens.surface());
        content.setBorder(BorderFactory.createEmptyBorder(12, 16, 16, 16));
        JScrollPane sp = new JScrollPane(content, ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED, ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        sp.setBorder(BorderFactory.createEmptyBorder());
        sp.getViewport().setBackground(UITokens.surface());
        sp.getVerticalScrollBar().setUnitIncrement(16);
        return sp;
    }

    private static void clear(Component c) {
        if (c instanceof JPanel p) p.setOpaque(false);
        if (c instanceof Container k) for (Component child : k.getComponents()) clear(child);
    }

    /** The sections the application's sidebar routes to (2026-10-24); the toggle column is gone. */
    public static final String SECTION_PROFILE = "Profile";
    public static final String SECTION_CREDENTIALS = "Credentials";
    public static final String SECTION_SETTINGS = "Settings";

    /** Shows one of the {@code SECTION_*} cards. */
    public void show(String section) {
        cardStack.show(section);
        if (SECTION_SETTINGS.equals(section)) refreshSyncStatus();
    }

    // ============================ Settings ============================

    private final JLabel syncStatus = blockStatus(NSAppUtil.SettingsPage.SYNC_STATUS);

    private JPanel buildSettingsArea() {
        JPanel area = new JPanel(new MigLayout("wrap 1, insets 0", "[grow,fill]"));
        // 2026-11-14 ("do the same for the settings page"): the rules between the blocks are as
        // wide as a block's text column (480 + the block's insets), like the Profile page's;
        // they ran the card's full width
        String rule = "gaptop 8, gapbottom 8, growx 0, width 504!";
        area.add(buildAppearance());
        area.add(new JSeparator(), rule);
        area.add(buildSync());
        area.add(new JSeparator(), rule);
        area.add(buildAssistant());
        area.add(new JSeparator(), rule);
        // both from zoxweb-core's RuntimeUtil (the maintainer: "runtime class has that feature … just reuse the code")
        area.add(memoryBlock(() -> RuntimeUtil.vmSnapshot().getUsedMemory(), RuntimeUtil::invokeGC));
        area.add(new JSeparator(), rule);
        area.add(buildDBBackup());
        area.add(new JSeparator(), rule);
        area.add(buildDBRestore());

        JPanel anchor = new JPanel(new BorderLayout());
        anchor.add(area, BorderLayout.NORTH);
        return anchor;
    }

    /**
     * The Memory section (2026-12-05; the maintainer: "add a section to do memory clear, like
     * when you invoke the garbage collector … if you click on the button, you do it manually"):
     * one button that asks Java to collect now, off the event thread, and a status line with
     * the memory in use before and after. Nothing of the application is closed or reset. The
     * page hands in zoxweb-core's own: {@code RuntimeUtil.invokeGC()} for the collection and
     * {@code RuntimeUtil.vmSnapshot().getUsedMemory()} for the reading.
     *
     * @param used    the memory in use, in bytes, read before and after
     * @param collect what the button runs; a parameter so a test can answer
     */
    static JPanel memoryBlock(java.util.function.LongSupplier used, Runnable collect) {
        JPanel panel = new JPanel(new MigLayout("wrap 1, insets 12, gapy 6", "[grow,fill]"));
        panel.setName(NSAppUtil.SettingsPage.MEMORY_TITLE.getName());
        panel.add(title(NSAppUtil.SettingsPage.MEMORY_TITLE));
        panel.add(blockNote(NSAppUtil.SettingsPage.MEMORY_NOTE), "growx 0");
        JButton free = GUIUtil.applyProp(new JButton(), NSAppUtil.SettingsPage.MEMORY_FREE);
        JLabel status = blockStatus(NSAppUtil.SettingsPage.MEMORY_STATUS);
        status.setText(NSAppUtil.text(AccountText.MEMORY_IN_USE, AppStatistics.formatBytes(used.getAsLong())));
        free.addActionListener(_ -> {
            long before = used.getAsLong();
            free.setEnabled(false);
            status.setText(AccountText.MEMORY_FREEING.getDisplayName());
            new SwingWorker<Long, Void>() {
                @Override
                protected Long doInBackground() {
                    collect.run();
                    return used.getAsLong();
                }

                @Override
                protected void done() {
                    free.setEnabled(true);
                    long now;
                    try {
                        now = get();
                    } catch (Exception e) {
                        now = used.getAsLong();
                    }
                    status.setText(memoryResult(before, now));
                }
            }.execute();
        });
        panel.add(free, "growx 0");
        panel.add(status);
        return panel;
    }

    /** What the Memory section says after a collection: what was freed, or that nothing was. */
    static String memoryResult(long before, long after) {
        long freed = before - after;
        return freed > 0
                ? NSAppUtil.text(AccountText.MEMORY_FREED, AppStatistics.formatBytes(freed), AppStatistics.formatBytes(before), AppStatistics.formatBytes(after))
                : NSAppUtil.text(AccountText.MEMORY_NOTHING, AppStatistics.formatBytes(after));
    }

    /**
     * The Sync section (2026-10-25): the MAC vendor list is downloaded at the first sign-in and
     * kept in the store for every account; this replaces it with the current one on demand
     * ({@link Session#syncMacVendors}). Its status line is the same text as the status bar's
     * (2026-10-27): re-read when the page is shown and whenever {@link Session#onMacVendorsChange}
     * says the table was filled — by the post-login load or a sync — so it never shows a stale state.
     */
    private JPanel buildSync() {
        JPanel panel = new JPanel(new MigLayout("wrap 1, insets 12, gapy 6", "[grow,fill]"));

        panel.add(title(NSAppUtil.SettingsPage.SYNC_TITLE));

        // WrapLabel, not a wrapping JTextArea: its height is computed at the wrap width, so the
        // block does not come out too tall on first show (the Phase 1 lesson)
        panel.add(blockNote(NSAppUtil.SettingsPage.SYNC_NOTE), "growx 0");

        JButton sync = GUIUtil.applyProp(new JButton(IconUtil.svgIcon("io/xlogistx/gui/icons/refresh.svg", 16, UITokens.text())),
                NSAppUtil.SettingsPage.SYNC);
        syncStatus.setForeground(UITokens.muted());

        sync.addActionListener(_ -> onSyncMacVendors(sync));
        panel.add(sync, "growx 0");
        panel.add(syncStatus);

        return panel;
    }

    /** The "last sync" day in the status line says it was synced; the event-driven refresh shows it. */
    private void onSyncMacVendors(JButton sync) {
        syncStatus.setText(NSAppUtil.SettingsPage.SYNC_DOWNLOADING.getDisplayName());
        BackgroundTask.run(this, sync, () -> {
            try {
                return ctx.session().syncMacVendors();
            } catch (IOException e) {
                throw new AccessSecurityException(NSAppUtil.text(AccountText.SYNC_FAILED, e.getMessage()), e);
            }
        }, status -> syncStatus.setText(syncStatusText(status)));
    }

    /**
     * Re-reads the stored list's timestamps off the EDT and shows them; "loading" while the
     * post-login load is still filling the table (the login screen waits for it, so this is rare).
     */
    private void refreshSyncStatus() {
        if (!ctx.session().isAuthenticated()) {
            syncStatus.setText(" ");
            return;
        }
        if (!ctx.session().macVendorsLoaded()) {
            syncStatus.setText(NSAppUtil.SettingsPage.SYNC_LOADING.getDisplayName());
            return;
        }
        BackgroundTask.run(this, null, () -> ctx.session().macVendorStatus(), status -> syncStatus.setText(syncStatusText(status)));
    }

    static String syncStatusText(Session.MacVendorStatus status) {
        if (!status.stored()) return AccountText.SYNC_NONE.getDisplayName();
        StringBuilder sb = new StringBuilder();
        sb.append(NSAppUtil.text(AccountText.SYNC_STORED, NumberFormat.getIntegerInstance(Locale.US).format(status.entries()), day(status.storedTs())));
        if (status.syncedTs() > status.storedTs()) sb.append(NSAppUtil.text(AccountText.SYNC_LAST, day(status.syncedTs())));
        return sb.toString();
    }

    private static String day(long epochMs) {
        return LocalDate.ofInstant(Instant.ofEpochMilli(epochMs), ZoneId.systemDefault()).toString();
    }

    // ==================== Appearance (Settings block) ====================

    /** The theme combo's, its status line's, the text-size control's and the Reset button's component names, for a test. */
    static final String THEME = NSAppUtil.SettingsPage.THEME.getName();
    static final String THEME_STATUS = NSAppUtil.SettingsPage.THEME_STATUS.getName();
    static final String TEXT_SIZE = NSAppUtil.SettingsPage.TEXT_SIZE.getName();
    static final String TEXT_SIZE_RESET = NSAppUtil.SettingsPage.TEXT_SIZE_RESET.getName();

    private Consumer<NSAppUtil.Theme> onThemeChange = _ -> {};
    private BooleanSupplier themeSwitchBlocked = () -> false;

    /** Hears a theme chosen on the Appearance block, after it is stored; {@code AppShell} hands it to the frame, which rebuilds the pages. */
    public void setOnThemeChange(Consumer<NSAppUtil.Theme> listener) {
        onThemeChange = listener != null ? listener : _ -> {};
    }

    /** Says when a theme switch must wait (a scan in progress): the combo snaps back and the row says so. */
    public void setThemeSwitchBlocked(BooleanSupplier blocked) {
        themeSwitchBlocked = blocked != null ? blocked : () -> false;
    }

    /**
     * The Appearance block (2026-11-02, {@code PLAN-appearance.md}): the theme, stored per
     * installation and applied at once by rebuilding the pages, and the control text size,
     * gui-audio's {@link FontSizeWidget} over {@link UIFontSize} with its own caption and Reset
     * link ({@code withLabel().withReset()}, 2026-11-06 — the unlock screen builds the same row).
     * The size is stored by the listener {@code NoSneakMain} registers on {@code UIFontSize}, so
     * any knob is remembered.
     */
    private JPanel buildAppearance() {
        return appearanceBlock(AppPrefs.theme(), theme -> {
            AppPrefs.theme(theme);
            onThemeChange.accept(theme);
        }, () -> themeSwitchBlocked.getAsBoolean());
    }

    /**
     * The block itself, in the Assistant block's shape; a factory so a test can build and paint it
     * on its own. {@code onTheme} hears a theme other than the one in force unless {@code blocked}
     * says so, in which case the combo snaps back and the status line reads the busy note.
     */
    static JPanel appearanceBlock(NSAppUtil.Theme current, Consumer<NSAppUtil.Theme> onTheme, BooleanSupplier blocked) {
        JPanel panel = new JPanel(new MigLayout("wrap 1, insets 12, gapy 6", "[grow,fill]"));

        panel.add(title(NSAppUtil.SettingsPage.APPEARANCE_TITLE));
        panel.add(blockNote(NSAppUtil.SettingsPage.APPEARANCE_NOTE), "growx 0");

        JComboBox<NSAppUtil.Theme> themes = GUIUtil.applyProp(new JComboBox<>(NSAppUtil.Theme.values()), NSAppUtil.SettingsPage.THEME);
        themes.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean selected, boolean focus) {
                super.getListCellRendererComponent(list, value, index, selected, focus);
                if (value instanceof NSAppUtil.Theme t) {
                    setText(t.getDisplayName());
                    setToolTipText(t.getDescription());
                }
                return this;
            }
        });
        NSAppUtil.Theme[] inForce = {current != null ? current : NSAppUtil.Theme.LIGHT};
        themes.setSelectedItem(inForce[0]);
        JLabel status = blockStatus(NSAppUtil.SettingsPage.THEME_STATUS);
        status.setText(NSAppUtil.SettingsPage.THEME_NOTE.getDisplayName());
        boolean[] reverting = {false};
        themes.addActionListener(_ -> {
            if (reverting[0]) return;
            NSAppUtil.Theme chosen = (NSAppUtil.Theme) themes.getSelectedItem();
            if (chosen == null || chosen == inForce[0]) return;
            if (blocked.getAsBoolean()) {
                reverting[0] = true;
                themes.setSelectedItem(inForce[0]);
                reverting[0] = false;
                status.setText(NSAppUtil.SettingsPage.THEME_BUSY.getDisplayName());
                status.setForeground(UITokens.danger());
                return;
            }
            inForce[0] = chosen;
            status.setText(NSAppUtil.SettingsPage.THEME_NOTE.getDisplayName());
            status.setForeground(UITokens.muted());
            onTheme.accept(chosen);
        });
        JLabel themeLabel = GUIUtil.applyProp(new JLabel(), NSAppUtil.SettingsPage.THEME_LABEL);
        themeLabel.setLabelFor(themes);
        JPanel themeRow = new JPanel(new MigLayout("insets 0, gapx 8", "[][][]"));
        themeRow.setOpaque(false);
        themeRow.add(themeLabel);
        themeRow.add(themes);
        themeRow.add(status);
        panel.add(themeRow, "growx 0");

        FontSizeWidget size = GUIUtil.applyProp(new FontSizeWidget().withLabel().withReset(), NSAppUtil.SettingsPage.TEXT_SIZE);
        GUIUtil.applyProp(size.getLabel(), NSAppUtil.SettingsPage.TEXT_SIZE_LABEL);
        GUIUtil.applyProp(size.getResetButton(), NSAppUtil.SettingsPage.TEXT_SIZE_RESET);
        // the widget's own flow starts two points in: pulled back so Font size lines up with Theme
        panel.add(size, "growx 0, pad 0 -2 0 -2");

        return panel;
    }

    // ==================== Assistant (Settings block) ====================

    /** The reply timeout spinner's component name ({@link NSAppUtil.SettingsPage#REPLY_TIMEOUT}). */
    static final String REPLY_TIMEOUT = NSAppUtil.SettingsPage.REPLY_TIMEOUT.getName();

    private IntConsumer onAssistantTimeoutChange = _ -> {};

    /**
     * Hears every change of the Assistant block's reply timeout, in seconds, after it is stored;
     * {@code AppShell} hands it to the assistant's context so the next request uses it.
     */
    public void setOnAssistantTimeoutChange(IntConsumer listener) {
        onAssistantTimeoutChange = listener != null ? listener : _ -> {};
    }

    /**
     * The Assistant block (2026-10-31, the maintainer: "the ai apis call sometimes they timeout
     * can we set the timeout as parameter in setting"): one spinner, the seconds a provider may
     * take to answer a request. The default is 180 s (40 until 2026-12-24); the setting is there to stretch it
     * when an endpoint is congested. Stored per installation in {@link AppPrefs} and pushed to
     * the assistant through {@link #setOnAssistantTimeoutChange} the moment it changes.
     */
    private JPanel buildAssistant() {
        return assistantBlock(AppPrefs.aiTimeoutSeconds(), seconds -> {
            AppPrefs.aiTimeoutSeconds(seconds);
            onAssistantTimeoutChange.accept(seconds);
        }, ctx.speech(), AppPrefs.speechModel(), AppPrefs::speechModel, AppPrefs.speechLanguage(), AppPrefs::speechLanguage);
    }

    /** The block with the speech model rows and the language on English, nothing stored for it. */
    static JPanel assistantBlock(int seconds, IntConsumer onChange, SpeechInput speech, String speechModel, Consumer<String> storeSpeechModel) {
        return assistantBlock(seconds, onChange, speech, speechModel, storeSpeechModel, SpeechInput.LANGUAGE_ENGLISH, _ -> {});
    }

    /** The speech language combo's component name ({@link NSAppUtil.SettingsPage#SPEECH_LANGUAGE}). */
    static final String SPEECH_LANGUAGE = NSAppUtil.SettingsPage.SPEECH_LANGUAGE.getName();

    /** The block with the reply timeout alone, as it was before the speech model (2026-11-27). */
    static JPanel assistantBlock(int seconds, IntConsumer onChange) {
        return assistantBlock(seconds, onChange, null, null, null, null, null);
    }

    /** The speech model field's component name ({@link NSAppUtil.SettingsPage#SPEECH_MODEL}). */
    static final String SPEECH_MODEL = NSAppUtil.SettingsPage.SPEECH_MODEL.getName();
    /** The Download button's component name ({@link NSAppUtil.SettingsPage#SPEECH_DOWNLOAD}). */
    static final String SPEECH_DOWNLOAD = NSAppUtil.SettingsPage.SPEECH_DOWNLOAD.getName();
    /** The speech status line's component name ({@link NSAppUtil.SettingsPage#SPEECH_STATUS}). */
    static final String SPEECH_STATUS = NSAppUtil.SettingsPage.SPEECH_STATUS.getName();

    /**
     * One entry of the Speech model list.
     *
     * @param source  what is stored and handed to the engine: a catalog model's URL, a file's
     *                path, or blank for <i>None</i>
     * @param present the file is on disk, so picking the entry uses it at once
     * @param size    megabytes to download for a catalog model that is not present, else 0
     */
    record SpeechChoice(String label, String source, boolean present, int size) {
        @Override
        public String toString() {
            return label;
        }
    }

    /**
     * The Speech model list (2026-11-27): <i>None</i>, the models offered for download with
     * whether each is on disk, any other {@code .bin} file found in the models folder, and the
     * stored source when it is none of those (a file of the subject's, picked with Choose file).
     */
    static List<SpeechChoice> speechChoices(SpeechInput speech, String stored) {
        List<SpeechChoice> out = new ArrayList<>();
        out.add(new SpeechChoice(NSAppUtil.SettingsPage.SPEECH_CHOICE_NONE.getDisplayName(), "", true, 0));
        Set<java.nio.file.Path> listed = new HashSet<>();
        for (SpeechInput.Model m : speech.catalog()) {
            boolean present = speech.isDownloaded(m);
            listed.add(speech.modelsDir().resolve(m.name()));
            out.add(new SpeechChoice(m.name() + " · "
                    + (m.multilingual() ? NSAppUtil.SettingsPage.SPEECH_TAG_MULTILINGUAL : NSAppUtil.SettingsPage.SPEECH_TAG_ENGLISH).getDisplayName()
                    + " · " + (present ? NSAppUtil.SettingsPage.SPEECH_TAG_DOWNLOADED.getDisplayName()
                    : m.megabytes() + " MB, " + NSAppUtil.SettingsPage.SPEECH_TAG_NOT_DOWNLOADED.getDisplayName()),
                    m.url(), present, present ? 0 : m.megabytes()));
        }
        for (java.nio.file.Path file : speech.modelFiles()) {
            if (!listed.add(file)) continue;
            out.add(new SpeechChoice(file.getFileName() + " · " + NSAppUtil.SettingsPage.SPEECH_TAG_FOLDER.getDisplayName(),
                    file.toString(), true, 0));
        }
        if (stored != null && !stored.isBlank() && out.stream().noneMatch(c -> sameSource(speech, c.source(), stored))) {
            java.nio.file.Path file = speech.localFile(stored);
            boolean present = file != null && java.nio.file.Files.isRegularFile(file);
            String name = file != null && file.getFileName() != null ? file.getFileName().toString() : stored.trim();
            out.add(new SpeechChoice(name + " · " + (present ? NSAppUtil.SettingsPage.SPEECH_TAG_FILE
                    : NSAppUtil.SettingsPage.SPEECH_TAG_MISSING).getDisplayName(), stored.trim(), present, 0));
        }
        return out;
    }

    /** Two sources are the same model when they stand for the same local file. */
    private static boolean sameSource(SpeechInput speech, String a, String b) {
        java.nio.file.Path fa = speech.localFile(a), fb = speech.localFile(b);
        return fa != null && fb != null && fa.toAbsolutePath().normalize().equals(fb.toAbsolutePath().normalize());
    }

    /**
     * The speech rows of the Assistant block (2026-11-27). First a field for a file path or a
     * URL with Apply; the same day the maintainer gave four whisper.cpp URLs and asked for a
     * list: "use those options to download these models, and once they're downloaded you put
     * them in a specific directory and the user can select them". So: a <b>Speech model</b> list
     * ({@link #speechChoices}), the <b>Language</b> box, <b>Download</b> and <b>Choose file</b>,
     * and a status line. Picking an entry whose file is on disk uses and stores it at once;
     * picking a model that is not downloaded changes nothing until Download has fetched it into
     * the engine's models folder (progress on the status line), after which it is used, stored,
     * and the list says <i>downloaded</i>. Choose file adds a file of the subject's as an entry.
     * Everything that touches the engine runs off the event thread. Where the platform has no
     * speech engine the rows are not built at all ({@link #assistantBlock}).
     */
    private static void addSpeechRows(JPanel panel, SpeechInput speech, String stored, Consumer<String> store,
                                      String language, Consumer<String> storeLanguage) {
        panel.add(blockNote(NSAppUtil.SettingsPage.SPEECH_NOTE), "growx 0, gaptop 8");

        JComboBox<SpeechChoice> models = GUIUtil.applyProp(new JComboBox<>(), NSAppUtil.SettingsPage.SPEECH_MODEL);
        JLabel label = GUIUtil.applyProp(new JLabel(), NSAppUtil.SettingsPage.SPEECH_MODEL_LABEL);
        label.setLabelFor(models);
        JPanel row = new JPanel(new MigLayout("insets 0, gapx 8", "[][]"));
        row.setOpaque(false);
        row.add(label);
        row.add(models, "width 372!");
        panel.add(row, "growx 0");

        // the language ("add two options, auto and English … English is the default one"):
        // stored and handed to the engine at once, off the event thread, since a change waits for a
        // transcription in flight before it drops the session
        JComboBox<String> languages = GUIUtil.applyProp(new JComboBox<>(new String[]{
                NSAppUtil.SettingsPage.SPEECH_LANGUAGE_ENGLISH.getDisplayName(),
                NSAppUtil.SettingsPage.SPEECH_LANGUAGE_AUTO.getDisplayName()}), NSAppUtil.SettingsPage.SPEECH_LANGUAGE);
        languages.setSelectedIndex(SpeechInput.LANGUAGE_AUTO.equals(SpeechInput.normalizeLanguage(language)) ? 1 : 0);
        languages.addActionListener(_ -> {
            String picked = languages.getSelectedIndex() == 1 ? SpeechInput.LANGUAGE_AUTO : SpeechInput.LANGUAGE_ENGLISH;
            storeLanguage.accept(picked);
            BackgroundTask.runCatching(panel, languages, () -> speech.setLanguage(picked), null);
        });
        JLabel languageLabel = GUIUtil.applyProp(new JLabel(), NSAppUtil.SettingsPage.SPEECH_LANGUAGE_LABEL);
        languageLabel.setLabelFor(languages);
        JPanel languageRow = new JPanel(new MigLayout("insets 0, gapx 8", "[][]"));
        languageRow.setOpaque(false);
        languageRow.add(languageLabel);
        languageRow.add(languages);
        panel.add(languageRow, "growx 0");

        JButton download = GUIUtil.applyProp(new JButton(), NSAppUtil.SettingsPage.SPEECH_DOWNLOAD);
        JButton choose = GUIUtil.applyProp(new JButton(), NSAppUtil.SettingsPage.SPEECH_CHOOSE);
        WrapLabel status = GUIUtil.applyProp(new WrapLabel(" "), NSAppUtil.SettingsPage.SPEECH_STATUS);
        status.setWrapWidth(480);
        status.setForeground(UITokens.muted());
        JPanel actions = new JPanel(new MigLayout("insets 0, gapx 8", "[][]"));
        actions.setOpaque(false);
        actions.add(download, "wmin pref");
        actions.add(choose, "wmin pref");
        panel.add(actions, "growx 0");
        panel.add(status, "growx 0");

        // the source in force: what is stored, changed only by a pick or a download that worked
        final String[] inForce = {stored != null ? stored.trim() : ""};
        final boolean[] filling = {false};
        JComponent[] controls = {models, download, choose};

        // (re)fills the list for what is on disk now and selects the entry of a source
        Consumer<String> fill = select -> {
            filling[0] = true;
            try {
                models.removeAllItems();
                List<SpeechChoice> choices = speechChoices(speech, inForce[0]);
                for (SpeechChoice c : choices) models.addItem(c);
                SpeechChoice chosen = choices.getFirst();
                for (SpeechChoice c : choices)
                    if (!c.source().isBlank() && select != null && sameSource(speech, c.source(), select)) chosen = c;
                models.setSelectedItem(chosen);
                download.setEnabled(!chosen.present());
            } finally {
                filling[0] = false;
            }
        };
        Runnable showInForce = () -> {
            status.setForeground(UITokens.muted());
            status.setText(speechStatusText(speech, inForce[0]));
            status.setToolTipText(speech.model() != null ? speech.model().toString() : null);
        };
        fill.accept(inForce[0]);
        showInForce.run();

        // uses a source (a check for a file on disk, a download for a URL that is not) and, when
        // that worked, stores it and shows the list as it now stands
        Consumer<String> apply = source -> {
            for (JComponent c : controls) c.setEnabled(false);
            status.setForeground(UITokens.muted());
            java.nio.file.Path local = speech.localFile(source);
            boolean fetching = SpeechInput.isURL(source) && (local == null || !java.nio.file.Files.isRegularFile(local));
            if (fetching) status.setText(NSAppUtil.SettingsPage.SPEECH_DOWNLOADING.getDisplayName());
            new SwingWorker<java.nio.file.Path, Void>() {
                private String shown;

                @Override
                protected java.nio.file.Path doInBackground() throws Exception {
                    // the monitor reports the bytes so far for every chunk: the line is
                    // refreshed only when what it says changes
                    return speech.prepare(source, (current, total) -> {
                        String text = speechDownloadText(current, total);
                        if (text.equals(shown)) return;
                        shown = text;
                        SwingUtilities.invokeLater(() -> status.setText(text));
                    });
                }

                @Override
                protected void done() {
                    for (JComponent c : controls) c.setEnabled(true);
                    try {
                        get();
                        inForce[0] = source == null ? "" : source.trim();
                        store.accept(inForce[0]);
                        fill.accept(inForce[0]);
                        showInForce.run();
                    } catch (Exception e) {
                        Throwable cause = e instanceof java.util.concurrent.ExecutionException && e.getCause() != null ? e.getCause() : e;
                        fill.accept(inForce[0]);
                        status.setForeground(UITokens.danger());
                        status.setText(cause.getMessage() != null ? cause.getMessage() : cause.toString());
                    }
                }
            }.execute();
        };

        models.addActionListener(_ -> {
            if (filling[0] || !(models.getSelectedItem() instanceof SpeechChoice choice)) return;
            download.setEnabled(!choice.present());
            if (choice.present()) {
                if (!choice.source().equals(inForce[0])) apply.accept(choice.source());
                else showInForce.run();
            } else {
                // not on disk: nothing changes until Download has fetched it
                status.setForeground(UITokens.muted());
                status.setText(NSAppUtil.SettingsPage.SPEECH_MISSING.getDisplayName() + " " + speech.modelsDir()
                        + (choice.size() > 0 ? NSAppUtil.text(AccountText.IN_BRACKETS, NSAppUtil.text(AccountText.SIZE_MB, choice.size())) : ""));
                status.setToolTipText(null);
            }
        });
        download.addActionListener(_ -> {
            if (models.getSelectedItem() instanceof SpeechChoice choice && !choice.present()) apply.accept(choice.source());
        });
        choose.addActionListener(_ -> {
            JFileChooser chooser = new JFileChooser();
            chooser.setDialogTitle(NSAppUtil.SettingsPage.SPEECH_CHOOSE_DIALOG.getDisplayName());
            chooser.setCurrentDirectory(AppPrefs.fileDirectory());
            if (chooser.showOpenDialog(panel) != JFileChooser.APPROVE_OPTION) return;
            File picked = chooser.getSelectedFile();
            AppPrefs.fileDirectory(picked);
            apply.accept(picked.getAbsolutePath());
        });
    }

    /** A byte count in the unit that fits it: bytes under 1 KB, whole KB under 1 MB, whole MB from there. */
    static String sizeText(long bytes) {
        if (bytes < Const.SizeInBytes.K.SIZE) return NSAppUtil.text(AccountText.SIZE_B, bytes);
        if (bytes < Const.SizeInBytes.M.SIZE) return NSAppUtil.text(AccountText.SIZE_KB, bytes / Const.SizeInBytes.K.SIZE);
        return NSAppUtil.text(AccountText.SIZE_MB, bytes / Const.SizeInBytes.M.SIZE);
    }

    /**
     * The status line of a download in progress: <i>Downloading… 37% of 141 MB</i> when the
     * server announced the size, <i>Downloading… 512 KB</i> when it did not. A percentage and a
     * size in its own unit, so a file of any size shows its progress (whole megabytes showed
     * <i>0 of 0 MB</i> for anything under one).
     *
     * @param current the bytes written so far
     * @param total   the download's size, not positive when unknown
     */
    static String speechDownloadText(long current, long total) {
        String head = NSAppUtil.SettingsPage.SPEECH_DOWNLOADING.getDisplayName() + " ";
        return total > 0 ? head + NSAppUtil.text(AccountText.PERCENT_OF, new PercentConverter(0, total).iPercent(current), sizeText(total))
                : head + sizeText(current);
    }

    /** The speech status line: the model in use (its file name; the tooltip has the folder) with its size, a stored model not on disk, or none. */
    static String speechStatusText(SpeechInput speech, String source) {
        java.nio.file.Path model = speech.model();
        if (model != null) {
            return NSAppUtil.SettingsPage.SPEECH_READY.getDisplayName() + " " + model.getFileName()
                    + NSAppUtil.text(AccountText.IN_BRACKETS, sizeText(model.toFile().length()));
        }
        if (source == null || source.isBlank()) return NSAppUtil.SettingsPage.SPEECH_NONE.getDisplayName();
        return NSAppUtil.SettingsPage.SPEECH_MISSING.getDisplayName() + " " + speech.modelsDir();
    }

    /** The block itself, in the Sync block's shape; a factory so a test can build and paint it on its own. */
    static JPanel assistantBlock(int seconds, IntConsumer onChange, SpeechInput speech, String speechModel, Consumer<String> storeSpeechModel,
                                 String speechLanguage, Consumer<String> storeSpeechLanguage) {
        JPanel panel = new JPanel(new MigLayout("wrap 1, insets 12, gapy 6", "[grow,fill]"));

        panel.add(title(NSAppUtil.SettingsPage.ASSISTANT_TITLE));
        panel.add(blockNote(NSAppUtil.SettingsPage.ASSISTANT_NOTE), "growx 0");

        JSpinner spinner = new JSpinner(new SpinnerNumberModel(AppPrefs.clampAiTimeout(seconds),
                AppPrefs.AI_TIMEOUT_MIN, AppPrefs.AI_TIMEOUT_MAX, 10));
        GUIUtil.applyProp(spinner, NSAppUtil.SettingsPage.REPLY_TIMEOUT);
        JFormattedTextField field = ((JSpinner.DefaultEditor) spinner.getEditor()).getTextField();
        field.setColumns(4);
        // a typed value counts as soon as it is valid, not only on Enter or focus loss
        if (field.getFormatter() instanceof DefaultFormatter df) df.setCommitsOnValidEdit(true);
        spinner.addChangeListener(_ -> onChange.accept(((Number) spinner.getValue()).intValue()));

        JLabel label = GUIUtil.applyProp(new JLabel(), NSAppUtil.SettingsPage.REPLY_TIMEOUT_LABEL);
        label.setLabelFor(spinner);
        JPanel row = new JPanel(new MigLayout("insets 0, gapx 8", "[][][]"));
        row.setOpaque(false);
        row.add(label);
        row.add(spinner);
        row.add(GUIUtil.applyProp(new JLabel(), NSAppUtil.SettingsPage.REPLY_TIMEOUT_UNIT));
        panel.add(row, "growx 0");

        // only where the platform has a speech engine: elsewhere there is no microphone in the
        // chat, so no model to point at or download
        if (speech != null && speech.isSupported())
            addSpeechRows(panel, speech, speechModel, storeSpeechModel, speechLanguage, storeSpeechLanguage);

        return panel;
    }

    // ==================== Backup and Restore (Settings blocks) ====================

    private static final String[] RESTORE_MODES = {
            NSAppUtil.SettingsPage.RESTORE_MODE_MERGE.getDisplayName(), NSAppUtil.SettingsPage.RESTORE_MODE_REPLACE.getDisplayName()};

    /** A block's note: a WrapLabel at the Sync block's width (its height is right on first show), named and worded by its descriptor. */
    private static WrapLabel blockNote(GetNameDescriptionDisplay ref) {
        WrapLabel note = GUIUtil.applyProp(new WrapLabel(ref.getDisplayName()), ref);
        note.setWrapWidth(480);
        note.setBorder(BorderFactory.createEmptyBorder(0, 0, 8, 0));
        return note;
    }

    /** A block's title, named by its descriptor. */
    private static JLabel title(GetNameDescriptionDisplay ref) {
        return GUIUtil.applyProp(PanelBuilder.title(ref.getDisplayName()), ref);
    }

    /** A block's muted status line, named by its descriptor; its text is filled at run time. */
    private static JLabel blockStatus(GetNameDescriptionDisplay ref) {
        JLabel status = GUIUtil.applyProp(new JLabel(" "), ref);
        status.setForeground(UITokens.muted());
        return status;
    }

    /**
     * The Restore block (2026-10-26; note and status in the Sync block's shape since 2026-10-27):
     * loads a backup archive into the store in Merge or Replace mode and signs the subject out.
     */
    private JPanel buildDBRestore() {
        JPanel panel = new JPanel(new MigLayout("wrap 1, insets 12, gapy 6", "[grow,fill]"));

        panel.add(title(NSAppUtil.SettingsPage.RESTORE_TITLE));
        panel.add(blockNote(NSAppUtil.SettingsPage.RESTORE_NOTE), "growx 0");

        JComboBox<String> mode = GUIUtil.applyProp(new JComboBox<>(RESTORE_MODES), NSAppUtil.SettingsPage.RESTORE_MODE);
        JButton restore = GUIUtil.applyProp(new JButton(new IconUtil.RollbackIcon(16)), NSAppUtil.SettingsPage.RESTORE);
        JLabel status = blockStatus(NSAppUtil.SettingsPage.RESTORE_STATUS);

        restore.addActionListener(_ -> onRestoreBackup(restore, status, mode.getSelectedIndex()));
        panel.add(mode, "growx 0, width 240!");
        panel.add(restore, "growx 0");
        panel.add(status);

        return panel;
    }

    private void onRestoreBackup(JButton restore, JLabel status, int modeIndex) {
        if (!(ctx.session().getDomainSecurityManager().getDataStore() instanceof H2PDataStore ds)) {
            JOptionPane.showMessageDialog(this, AccountText.NOT_RESTORABLE.getDisplayName(),
                    NSAppUtil.SettingsPage.RESTORE_ERROR_DIALOG.getDisplayName(), JOptionPane.ERROR_MESSAGE);
            return;
        }

        H2PDataStore.RestoreMode mode = modeIndex == 1
                ? H2PDataStore.RestoreMode.WIPE_AND_LOAD
                : H2PDataStore.RestoreMode.MERGE;

        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle(NSAppUtil.SettingsPage.RESTORE_DIALOG.getDisplayName());
        chooser.setCurrentDirectory(AppPrefs.fileDirectory());
        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) return;

        File source = chooser.getSelectedFile();
        AppPrefs.fileDirectory(source);
        String warning = mode == H2PDataStore.RestoreMode.WIPE_AND_LOAD
                ? NSAppUtil.text(AccountText.RESTORE_WIPE, source.getName())
                : NSAppUtil.text(AccountText.RESTORE_MERGE, source.getName());

        if (JOptionPane.showConfirmDialog(this, warning, NSAppUtil.SettingsPage.RESTORE_DIALOG.getDisplayName(),
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.WARNING_MESSAGE) != JOptionPane.OK_OPTION) {
            return;
        }

        status.setText(NSAppUtil.SettingsPage.RESTORING.getDisplayName());
        BackgroundTask.run(this, restore,
                // a whole-store restore needs the store's system context, not a subject
                () -> ctx.session().runAsSystem(() -> {
                    try (InputStream in = new BufferedInputStream(new FileInputStream(source))) {
                        return ds.restore(in, mode);
                    } catch (IOException e) {
                        throw new UncheckedIOException(e);
                    }
                }),
                _ -> {
                    status.setText(NSAppUtil.SettingsPage.RESTORED.getDisplayName() + " " + source.getName());
                    ctx.session().logout();
                    JOptionPane.showMessageDialog(this,
                            AccountText.RESTORE_DONE.getDisplayName());
                });
    }

    /**
     * The Backup block (2026-10-26; note and status in the Sync block's shape since 2026-10-27):
     * dumps the whole store to a zip archive named after the store and the day.
     */
    private JPanel buildDBBackup() {
        JPanel panel = new JPanel(new MigLayout("wrap 1, insets 12, gapy 6", "[grow,fill]"));

        panel.add(title(NSAppUtil.SettingsPage.BACKUP_TITLE));
        panel.add(blockNote(NSAppUtil.SettingsPage.BACKUP_NOTE), "growx 0");

        JButton export = GUIUtil.applyProp(new JButton(new IconUtil.SaveIcon(16)), NSAppUtil.SettingsPage.EXPORT);
        JLabel status = blockStatus(NSAppUtil.SettingsPage.BACKUP_STATUS);

        export.addActionListener(_ -> onExportBackup(export, status));
        panel.add(export, "growx 0");
        panel.add(status);

        return panel;
    }

    private void onExportBackup(JButton export, JLabel status) {
        if (!(ctx.session().getDomainSecurityManager().getDataStore() instanceof H2PDataStore ds)) {
            JOptionPane.showMessageDialog(this, AccountText.NOT_EXPORTABLE.getDisplayName(),
                    NSAppUtil.SettingsPage.BACKUP_ERROR_DIALOG.getDisplayName(), JOptionPane.ERROR_MESSAGE);
            return;
        }

        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle(NSAppUtil.SettingsPage.EXPORT_DIALOG.getDisplayName());
        chooser.setCurrentDirectory(AppPrefs.fileDirectory());
        chooser.setSelectedFile(new File(NoSneakMain.dbName + "-backup-" + LocalDate.now() + ".zip"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;

        File target = chooser.getSelectedFile();
        AppPrefs.fileDirectory(target);
        if (target.exists() && JOptionPane.showConfirmDialog(this,
                NSAppUtil.text(AccountText.EXPORT_REPLACE, target.getName()), NSAppUtil.SettingsPage.EXPORT_DIALOG.getDisplayName(),
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.WARNING_MESSAGE) != JOptionPane.OK_OPTION) {
            return;
        }

        status.setText(NSAppUtil.SettingsPage.EXPORTING.getDisplayName());
        BackgroundTask.run(this, export,
                // a whole-store dump needs the store's system context, not a subject
                () -> ctx.session().runAsSystem(() -> {
                    try (OutputStream out = new BufferedOutputStream(new FileOutputStream(target))) {
                        ds.dumpZip(out);
                    } catch (IOException e) {
                        throw new UncheckedIOException(e);
                    }
                    return target.length();
                }),
                size -> {
                    status.setText(NSAppUtil.text(AccountText.EXPORT_SIZE, NSAppUtil.SettingsPage.EXPORTED.getDisplayName(), target.getName(), size / 1024));
                    JOptionPane.showMessageDialog(this, NSAppUtil.text(AccountText.EXPORT_DONE, target.getAbsolutePath()));
                });
    }

    // ============================ Profile & identifiers ============================

    /** The Profile page's content: the profile card or the address detail, both 480 px wide like the Settings blocks. */
    private JPanel buildProfileArea() {
        profileCards.add(buildProfile(), "profile");
        profileCards.add(buildEditAddress(), "editAddress");
        profileCards.add(buildChangePassword(), "changePassword");
        profileCards.show("profile");

        JPanel anchor = new JPanel(new MigLayout("insets 0", "[480!]"));
        anchor.setOpaque(false);
        anchor.add(profileCards.view(), "growx, aligny top");
        JPanel p = new JPanel(new BorderLayout());
        p.setOpaque(false);
        p.add(anchor, BorderLayout.NORTH);
        return p;
    }

    private final JLabel profileStatus = blockStatus(NSAppUtil.ProfilePage.STATUS);

    /**
     * The profile card (re-laid out 2026-10-27 in the Settings page's shape): four blocks
     * separated by rules — <b>Name</b> (a {@link FormPanel} with the page's one primary action,
     * Save changes, and a status line instead of a dialog), <b>Password</b> (moved here from the
     * API Keys page on 2026-11-04: the one row's Edit flips to the change-password card),
     * <b>Identifiers</b> and <b>Addresses</b> (the three {@link ListSection}s, each with a
     * description of what the list is for).
     */
    private JPanel buildProfile() {
        passwordSection = ListSection.of(() -> ctx.session().getAllCredentialForUserByType(CredentialInfo.Type.PASSWORD).stream().filter(CIPassword.class::isInstance).map(CIPassword.class::cast).toList())
                .title(NSAppUtil.ProfilePage.PASSWORD.getDisplayName())
                .description(NSAppUtil.ProfilePage.PASSWORD.getDescription())
                .label(SubjectPanel::passwordLabel)
                .onEdit(_ -> () -> profileCards.show("changePassword"))
                .build();

        identifiers = ListSection.of(() -> ctx.session().getAllPrincipalIDForLoggedInUser())
                .title(NSAppUtil.ProfilePage.IDENTIFIERS.getDisplayName())
                .description(NSAppUtil.ProfilePage.IDENTIFIERS.getDescription())
                .addButton(NSAppUtil.ProfilePage.IDENTIFIERS_ADD.getDisplayName(), this::onAddIdentifier)
                .label(PrincipalIdentifier::getPrincipalID)
                .onRemove(p -> () -> onRemoveIdentifier(p))
                .build();

        addressSection = ListSection.of(() -> ctx.session().getAllAddresses())
                .title(NSAppUtil.ProfilePage.ADDRESSES.getDisplayName())
                .description(NSAppUtil.ProfilePage.ADDRESSES.getDescription())
                .addButton(NSAppUtil.ProfilePage.ADDRESSES_ADD.getDisplayName(), this::onAddAddress)
                .label(this::addressLabel)
                .onEdit(p -> () -> onEditAddress(p))
                .onRemove(p -> () -> onRemoveAddress(p))
                .emptyText(NSAppUtil.ProfilePage.ADDRESSES_EMPTY.getDisplayName())
                .build();

        FormPanel form = new FormPanel();
        form.field(NSAppUtil.ProfilePage.FIRST_NAME.getDisplayName(), GUIUtil.applyProp(firstName, NSAppUtil.ProfilePage.FIRST_NAME_FIELD));
        form.field(NSAppUtil.ProfilePage.LAST_NAME.getDisplayName(), GUIUtil.applyProp(lastName, NSAppUtil.ProfilePage.LAST_NAME_FIELD));
        form.field(NSAppUtil.ProfilePage.DOB.getDisplayName(), GUIUtil.applyProp(dob, NSAppUtil.ProfilePage.DOB_FIELD), NSAppUtil.ProfilePage.DOB.getDescription());
        UITokens.primary(saveProfile);
        saveProfile.addActionListener(_ -> onSaveProfile());

        JPanel name = new JPanel(new MigLayout("wrap 1, insets 12, gapy 6", "[grow,fill]"));
        name.setOpaque(false);
        name.add(title(NSAppUtil.ProfilePage.NAME_TITLE));
        name.add(blockNote(NSAppUtil.ProfilePage.NAME_NOTE), "growx 0");
        name.add(form, "growx");
        name.add(saveProfile, "growx 0, gaptop 10");
        name.add(profileStatus);

        JPanel card = new JPanel(new MigLayout("wrap 1, insets 0", "[grow,fill]"));
        card.setOpaque(false);
        card.add(name);
        card.add(new JSeparator(), "gaptop 8, gapbottom 8");
        card.add(passwordSection, "gapx 12 12");
        card.add(new JSeparator(), "gaptop 16, gapbottom 8");
        card.add(identifiers, "gapx 12 12");
        card.add(new JSeparator(), "gaptop 16, gapbottom 8");
        card.add(addressSection, "gapx 12 12, gapbottom 12");
        return card;
    }

    private void onSaveProfile() {
        Map<String, String> fields = new LinkedHashMap<>();
        fields.put("firstName", firstName.getText());
        fields.put("lastName", lastName.getText());
        fields.put("dob", dob.getText());
        profileStatus.setText(NSAppUtil.ProfilePage.SAVING.getDisplayName());
        BackgroundTask.runCatching(this, saveProfile,
                () -> ctx.session().saveProfile(fields),
                () -> profileStatus.setText(NSAppUtil.ProfilePage.SAVED.getDisplayName()));
    }

    private void populateProfile() {
        Map<String, String> p = ctx.session().loadProfile(PROFILE_KEYS);
        firstName.setText(p.get("firstName"));
        lastName.setText(p.get("lastName"));
        dob.setText(p.get("dob"));
    }

    private void onAddIdentifier() {
        JComboBox<String> kind = new JComboBox<>(new String[]{AccountText.KIND_EMAIL.getDisplayName(), AccountText.KIND_USERNAME.getDisplayName()});
        JTextField value = new JTextField(24);
        JPanel form = new JPanel(new MigLayout("wrap 2, insets 8, gapx 10, gapy 6", "[left][grow,fill]"));
        addRow(form, NSAppUtil.ProfilePage.ADD_IDENTIFIER_KIND.getDisplayName(), GUIUtil.applyProp(kind, NSAppUtil.ProfilePage.ADD_IDENTIFIER_KIND));
        addRow(form, NSAppUtil.ProfilePage.ADD_IDENTIFIER_VALUE.getDisplayName(), GUIUtil.applyProp(value, NSAppUtil.ProfilePage.ADD_IDENTIFIER_VALUE_FIELD));

        int ok = JOptionPane.showConfirmDialog(this, form, NSAppUtil.ProfilePage.ADD_IDENTIFIER_DIALOG.getDisplayName(),
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (ok != JOptionPane.OK_OPTION) return;

        String id = value.getText().trim();
        if (id.isEmpty()) return;
        if (AccountText.KIND_EMAIL.getDisplayName().equals(kind.getSelectedItem()) && !FilterType.EMAIL.isValid(id)) {
            JOptionPane.showMessageDialog(this, AccountText.BAD_EMAIL.getDisplayName(),
                    NSAppUtil.ProfilePage.INVALID_EMAIL_DIALOG.getDisplayName(), JOptionPane.WARNING_MESSAGE);
            return;
        }
        BackgroundTask.runCatching(this, null,
                () -> ctx.session().addIdentifier(id),
                () -> identifiers.refresh());
    }

    private static String deleteConfirm(String name, String noun) {
        return name == null || name.isBlank() ? NSAppUtil.text(AccountText.DELETE_UNNAMED, noun) : NSAppUtil.text(AccountText.DELETE_NAMED, name);
    }

    private void onRemoveIdentifier(PrincipalIdentifier p) {
        int ok = JOptionPane.showConfirmDialog(this,
                deleteConfirm(p.getPrincipalID(), AccountText.NOUN_IDENTIFIER.getDisplayName()), NSAppUtil.ProfilePage.DELETE_IDENTIFIER_DIALOG.getDisplayName(),
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.WARNING_MESSAGE);
        if (ok != JOptionPane.OK_OPTION) return;
        BackgroundTask.runCatching(this, null,
                () -> ctx.session().removeIdentifier(p),
                () -> identifiers.refresh());
    }

    /**
     * Reads a string field from an address map, empty string when unset.
     */
    private static String field(NVGenericMap a, String key) {
        Object v = a.getValue(key);
        return v == null ? "" : v.toString();
    }

    /**
     * Row label: the address's own label, else a "street, city" summary, else "Address".
     */
    private String addressLabel(NVGenericMap a) {
        String label = field(a, A_LABEL);
        if (!label.isBlank()) return label;
        String s = field(a, A_STREET).trim(), c = field(a, A_CITY).trim();
        String joined = (s.isBlank() || c.isBlank()) ? (s + c) : (s + ", " + c);
        return joined.isBlank() ? AccountText.ADDRESS.getDisplayName() : joined;
    }

    private void onAddAddress() {
        selectedAddress = null;
        addrLabel.setText("");
        addrStreet.setText("");
        addrCity.setText("");
        addrRegion.setText("");
        addrPostCode.setText("");
        addrCountry.setSelectedIndex(-1);
        profileCards.show("editAddress");

    }

    private void onRemoveAddress(NVGenericMap addr) {
        int ok = JOptionPane.showConfirmDialog(this,
                deleteConfirm(addressLabel(addr), AccountText.NOUN_ADDRESS.getDisplayName()),
                NSAppUtil.ProfilePage.DELETE_ADDRESS_DIALOG.getDisplayName(), JOptionPane.OK_CANCEL_OPTION, JOptionPane.WARNING_MESSAGE);
        if (ok != JOptionPane.OK_OPTION) return;
        BackgroundTask.runCatching(this, null,
                () -> ctx.session().deleteAddress(addr),
                () -> {
                    addressSection.refresh();
                    JOptionPane.showMessageDialog(this, AccountText.ADDRESS_DELETED.getDisplayName());
                });
    }

    /**
     * The address detail card (fields + Save), reached by "+ Add address" or a per-row Edit.
     */
    private JPanel buildEditAddress() {
        JButton save = UITokens.primary(GUIUtil.applyProp(new JButton(IconUtil.svgIcon("io/xlogistx/gui/icons/save.svg", 16, Color.WHITE)), NSAppUtil.AddressEditor.SAVE));
        save.addActionListener(_ -> onSaveAddress(save));

        // the same stacked form as the Name block (2026-10-27); Back returns to the profile card
        FormPanel form = new FormPanel();
        form.field(NSAppUtil.AddressEditor.LABEL.getDisplayName(), GUIUtil.applyProp(addrLabel, NSAppUtil.AddressEditor.LABEL_FIELD), NSAppUtil.AddressEditor.LABEL.getDescription());
        form.field(NSAppUtil.AddressEditor.STREET.getDisplayName(), GUIUtil.applyProp(addrStreet, NSAppUtil.AddressEditor.STREET_FIELD));
        form.field(NSAppUtil.AddressEditor.CITY.getDisplayName(), GUIUtil.applyProp(addrCity, NSAppUtil.AddressEditor.CITY_FIELD));
        form.field(NSAppUtil.AddressEditor.REGION.getDisplayName(), GUIUtil.applyProp(addrRegion, NSAppUtil.AddressEditor.REGION_FIELD));
        form.field(NSAppUtil.AddressEditor.POSTAL.getDisplayName(), GUIUtil.applyProp(addrPostCode, NSAppUtil.AddressEditor.POSTAL_FIELD));
        form.field(NSAppUtil.AddressEditor.COUNTRY.getDisplayName(), GUIUtil.applyProp(addrCountry, NSAppUtil.AddressEditor.COUNTRY_FIELD));

        JPanel detail = PanelBuilder.detail(NSAppUtil.AddressEditor.EDITOR.getDisplayName(),
                () -> profileCards.show("profile"),
                panel -> {
                    panel.add(blockNote(NSAppUtil.AddressEditor.NOTE), "growx, wmin 0");
                    panel.add(form, "growx, wmin 0");
                    panel.add(save, "gaptop 12");
                });
        detail.setName(NSAppUtil.AddressEditor.EDITOR.getName());
        return detail;
    }

    /**
     * Opens the detail card populated from {@code address} (null = a blank, new address).
     */
    private void onEditAddress(NVGenericMap address) {
        selectedAddress = address;
        addrLabel.setText(field(address, A_LABEL));
        addrStreet.setText(field(address, A_STREET));
        addrCity.setText(field(address, A_CITY));
        addrRegion.setText(field(address, A_STATE));
        addrPostCode.setText(field(address, A_POSTAL));
        String country = field(address, A_COUNTRY);
        if (country.isBlank()) addrCountry.setSelectedIndex(-1);
        else addrCountry.setSelectedItem(country);
        profileCards.show("editAddress");
    }


    private void onSaveAddress(JButton save) {
        // Require at least a label or street so we don't store an empty "Address" row.
        if (addrLabel.getText().isBlank() && addrStreet.getText().isBlank()) {
            JOptionPane.showMessageDialog(this,
                    AccountText.ADDRESS_EMPTY.getDisplayName(),
                    NSAppUtil.AddressEditor.MISSING_DIALOG.getDisplayName(), JOptionPane.WARNING_MESSAGE);
            return;
        }

        NVGenericMap target = (selectedAddress != null) ? selectedAddress : new NVGenericMap();
        Object country = addrCountry.getSelectedItem();
        target.build(A_LABEL, addrLabel.getText())
                .build(A_STREET, addrStreet.getText())
                .build(A_CITY, addrCity.getText())
                .build(A_STATE, addrRegion.getText())
                .build(A_POSTAL, addrPostCode.getText())
                .build(A_COUNTRY, country == null ? "" : country.toString());

        boolean isNew = (selectedAddress == null);
        BackgroundTask.runCatching(this, save,
                () -> {
                    if (isNew) {
                        ctx.session().addAddress(target);
                    } else {
                        ctx.session().changeAddressDetails(target);
                    }
                },
                () -> {
                    selectedAddress = null;
                    profileCards.show("profile");
                    addressSection.refresh();
                });
    }

    // ============================ API keys (table page) ============================

    /**
     * The API keys page, in the shape of the Probe groups and Scan history pages since 2026-11-04
     * (the maintainer: "the api key panel it is still like the old look, make it standard like the
     * rest of the application"): the page frame with the one primary action, <b>Add API key</b>;
     * a bar with a search box and the count; a split card — the keys table on the left
     * ({@link ApiKeyTableModel}, columns from {@link NSAppUtil.ApiKeyColumn}), the detail stack
     * {@code credentialCards} on the right: <b>howto</b> with nothing selected, <b>key</b> for the
     * selected row (its label with Edit / Delete, its facts), <b>editAPI</b> the editor.
     */
    private JPanel buildCredentials() {
        PagePanel page = new PagePanel(NSAppUtil.Screen.API_KEYS.getDisplayName(), NSAppUtil.ApiKeysPage.PAGE.getDescription());
        page.setName(NSAppUtil.ApiKeysPage.PAGE.getName());
        JButton addKey = UITokens.primary(GUIUtil.applyProp(new JButton(IconUtil.svgIcon("io/xlogistx/gui/icons/plus.svg", 14, Color.WHITE)), NSAppUtil.ApiKeysPage.ADD));
        addKey.addActionListener(_ -> onAddAPIKey());
        page.action(addKey);

        JPanel bar = new JPanel(new MigLayout("insets 0, gapx 8", "[260!][]push"));
        bar.setOpaque(false);
        GUIUtil.applyProp(apiKeySearch, NSAppUtil.ApiKeysPage.SEARCH);
        apiKeySearch.putClientProperty("JTextField.leadingIcon", new IconUtil.SearchIcon(14));
        bar.add(apiKeySearch, "growx");
        GUIUtil.applyProp(apiKeyCount, NSAppUtil.ApiKeysPage.COUNT);
        apiKeyCount.setForeground(UITokens.muted());
        apiKeyCount.setFont(UITokens.font(Font.PLAIN, -1f));
        bar.add(apiKeyCount);
        page.add(bar, "growx");

        Tables.style(GUIUtil.applyProp(apiKeyTable, NSAppUtil.ApiKeysPage.TABLE));
        Tables.width(apiKeyTable, ApiKeyTableModel.COL_LABEL, 160);
        Tables.width(apiKeyTable, ApiKeyTableModel.COL_PROVIDER, 130);
        Tables.width(apiKeyTable, ApiKeyTableModel.COL_BASE_URL, 220);
        Tables.width(apiKeyTable, ApiKeyTableModel.COL_SCOPE, 140);
        Tables.width(apiKeyTable, ApiKeyTableModel.COL_DESCRIPTION, 200);
        apiKeyTable.getColumnModel().getColumn(ApiKeyTableModel.COL_BASE_URL).setCellRenderer(new MonoRenderer());
        apiKeyTable.setRowSorter(apiKeySorter);
        apiKeyTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        apiKeyTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) showKeyDetail(selectedKeyRow());
        });
        apiKeyTable.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                if (e.getClickCount() != 2) return;
                KeyRow row = selectedKeyRow();
                if (row != null) onEditAPIKey(row.key());
            }
        });
        apiKeySearch.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            public void insertUpdate(javax.swing.event.DocumentEvent e) {
                filterApiKeys();
            }

            public void removeUpdate(javax.swing.event.DocumentEvent e) {
                filterApiKeys();
            }

            public void changedUpdate(javax.swing.event.DocumentEvent e) {
                filterApiKeys();
            }
        });

        JScrollPane tableScroll = new JScrollPane(apiKeyTable);
        tableScroll.setBorder(BorderFactory.createEmptyBorder());
        tableScroll.getViewport().setBackground(UITokens.surface());
        tableScroll.setMinimumSize(new Dimension(0, 0));

        credentialCards.add(buildKeyHowTo(), "howto");
        credentialCards.add(buildKeyCard(), "key");
        credentialCards.add(scroll(buildEditAPIKey()), "editAPI");
        JComponent detail = credentialCards.view();
        detail.setBackground(UITokens.surfaceAlt());
        detail.setOpaque(true);
        detail.setBorder(BorderFactory.createMatteBorder(0, 1, 0, 0, UITokens.border()));
        detail.setMinimumSize(new Dimension(0, 0));
        credentialCards.show("howto");

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, tableScroll, detail);
        split.setResizeWeight(0.55);
        split.setBorder(BorderFactory.createLineBorder(UITokens.border()));
        split.setDividerSize(6);
        split.setMinimumSize(new Dimension(0, 0));
        page.add(split, "grow, push");
        return page;
    }

    /** The detail pane with nothing selected: what a key is for, and the two steps to use one. */
    private JPanel buildKeyHowTo() {
        JPanel p = new JPanel(new MigLayout("insets 20, wrap 1, gapy 6", "[grow,fill]"));
        p.setOpaque(false);
        JLabel t = GUIUtil.applyProp(new JLabel(), NSAppUtil.ApiKeysPage.HOWTO_TITLE);
        t.setFont(UITokens.font(Font.BOLD, 2f));
        p.add(t, "gapbottom 4");
        WrapLabel what = GUIUtil.applyProp(new WrapLabel(""), NSAppUtil.ApiKeysPage.HOWTO_TEXT);
        what.setWrapWidth(300);
        what.setForeground(UITokens.muted());
        p.add(what, "gapbottom 8");

        JButton add = UITokens.link(GUIUtil.applyProp(new JButton(), NSAppUtil.ApiKeysPage.HOWTO_ADD));
        add.addActionListener(_ -> onAddAPIKey());
        p.add(add, "growx 0");
        p.add(howToNote(NSAppUtil.ApiKeysPage.HOWTO_ADD.getDescription()));

        JButton providers = UITokens.link(GUIUtil.applyProp(new JButton(), NSAppUtil.ApiKeysPage.HOWTO_PROVIDERS));
        providers.addActionListener(_ -> ctx.nav().show(NSAppUtil.Screen.PROVIDERS));
        p.add(providers, "growx 0, gaptop 8");
        p.add(howToNote(NSAppUtil.ApiKeysPage.HOWTO_PROVIDERS.getDescription()));
        return p;
    }

    private static WrapLabel howToNote(String text) {
        WrapLabel l = new WrapLabel(text);
        l.setWrapWidth(290);
        l.setForeground(UITokens.muted());
        l.setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 0));
        return l;
    }

    /** The detail pane for a selected key: the label with Edit / Delete, then its facts (never the secret). */
    private JPanel buildKeyCard() {
        JPanel p = new JPanel(new MigLayout("insets 16, wrap 1, gapy 8, fill", "[grow,fill]", "[][]push"));
        p.setOpaque(false);
        GUIUtil.applyProp(apiKeyTitle, NSAppUtil.ApiKeysPage.KEY_TITLE);
        apiKeyTitle.setFont(UITokens.font(Font.BOLD, 2f));
        // Edit and Delete follow the label, on the left (2026-11-14, "do the same for the api
        // keys page"), as in the probe and probe group detail panes; they were at the right end
        JPanel header = new JPanel(new MigLayout("insets 0, gapx 8", "[][][]push"));
        header.setOpaque(false);
        header.add(apiKeyTitle, "wmin 0");
        JButton edit = GUIUtil.applyProp(new JButton(new IconUtil.EditIcon(16)), NSAppUtil.ApiKeysPage.EDIT);
        edit.addActionListener(_ -> {
            KeyRow row = selectedKeyRow();
            if (row != null) onEditAPIKey(row.key());
        });
        JButton delete = GUIUtil.applyProp(new JButton(new IconUtil.DeleteIcon(16)), NSAppUtil.ApiKeysPage.DELETE);
        delete.setForeground(UITokens.danger());
        delete.addActionListener(_ -> {
            KeyRow row = selectedKeyRow();
            if (row != null) onDeleteAPIKey(row.key());
        });
        for (JButton b : new JButton[]{edit, delete}) {
            b.putClientProperty("JButton.buttonType", "toolBarButton");
            header.add(b, "wmin pref");
        }
        p.add(header);
        p.add(apiKeyFacts);
        return p;
    }

    /** Fills the detail pane for {@code row}; null shows the how-to card. The editor, when open, stays open. */
    private void showKeyDetail(KeyRow row) {
        if (row == null) {
            credentialCards.show("howto");
            return;
        }
        apiKeyTitle.setText(row.label());
        apiKeyFacts.clear();
        WrapLabel description = apiKeyFacts.put(NSAppUtil.ApiKeysPage.FACT_DESCRIPTION.getDisplayName(), row.description().isEmpty() ? "—" : row.description());
        if (description != null) description.setWrapWidth(260);
        apiKeyFacts.put(NSAppUtil.ApiKeysPage.FACT_PROVIDER.getDisplayName(), row.provider().isEmpty() ? "—" : row.provider());
        apiKeyFacts.putMono(NSAppUtil.ApiKeysPage.FACT_BASE_URL.getDisplayName(), row.baseUrl().isEmpty() ? "—" : row.baseUrl());
        apiKeyFacts.putMono(NSAppUtil.ApiKeysPage.FACT_SCOPE.getDisplayName(), row.scope().isEmpty() ? "—" : row.scope());
        if (!row.auth().isEmpty()) apiKeyFacts.putMono(NSAppUtil.ApiKeysPage.FACT_AUTH.getDisplayName(), row.auth());
        apiKeyFacts.put(NSAppUtil.ApiKeysPage.FACT_KIND.getDisplayName(), row.kind());
        apiKeyFacts.put(NSAppUtil.ApiKeysPage.FACT_SECRET.getDisplayName(), NSAppUtil.ApiKeysPage.FACT_SECRET.getDescription());
        apiKeyFacts.revalidate();
        apiKeyFacts.repaint();
        credentialCards.show("key");
    }

    private KeyRow selectedKeyRow() {
        int row = apiKeyTable.getSelectedRow();
        return row < 0 ? null : apiKeyModel.at(apiKeyTable.convertRowIndexToModel(row));
    }

    /**
     * Re-reads the subject's keys off the EDT (the session's metadata readers walk each key's
     * property bag) and rebuilds the table; the selection survives by GUID. Signed out, the
     * session returns nothing and the table empties.
     */
    private void reloadApiKeys() {
        KeyRow before = selectedKeyRow();
        BackgroundTask.run(this, null,
                () -> {
                    List<KeyRow> rows = new ArrayList<>();
                    for (CredentialInfo c : ctx.session().getAllCredentialForUserByType(CredentialInfo.Type.API_KEY)) {
                        if (c instanceof SubjectAPIKey k) rows.add(keyRow(k));
                    }
                    rows.sort(Comparator.comparing(KeyRow::label, String.CASE_INSENSITIVE_ORDER));
                    return rows;
                },
                rows -> {
                    apiKeyModel.setRows(rows);
                    filterApiKeys();
                    if (before != null && selectKeyByGUID(before.key().getGUID())) return;
                    apiKeyTable.clearSelection();
                    showKeyDetail(null);
                });
    }

    /** One table row: the key and the strings the page shows for it, read once here. */
    private KeyRow keyRow(SubjectAPIKey k) {
        Session session = ctx.session();
        boolean external = session.isExternalKey(k);
        String label = k.getName();
        if (label == null || label.isBlank()) label = AccountText.NOUN_API_KEY.getDisplayName();
        String scope;
        if (external) {
            String d = session.vendorDomainOf(k), a = session.vendorAppOf(k);
            scope = d == null || a == null ? "" : d + " · " + a;
        } else {
            scope = k.getAppID() == null ? "" : k.getAppID().getDomainID() + " · " + k.getAppID().getAppID();
        }
        String auth = Objects.toString(session.authTypeOf(k), "").trim();
        String header = Objects.toString(session.headerNameOf(k), "").trim();
        if (!header.isEmpty()) auth = auth.isEmpty() ? header : auth + " · " + header;
        return new KeyRow(k, label,
                Objects.toString(k.getDescription(), "").trim(),
                Objects.toString(session.providerOf(k), "").trim(),
                Objects.toString(session.baseUrlOf(k), "").trim(),
                scope, auth,
                (external ? NSAppUtil.ApiKeysPage.KIND_EXTERNAL : NSAppUtil.ApiKeysPage.KIND_INTERNAL).getDisplayName());
    }

    private boolean selectKeyByGUID(String guid) {
        if (guid == null) return false;
        for (int i = 0; i < apiKeyTable.getRowCount(); i++) {
            if (guid.equals(apiKeyModel.at(apiKeyTable.convertRowIndexToModel(i)).key().getGUID())) {
                apiKeyTable.setRowSelectionInterval(i, i);
                apiKeyTable.scrollRectToVisible(apiKeyTable.getCellRect(i, 0, true));
                return true;
            }
        }
        return false;
    }

    private void filterApiKeys() {
        String q = apiKeySearch.getText().trim().toLowerCase(Locale.ROOT);
        apiKeySorter.setRowFilter(new RowFilter<>() {
            @Override
            public boolean include(Entry<? extends ApiKeyTableModel, ? extends Integer> entry) {
                return entry.getModel().at(entry.getIdentifier()).matches(q);
            }
        });
        int shown = apiKeyTable.getRowCount(), all = apiKeyModel.getRowCount();
        apiKeyCount.setText(all == 0 ? NSAppUtil.ApiKeysPage.KEYS_EMPTY.getDisplayName()
                : shown != all ? NSAppUtil.text(AccountText.KEYS_SHOWN, shown, all) : all == 1 ? AccountText.KEYS_ONE.getDisplayName() : NSAppUtil.text(AccountText.KEYS_MANY, all));
    }

    /** A key as the table shows it; {@code matches} is the search box's rule. */
    record KeyRow(SubjectAPIKey key, String label, String description, String provider, String baseUrl,
                  String scope, String auth, String kind) {
        boolean matches(String q) {
            if (q.isEmpty()) return true;
            for (String s : new String[]{label, description, provider, baseUrl, scope}) {
                if (s.toLowerCase(Locale.ROOT).contains(q)) return true;
            }
            return false;
        }
    }

    /** The keys table: columns from {@link NSAppUtil.ApiKeyColumn}, rows of {@link KeyRow}. */
    static final class ApiKeyTableModel extends AbstractTableModel {
        static final int COL_LABEL = NSAppUtil.ApiKeyColumn.LABEL.ordinal(),
                COL_PROVIDER = NSAppUtil.ApiKeyColumn.PROVIDER.ordinal(),
                COL_BASE_URL = NSAppUtil.ApiKeyColumn.BASE_URL.ordinal(),
                COL_SCOPE = NSAppUtil.ApiKeyColumn.SCOPE.ordinal(),
                COL_DESCRIPTION = NSAppUtil.ApiKeyColumn.DESCRIPTION.ordinal();
        private final List<KeyRow> rows = new ArrayList<>();

        void setRows(List<KeyRow> fresh) {
            rows.clear();
            rows.addAll(fresh);
            fireTableDataChanged();
        }

        KeyRow at(int modelRow) {
            return rows.get(modelRow);
        }

        @Override
        public int getRowCount() {
            return rows.size();
        }

        @Override
        public int getColumnCount() {
            return NSAppUtil.ApiKeyColumn.values().length;
        }

        @Override
        public String getColumnName(int column) {
            return NSAppUtil.ApiKeyColumn.values()[column].getDisplayName();
        }

        @Override
        public boolean isCellEditable(int rowIndex, int columnIndex) {
            return false;
        }

        @Override
        public Object getValueAt(int rowIndex, int columnIndex) {
            KeyRow r = rows.get(rowIndex);
            return switch (NSAppUtil.ApiKeyColumn.values()[columnIndex]) {
                case LABEL -> r.label();
                case PROVIDER -> r.provider().isEmpty() ? "—" : r.provider();
                case BASE_URL -> r.baseUrl();
                case SCOPE -> r.scope().isEmpty() ? "—" : r.scope();
                case DESCRIPTION -> r.description();
            };
        }
    }

    private static final class MonoRenderer extends javax.swing.table.DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
            super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            setFont(UITokens.mono(-1.5f));
            if (!isSelected) setForeground(UITokens.muted());
            return this;
        }
    }

    static String passwordLabel(CIPassword p) {
        long ts = Math.max(p.getLastTimeUpdated(), p.getCreationTime());
        if (ts <= 0) return AccountText.PASSWORD_SET.getDisplayName();
        long days = (System.currentTimeMillis() - ts) / 86_400_000L;
        if (days <= 0) return AccountText.PASSWORD_TODAY.getDisplayName();
        return days == 1 ? AccountText.PASSWORD_ONE_DAY.getDisplayName() : NSAppUtil.text(AccountText.PASSWORD_DAYS, days);
    }

    // ============================ Add API key ============================

    private void onAddAPIKey() {

        APIKey<String> generated;
        try {
            generated = ctx.session().generateAPIKey();
        } catch (AccessSecurityException e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), NSAppUtil.ApiKeysPage.ERROR_DIALOG.getDisplayName(), JOptionPane.ERROR_MESSAGE);
            return;
        }

        // --- Generate card: label + read-only (copyable) key + Copy ---
        JTextField genLabel = GUIUtil.applyProp(textField(""), NSAppUtil.ApiKeysPage.GENERATE_LABEL_FIELD);
        JTextField genDescription = GUIUtil.applyProp(textField(""), NSAppUtil.ApiKeysPage.DESCRIPTION_FIELD);
        JTextField genKey = GUIUtil.applyProp(new JTextField(generated.getAPIKey(), 28), NSAppUtil.ApiKeysPage.GENERATE_KEY);
        genKey.setEditable(false);               // selectable + copyable, not editable
        JButton copy = GUIUtil.applyProp(GUIUtil.iconButton(new IconUtil.CopyIcon(16)), NSAppUtil.ApiKeysPage.GENERATE_COPY);
        copy.addActionListener(_ -> {
            GUIUtil.copyToClipboard(genKey.getText(), SECRET_CLIPBOARD_MILLIS);
            copy.setIcon(new IconUtil.CheckIcon(16));
            copy.setToolTipText(COPIED_TIP);
        });
        JButton refresh = GUIUtil.applyProp(GUIUtil.iconButton(new IconUtil.RefreshIcon(16)), NSAppUtil.ApiKeysPage.GENERATE_REFRESH);
        refresh.addActionListener(_ -> {
            APIKey<String> refreshed;
            try {
                refreshed = ctx.session().generateAPIKey();
            } catch (AccessSecurityException e) {
                JOptionPane.showMessageDialog(this, e.getMessage(), NSAppUtil.ApiKeysPage.ERROR_DIALOG.getDisplayName(), JOptionPane.ERROR_MESSAGE);
                return;
            }
            genKey.setText(refreshed.getAPIKey());
            // new key → the old "Copied" state no longer applies
            copy.setIcon(new IconUtil.CopyIcon(16));
            copy.setToolTipText(NSAppUtil.ApiKeysPage.GENERATE_COPY.getDescription());
        });
        JPanel copyRow = new JPanel(new FlowLayout(FlowLayout.LEFT));
        copyRow.add(genKey);
        copyRow.add(refresh);
        copyRow.add(copy);

        JPanel generateCard = new JPanel(new MigLayout(
                "wrap 2, insets 12, gapx 10, gapy 6",
                "[left][grow,fill]"
        ));

        addSection(generateCard, NSAppUtil.ApiKeysPage.SECTION_KEY.getDisplayName());
        addRow(generateCard, NSAppUtil.ApiKeysPage.LABEL.getDisplayName(), genLabel);
        addRow(generateCard, NSAppUtil.ApiKeysPage.DESCRIPTION.getDisplayName(), genDescription);
        addRow(generateCard, NSAppUtil.ApiKeysPage.GENERATE_KEY.getDisplayName(), copyRow);

        // --- Enter-existing card: the stacked form (2026-10-27), see newAddKeyForm ---
        AddKeyForm in = newAddKeyForm();

        // --- cards (the generate card stays registered for when local keys return) ---
        CardStack cards = new CardStack();
        cards.add(generateCard, "generate");
        cards.add(in.panel, "input");
        cards.show("input");

        String[] actions = {NSAppUtil.ApiKeysPage.ADD_CREATE.getDisplayName(), NSAppUtil.ApiKeysPage.ADD_CANCEL.getDisplayName()};
        boolean generating = false; //generateButton.isSelected();
        // The dialog comes back, with what was typed and the reason, until the answers are
        // complete or the subject cancels: a key with no secret is never handed to the store.
        while (true) {
            int result = JOptionPane.showOptionDialog(this, cards.view(), NSAppUtil.ApiKeysPage.ADD_DIALOG.getDisplayName(),
                    JOptionPane.DEFAULT_OPTION, JOptionPane.PLAIN_MESSAGE, null, actions, actions[0]);
            if (result != 0) return;   // Cancel or dialog closed
            if (generating) break;
            String problem = addKeyProblem(in.label.getText(), new String(in.key.getPassword()),
                    in.appID.getText(), in.domainID.getText());
            if (problem == null) break;
            in.message.error(problem);
        }

        String label = generating ? genLabel.getText() : in.label.getText();
        String description = generating ? genDescription.getText() : in.description.getText();
        String appId = generating ? "" : in.appID.getText().trim();
        String domainId = generating ? "" : in.domainID.getText().trim();
        String key = generating ? genKey.getText() : new String(in.key.getPassword()).trim();
        String provider = generating ? "" : comboText(inProvider);
        String baseURI = generating ? "" : in.baseURI.getText().trim();
        String authScheme = generating ? "" : in.authScheme.getText().trim();
        String headerName = generating ? "" : in.headerName.getText().trim();

        BackgroundTask.runCatching(this, null,
                () -> ctx.session().storeAPIKey(label, description, domainId, appId, key, provider, baseURI, authScheme, headerName, !generating),
                () -> {
                    reloadApiKeys();
                    JOptionPane.showMessageDialog(this, AccountText.KEY_ADDED.getDisplayName());
                });
    }


    /**
     * Why the add dialog's answers cannot become a key, or null when they can: the API key
     * itself first (blank or spaces only is no key), then the label, then the scope pair.
     */
    static String addKeyProblem(String label, String key, String appID, String domainID) {
        if (key == null || key.isBlank()) return AccountText.KEY_NO_KEY.getDisplayName();
        if (label == null || label.isBlank()) return AccountText.KEY_NO_LABEL.getDisplayName();
        boolean app = appID != null && !appID.isBlank();
        boolean domain = domainID != null && !domainID.isBlank();
        return app != domain ? AccountText.KEY_SCOPE.getDisplayName() : null;
    }

    /** The add dialog's form and its fields (one object so the dialog and the render harness share it). */
    private static final class AddKeyForm {
        final JPanel panel;
        final InlineMessage message = GUIUtil.applyProp(new InlineMessage(), NSAppUtil.ApiKeysPage.ADD_MESSAGE);
        final JTextField label = GUIUtil.applyProp(textField(""), NSAppUtil.ApiKeysPage.LABEL_FIELD);
        final JTextField description = GUIUtil.applyProp(textField(""), NSAppUtil.ApiKeysPage.DESCRIPTION_FIELD);
        final JPasswordField key = GUIUtil.applyProp(new JPasswordField(28), NSAppUtil.ApiKeysPage.KEY_FIELD);
        final JTextField appID = GUIUtil.applyProp(textField(""), NSAppUtil.ApiKeysPage.APP_ID_FIELD);
        final JTextField domainID = GUIUtil.applyProp(textField(""), NSAppUtil.ApiKeysPage.DOMAIN_ID_FIELD);
        final JTextField baseURI = GUIUtil.applyProp(textField(""), NSAppUtil.ApiKeysPage.BASE_URL_FIELD);
        final JTextField authScheme = GUIUtil.applyProp(textField(""), NSAppUtil.ApiKeysPage.AUTH_SCHEME_FIELD);
        final JTextField headerName = GUIUtil.applyProp(textField(""), NSAppUtil.ApiKeysPage.HEADER_NAME_FIELD);

        AddKeyForm(JComboBox<String> provider) {
            FormPanel form = new FormPanel();
            form.row(title(NSAppUtil.ApiKeysPage.ADD_TITLE), "growx");
            form.row(blockNote(NSAppUtil.ApiKeysPage.ADD_NOTE), "growx, wmin 0");
            form.row(PanelBuilder.sectionHeader(NSAppUtil.ApiKeysPage.SECTION_KEY.getDisplayName()), "growx, gaptop 10");
            form.requiredField(NSAppUtil.ApiKeysPage.LABEL.getDisplayName(), label);
            form.field(NSAppUtil.ApiKeysPage.DESCRIPTION.getDisplayName(), description);
            form.requiredField(NSAppUtil.ApiKeysPage.KEY.getDisplayName(), PanelBuilder.passwordField(key));
            form.row(PanelBuilder.sectionHeader(NSAppUtil.ApiKeysPage.SECTION_SCOPE.getDisplayName()), "growx, gaptop 10");
            form.field(NSAppUtil.ApiKeysPage.APP_ID.getDisplayName(), appID);
            form.field(NSAppUtil.ApiKeysPage.DOMAIN_ID.getDisplayName(), domainID, NSAppUtil.ApiKeysPage.DOMAIN_ID.getDescription());
            form.row(PanelBuilder.sectionHeader(NSAppUtil.ApiKeysPage.SECTION_ENDPOINT.getDisplayName()), "growx, gaptop 10");
            form.field(NSAppUtil.ApiKeysPage.PROVIDER.getDisplayName(), provider, NSAppUtil.ApiKeysPage.PROVIDER.getDescription());
            form.field(NSAppUtil.ApiKeysPage.BASE_URL.getDisplayName(), baseURI);
            panel = new JPanel(new MigLayout("insets 12", "[480!]")); // the note's wrap width
            panel.setOpaque(false);
            panel.add(form, "growx, wrap");
            panel.add(message, "growx, wmin 0");
        }
    }

    private AddKeyForm newAddKeyForm() {
        inProvider.setEditable(true);
        inProvider.setSelectedItem(null);
        if (inProvider.getEditor().getEditorComponent() instanceof JTextField providerEditor) {
            GUIUtil.applyProp(providerEditor, NSAppUtil.ApiKeysPage.PROVIDER_FIELD);
        }
        return new AddKeyForm(inProvider);
    }

    // ============================ Change password ============================

    /** The change-password card of the Profile page (the stacked form since 2026-10-27; Back returns to the profile card). */
    private JPanel buildChangePassword() {
        JButton submit = UITokens.primary(GUIUtil.applyProp(new JButton(IconUtil.svgIcon("io/xlogistx/gui/icons/save.svg", 16, Color.WHITE)), NSAppUtil.PasswordEditor.SUBMIT));
        submit.addActionListener(_ -> onChangePassword(submit));

        FormPanel form = new FormPanel();
        form.requiredField(NSAppUtil.PasswordEditor.CURRENT.getDisplayName(), PanelBuilder.passwordField(GUIUtil.applyProp(currentPwd, NSAppUtil.PasswordEditor.CURRENT_FIELD)));
        form.requiredField(NSAppUtil.PasswordEditor.NEW.getDisplayName(), PanelBuilder.passwordField(GUIUtil.applyProp(newPwd, NSAppUtil.PasswordEditor.NEW_FIELD)));
        form.requiredField(NSAppUtil.PasswordEditor.CONFIRM.getDisplayName(), PanelBuilder.passwordField(GUIUtil.applyProp(confirmPwd, NSAppUtil.PasswordEditor.CONFIRM_FIELD)),
                NSAppUtil.PasswordEditor.CONFIRM.getDescription());

        JPanel detail = PanelBuilder.detail(NSAppUtil.PasswordEditor.EDITOR.getDisplayName(),
                () -> profileCards.show("profile"),
                panel -> {
                    panel.add(blockNote(NSAppUtil.PasswordEditor.NOTE), "growx, wmin 0");
                    panel.add(form, "growx, wmin 0");
                    panel.add(submit, "gaptop 12");
                });
        detail.setName(NSAppUtil.PasswordEditor.EDITOR.getName());
        return detail;
    }

    private void onChangePassword(JButton submit) {
        char[] cur = currentPwd.getPassword();
        char[] next = newPwd.getPassword();

        if (!Arrays.equals(next, confirmPwd.getPassword())) {
            JOptionPane.showMessageDialog(this, AccountText.PASSWORD_MISMATCH.getDisplayName(), NSAppUtil.PasswordEditor.ERROR_DIALOG.getDisplayName(), JOptionPane.ERROR_MESSAGE);
            return;
        }

        BackgroundTask.runCatching(this, submit,
                () -> ctx.session().changePassword(cur, next),
                () -> {
                    JOptionPane.showMessageDialog(this, AccountText.PASSWORD_CHANGED.getDisplayName());
                    currentPwd.setText("");
                    newPwd.setText("");
                    confirmPwd.setText("");
                    profileCards.show("profile");
                    passwordSection.refresh();
                });
    }

    // ============================ Edit API key ============================

    private JPanel buildEditAPIKey() {

        // save api key button
        JButton submit = GUIUtil.applyProp(new JButton(IconUtil.svgIcon("io/xlogistx/gui/icons/save.svg", 16, Color.WHITE)), NSAppUtil.ApiKeysPage.SAVE);

        rotateKey.addActionListener(_ -> onRotateAPIKey(rotateKey));

        // copy api key button
        JButton copyKey = GUIUtil.applyProp(GUIUtil.iconButton(new IconUtil.CopyIcon(16)), NSAppUtil.ApiKeysPage.COPY_KEY);
        submit.addActionListener(_ -> onEditAPIDetails(submit));
        copyKey.addActionListener(_ -> {
            if (selectedKey != null && selectedKey.getAPIKey() != null) {
                GUIUtil.copyToClipboard(selectedKey.getAPIKey(), SECRET_CLIPBOARD_MILLIS);
                copyKey.setToolTipText(COPIED_TIP);
            }
        });

        // Toggle: masking is currently on when isKeyShown is false, so flip it.
        showKey.addActionListener(_ -> setKeyMasked(isKeyShown));

        editKeySecret.setEditable(false);
        keyAppID.setEditable(true);
        keyDomainID.setEditable(true);
        keyProvider.setEditable(true);
        keyURI.setEditable(true);

        // the secret with its Copy and Show buttons on one line (the rotate button stays out, see CLAUDE.md)
        JPanel keyView = new JPanel(new MigLayout("insets 0, gapx 4", "[grow,fill][][]"));
        keyView.setOpaque(false);
        keyView.add(editKeySecret);
        keyView.add(copyKey);
        keyView.add(showKey);

        // the stacked form since 2026-10-27, with the add dialog's sections
        UITokens.primary(submit);
        FormPanel form = new FormPanel();
        form.row(PanelBuilder.sectionHeader(NSAppUtil.ApiKeysPage.SECTION_KEY.getDisplayName()), "growx");
        form.requiredField(NSAppUtil.ApiKeysPage.LABEL.getDisplayName(), GUIUtil.applyProp(editKeyLabel, NSAppUtil.ApiKeysPage.LABEL_EDIT_FIELD));
        form.field(NSAppUtil.ApiKeysPage.DESCRIPTION.getDisplayName(), GUIUtil.applyProp(editKeyDescription, NSAppUtil.ApiKeysPage.DESCRIPTION_EDIT_FIELD));
        form.requiredField(NSAppUtil.ApiKeysPage.EDIT_KEY.getDisplayName(), GUIUtil.applyProp(keyView, NSAppUtil.ApiKeysPage.EDIT_KEY), NSAppUtil.ApiKeysPage.EDIT_KEY.getDescription());
        form.row(PanelBuilder.sectionHeader(NSAppUtil.ApiKeysPage.SECTION_SCOPE.getDisplayName()), "growx, gaptop 10");
        form.field(NSAppUtil.ApiKeysPage.APP_ID.getDisplayName(), GUIUtil.applyProp(keyAppID, NSAppUtil.ApiKeysPage.APP_ID_EDIT_FIELD));
        form.field(NSAppUtil.ApiKeysPage.DOMAIN_ID.getDisplayName(), GUIUtil.applyProp(keyDomainID, NSAppUtil.ApiKeysPage.DOMAIN_ID_EDIT_FIELD), NSAppUtil.ApiKeysPage.DOMAIN_ID.getDescription());
        form.row(PanelBuilder.sectionHeader(NSAppUtil.ApiKeysPage.SECTION_ENDPOINT.getDisplayName()), "growx, gaptop 10");
        form.field(NSAppUtil.ApiKeysPage.PROVIDER.getDisplayName(), GUIUtil.applyProp(keyProvider, NSAppUtil.ApiKeysPage.PROVIDER), NSAppUtil.ApiKeysPage.PROVIDER.getDescription());
        form.field(NSAppUtil.ApiKeysPage.BASE_URL.getDisplayName(), GUIUtil.applyProp(keyURI, NSAppUtil.ApiKeysPage.BASE_URL_EDIT_FIELD));

        JButton deleteKey = GUIUtil.applyProp(new JButton(new IconUtil.DeleteIcon(16)), NSAppUtil.ApiKeysPage.DELETE);
        deleteKey.addActionListener(_ -> onDeleteAPIKey(selectedKey));
        JPanel actions = new JPanel(new MigLayout("insets 0, gapx 8"));
        actions.setOpaque(false);
        actions.add(submit);
        actions.add(deleteKey);

        JPanel detail = PanelBuilder.detail(NSAppUtil.ApiKeysPage.EDITOR.getDisplayName(),
                () -> showKeyDetail(selectedKeyRow()),
                panel -> {
                    panel.add(form, "growx, wmin 0");
                    panel.add(actions, "gaptop 12");
                }
        );
        detail.setName(NSAppUtil.ApiKeysPage.EDITOR.getName());
        return detail;
    }

    private void onEditAPIKey(SubjectAPIKey key) {
        selectedKey = key;

        // External (third-party) keys aren't issued by us, so they can't be rotated.
        boolean external = ctx.session().isExternalKey(key);
        rotateKey.setEnabled(!external);
        rotateKey.setToolTipText(external ? NSAppUtil.ApiKeysPage.ROTATE_EXTERNAL.getDescription() : NSAppUtil.ApiKeysPage.ROTATE.getDescription());

        editKeySecret.setText(key.getAPIKey());
        editKeySecret.setCaretPosition(0);
        setKeyMasked(true);   // every key opens hidden, regardless of the previous selection
        editKeyLabel.setText(key.getName());
        editKeyDescription.setText(key.getDescription());

        if (external) {
            // a vendor's domain/app lives on the key's property bag (Session.APIKeyInfo)
            keyAppID.setText(Objects.requireNonNullElse(ctx.session().vendorAppOf(key), ""));
            keyDomainID.setText(Objects.requireNonNullElse(ctx.session().vendorDomainOf(key), ""));
        } else if (key.getAppID() != null) {
            keyAppID.setText(key.getAppID().getAppID());
            keyDomainID.setText(key.getAppID().getDomainID());
        } else {
            keyAppID.setText("");
            keyDomainID.setText("");
        }

        String provider = ctx.session().providerOf(key);
        String baseUrl = ctx.session().baseUrlOf(key);
        String scheme = ctx.session().authTypeOf(key);
        String header = ctx.session().headerNameOf(key);
        keyProvider.setSelectedItem(provider);
        keyURI.setText(baseUrl == null ? "" : baseUrl);
        authScheme.setText(scheme == null ? "" : scheme);
        headerName.setText(header == null ? "" : header);

        credentialCards.show("editAPI");
    }

    private static String comboText(JComboBox<String> combo) {
        Object value = combo.isEditable() && combo.getEditor() != null
                ? combo.getEditor().getItem()
                : combo.getSelectedItem();
        return Objects.toString(value, "").trim();
    }

    private void setKeyMasked(boolean masked) {
        editKeySecret.setEchoChar(masked ? defaultEcho : (char) 0);
        showKey.setIcon(masked ? new IconUtil.VisibleIcon(16) : new IconUtil.InvisibleIcon(16));
        showKey.setToolTipText(masked ? NSAppUtil.ApiKeysPage.SHOW_KEY.getDescription() : NSAppUtil.ApiKeysPage.HIDE_KEY.getDescription());
        isKeyShown = !masked;
    }

    private void onEditAPIDetails(JButton submit) {
        String label = editKeyLabel.getText().trim();
        String description = editKeyDescription.getText().trim();

        if (label.isBlank()) {
            JOptionPane.showMessageDialog(this,
                    AccountText.KEY_NO_LABEL.getDisplayName(),
                    NSAppUtil.ApiKeysPage.MISSING_DIALOG.getDisplayName(), JOptionPane.WARNING_MESSAGE);
            return;
        }

        String appID = keyAppID.getText().trim();
        String domainID = keyDomainID.getText().trim();
        if (appID.isBlank() != domainID.isBlank()) {
            JOptionPane.showMessageDialog(this,
                    AccountText.KEY_SCOPE.getDisplayName(),
                    NSAppUtil.ApiKeysPage.MISSING_DIALOG.getDisplayName(), JOptionPane.WARNING_MESSAGE);
            return;
        }
        String provider = comboText(keyProvider);
        String uri = keyURI.getText();
        String scheme = authScheme.getText();
        String header = headerName.getText();

        BackgroundTask.runCatching(this, submit,
                () -> ctx.session().changeAPIDetails(selectedKey, label, description, domainID, appID,
                        provider, uri, scheme, header),
                () -> {
                    JOptionPane.showMessageDialog(this, AccountText.KEY_UPDATED.getDisplayName());
                    selectedKey = null;
                    editKeySecret.setText("");
                    editKeyLabel.setText("");
                    editKeyDescription.setText("");
                    keyAppID.setText("");
                    keyDomainID.setText("");
                    keyProvider.setSelectedItem(null);
                    keyURI.setText("");
                    authScheme.setText("");
                    headerName.setText("");
                    reloadApiKeys();
                });
    }

    private void onRotateAPIKey(JButton src) {
        if (selectedKey == null) return;
        int ok = JOptionPane.showConfirmDialog(this,
                AccountText.KEY_ROTATE_QUESTION.getDisplayName(),
                NSAppUtil.ApiKeysPage.ROTATE_DIALOG.getDisplayName(), JOptionPane.OK_CANCEL_OPTION, JOptionPane.WARNING_MESSAGE);
        if (ok != JOptionPane.OK_OPTION) return;

        BackgroundTask.runCatching(this, src,
                () -> ctx.session().rotateAPIKey(selectedKey),
                () -> {
                    // rotate mutates selectedKey in place; re-populate so the new secret shows.
                    onEditAPIKey(selectedKey);
                    reloadApiKeys();
                    JOptionPane.showMessageDialog(this, AccountText.KEY_ROTATED.getDisplayName());
                });
    }

    private void onDeleteAPIKey(SubjectAPIKey key) {
        if (key == null) return;
        int ok = JOptionPane.showConfirmDialog(this,
                deleteConfirm(key.getName(), AccountText.NOUN_API_KEY.getDisplayName()),
                NSAppUtil.ApiKeysPage.DELETE_DIALOG.getDisplayName(), JOptionPane.OK_CANCEL_OPTION, JOptionPane.WARNING_MESSAGE);
        if (ok != JOptionPane.OK_OPTION) return;

        BackgroundTask.runCatching(this, null,
                () -> ctx.session().deleteAPIKey(key),
                () -> {
                    if (selectedKey == key) {
                        selectedKey = null;
                        editKeySecret.setText("");
                    }
                    apiKeyTable.clearSelection();
                    reloadApiKeys();
                    JOptionPane.showMessageDialog(this, AccountText.KEY_DELETED.getDisplayName());
                });
    }
}
