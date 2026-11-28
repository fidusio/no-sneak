package io.xlogistx.nosneak.ai.assistant;

import io.xlogistx.nosneak.ai.assistant.panels.ChatPanel;
import io.xlogistx.nosneak.ai.model.AIChat;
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
import java.util.concurrent.Callable;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The chat's microphone (2026-11-27): shown only where the platform has a speech engine, a click
 * without a model says where to set one, a click with one starts listening (the stop icon), a
 * second click puts what was said into the prompt at the caret, and a reset discards an
 * utterance in flight. A real {@link ChatPanel} over a fake microphone and engine
 * ({@link SpeechInputTest#fake}). With {@code -Drender.dir} the composer is painted in each state.
 */
@Timeout(60)
public class ChatPanelMicTest {

    @Test
    public void theMicrophoneIsOnlyOfferedWhereThereIsAnEngine(@TempDir Path dir) throws Exception {
        assertTrue(mic(panel(SpeechInputTest.fake(dir, true, "x"))).isVisible());
        assertFalse(mic(panel(SpeechInputTest.fake(dir, false, "x"))).isVisible(), "no engine, no microphone");
    }

    @Test
    public void aClickListensAndASecondClickPutsTheTextInThePrompt(@TempDir Path dir) throws Exception {
        SpeechInput speech = SpeechInputTest.fake(dir, true, " and port 2022 [BLANK_AUDIO]");
        ChatPanel panel = panel(speech);
        JButton mic = mic(panel);
        JTextArea composer = onEDT(() -> find(panel, JTextArea.class, null));
        JLabel status = onEDT(() -> find(panel, JLabel.class, AIAssistantUtil.Composer.SPEECH_STATUS.getName()));
        assertNotNull(status);
        assertFalse(status.isVisible(), "nothing to say yet");
        render(panel, "chat-mic-idle.png");

        // no model yet: the click says where to set one and nothing listens
        click(mic);
        assertEquals(AIAssistantUtil.Composer.SPEECH_NO_MODEL.getDisplayName(), onEDT(status::getText));
        assertTrue(onEDT(status::isVisible));
        assertEquals(io.xlogistx.s2t.SpeechToText.State.IDLE, speech.state());

        speech.use(Files.write(dir.resolve("m.bin"), new byte[]{1}).toString());
        onEDT(() -> {
            panel.setComposerText("scan arcina-gw");
            return null;
        });

        click(mic);
        await(() -> AIAssistantUtil.Composer.MIC_STOP.getDescription().equals(mic.getToolTipText()), "the stop icon while listening");
        assertEquals(io.xlogistx.s2t.SpeechToText.State.LISTENING, speech.state());
        assertEquals(AIAssistantUtil.Composer.SPEECH_LISTENING.getDisplayName(), onEDT(status::getText));
        assertTrue(onEDT(mic::isEnabled), "it is the stop button now");
        render(panel, "chat-mic-listening.png");

        click(mic);
        await(() -> composer.getText().contains("2022"), "the text lands in the prompt");
        assertEquals("scan arcina-gw and port 2022", onEDT(composer::getText), "at the caret, a space before it, the marker dropped");
        await(() -> !status.isVisible(), "the status line clears");
        assertEquals(AIAssistantUtil.Composer.MIC.getDescription(), onEDT(mic::getToolTipText));
        assertTrue(onEDT(mic::isEnabled));
        render(panel, "chat-mic-done.png");

        // a reset (sign-out) while listening discards the utterance
        click(mic);
        await(() -> speech.state() == io.xlogistx.s2t.SpeechToText.State.LISTENING, "listening again");
        onEDT(() -> {
            panel.reset();
            return null;
        });
        await(() -> speech.state() == io.xlogistx.s2t.SpeechToText.State.IDLE, "the capture ends");
        Thread.sleep(200);
        assertEquals("", onEDT(composer::getText), "nothing of the discarded utterance arrives");
        speech.close();
    }

    @Test
    public void silenceInsertsNothingAndSaysSo(@TempDir Path dir) throws Exception {
        SpeechInput speech = SpeechInputTest.fake(dir, true, "[BLANK_AUDIO]");
        speech.use(Files.write(dir.resolve("m.bin"), new byte[]{1}).toString());
        ChatPanel panel = panel(speech);
        JButton mic = mic(panel);
        JTextArea composer = onEDT(() -> find(panel, JTextArea.class, null));
        JLabel status = onEDT(() -> find(panel, JLabel.class, AIAssistantUtil.Composer.SPEECH_STATUS.getName()));

        click(mic);
        await(() -> speech.state() == io.xlogistx.s2t.SpeechToText.State.LISTENING, "listening");
        click(mic);
        await(() -> AIAssistantUtil.Composer.SPEECH_NOTHING.getDisplayName().equals(status.getText()), "it says nothing was heard");
        assertEquals("", onEDT(composer::getText));
        speech.close();
    }

    /**
     * With {@code -Drender.dir}: the composer idle and listening under FlatLaf Light and Dark.
     * The host's theme files ({@code themes/}) apply when they are on the classpath, which they
     * are when this class is run with no-sneak-app's test path.
     */
    @Test
    public void rendersUnderTheThemes(@TempDir Path dir) throws Exception {
        if (System.getProperty("render.dir", System.getenv("RENDER_DIR")) == null) return;
        LookAndFeel before = UIManager.getLookAndFeel();
        try {
            com.formdev.flatlaf.fonts.roboto.FlatRobotoFont.install();
            com.formdev.flatlaf.FlatLaf.registerCustomDefaultsSource("themes");
            for (String theme : new String[]{"light", "dark"}) {
                onEDT(() -> {
                    if (theme.equals("light")) com.formdev.flatlaf.FlatLightLaf.setup();
                    else com.formdev.flatlaf.themes.FlatMacDarkLaf.setup();
                    UIManager.put("defaultFont", new Font(com.formdev.flatlaf.fonts.roboto.FlatRobotoFont.FAMILY, Font.PLAIN, 13));
                    return null;
                });
                SpeechInput speech = SpeechInputTest.fake(dir, true, "x");
                speech.use(Files.write(dir.resolve("m-" + theme + ".bin"), new byte[]{1}).toString());
                ChatPanel panel = panel(speech);
                JButton mic = mic(panel);
                onEDT(() -> {
                    panel.setComposerText("scan arcina-gw");
                    return null;
                });
                render(panel, "chat-mic-" + theme + "-idle.png");
                click(mic);
                await(() -> speech.state() == io.xlogistx.s2t.SpeechToText.State.LISTENING
                        && AIAssistantUtil.Composer.MIC_STOP.getDescription().equals(mic.getToolTipText()), "listening");
                render(panel, "chat-mic-" + theme + "-listening.png");
                speech.close();
            }
        } finally {
            onEDT(() -> {
                UIManager.put("defaultFont", null);
                UIManager.setLookAndFeel(before);
                return null;
            });
        }
    }

    private static ChatPanel panel(SpeechInput speech) throws Exception {
        return onEDT(() -> {
            AssistantContextTest.MemoryRepository repo = new AssistantContextTest.MemoryRepository();
            AssistantContext ctx = new AssistantContext(null, repo);
            ctx.setSpeech(speech);
            ChatPanel panel = new ChatPanel(ctx);
            ctx.setCurrentChat(repo.saveChat(new AIChat("posture")));
            return panel;
        });
    }

    private static JButton mic(ChatPanel panel) throws Exception {
        JButton mic = onEDT(() -> find(panel, JButton.class, ChatPanel.MIC));
        assertNotNull(mic, "the input box carries the microphone");
        assertNotNull(mic.getIcon(), "an icon, no text");
        return mic;
    }

    private static void click(JButton b) throws Exception {
        onEDT(() -> {
            b.doClick(0);
            return null;
        });
    }

    private static void await(Callable<Boolean> condition, String what) throws Exception {
        long deadline = System.currentTimeMillis() + 15_000;
        while (System.currentTimeMillis() < deadline) {
            if (Boolean.TRUE.equals(onEDT(condition))) return;
            Thread.sleep(20);
        }
        fail("timed out: " + what);
    }

    private static void render(JComponent c, String file) throws Exception {
        String dir = System.getProperty("render.dir", System.getenv("RENDER_DIR"));
        if (dir == null) return;
        onEDT(() -> {
            c.setSize(900, 420);
            layoutAll(c);
            layoutAll(c);
            BufferedImage img = new BufferedImage(c.getWidth(), c.getHeight(), BufferedImage.TYPE_INT_RGB);
            Graphics2D g = img.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            c.paint(g);
            g.dispose();
            ImageIO.write(img, "png", new File(dir, file));
            return null;
        });
    }

    private static void layoutAll(Component c) {
        c.invalidate();
        if (c instanceof Container k) {
            for (Component child : k.getComponents()) layoutAll(child);
            k.doLayout();
            for (Component child : k.getComponents()) layoutAll(child);
        }
    }

    private static <T extends Component> T find(Component root, Class<T> type, String name) {
        if (type.isInstance(root) && (name == null || name.equals(root.getName())))
            return type.cast(root);
        if (root instanceof Container c) {
            for (Component child : c.getComponents()) {
                T found = find(child, type, name);
                if (found != null) return found;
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
