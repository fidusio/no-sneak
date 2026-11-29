package io.xlogistx.nosneak.ai.assistant;

import com.sun.net.httpserver.HttpServer;
import io.xlogistx.s2t.S2TException;
import io.xlogistx.s2t.SpeechToText;
import io.xlogistx.s2t.SpeechToTextFactory;
import io.xlogistx.s2t.Transcriber;
import io.xlogistx.s2t.Transcript;
import io.xlogistx.s2t.TranscriptListener;
import io.xlogistx.s2t.audio.AudioSource;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

/**
 * {@link SpeechInput} (2026-11-27): where the model comes from (a file used in place, a URL
 * downloaded once into the models folder, a failed download leaving nothing behind) and the
 * listening session, driven with a fake microphone and a fake engine, so it runs on any machine
 * with no audio device, no native library and no model.
 */
@Timeout(30)
public class SpeechInputTest {

    /** A {@link SpeechInput} whose microphone produces silence and whose engine always answers {@code says}. */
    public static SpeechInput fake(Path modelsDir, boolean supported, String says) {
        return new SpeechInput(modelsDir, () -> supported, (model, language, listener) ->
                SpeechToTextFactory.create(new Transcriber() {
                    @Override
                    public String transcribe(float[] samples, int offset, int length) {
                        return says.replace("{language}", language);
                    }

                    @Override
                    public void close() {
                    }
                }, FakeSource::new, listener, Executors.newSingleThreadExecutor(r -> {
                    Thread t = new Thread(r, "fake-s2t");
                    t.setDaemon(true);
                    return t;
                }), 60));
    }

    /** 10 ms of audio per read until closed. */
    private static final class FakeSource implements AudioSource {
        @Override
        public void open() {
        }

        @Override
        public int read(float[] buffer, int offset, int length) {
            try {
                Thread.sleep(2);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return -1;
            }
            int n = Math.min(length, 160);
            for (int i = 0; i < n; i++) buffer[offset + i] = 0.25f;
            return n;
        }

        @Override
        public void close() {
        }
    }

    @Test
    public void theEnginesMarkersAreDroppedFromTheText() {
        assertEquals("", SpeechInput.clean("[BLANK_AUDIO]"));
        assertEquals("", SpeechInput.clean(null));
        assertEquals("Scan the gateway.", SpeechInput.clean("  Scan the  gateway. [MUSIC] "));
        assertEquals("Check port 22", SpeechInput.clean("(wind blowing) Check port 22"));
        assertEquals("grade [10.0.0.1]", SpeechInput.clean("grade [10.0.0.1]"), "only letter-only markers go");
    }

    @Test
    public void aSourceIsAFileOrAURL(@TempDir Path dir) {
        SpeechInput speech = fake(dir, true, "x");
        assertTrue(SpeechInput.isURL("HTTPS://host/m.bin"));
        assertTrue(SpeechInput.isURL(" http://host/m.bin"));
        assertFalse(SpeechInput.isURL("D:/models/m.bin"));
        assertFalse(SpeechInput.isURL(null));
        assertEquals("ggml-base.en.bin", SpeechInput.fileNameOf("https://host/a/b/ggml-base.en.bin?download=true"));
        assertEquals("speech-model.bin", SpeechInput.fileNameOf("https://host/"));
        assertEquals("a_b.bin", SpeechInput.fileNameOf("https://host/a%20b.bin"));
        assertEquals(dir.resolve("m.bin"), speech.localFile("https://host/x/m.bin"), "a URL lives in the models folder");
        assertEquals(Path.of("D:/models/m.bin"), speech.localFile(" D:/models/m.bin "), "a file is used where it is");
        assertNull(speech.localFile("  "));
    }

    @Test
    public void aFileIsUsedInPlaceAndAMissingOneIsRefused(@TempDir Path dir) throws Exception {
        SpeechInput speech = fake(dir.resolve("models"), true, "x");
        Path file = Files.write(dir.resolve("my.bin"), new byte[]{1, 2, 3});

        assertEquals(file, speech.prepare(file.toString(), null));
        assertEquals(file, speech.model());
        assertEquals(file.toString(), speech.source());
        assertFalse(Files.exists(dir.resolve("models")), "nothing is copied");

        IOException refused = assertThrows(IOException.class, () -> speech.prepare(dir.resolve("gone.bin").toString(), null));
        assertTrue(refused.getMessage().contains("No such file"), refused.getMessage());
        assertEquals(file, speech.model(), "a refused source leaves the model in use alone");

        assertNull(speech.prepare("  ", null), "blank unsets it");
        assertNull(speech.model());
        assertFalse(speech.use(dir.resolve("gone.bin").toString()), "at start-up a missing file is simply not in use");
        assertTrue(speech.use(file.toString()));
    }

    @Test
    public void aURLIsDownloadedOnceIntoTheModelsFolder(@TempDir Path dir) throws Exception {
        byte[] body = new byte[200_000];
        for (int i = 0; i < body.length; i++) body[i] = (byte) i;
        AtomicInteger hits = new AtomicInteger();
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/models/tiny.bin", exchange -> {
            hits.incrementAndGet();
            exchange.sendResponseHeaders(200, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        server.createContext("/models/none.bin", exchange -> {
            exchange.sendResponseHeaders(404, -1);
            exchange.close();
        });
        server.start();
        try {
            String base = "http://127.0.0.1:" + server.getAddress().getPort() + "/models/";
            Path models = dir.resolve("models");
            SpeechInput speech = fake(models, true, "x");
            AtomicLong last = new AtomicLong(), total = new AtomicLong();

            // a ProgressMonitor hears deltas and the observer keeps the sum; 200 KB is many of
            // OkHTTPCall's 8K chunks, so a monitor fed running sums would end far above the length
            Path model = speech.prepare(base + "tiny.bin", (delta, of) -> {
                last.addAndGet(delta);
                total.set(of);
            });
            assertEquals(models.resolve("tiny.bin"), model);
            assertArrayEquals(body, Files.readAllBytes(model));
            assertEquals(body.length, last.get(), "the progress reaches the end");
            assertEquals(body.length, total.get());
            assertEquals(model, speech.model());

            speech.prepare(base + "tiny.bin", null);
            assertEquals(1, hits.get(), "a model already in the folder is not fetched again");
            assertTrue(fake(models, true, "x").use(base + "tiny.bin"), "and the next start finds it there");

            IOException refused = assertThrows(IOException.class, () -> speech.prepare(base + "none.bin", null));
            assertTrue(refused.getMessage().contains("404"), refused.getMessage());
            assertFalse(Files.exists(models.resolve("none.bin")), "a refused download leaves no model");
            assertFalse(Files.exists(models.resolve("none.bin.part")), "and no partial file");
        } finally {
            server.stop(0);
        }
    }

    @Test
    public void anUtteranceComesBackAsText(@TempDir Path dir) throws Exception {
        Path file = Files.write(dir.resolve("m.bin"), new byte[]{1});
        SpeechInput speech = fake(dir, true, " hello there [BLANK_AUDIO]");
        speech.use(file.toString());
        assertEquals(SpeechToText.State.IDLE, speech.state());

        AtomicReference<String> heard = new AtomicReference<>();
        CountDownLatch done = new CountDownLatch(1);
        speech.start(new TranscriptListener() {
            @Override
            public void onTranscript(Transcript transcript) {
                heard.set(transcript.text());
                done.countDown();
            }

            @Override
            public void onError(S2TException error) {
                heard.set("error: " + error.getMessage());
                done.countDown();
            }
        });
        assertEquals(SpeechToText.State.LISTENING, speech.state());
        Thread.sleep(50);
        speech.stop();
        assertTrue(done.await(10, TimeUnit.SECONDS), "no transcript arrived");
        assertEquals("hello there", SpeechInput.clean(heard.get()));
        speech.close();
        assertEquals(SpeechToText.State.IDLE, speech.state(), "closed: the next start loads again");
    }

    @Test
    public void theLanguageIsEnglishUnlessAutoAndAChangeRebuildsTheSession(@TempDir Path dir) throws Exception {
        assertEquals("en", SpeechInput.normalizeLanguage(null));
        assertEquals("en", SpeechInput.normalizeLanguage("fr"), "only the two options exist");
        assertEquals("auto", SpeechInput.normalizeLanguage(" AUTO "));

        SpeechInput speech = fake(dir, true, "spoken in {language}");
        speech.use(Files.write(dir.resolve("m.bin"), new byte[]{1}).toString());
        assertEquals("en", speech.language(), "English is the default");
        assertEquals("spoken in en", say(speech));

        speech.setLanguage("auto");
        assertEquals("auto", speech.language());
        assertEquals("spoken in auto", say(speech), "the next utterance is on a session built for the new language");
        speech.setLanguage("auto");
        speech.setLanguage("en");
        assertEquals("spoken in en", say(speech));
        speech.close();
    }

    /** One utterance through the session: start, a moment of audio, stop, the text. */
    private static String say(SpeechInput speech) throws Exception {
        AtomicReference<String> heard = new AtomicReference<>();
        CountDownLatch done = new CountDownLatch(1);
        speech.start(new TranscriptListener() {
            @Override
            public void onTranscript(Transcript transcript) {
                heard.set(transcript.text());
                done.countDown();
            }

            @Override
            public void onError(S2TException error) {
                heard.set("error: " + error.getMessage());
                done.countDown();
            }
        });
        Thread.sleep(40);
        speech.stop();
        assertTrue(done.await(10, TimeUnit.SECONDS), "no transcript arrived");
        long deadline = System.currentTimeMillis() + 5_000;
        while (speech.state() != SpeechToText.State.IDLE && System.currentTimeMillis() < deadline) Thread.sleep(5);
        return heard.get();
    }

    @Test
    public void modelsOfAnEarlierFolderAreMovedNotOverwritten(@TempDir Path dir) throws Exception {
        Path old = Files.createDirectories(dir.resolve("old")), now = dir.resolve("store").resolve("speech-models");
        Files.write(old.resolve("ggml-base.en.bin"), new byte[]{1, 2, 3});
        Files.write(old.resolve("ggml-tiny.bin"), new byte[]{4});
        Files.write(old.resolve("notes.txt"), new byte[]{5});
        Files.createDirectories(now);
        Files.write(now.resolve("ggml-tiny.bin"), new byte[]{9, 9});

        assertEquals(1, SpeechInput.adopt(old, now), "the one model the new folder lacks");
        assertArrayEquals(new byte[]{1, 2, 3}, Files.readAllBytes(now.resolve("ggml-base.en.bin")));
        assertFalse(Files.exists(old.resolve("ggml-base.en.bin")), "moved, not copied");
        assertArrayEquals(new byte[]{9, 9}, Files.readAllBytes(now.resolve("ggml-tiny.bin")), "a model already there is left alone");
        assertTrue(Files.exists(old.resolve("ggml-tiny.bin")));
        assertTrue(Files.exists(old.resolve("notes.txt")), "only model files move");
        assertEquals(0, SpeechInput.adopt(dir.resolve("nowhere"), now));
        assertEquals(0, SpeechInput.adopt(old, now), "a second pass moves nothing");

        SpeechInput speech = fake(now, true, "x");
        assertTrue(speech.use(CATALOG_URL), "a stored catalog model resolves to the adopted file");
        assertEquals(now.resolve("ggml-base.en.bin"), speech.model());
    }

    private static final String CATALOG_URL = SpeechInput.CATALOG.getFirst().url();

    @Test
    public void noModelOrNoEngineIsSaidPlainly(@TempDir Path dir) throws Exception {
        TranscriptListener nobody = new TranscriptListener() {
            @Override
            public void onTranscript(Transcript transcript) {
            }

            @Override
            public void onError(S2TException error) {
            }
        };
        S2TException noModel = assertThrows(S2TException.class, () -> fake(dir, true, "x").start(nobody));
        assertTrue(noModel.getMessage().contains("No speech model"), noModel.getMessage());

        SpeechInput elsewhere = fake(dir, false, "x");
        elsewhere.use(Files.write(dir.resolve("m.bin"), new byte[]{1}).toString());
        assertFalse(elsewhere.isSupported());
        S2TException noEngine = assertThrows(S2TException.class, () -> elsewhere.start(nobody));
        assertTrue(noEngine.getMessage().contains("not available"), noEngine.getMessage());
    }
}
