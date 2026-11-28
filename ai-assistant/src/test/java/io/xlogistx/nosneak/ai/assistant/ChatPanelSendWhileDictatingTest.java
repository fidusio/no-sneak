package io.xlogistx.nosneak.ai.assistant;

import io.xlogistx.api.ai.AIAPI;
import io.xlogistx.nosneak.ai.AIModelCatalog;
import io.xlogistx.nosneak.ai.AIProvider;
import io.xlogistx.nosneak.ai.assistant.panels.ChatPanel;
import io.xlogistx.nosneak.ai.model.AIChat;
import io.xlogistx.nosneak.ai.model.AIRequest;
import io.xlogistx.nosneak.ai.model.AIResponse;
import io.xlogistx.s2t.SpeechToText;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;
import org.zoxweb.server.io.UByteArrayInputStream;
import org.zoxweb.shared.security.APIKey;
import org.zoxweb.shared.task.ConsumerCallback;
import org.zoxweb.shared.util.NVGenericMap;

import javax.swing.*;
import java.awt.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Send while the microphone is listening (2026-11-27; the maintainer: "if I click send and it is
 * recording, you stop recording, you transcribe, and you do the send automatically"): one click
 * stops the utterance, puts its text in the prompt and sends. A real {@link ChatPanel}, a fake
 * microphone and engine, and a provider that records what reaches it.
 */
@Timeout(60)
public class ChatPanelSendWhileDictatingTest {

    /** Records every request it is asked to send; never answers. */
    private static final class RecordingProvider implements AIProvider {
        final List<String> sent = new CopyOnWriteArrayList<>();

        public String getID() { return "p"; }
        public String getName() { return "p"; }
        public String getDescription() { return null; }

        public AIModelCatalog getModelCatalog() {
            return new AIModelCatalog() {
                public String[] models() { return new String[]{"m"}; }
                public String[] refresh() { return models(); }
                public Instant lastSynced() { return Instant.EPOCH; }
            };
        }

        public void setAPIKey(APIKey<String> key) { }
        public APIKey<String> getAPIKey() { return null; }
        public void setHTTPAPICaller(AIAPI caller) { }
        public AIAPI getHTTPAPICaller() { return null; }
        public AIResponse send(AIRequest req, String skill) { throw new UnsupportedOperationException(); }
        public void asyncSend(AIRequest req, String skill, ConsumerCallback<NVGenericMap> cb) { sent.add(req.getContent()); }
        public void asyncImageSend(AIRequest req, String skill, ConsumerCallback<NVGenericMap> cb, UByteArrayInputStream... images) { sent.add(req.getContent()); }
    }

    private record Rig(ChatPanel panel, RecordingProvider provider, SpeechInput speech, JButton mic, JButton send, JTextArea composer) { }

    private static Rig rig(Path dir, String says) throws Exception {
        SpeechInput speech = SpeechInputTest.fake(dir, true, says);
        speech.use(Files.write(dir.resolve("m.bin"), new byte[]{1}).toString());
        RecordingProvider provider = new RecordingProvider();
        ChatPanel panel = onEDT(() -> {
            AssistantContextTest.MemoryRepository repo = new AssistantContextTest.MemoryRepository();
            AssistantContext ctx = new AssistantContext(null, repo);
            ctx.setSpeech(speech);
            ctx.getProviders().put("p", provider);
            ChatPanel p = new ChatPanel(ctx);
            AIChat chat = repo.saveChat(new AIChat("posture"));
            chat.setProvider("p");
            chat.setModel("m");
            ctx.setCurrentChat(chat);
            return p;
        });
        return new Rig(panel, provider, speech,
                onEDT(() -> find(panel, JButton.class, ChatPanel.MIC)),
                onEDT(() -> find(panel, JButton.class, AIAssistantUtil.Composer.SEND.getName())),
                onEDT(() -> find(panel, JTextArea.class, null)));
    }

    @Test
    public void sendStopsTheMicrophoneAndSendsWhatWasSaid(@TempDir Path dir) throws Exception {
        Rig rig = rig(dir, " and port 2022");
        onEDT(() -> {
            rig.panel.setComposerText("scan arcina-gw");
            return null;
        });
        click(rig.mic);
        await(() -> rig.speech.state() == SpeechToText.State.LISTENING, "listening");
        Thread.sleep(150); // let the capture read something: an utterance with no audio is silence

        click(rig.send);
        assertTrue(rig.provider.sent.isEmpty() || rig.provider.sent.getFirst().contains("2022"), "nothing goes before the text has arrived");
        await(() -> !rig.provider.sent.isEmpty(), "the send follows by itself");
        assertEquals(List.of("scan arcina-gw and port 2022"), rig.provider.sent, "typed and said, one message");
        assertEquals(SpeechToText.State.IDLE, rig.speech.state(), "the microphone is off");
        assertEquals("", onEDT(rig.composer::getText), "sent, so the prompt is empty");
        assertTrue(onEDT(rig.mic::getToolTipText).startsWith(AIAssistantUtil.Composer.MIC.getDescription()));
        rig.speech.close();
    }

    @Test
    public void silenceStillSendsWhatWasTyped(@TempDir Path dir) throws Exception {
        Rig rig = rig(dir, "[BLANK_AUDIO]");
        onEDT(() -> {
            rig.panel.setComposerText("grade 10.0.0.12");
            return null;
        });
        click(rig.mic);
        await(() -> rig.speech.state() == SpeechToText.State.LISTENING, "listening");
        click(rig.send);
        await(() -> !rig.provider.sent.isEmpty(), "the send follows");
        assertEquals(List.of("grade 10.0.0.12"), rig.provider.sent);
        rig.speech.close();
    }

    @Test
    public void aResetWhileWaitingSendsNothing(@TempDir Path dir) throws Exception {
        Rig rig = rig(dir, "delete everything");
        click(rig.mic);
        await(() -> rig.speech.state() == SpeechToText.State.LISTENING, "listening");
        onEDT(() -> {
            rig.send.doClick(0);
            rig.panel.reset(); // sign-out right after the click
            return null;
        });
        await(() -> rig.speech.state() == SpeechToText.State.IDLE, "the capture ends");
        Thread.sleep(300);
        assertTrue(rig.provider.sent.isEmpty(), "a discarded utterance is not sent");
        rig.speech.close();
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
