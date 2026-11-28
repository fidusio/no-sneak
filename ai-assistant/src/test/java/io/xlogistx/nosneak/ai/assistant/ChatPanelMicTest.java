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
        assertTrue(onEDT(mic::getToolTipText).startsWith(AIAssistantUtil.Composer.MIC.getDescription()));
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
                    UIManager.put("defaultFont", com.formdev.flatlaf.util.FontUtils.getCompositeFont(com.formdev.flatlaf.fonts.roboto.FlatRobotoFont.FAMILY, Font.PLAIN, 13));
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

    /**
     * Auto language (2026-11-27; the maintainer: "if the text is in Arabic, you should be able
     * to display it inside the prompt area"): what the engine returns in Arabic lands in the
     * prompt unchanged and the prompt's font can draw it. With {@code -Drender.dir} the prompt
     * and a sent bubble are painted under the app's light theme.
     */
    @Test
    public void arabicIsShownInThePrompt(@TempDir Path dir) throws Exception {
        String arabic = "افحص المنفذ 2022 على البوابة";
        boolean render = System.getProperty("render.dir", System.getenv("RENDER_DIR")) != null;
        LookAndFeel before = UIManager.getLookAndFeel();
        try {
            if (render) {
                com.formdev.flatlaf.fonts.roboto.FlatRobotoFont.install();
                com.formdev.flatlaf.FlatLaf.registerCustomDefaultsSource("themes");
                onEDT(() -> {
                    com.formdev.flatlaf.FlatLightLaf.setup();
                    UIManager.put("defaultFont", com.formdev.flatlaf.util.FontUtils.getCompositeFont(com.formdev.flatlaf.fonts.roboto.FlatRobotoFont.FAMILY, Font.PLAIN, 13));
                    return null;
                });
            }
            SpeechInput speech = SpeechInputTest.fake(dir, true, " " + arabic + " ");
            speech.use(Files.write(dir.resolve("m.bin"), new byte[]{1}).toString());
            ChatPanel panel = panel(speech);
            JButton mic = mic(panel);
            JTextArea composer = onEDT(() -> find(panel, JTextArea.class, null));
            click(mic);
            await(() -> speech.state() == io.xlogistx.s2t.SpeechToText.State.LISTENING, "listening");
            Thread.sleep(150);
            click(mic);
            await(() -> !composer.getText().isEmpty(), "the text lands in the prompt");
            assertEquals(arabic, onEDT(composer::getText), "the Arabic text, as the engine gave it");
            render(panel, "chat-mic-arabic.png");
            if (render) assertEquals(-1, (int) onEDT(() -> composer.getFont().canDisplayUpTo(arabic)), "under the app's font the prompt can draw it");
            if (render) {
                JComponent bubble = onEDT(() -> AssistantUtil.chatBubble(arabic, true, null, null, null));
                onEDT(() -> {
                    bubble.setSize(420, 90);
                    return null;
                });
                render(bubble, "chat-bubble-arabic.png");
            }
            speech.close();
        } finally {
            onEDT(() -> {
                UIManager.put("defaultFont", null);
                UIManager.setLookAndFeel(before);
                return null;
            });
        }
    }

    /**
     * A change made in Settings reaches the chat (2026-11-27; the maintainer: "make sure it gets
     * updated inside the chat window … not keep stale the old one"): the page holds the
     * application's one engine, so the next utterance is in the new language and the
     * microphone's tooltip names it; and a change made while the chat is listening ends that
     * utterance instead of leaving the microphone on an engine that is gone.
     */
    @Test
    public void aLanguageChangedInSettingsIsTheOneTheChatUses(@TempDir Path dir) throws Exception {
        SpeechInput speech = SpeechInputTest.fake(dir, true, "said in {language}");
        speech.use(Files.write(dir.resolve("m.bin"), new byte[]{1}).toString());
        ChatPanel panel = panel(speech);
        JButton mic = mic(panel);
        JTextArea composer = onEDT(() -> find(panel, JTextArea.class, null));
        assertTrue(onEDT(mic::getToolTipText).endsWith(AIAssistantUtil.Composer.MIC_LANGUAGE_ENGLISH.getDisplayName()));

        dictate(speech, mic);
        await(() -> composer.getText().equals("said in en"), "English first");

        speech.setLanguage("auto"); // what the Settings page's Language box does
        assertTrue(onEDT(mic::getToolTipText).endsWith(AIAssistantUtil.Composer.MIC_LANGUAGE_AUTO.getDisplayName()), "the tooltip follows");
        onEDT(() -> {
            composer.setText("");
            return null;
        });
        dictate(speech, mic);
        await(() -> composer.getText().equals("said in auto"), "the next utterance is in the new language");

        // changed while listening: the utterance ends, the microphone is itself again and works
        onEDT(() -> {
            composer.setText("");
            return null;
        });
        click(mic);
        await(() -> speech.state() == io.xlogistx.s2t.SpeechToText.State.LISTENING
                && AIAssistantUtil.Composer.MIC_STOP.getDescription().equals(mic.getToolTipText()), "listening");
        speech.setLanguage("en");
        await(() -> mic.isEnabled() && mic.getToolTipText().startsWith(AIAssistantUtil.Composer.MIC.getDescription()), "the microphone is idle again");
        JLabel status = onEDT(() -> find(panel, JLabel.class, AIAssistantUtil.Composer.SPEECH_STATUS.getName()));
        assertFalse(onEDT(status::isVisible), "no Listening line left behind");
        assertEquals("", onEDT(composer::getText), "nothing of the ended utterance arrives");
        dictate(speech, mic);
        await(() -> composer.getText().equals("said in en"), "and the next one is in English again");
        speech.close();
    }

    /** One utterance: click, a moment of audio, click. */
    private static void dictate(SpeechInput speech, JButton mic) throws Exception {
        click(mic);
        await(() -> speech.state() == io.xlogistx.s2t.SpeechToText.State.LISTENING
                && AIAssistantUtil.Composer.MIC_STOP.getDescription().equals(mic.getToolTipText()), "listening");
        Thread.sleep(150);
        click(mic);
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
