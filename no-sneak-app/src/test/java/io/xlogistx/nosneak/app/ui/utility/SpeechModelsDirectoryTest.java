package io.xlogistx.nosneak.app.ui.utility;

import io.xlogistx.nosneak.ai.assistant.SpeechInput;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The speech models live beside the store (2026-11-28; the maintainer: "they should be
 * downloaded where the user selects to put his no-sneak database and file"): the application's
 * speech engine keeps its models in the {@code speech-models} folder of the store's directory,
 * and a model downloaded into the earlier folder is moved there. Temporary folders only: the
 * real ones are never named here.
 */
class SpeechModelsDirectoryTest {

    @Test
    void theModelsFolderIsInsideTheStoreDirectoryAndAdoptsTheEarlierOne(@TempDir Path store, @TempDir Path earlier) throws Exception {
        Files.write(earlier.resolve("ggml-base.en.bin"), new byte[]{1, 2, 3});

        SpeechInput speech = AppContext.speechBeside(store.toFile(), earlier);

        assertEquals("speech-models", AppContext.SPEECH_MODELS_DIR);
        assertEquals(store.resolve("speech-models"), speech.modelsDir());
        assertEquals(store.resolve("speech-models").resolve("ggml-tiny.bin"),
                speech.localFile(SpeechInput.CATALOG.get(1).url()), "a download lands there");
        assertTrue(speech.isDownloaded(SpeechInput.CATALOG.getFirst()), "the model downloaded earlier came along");
        assertFalse(Files.exists(earlier.resolve("ggml-base.en.bin")), "moved, not copied");
        assertTrue(speech.use(SpeechInput.CATALOG.getFirst().url()), "and the stored choice still resolves to it");
    }

    @Test
    void anEmptyEarlierFolderCreatesNothing(@TempDir Path store, @TempDir Path earlier) {
        SpeechInput speech = AppContext.speechBeside(store.toFile(), earlier);
        assertEquals(store.resolve("speech-models"), speech.modelsDir());
        assertFalse(Files.exists(store.resolve("speech-models")), "the folder appears with the first download");
    }
}
