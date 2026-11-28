package io.xlogistx.nosneak.app.ui;

import com.formdev.flatlaf.FlatLaf;
import io.xlogistx.gui.WrapLabel;
import io.xlogistx.nosneak.ai.assistant.SpeechInput;
import io.xlogistx.nosneak.app.NSAppUtil;
import io.xlogistx.nosneak.app.NoSneakMain;
import io.xlogistx.nosneak.app.ui.utility.AppPrefs;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;

import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The speech model rows of the Settings page's Assistant block (2026-11-27): the field starts on
 * the stored source, Apply uses an existing file and stores it, refuses a missing one with the
 * reason and stores nothing, and the rows are absent where the platform has no speech engine.
 * The download path is {@code SpeechInputTest}'s, in ai-assistant. With {@code -Drender.dir}
 * the block is painted in each theme; the OS preferences are never written here.
 */
@Timeout(60)
class SettingsSpeechModelTest {

    private static SpeechInput speech(Path dir, boolean supported) {
        return new SpeechInput(dir.resolve("models"), () -> supported, (model, listener) -> {
            throw new io.xlogistx.s2t.S2TException("no engine in this test");
        });
    }

    @Test
    void applyUsesAFileAndRefusesAMissingOne(@TempDir Path dir) throws Exception {
        Path file = Files.write(dir.resolve("ggml-test.bin"), new byte[3 << 20]);
        SpeechInput speech = speech(dir, true);
        List<String> stored = new ArrayList<>();
        JPanel block = onEDT(() -> SubjectPanel.assistantBlock(AppPrefs.AI_TIMEOUT_DEFAULT, _ -> {}, speech, null, stored::add));
        JTextField field = find(block, SubjectPanel.SPEECH_MODEL);
        JButton apply = find(block, SubjectPanel.SPEECH_APPLY);
        WrapLabel status = find(block, SubjectPanel.SPEECH_STATUS);
        assertNotNull(field);
        assertNotNull(apply);
        assertEquals("", field.getText());
        assertTrue(status.getText().contains(NSAppUtil.SettingsPage.SPEECH_NONE.getDisplayName()), status.getText());

        onEDT(() -> {
            field.setText(dir.resolve("gone.bin").toString());
            apply.doClick(0);
            return null;
        });
        await(() -> status.getText().contains("No such file"), "the reason is on the status line");
        assertTrue(stored.isEmpty(), "a refused source is not stored");
        assertNull(speech.model());
        assertTrue(onEDT(apply::isEnabled), "and the row is usable again");

        onEDT(() -> {
            field.setText(file.toString());
            apply.doClick(0);
            return null;
        });
        await(() -> status.getText().contains(NSAppUtil.SettingsPage.SPEECH_READY.getDisplayName()), "ready");
        assertEquals(List.of(file.toString()), stored);
        assertEquals(file, speech.model());
        assertTrue(status.getText().contains("(3 MB)"), status.getText());
    }

    @Test
    void theRowsStartOnTheStoredSourceAndAreAbsentWithoutAnEngine(@TempDir Path dir) throws Exception {
        Path file = Files.write(dir.resolve("ggml-test.bin"), new byte[]{1});
        SpeechInput speech = speech(dir, true);
        speech.use(file.toString());
        JPanel block = onEDT(() -> SubjectPanel.assistantBlock(40, _ -> {}, speech, file.toString(), _ -> {}));
        assertEquals(file.toString(), SettingsSpeechModelTest.<JTextField>find(block, SubjectPanel.SPEECH_MODEL).getText());
        assertTrue(SettingsSpeechModelTest.<WrapLabel>find(block, SubjectPanel.SPEECH_STATUS).getText()
                .contains(NSAppUtil.SettingsPage.SPEECH_READY.getDisplayName()));

        String url = "https://example.org/models/ggml-base.en.bin";
        JPanel pending = onEDT(() -> SubjectPanel.assistantBlock(40, _ -> {}, speech(dir, true), url, _ -> {}));
        assertTrue(SettingsSpeechModelTest.<WrapLabel>find(pending, SubjectPanel.SPEECH_STATUS).getText()
                .contains(NSAppUtil.SettingsPage.SPEECH_MISSING.getDisplayName()), "a URL not fetched yet");

        JPanel off = onEDT(() -> SubjectPanel.assistantBlock(40, _ -> {}, speech(dir, false), null, _ -> {}));
        assertNull(find(off, SubjectPanel.SPEECH_MODEL), "no engine: no speech rows at all");
        assertNull(find(off, SubjectPanel.SPEECH_APPLY));
        assertNull(find(off, SubjectPanel.SPEECH_STATUS));
        assertNull(find(off, NSAppUtil.SettingsPage.SPEECH_NOTE.getName()), "nor their note");
        assertNotNull(find(off, SubjectPanel.REPLY_TIMEOUT), "the reply timeout is still there");

        assertNull(find(onEDT(() -> SubjectPanel.assistantBlock(40, _ -> {})), SubjectPanel.SPEECH_MODEL),
                "the two-argument block has no speech rows");
    }

    @Test
    void renders(@TempDir Path dir) throws Exception {
        String out = System.getProperty("render.dir", System.getenv("RENDER_DIR"));
        if (out == null) return;
        System.setProperty("java.awt.headless", "true");
        FlatLaf.registerCustomDefaultsSource("themes");
        Path file = Files.write(dir.resolve("ggml-base.en.bin"), new byte[5 << 20]);
        for (NSAppUtil.Theme theme : NSAppUtil.Theme.values()) {
            onEDT(() -> {
                NoSneakMain.installLookAndFeel(theme);
                SpeechInput speech = speech(dir, true);
                speech.use(file.toString());
                JPanel c = SubjectPanel.assistantBlock(40, _ -> {}, speech, file.toString(), _ -> {});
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
