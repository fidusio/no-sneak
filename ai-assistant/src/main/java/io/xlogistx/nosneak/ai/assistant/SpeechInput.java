package io.xlogistx.nosneak.ai.assistant;

import io.xlogistx.s2t.S2TConfig;
import io.xlogistx.s2t.S2TException;
import io.xlogistx.s2t.SpeechToText;
import io.xlogistx.s2t.SpeechToTextFactory;
import io.xlogistx.s2t.Transcript;
import io.xlogistx.s2t.TranscriptListener;
import io.xlogistx.s2t.platform.NativePlatforms;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.util.Locale;
import java.util.function.BooleanSupplier;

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

    /** Builds the listening session over a model file; the seam tests use for a fake microphone and engine. */
    public interface SessionFactory {
        SpeechToText create(Path model, TranscriptListener listener) throws S2TException;
    }

    /** Download progress: bytes so far and the total, -1 when the server did not say. */
    public interface Progress {
        void update(long done, long total);
    }

    private final Path modelsDir;
    private final BooleanSupplier supported;
    private final SessionFactory factory;

    private volatile String source;
    private volatile Path model;
    private volatile TranscriptListener current;
    private SpeechToText session;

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
                (model, listener) -> SpeechToTextFactory.create(S2TConfig.builder().modelPath(model).build(), listener));
    }

    public SpeechInput(Path modelsDir, BooleanSupplier supported, SessionFactory factory) {
        this.modelsDir = modelsDir;
        this.supported = supported;
        this.factory = factory;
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
     * @return the model file, or null for a blank source
     * @throws IOException a missing file, a refused or failed download
     */
    public Path prepare(String source, Progress progress) throws IOException {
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

    /** Streams the URL into {@code target} through a {@code .part} file, so a broken download never reads as a model. */
    static void download(URI uri, Path target, Progress progress) throws IOException {
        Files.createDirectories(target.getParent());
        Path part = target.resolveSibling(target.getFileName() + ".part");
        HttpClient client = HttpClient.newBuilder()
                .followRedirects(HttpClient.Redirect.NORMAL)
                .connectTimeout(Duration.ofSeconds(20))
                .build();
        try {
            HttpResponse<InputStream> response = client.send(
                    HttpRequest.newBuilder(uri).GET().build(), HttpResponse.BodyHandlers.ofInputStream());
            try (InputStream in = response.body()) {
                if (response.statusCode() != 200)
                    throw new IOException("The server answered " + response.statusCode() + " for " + uri);
                long total = response.headers().firstValueAsLong("Content-Length").orElse(-1);
                long done = 0;
                try (OutputStream out = Files.newOutputStream(part)) {
                    byte[] buffer = new byte[64 * 1024];
                    for (int n; (n = in.read(buffer)) >= 0; ) {
                        out.write(buffer, 0, n);
                        done += n;
                        if (progress != null) progress.update(done, total);
                    }
                }
                if (done == 0) throw new IOException("The download from " + uri + " was empty");
                if (total >= 0 && done != total)
                    throw new IOException("The download from " + uri + " stopped at " + done + " of " + total + " bytes");
            }
            Files.move(part, target, StandardCopyOption.REPLACE_EXISTING);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("The download was interrupted", e);
        } catch (IllegalArgumentException e) {
            throw new IOException("Not a usable URL: " + uri, e);
        } finally {
            Files.deleteIfExists(part);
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
        if (session == null) session = factory.create(file, relay);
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
        session = null;
        current = null;
        if (s != null) {
            try {
                s.close();
            } catch (RuntimeException ignored) {
                // closing is best effort: the session is gone either way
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
