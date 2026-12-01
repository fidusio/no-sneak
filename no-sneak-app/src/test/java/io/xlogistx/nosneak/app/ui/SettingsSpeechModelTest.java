package io.xlogistx.nosneak.app.ui;

import com.formdev.flatlaf.FlatLaf;
import com.sun.net.httpserver.HttpServer;
import io.xlogistx.gui.WrapLabel;
import io.xlogistx.nosneak.ai.assistant.SpeechInput;
import io.xlogistx.nosneak.app.NSAppUtil;
import io.xlogistx.nosneak.app.NoSneakMain;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;

import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.net.InetSocketAddress;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The speech rows of the Settings page's Assistant block (2026-11-27): the Speech model list
 * offers the models that can be downloaded and says which are on disk, a downloaded one is used
 * the moment it is picked, one that is not changes nothing until Download has fetched it into
 * the models folder, a file of the subject's is an entry of its own, and the Language box stores
 * its choice and tells the engine. The catalog here points at a local server. The rows are
 * absent where the platform has no speech engine. With {@code -Drender.dir} the block is painted
 * in each theme; the OS preferences are never written here.
 */
@Timeout(60)
class SettingsSpeechModelTest {

    private static final SpeechInput.SessionFactory NO_ENGINE = (model, language, listener) -> {
        throw new io.xlogistx.s2t.S2TException("no engine in this test");
    };

    private static SpeechInput speech(Path dir, boolean supported) {
        return new SpeechInput(dir.resolve("models"), () -> supported, NO_ENGINE);
    }

    @Test
    void theListOffersTheModelsAndDownloadFetchesThePickedOne(@TempDir Path dir) throws Exception {
        byte[] body = new byte[2 << 20];
        AtomicInteger hits = new AtomicInteger();
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/m/", exchange -> {
            hits.incrementAndGet();
            exchange.sendResponseHeaders(200, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        server.start();
        try {
            String base = "http://127.0.0.1:" + server.getAddress().getPort() + "/m/";
            Path models = dir.resolve("models");
            Files.createDirectories(models);
            Files.write(models.resolve("ggml-have.bin"), new byte[1 << 20]);   // already downloaded
            Files.write(models.resolve("my-own.bin"), new byte[]{1});          // put there by hand
            SpeechInput speech = new SpeechInput(models, () -> true, NO_ENGINE, List.of(
                    new SpeechInput.Model("ggml-have.bin", base + "ggml-have.bin", 142, false),
                    new SpeechInput.Model("ggml-want.bin", base + "ggml-want.bin", 75, true)));
            List<String> stored = new ArrayList<>();
            JPanel block = onEDT(() -> SubjectPanel.assistantBlock(40, _ -> {}, speech, null, stored::add));
            JComboBox<SubjectPanel.SpeechChoice> list = find(block, SubjectPanel.SPEECH_MODEL);
            JButton download = find(block, SubjectPanel.SPEECH_DOWNLOAD);
            WrapLabel status = find(block, SubjectPanel.SPEECH_STATUS);
            assertNotNull(list);
            assertNotNull(download);

            // None, the two offered models, the file found in the folder
            assertEquals(4, list.getItemCount());
            assertEquals(NSAppUtil.SettingsPage.SPEECH_CHOICE_NONE.getDisplayName(), list.getItemAt(0).label());
            assertEquals("ggml-have.bin · English only · downloaded", list.getItemAt(1).label());
            assertEquals("ggml-want.bin · multilingual · 75 MB, not downloaded", list.getItemAt(2).label());
            assertEquals("my-own.bin · in the models folder", list.getItemAt(3).label());
            assertEquals(0, list.getSelectedIndex(), "nothing stored: None");
            assertFalse(download.isEnabled(), "nothing to download for None");
            assertTrue(status.getText().contains(NSAppUtil.SettingsPage.SPEECH_NONE.getDisplayName()), status.getText());

            // a downloaded model is used the moment it is picked
            onEDT(() -> {
                list.setSelectedIndex(1);
                return null;
            });
            await(() -> models.resolve("ggml-have.bin").equals(speech.model()), "the picked model is in use");
            await(() -> stored.equals(List.of(base + "ggml-have.bin")), "and stored");
            await(() -> status.getText().contains(NSAppUtil.SettingsPage.SPEECH_READY.getDisplayName() + " ggml-have.bin (1 MB)"), "the status says so");
            assertEquals(0, hits.get(), "nothing was fetched for it");

            // one that is not downloaded changes nothing until Download
            onEDT(() -> {
                list.setSelectedIndex(2);
                return null;
            });
            assertTrue(onEDT(download::isEnabled));
            assertTrue(status.getText().contains(NSAppUtil.SettingsPage.SPEECH_MISSING.getDisplayName()), status.getText());
            assertEquals(models.resolve("ggml-have.bin"), speech.model(), "the model in use is still the old one");
            assertEquals(1, stored.size());

            onEDT(() -> {
                download.doClick(0);
                return null;
            });
            await(() -> models.resolve("ggml-want.bin").equals(speech.model()), "downloaded and in use");
            assertEquals(1, hits.get());
            assertEquals(body.length, Files.size(models.resolve("ggml-want.bin")), "in the models folder");
            await(() -> stored.equals(List.of(base + "ggml-have.bin", base + "ggml-want.bin")), "the downloaded model is stored");
            await(() -> list.getSelectedIndex() == 2 && list.getItemAt(2).label().equals("ggml-want.bin · multilingual · downloaded"), "the list says downloaded");
            assertFalse(onEDT(download::isEnabled), "nothing left to download for it");

            // a file found in the folder is picked like any downloaded model
            onEDT(() -> {
                list.setSelectedIndex(3);
                return null;
            });
            await(() -> models.resolve("my-own.bin").equals(speech.model()), "the folder's file is in use");

            // None unsets the model
            onEDT(() -> {
                list.setSelectedIndex(0);
                return null;
            });
            await(() -> speech.model() == null && "".equals(stored.getLast()), "no model, and that is stored");
        } finally {
            server.stop(0);
        }
    }

    @Test
    void aStoredModelIsSelectedAndAFileOfTheSubjectsIsAnEntry(@TempDir Path dir) throws Exception {
        Path mine = Files.write(dir.resolve("my model.bin"), new byte[]{1});
        SpeechInput speech = speech(dir, true);
        speech.use(mine.toString());
        JPanel block = onEDT(() -> SubjectPanel.assistantBlock(40, _ -> {}, speech, mine.toString(), _ -> {}));
        JComboBox<SubjectPanel.SpeechChoice> list = find(block, SubjectPanel.SPEECH_MODEL);
        assertEquals(1 + SpeechInput.CATALOG.size() + 1, list.getItemCount(), "None, the four offered, the subject's file");
        assertEquals("my model.bin · your file", ((SubjectPanel.SpeechChoice) list.getSelectedItem()).label());
        assertTrue(SettingsSpeechModelTest.<WrapLabel>find(block, SubjectPanel.SPEECH_STATUS).getText()
                .contains(NSAppUtil.SettingsPage.SPEECH_READY.getDisplayName()));

        // the four the maintainer named, none on disk in a fresh folder
        List<String> names = new ArrayList<>();
        for (int i = 1; i <= 4; i++) names.add(list.getItemAt(i).label());
        assertEquals(List.of(
                "ggml-base.en.bin · English only · 142 MB, not downloaded",
                "ggml-tiny.bin · multilingual · 75 MB, not downloaded",
                "ggml-base.bin · multilingual · 142 MB, not downloaded",
                "ggml-small.bin · multilingual · 466 MB, not downloaded"), names);
        for (SpeechInput.Model m : SpeechInput.CATALOG)
            assertEquals("https://huggingface.co/ggerganov/whisper.cpp/resolve/main/" + m.name(), m.url());

        // a stored catalog model that is not on disk: selected, and the status says to download it
        String url = SpeechInput.CATALOG.get(2).url();
        JPanel pending = onEDT(() -> SubjectPanel.assistantBlock(40, _ -> {}, speech(dir, true), url, _ -> {}));
        JComboBox<SubjectPanel.SpeechChoice> pendingList = find(pending, SubjectPanel.SPEECH_MODEL);
        assertEquals(3, pendingList.getSelectedIndex());
        assertTrue(SettingsSpeechModelTest.<JButton>find(pending, SubjectPanel.SPEECH_DOWNLOAD).isEnabled());
        assertTrue(SettingsSpeechModelTest.<WrapLabel>find(pending, SubjectPanel.SPEECH_STATUS).getText()
                .contains(NSAppUtil.SettingsPage.SPEECH_MISSING.getDisplayName()));
    }

    @Test
    void theDownloadLineShowsProgressForAFileOfAnySize() {
        String head = NSAppUtil.SettingsPage.SPEECH_DOWNLOADING.getDisplayName() + " ";
        // under a megabyte: whole megabytes said "0 of 0 MB" from start to end
        assertEquals(head + "0% of 500 KB", SubjectPanel.speechDownloadText(0, 512_000));
        assertEquals(head + "50% of 500 KB", SubjectPanel.speechDownloadText(256_000, 512_000));
        assertEquals(head + "100% of 500 KB", SubjectPanel.speechDownloadText(512_000, 512_000));
        assertEquals(head + "100% of 900 B", SubjectPanel.speechDownloadText(900, 900));
        // a model: the percentage moves, the size is in megabytes
        assertEquals(head + "37% of 141 MB", SubjectPanel.speechDownloadText(55_000_000L, 148_000_000L));
        assertEquals(head + "99% of 141 MB", SubjectPanel.speechDownloadText(147_999_999L, 148_000_000L));
        // no size announced: what arrived so far, in its own unit
        assertEquals(head + "300 B", SubjectPanel.speechDownloadText(300, -1));
        assertEquals(head + "200 KB", SubjectPanel.speechDownloadText(204_800, -1));
        assertEquals(head + "12 MB", SubjectPanel.speechDownloadText(12L << 20, 0));
    }

    @Test
    void theRowsAreAbsentWithoutAnEngine(@TempDir Path dir) throws Exception {
        JPanel off = onEDT(() -> SubjectPanel.assistantBlock(40, _ -> {}, speech(dir, false), null, _ -> {}));
        assertNull(find(off, SubjectPanel.SPEECH_MODEL), "no engine: no speech rows at all");
        assertNull(find(off, SubjectPanel.SPEECH_DOWNLOAD));
        assertNull(find(off, SubjectPanel.SPEECH_LANGUAGE));
        assertNull(find(off, SubjectPanel.SPEECH_STATUS));
        assertNull(find(off, NSAppUtil.SettingsPage.SPEECH_NOTE.getName()), "nor their note");
        assertNotNull(find(off, SubjectPanel.REPLY_TIMEOUT), "the reply timeout is still there");
        assertNull(find(onEDT(() -> SubjectPanel.assistantBlock(40, _ -> {})), SubjectPanel.SPEECH_MODEL),
                "the two-argument block has no speech rows");
    }

    @Test
    void theLanguageIsEnglishByDefaultAndAutoIsStoredAndHandedToTheEngine(@TempDir Path dir) throws Exception {
        SpeechInput speech = speech(dir, true);
        List<String> stored = new ArrayList<>();
        JPanel block = onEDT(() -> SubjectPanel.assistantBlock(40, _ -> {}, speech, null, _ -> {}, "en", stored::add));
        JComboBox<String> languages = find(block, SubjectPanel.SPEECH_LANGUAGE);
        assertNotNull(languages);
        assertEquals(2, languages.getItemCount(), "English and Auto");
        assertEquals(NSAppUtil.SettingsPage.SPEECH_LANGUAGE_ENGLISH.getDisplayName(), languages.getSelectedItem(), "English is the default");
        assertEquals("en", speech.language());

        onEDT(() -> {
            languages.setSelectedIndex(1);
            return null;
        });
        assertEquals(List.of("auto"), stored);
        await(() -> "auto".equals(speech.language()), "the engine is told");

        onEDT(() -> {
            languages.setSelectedIndex(0);
            return null;
        });
        assertEquals(List.of("auto", "en"), stored);
        await(() -> "en".equals(speech.language()), "and back");

        JPanel onAuto = onEDT(() -> SubjectPanel.assistantBlock(40, _ -> {}, speech(dir, true), null, _ -> {}, "auto", _ -> {}));
        assertEquals(NSAppUtil.SettingsPage.SPEECH_LANGUAGE_AUTO.getDisplayName(),
                SettingsSpeechModelTest.<JComboBox<String>>find(onAuto, SubjectPanel.SPEECH_LANGUAGE).getSelectedItem(), "a stored Auto is shown");
    }

    @Test
    void renders(@TempDir Path dir) throws Exception {
        String out = System.getProperty("render.dir", System.getenv("RENDER_DIR"));
        if (out == null) return;
        FlatLaf.registerCustomDefaultsSource("themes");
        Path models = dir.resolve("models");
        Files.createDirectories(models);
        Path file = Files.write(models.resolve("ggml-base.en.bin"), new byte[5 << 20]);
        for (NSAppUtil.Theme theme : NSAppUtil.Theme.values()) {
            onEDT(() -> {
                NoSneakMain.installLookAndFeel(theme);
                SpeechInput speech = speech(dir, true);
                String source = SpeechInput.CATALOG.getFirst().url();
                speech.use(source);
                assertEquals(file, speech.model());
                JPanel c = SubjectPanel.assistantBlock(40, _ -> {}, speech, source, _ -> {});
                c.setSize(620, 10);
                layoutAll(c);
                c.setSize(620, c.getPreferredSize().height + 24);
                layoutAll(c);
                layoutAll(c);
                BufferedImage img = new BufferedImage(c.getWidth(), c.getHeight(), BufferedImage.TYPE_INT_RGB);
                Graphics2D g = img.createGraphics();
                g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                g.setColor(UIManager.getColor("Panel.background"));
                g.fillRect(0, 0, img.getWidth(), img.getHeight());
                c.paint(g);
                g.dispose();
                ImageIO.write(img, "png", new File(out, "settings-speech-" + theme.name().toLowerCase() + ".png"));
                return null;
            });
        }
    }

    private static void layoutAll(Component c) {
        c.invalidate();
        if (c instanceof Container k) {
            for (Component child : k.getComponents()) layoutAll(child);
            k.doLayout();
            for (Component child : k.getComponents()) layoutAll(child);
        }
    }

    private static void await(Callable<Boolean> condition, String what) throws Exception {
        long deadline = System.currentTimeMillis() + 15_000;
        while (System.currentTimeMillis() < deadline) {
            if (Boolean.TRUE.equals(onEDT(condition))) return;
            Thread.sleep(20);
        }
        fail("timed out: " + what);
    }

    @SuppressWarnings("unchecked")
    private static <T extends Component> T find(Container root, String name) {
        for (Component c : root.getComponents()) {
            if (name.equals(c.getName())) return (T) c;
            if (c instanceof Container k) {
                T hit = find(k, name);
                if (hit != null) return hit;
            }
        }
        return null;
    }

    private static <T> T onEDT(Callable<T> work) throws Exception {
        AtomicReference<T> out = new AtomicReference<>();
        AtomicReference<Exception> failure = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            try {
                out.set(work.call());
            } catch (Exception e) {
                failure.set(e);
            }
        });
        if (failure.get() != null) throw failure.get();
        return out.get();
    }
}
