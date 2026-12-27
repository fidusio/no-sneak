package io.xlogistx.nosneak.app.ui.utility;

import io.xlogistx.gui.UIFontSize;
import io.xlogistx.nosneak.app.NSAppUtil;

import java.io.File;
import java.util.prefs.Preferences;

/**
 * The few settings that live <b>outside</b> the encrypted store, in {@link Preferences} of the
 * OS user (the registry on Windows, {@code ~/.java/.userPrefs} on Linux, the Java prefs plist on
 * macOS). They exist because the setup screen needs them before any vault is open; nothing
 * secret goes here — a vault password is never stored, only directories.
 *
 * <ul>
 *   <li>{@link #storeLocation()} — the installation directory the app last opened, offered on
 *       the setup screen so the subject only types the vault password.</li>
 *   <li>{@link #fileDirectory()} — where the backup / restore choosers last landed.</li>
 *   <li>{@link #aiTimeoutSeconds()} — the assistant's reply timeout (2026-10-31), set on the
 *       Settings page; per installation, like the rest, because a timeout is about this
 *       machine's connection rather than an account.</li>
 *   <li>{@link #statisticsRefreshSeconds()} — how often the Statistics window reads its figures
 *       (2026-12-05), picked in that window.</li>
 *   <li>{@link #theme()} — the look (2026-11-02, the Settings page's Appearance block): Light,
 *       or Dark, installed before the unlock screen and switched live.</li>
 *   <li>{@link #uiFontSize()} — the control text size in points (same day), applied before the
 *       unlock screen and whenever the Appearance block's control moves. Both are about this
 *       screen, not the account, and are needed before any login.</li>
 * </ul>
 *
 * Readers return null when nothing is saved or the saved directory no longer exists; writers
 * ignore null and blank values.
 */
public final class AppPrefs {

    private static final Preferences PREFS = Preferences.userNodeForPackage(AppPrefs.class);
    static final String STORE_LOCATION = "store.location";
    static final String FILE_DIRECTORY = "file.directory";
    private static final String STATISTICS_REFRESH = "statisticsRefreshSeconds";
    static final String AI_TIMEOUT = "ai.timeout.seconds";
    static final String THEME = "ui.theme";
    static final String UI_FONT_SIZE = "ui.font.size";
    static final String SPEECH_MODEL = "ai.speech.model";
    static final String SPEECH_LANGUAGE = "ai.speech.language";
    static final String MAIL_FROM = "mail.from";
    static final String SIDEBAR_WIDTH = "ui.sidebar.width";

    /** The reply timeout's default (180 s since 2026-12-24; it was the http library's own 40 s) and bounds, in seconds; the Settings spinner moves in tens. */
    public static final int AI_TIMEOUT_DEFAULT = 180, AI_TIMEOUT_MIN = 10, AI_TIMEOUT_MAX = 600;
    /** The control text size the app ships with, in points: the Roboto default font {@code NoSneakMain} installs. */
    public static final float UI_FONT_SIZE_DEFAULT = 13f;

    private AppPrefs() {}

    /** The installation directory of the last successful open or create, or null. */
    public static File storeLocation() {
        return existingDirectory(PREFS.get(STORE_LOCATION, null));
    }

    /** Records the installation directory; call only after the store opened. */
    public static void storeLocation(String location) {
        put(STORE_LOCATION, location);
    }

    /** The directory the file choosers last used, or null. */
    public static File fileDirectory() {
        return existingDirectory(PREFS.get(FILE_DIRECTORY, null));
    }

    /** Records the directory of a chosen file (the file's parent when given a file). */
    public static void fileDirectory(File chosen) {
        if (chosen == null) return;
        File dir = chosen.isDirectory() ? chosen : chosen.getAbsoluteFile().getParentFile();
        if (dir != null) put(FILE_DIRECTORY, dir.getAbsolutePath());
    }

    /** Seconds between two readings of the Statistics window (2026-12-05); 1 when nothing is stored. */
    public static int statisticsRefreshSeconds() {
        return Math.max(1, Math.min(60, PREFS.getInt(STATISTICS_REFRESH, 1)));
    }

    /** The width the sidebar was dragged to (2026-12-14), in pixels; 0 when it never was, and the sidebar's own width applies. */
    public static int sidebarWidth() {
        return Math.max(0, PREFS.getInt(SIDEBAR_WIDTH, 0));
    }

    /** Records the sidebar's width, in pixels. */
    public static void sidebarWidth(int pixels) {
        PREFS.putInt(SIDEBAR_WIDTH, Math.max(0, pixels));
    }

    /** Records the Statistics window's refresh rate, in seconds. */
    public static void statisticsRefreshSeconds(int seconds) {
        PREFS.putInt(STATISTICS_REFRESH, Math.max(1, Math.min(60, seconds)));
    }

    /** Seconds the assistant waits for a provider's reply; the default when nothing is stored, always within the bounds. */
    public static int aiTimeoutSeconds() {
        return clampAiTimeout(PREFS.getInt(AI_TIMEOUT, AI_TIMEOUT_DEFAULT));
    }

    /** Records the reply timeout, clamped to the bounds. */
    public static void aiTimeoutSeconds(int seconds) {
        PREFS.putInt(AI_TIMEOUT, clampAiTimeout(seconds));
    }

    public static int clampAiTimeout(int seconds) {
        return Math.max(AI_TIMEOUT_MIN, Math.min(AI_TIMEOUT_MAX, seconds));
    }

    /** The speech model the chat's microphone uses, as the subject gave it (a file path or a URL), or null. */
    public static String speechModel() {
        String source = PREFS.get(SPEECH_MODEL, null);
        return source == null || source.isBlank() ? null : source;
    }

    /** Records the speech model's file path or URL; null or blank forgets it. */
    public static void speechModel(String source) {
        if (source == null || source.isBlank()) PREFS.remove(SPEECH_MODEL);
        else PREFS.put(SPEECH_MODEL, source.trim());
    }

    /** The sender's address the Send by email form last used (2026-12-14), or null. */
    public static String mailFrom() {
        String from = PREFS.get(MAIL_FROM, null);
        return from == null || from.isBlank() ? null : from;
    }

    /** Records the sender's address of a message that was sent; null or blank forgets it. */
    public static void mailFrom(String from) {
        if (from == null || from.isBlank()) PREFS.remove(MAIL_FROM);
        else PREFS.put(MAIL_FROM, from.trim());
    }

    /** The language the chat's microphone transcribes in: {@code en}, the default, or {@code auto}. */
    public static String speechLanguage() {
        return io.xlogistx.nosneak.ai.assistant.SpeechInput.normalizeLanguage(PREFS.get(SPEECH_LANGUAGE, null));
    }

    /** Records the speech language; anything but {@code auto} is English. */
    public static void speechLanguage(String language) {
        PREFS.put(SPEECH_LANGUAGE, io.xlogistx.nosneak.ai.assistant.SpeechInput.normalizeLanguage(language));
    }

    /** The theme to install; {@link NSAppUtil.Theme#LIGHT} when nothing is stored or the stored name is unknown. */
    public static NSAppUtil.Theme theme() {
        return NSAppUtil.Theme.of(PREFS.get(THEME, null));
    }

    /** Records the theme by its name; null is ignored. */
    public static void theme(NSAppUtil.Theme theme) {
        if (theme != null) PREFS.put(THEME, theme.getName());
    }

    /** The control text size in points; the default when nothing is stored, always within {@code UIFontSize}'s bounds. */
    public static float uiFontSize() {
        return clampUiFontSize(PREFS.getFloat(UI_FONT_SIZE, UI_FONT_SIZE_DEFAULT));
    }

    /** Records the text size, clamped to the bounds. */
    public static void uiFontSize(float size) {
        PREFS.putFloat(UI_FONT_SIZE, clampUiFontSize(size));
    }

    /** {@code size} within {@link UIFontSize#MIN}..{@link UIFontSize#MAX}; the default for NaN. */
    public static float clampUiFontSize(float size) {
        return UIFontSize.clamp(Float.isNaN(size) ? UI_FONT_SIZE_DEFAULT : size);
    }

    private static File existingDirectory(String path) {
        if (path == null || path.isBlank()) return null;
        File dir = new File(path);
        return dir.isDirectory() ? dir : null;
    }

    private static void put(String key, String value) {
        if (value == null || value.isBlank()) return;
        PREFS.put(key, value.trim());
    }
}
