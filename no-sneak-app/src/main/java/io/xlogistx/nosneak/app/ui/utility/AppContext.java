package io.xlogistx.nosneak.app.ui.utility;

import io.xlogistx.nosneak.ai.assistant.SpeechInput;
import io.xlogistx.nosneak.app.NSAppUtil;
import io.xlogistx.shiro.ds.ShiroDSDomainSecurityManager;

import java.util.function.Consumer;

/**
 * Per-application service locator. Holds the single shared {@link Session} and
 * {@link Navigator} so screens and the menu bar can reach them without wiring
 * dependencies through every constructor.
 */
public class AppContext {
    private final Session session;
    private Navigator navigator;
    private Consumer<NSAppUtil.Theme> themeSwitcher = _ -> {};
    /**
     * Speech to text for the chat's microphone (2026-11-27), one for the life of the application:
     * the pages are rebuilt on a theme switch, the loaded model is not. Built by
     * {@link #setSpeechModelsDirectory} when the frame knows the store's directory, else on first
     * use with the engine's default folder.
     */
    private SpeechInput speech;
    /** The folder, inside the store's directory, that holds the downloaded speech models. */
    public static final String SPEECH_MODELS_DIR = "speech-models";

    public AppContext(ShiroDSDomainSecurityManager domainSecurityManager) {
        session = new Session(domainSecurityManager);
    }

    /**
     * @return the shared authentication/session state.
     */
    public Session session() {
        return session;
    }

    /** @return the application's speech to text; the frame closes it on exit. */
    public synchronized SpeechInput speech() {
        if (speech == null) speech = new SpeechInput();
        return speech;
    }

    /**
     * Keeps the speech models beside the store (the maintainer, 2026-11-28: "they should be
     * downloaded where the user selects to put his no-sneak database and file"): the folder
     * {@value #SPEECH_MODELS_DIR} in the installation directory. Models already downloaded into
     * the engine's default folder, where the first version put them, are moved in. Called once by
     * the frame when the store opens, before any page asks for {@link #speech()}; later calls
     * and a null directory change nothing.
     */
    public synchronized void setSpeechModelsDirectory(java.io.File storeDirectory) {
        if (speech != null || storeDirectory == null) return;
        speech = speechBeside(storeDirectory, SpeechInput.defaultModelsDir());
    }

    /**
     * The engine whose models folder is {@value #SPEECH_MODELS_DIR} inside {@code storeDirectory},
     * after the models of {@code earlierFolder} were moved into it. Static and taking both
     * folders, so a test never touches the real ones.
     */
    static SpeechInput speechBeside(java.io.File storeDirectory, java.nio.file.Path earlierFolder) {
        java.nio.file.Path models = storeDirectory.toPath().resolve(SPEECH_MODELS_DIR);
        SpeechInput.adopt(earlierFolder, models);
        return new SpeechInput(models);
    }

    /**
     * @return the shared top-level screen navigator.
     */
    /**
     * Runs {@code work} on the Swing event thread: at once when the caller is already on it,
     * queued otherwise. For session listeners that touch components: a login fires its event on
     * the worker thread that ran it, a sign-out and a theme switch fire on the event thread
     * (2026-12-06).
     */
    public static void onEventThread(Runnable work) {
        if (javax.swing.SwingUtilities.isEventDispatchThread()) work.run();
        else javax.swing.SwingUtilities.invokeLater(work);
    }

    public Navigator nav() {
        return navigator;
    }

    /**
     * Registers the navigator. Called once by {@code AppShell} after the
     * CardLayout host exists.
     *
     * @param n the navigator to share
     */
    public void setNavigator(Navigator n) {
        this.navigator = n;
    }

    /**
     * Registers how a theme chosen on the Settings page is applied (2026-11-02): the frame
     * rebuilds the pages on this context, so the shell never needs to know the frame.
     */
    public void setThemeSwitcher(Consumer<NSAppUtil.Theme> switcher) {
        this.themeSwitcher = switcher != null ? switcher : _ -> {};
    }

    /** Applies a theme chosen on the Settings page through the registered switcher. */
    public void switchTheme(NSAppUtil.Theme theme) {
        themeSwitcher.accept(theme);
    }
}
