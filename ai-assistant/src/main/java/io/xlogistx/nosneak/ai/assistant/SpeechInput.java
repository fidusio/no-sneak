package io.xlogistx.nosneak.ai.assistant;

import io.xlogistx.s2t.*;
import io.xlogistx.s2t.platform.NativePlatforms;
import org.zoxweb.server.http.OkHTTPCall;
import org.zoxweb.shared.http.HTTPMessageConfig;
import org.zoxweb.shared.http.HTTPMessageConfigInterface;
import org.zoxweb.shared.http.HTTPMethod;
import org.zoxweb.shared.http.HTTPResponseData;
import org.zoxweb.shared.util.ProgressMonitor;

import java.io.IOException;
import java.io.OutputStream;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.BooleanSupplier;
import java.util.stream.Stream;

/**
 * Speech to text for the chat's microphone (2026-11-27; the maintainer: "add like a voice to
 * speech inside the AI chat … initially this is only for Windows", then "inside the setting the
 * user has to point to the model. The model could be URL or a file. If it's a file, you just load
 * it. If it's URL, you download it and put it somewhere where the application is"). Swing-free.
 * <p>
 * The engine is io-xlogistx's {@code xlogistx-s2t} (whisper.cpp, offline: the audio never leaves
 * the machine). This class adds what an application needs around it: whether the platform has a
 * native library at all ({@link #isSupported()}, asked of the module, so a platform built later
 * needs no change here), where the model comes from ({@link #prepare}: a file is used in place, a
 * URL is downloaded once into {@link #modelsDir()}), and one listening session created on the
 * first {@link #start} and kept, since loading the model takes a second or more.
 * <p>
 * {@link #prepare}, {@link #start} and {@link #close} block (a download, the model load, a
 * running transcription): call them off the event thread. Listener callbacks arrive on the
 * module's threads, never the event thread.
 */
public class SpeechInput implements AutoCloseable {

    /** Builds the listening session over a model file and a language; the seam tests use for a fake microphone and engine. */
    public interface SessionFactory {
        SpeechToText create(Path model, String language, TranscriptListener listener) throws S2TException;
    }

    /** English: the default, and what an English-only model ({@code .en}) speaks anyway. */
    public static final String LANGUAGE_ENGLISH = "en";
    /** The engine detects the language of each utterance; useful with a multilingual model. */
    public static final String LANGUAGE_AUTO = "auto";

    /**
     * A model the application knows where to fetch (2026-11-27; the maintainer gave the four
     * URLs: "use those options to download these models, and once they're downloaded you put
     * them in a specific directory and the user can select them").
     *
     * @param megabytes the download's size, as whisper.cpp states it
     */
    public record Model(String name, String url, int megabytes, boolean multilingual) {
    }

    private static final String WHISPER_CPP = "https://huggingface.co/ggerganov/whisper.cpp/resolve/main/";
    /** whisper.cpp's own ggml files; the English-only base model first, the one the microphone was built on. */
    public static final List<Model> CATALOG = List.of(
            new Model("ggml-base.en.bin", WHISPER_CPP + "ggml-base.en.bin", 142, false),
            new Model("ggml-tiny.bin", WHISPER_CPP + "ggml-tiny.bin", 75, true),
            new Model("ggml-base.bin", WHISPER_CPP + "ggml-base.bin", 142, true),
            new Model("ggml-small.bin", WHISPER_CPP + "ggml-small.bin", 466, true));

    private final Path modelsDir;
    private final BooleanSupplier supported;
    private final SessionFactory factory;
    private final List<Model> catalog;

    private volatile String source;
    private volatile Path model;
    private volatile TranscriptListener current;
    private volatile String language = LANGUAGE_ENGLISH;
    private volatile SpeechToText session;

    /** One listener for the life of the session, forwarding to whoever started the utterance. */
    private final TranscriptListener relay = new TranscriptListener() {
        @Override
        public void onTranscript(Transcript transcript) {
            TranscriptListener l = current;
            if (l != null) l.onTranscript(transcript);
        }

        @Override
        public void onError(S2TException error) {
            TranscriptListener l = current;
            if (l != null) l.onError(error);
        }

        @Override
        public void onStateChange(SpeechToText.State state) {
            TranscriptListener l = current;
            if (l != null) l.onStateChange(state);
        }
    };

    /** The real thing: the module's own platform check, microphone and engine; downloads under {@link #defaultModelsDir()}. */
    public SpeechInput() {
        this(defaultModelsDir(), SpeechInput::platformSupported,
                (model, language, listener) -> SpeechToTextFactory.create(
                        S2TConfig.builder().modelPath(model).language(language).build(), listener));
    }

    /** The real engine with the models kept in a folder of the host's choosing (no-sneak: beside its store). */
    public SpeechInput(Path modelsDir) {
        this(modelsDir, SpeechInput::platformSupported,
                (model, language, listener) -> SpeechToTextFactory.create(
                        S2TConfig.builder().modelPath(model).language(language).build(), listener));
    }

    public SpeechInput(Path modelsDir, BooleanSupplier supported, SessionFactory factory) {
        this(modelsDir, supported, factory, CATALOG);
    }

    /**
     * Moves the model files ({@code .bin}) of one folder into another, leaving alone any name the
     * target already has: how models downloaded into an earlier models folder follow the host to
     * its new one instead of being downloaded again. Best effort; a file that cannot be moved
     * stays where it is.
     *
     * @return how many files were moved
     */
    public static int adopt(Path from, Path to) {
        if (from == null || to == null || !Files.isDirectory(from)) return 0;
        int moved = 0;
        try (Stream<Path> files = Files.list(from)) {
            List<Path> models = files.filter(f -> Files.isRegularFile(f)
                    && f.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".bin")).toList();
            if (models.isEmpty()) return 0;
            Files.createDirectories(to);
            for (Path model : models) {
                Path target = to.resolve(model.getFileName());
                if (Files.exists(target)) continue;
                try {
                    Files.move(model, target);
                    moved++;
                } catch (IOException e) {
                    // stays where it is; the list will offer it for download again
                }
            }
        } catch (IOException e) {
            // an unreadable folder has nothing to adopt
        }
        return moved;
    }

    /** @param catalog the models offered for download; a test points it at a local server */
    public SpeechInput(Path modelsDir, BooleanSupplier supported, SessionFactory factory, List<Model> catalog) {
        this.modelsDir = modelsDir;
        this.supported = supported;
        this.factory = factory;
        this.catalog = List.copyOf(catalog);
    }

    /** The models offered for download. */
    public List<Model> catalog() {
        return catalog;
    }

    /** Whether a catalog model has been downloaded into {@link #modelsDir()}. */
    public boolean isDownloaded(Model model) {
        return Files.isRegularFile(modelsDir.resolve(model.name()));
    }

    /** The {@code .bin} files in {@link #modelsDir()}, by name: the downloaded models, and any put there by hand. */
    public List<Path> modelFiles() {
        List<Path> out = new ArrayList<>();
        if (!Files.isDirectory(modelsDir)) return out;
        try (Stream<Path> files = Files.list(modelsDir)) {
            files.filter(f -> Files.isRegularFile(f) && f.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".bin"))
                    .sorted().forEach(out::add);
        } catch (IOException e) {
            // an unreadable folder lists nothing
        }
        return out;
    }

    /** {@code ~/.xlogistx/s2t/models}, beside the directory the module unpacks its native libraries into. */
    public static Path defaultModelsDir() {
        return Path.of(System.getProperty("user.home", "."), ".xlogistx", "s2t", "models");
    }

    private static boolean platformSupported() {
        try {
            return NativePlatforms.current() != null;
        } catch (S2TException | RuntimeException e) {
            return false;
        }
    }

    /** Whether this machine has a speech engine: Windows x86-64 today. The microphone is not offered otherwise. */
    public boolean isSupported() {
        return supported.getAsBoolean();
    }

    /** Whether the model is in memory: an engine was built and not closed since. Never blocks. */
    public boolean isLoaded() {
        return session != null;
    }

    /** Where a model given as a URL is kept. */
    public Path modelsDir() {
        return modelsDir;
    }

    /** The model as the subject gave it (a file path or a URL), or null. */
    public String source() {
        return source;
    }

    /** The model file in use, or null when none is set or it is not on disk. */
    public Path model() {
        return model;
    }

    /** {@link #LANGUAGE_ENGLISH} or {@link #LANGUAGE_AUTO}. */
    public String language() {
        return language;
    }

    /**
     * The language utterances are transcribed in (2026-11-27; the maintainer: "add two options,
     * auto and English … English is the default one"): {@link #LANGUAGE_AUTO} lets the engine
     * detect it, anything else is English. A change drops the session, since the language is
     * fixed when the engine is built; the next {@link #start} builds it again. Blocks while a
     * transcription runs.
     */
    public synchronized void setLanguage(String language) {
        String next = normalizeLanguage(language);
        if (next.equals(this.language)) return;
        this.language = next;
        closeSession();
    }

    public static String normalizeLanguage(String language) {
        return language != null && LANGUAGE_AUTO.equalsIgnoreCase(language.trim()) ? LANGUAGE_AUTO : LANGUAGE_ENGLISH;
    }

    public static boolean isURL(String source) {
        if (source == null) return false;
        String s = source.trim().toLowerCase(Locale.ROOT);
        return s.startsWith("http://") || s.startsWith("https://");
    }

    /** The file name a URL is stored under: its last path segment, reduced to letters, digits, dot, dash and underscore. */
    public static String fileNameOf(String url) {
        String path;
        try {
            path = URI.create(url.trim()).getPath();
        } catch (IllegalArgumentException e) {
            path = null;
        }
        String name = path == null ? "" : path.substring(path.lastIndexOf('/') + 1);
        name = name.replaceAll("[^A-Za-z0-9._-]", "_");
        return name.isBlank() || name.chars().allMatch(c -> c == '.' || c == '_') ? "speech-model.bin" : name;
    }

    /** The local file a source stands for, present or not: the path itself, or a URL's place under {@link #modelsDir()}. Null for a blank or unusable source. */
    public Path localFile(String source) {
        if (source == null || source.isBlank()) return null;
        if (isURL(source)) return modelsDir.resolve(fileNameOf(source));
        try {
            return Path.of(source.trim());
        } catch (InvalidPathException e) {
            return null;
        }
    }

    /**
     * Takes the source as it stands, without downloading: the start-up path. The model is in use
     * when its file is on disk, else unset until {@link #prepare} fetches it.
     *
     * @return true when a model file is now in use
     */
    public synchronized boolean use(String source) {
        this.source = source == null || source.isBlank() ? null : source.trim();
        Path file = localFile(this.source);
        Path next = file != null && Files.isRegularFile(file) ? file : null;
        if (next == null || !next.equals(model)) closeSession();
        model = next;
        return model != null;
    }

    /**
     * Makes the source usable: a file must exist and is used in place; a URL is downloaded into
     * {@link #modelsDir()} unless a file of its name is already there. A blank source unsets the
     * model. Blocking.
     *
     * @param progress hears a download as zoxweb's {@link ProgressMonitor} defines it and
     *                 {@code OkHTTPCall} reports it: the bytes written so far (a running sum, not
     *                 a delta, so the observer adds nothing up) and the download's size, -1
     *                 when the server did not say; may be null
     * @return the model file, or null for a blank source
     * @throws IOException a missing file, a refused or failed download
     */
    public Path prepare(String source, ProgressMonitor<Long> progress) throws IOException {
        if (source == null || source.isBlank()) {
            use(null);
            return null;
        }
        Path file = localFile(source);
        if (file == null) throw new IOException("Not a file path or a URL: " + source.trim());
        if (isURL(source)) {
            if (!Files.isRegularFile(file)) download(URI.create(source.trim()), file, progress);
        } else if (!Files.isRegularFile(file)) {
            throw new IOException("No such file: " + file);
        }
        use(source);
        return model;
    }

    /**
     * A plain GET of the URL, streamed into {@code target} through a {@code .part} file, so a
     * broken download never reads as a model. The call is zoxweb's {@code OkHTTPCall} over an
     * {@code HTTPMessageConfigInterface} (2026-11-29; the maintainer: "OkHTTPCall can take an
     * external output stream to write the result to … and it also can take a progress monitor. I
     * want you to use this inside the speech download"): the {@code .part} file is the message's
     * output stream, so the body goes to disk as it arrives and the largest model, close to half a
     * gigabyte, is never held in memory, and the caller's monitor is the message's progress
     * monitor. The call picks zoxweb's shared client for a checked connection (redirects
     * followed, SSL checks on, 60 s to connect and per read), so no client is built or shut down
     * here.
     */
    static void download(URI uri, Path target, ProgressMonitor<Long> progress) throws IOException {
        Files.createDirectories(target.getParent());
        Path part = target.resolveSibling(target.getFileName() + ".part");
        //OkHttpClient client = OkHTTPCall.createOkHttpBuilder(null, true, null, 60, true, 0, 0).build();
        try {
            // the size the server announced, as the call reports it (-1 when it did not)
            AtomicLong announced = new AtomicLong(-1);
            HTTPResponseData response;
            try (OutputStream out = Files.newOutputStream(part)) {
                HTTPMessageConfigInterface get = HTTPMessageConfig.createAndInit(uri.toString(), null, HTTPMethod.GET);
                // a refusal comes back as a response, to be worded here
                get.setHTTPErrorAsException(false);
                get.setOutputStream(out, false).setProgressMonitor((current, total) -> {
                    announced.set(total);
                    if (progress != null) progress.update(current, total);
                });
                response = OkHTTPCall.send(get);
            }
            if (response == null) throw new IOException("Nothing was downloaded from " + uri);
            if (response.getStatus() != 200)
                throw new IOException("The server answered " + response.getStatus() + " for " + uri);
            long done = Files.size(part);
            if (done == 0) throw new IOException("The download from " + uri + " was empty");
            if (announced.get() >= 0 && done != announced.get())
                throw new IOException("The download from " + uri + " stopped at " + done + " of " + announced.get() + " bytes");
            Files.move(part, target, StandardCopyOption.REPLACE_EXISTING);
        } catch (javax.net.ssl.SSLException e) {
            // the certificate check is never relaxed; say what to do instead of the raw PKIX text
            throw new IOException("The certificate of " + uri.getHost() + " is not trusted by this application, so nothing"
                    + " was downloaded. Download the file with a browser and pick it with Choose file.", e);
        } catch (IllegalArgumentException e) {
            throw new IOException("Not a usable URL: " + uri, e);
        } finally {
            Files.deleteIfExists(part);
//            client.dispatcher().executorService().shutdown();
//            client.connectionPool().evictAll();
        }
    }

    /**
     * Opens the microphone and starts collecting an utterance; the first call also loads the
     * model, which blocks for a second or more. {@code listener} hears this utterance's state
     * changes, text and errors.
     *
     * @throws S2TException no model set, an unusable model, no microphone
     */
    public synchronized void start(TranscriptListener listener) throws S2TException {
        if (!isSupported()) throw new S2TException("Speech to text is not available on this system");
        Path file = model;
        if (file == null) throw new S2TException("No speech model is set");
        if (session == null) session = factory.create(file, language, relay);
        current = listener;
        session.start();
    }

    /** Ends the utterance and hands it to the engine; the text arrives on the listener. Nothing unless listening. */
    public synchronized void stop() {
        if (session != null) session.stop();
    }

    /** Ends the utterance and discards it. Nothing unless listening. */
    public synchronized void cancel() {
        if (session != null) session.cancel();
    }

    public synchronized SpeechToText.State state() {
        return session == null ? SpeechToText.State.IDLE : session.state();
    }

    /** Drops the session and the loaded model; the next {@link #start} loads it again. */
    @Override
    public synchronized void close() {
        closeSession();
    }

    private void closeSession() {
        SpeechToText s = session;
        TranscriptListener listening = current;
        session = null;
        current = null;
        if (s != null) {
            try {
                s.close();
            } catch (RuntimeException ignored) {
                // closing is best effort: the session is gone either way
            }
            // whoever started an utterance on that session is told it is over (a model or a
            // language changed in Settings while the chat was listening), or its microphone
            // would stay on a session that no longer exists
            if (listening != null) {
                try {
                    listening.onStateChange(SpeechToText.State.CLOSED);
                } catch (RuntimeException ignored) {
                    // a faulty listener must not stop the change
                }
            }
        }
    }

    /**
     * The engine's raw text made fit for a prompt: its markers for silence and noise
     * ({@code [BLANK_AUDIO]}, {@code [MUSIC]}, {@code (wind blowing)}) dropped, white space
     * collapsed. Empty when nothing was said.
     */
    public static String clean(String text) {
        if (text == null) return "";
        return text.replaceAll("\\[[A-Za-z_ ]+]|\\([a-z ]+\\)", " ").replaceAll("\\s+", " ").trim();
    }
}
