package io.xlogistx.nosneak.ai.assistant;

import io.xlogistx.nosneak.ai.assistant.panels.ChatPanel;
import io.xlogistx.nosneak.ai.assistant.panels.HistoryMarker;
import io.xlogistx.nosneak.ai.assistant.panels.HistoryMarkerTest;
import io.xlogistx.nosneak.ai.model.AIChat;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The history marker in the chat (2026-11-27): a flag on every prompt but the first puts it
 * there, a rule in the transcript shows it and its X removes it, <i>Start history here</i> puts
 * it after the last message, <i>Clear history</i> takes off the marker and the tick, and the
 * marker is saved with the chat. A real {@link ChatPanel} on the in-memory repository. With
 * {@code -Drender.dir} the page is painted with a marker under both FlatLaf themes.
 */
@Timeout(60)
public class ChatPanelHistoryMarkerTest {

    @Test
    public void theMarkerIsSetShownAndCleared() throws Exception {
        AssistantContextTest.MemoryRepository repo = new AssistantContextTest.MemoryRepository();
        AssistantContext ctx = new AssistantContext(null, repo);
        ChatPanel panel = onEDT(() -> {
            ChatPanel p = new ChatPanel(ctx);
            ctx.setCurrentChat(repo.saveChat(HistoryMarkerTest.chat(3)));
            return p;
        });
        AIChat chat = ctx.currentChat();
        JCheckBox box = onEDT(() -> find(panel, JCheckBox.class, AIAssistantUtil.ChatPage.SEND_HISTORY.getName()));
        JButton startHere = onEDT(() -> find(panel, JButton.class, AIAssistantUtil.ChatPage.HISTORY_START_HERE.getName()));
        JButton clear = onEDT(() -> find(panel, JButton.class, AIAssistantUtil.ChatPage.HISTORY_CLEAR.getName()));
        assertNotNull(box);
        assertNotNull(startHere);
        assertNotNull(clear);

        // no marker: a flag on the second and third prompt, none on the first, no rule
        assertEquals(2, onEDT(() -> all(panel, AIAssistantUtil.ChatBubble.MARK.getName()).size()), "the first prompt carries no flag");
        assertNull(onEDT(() -> find(panel, JLabel.class, AIAssistantUtil.ChatPage.HISTORY_MARKER.getName())));
        assertEquals(AIAssistantUtil.ChatPage.SEND_HISTORY.getDisplayName(), box.getText());
        assertFalse(box.isSelected());
        assertFalse(clear.isEnabled(), "nothing to clear");

        // the flag of the third prompt: history from message 2 on
        onEDT(() -> {
            ((JButton) all(panel, AIAssistantUtil.ChatBubble.MARK.getName()).get(1)).doClick(0);
            return null;
        });
        assertEquals(2, HistoryMarker.startOf(chat));
        assertTrue(onEDT(box::isSelected), "a marker ticks Send history: it does nothing without it");
        assertEquals(AIAssistantUtil.ChatPage.SEND_HISTORY_FROM_MARKER.getDisplayName(), onEDT(box::getText));
        assertNotNull(onEDT(() -> find(panel, JLabel.class, AIAssistantUtil.ChatPage.HISTORY_MARKER.getName())), "the rule in the transcript");
        assertEquals(1, onEDT(() -> all(panel, AIAssistantUtil.ChatBubble.UNMARK.getName()).size()), "the marked prompt says so");
        assertEquals(1, onEDT(() -> all(panel, AIAssistantUtil.ChatBubble.MARK.getName()).size()));
        await(() -> HistoryMarker.startOf(repo.getChat(chat.getGUID())) == 2, "the marker is on the chat the repository holds");
        assertTrue(onEDT(clear::isEnabled));
        render(panel, "chat-history-marker.png");

        // the X on the rule: from the beginning again; the tick stays
        onEDT(() -> {
            find(panel, JButton.class, AIAssistantUtil.ChatPage.HISTORY_MARKER_REMOVE.getName()).doClick(0);
            return null;
        });
        assertEquals(0, HistoryMarker.startOf(chat));
        assertNull(onEDT(() -> find(panel, JLabel.class, AIAssistantUtil.ChatPage.HISTORY_MARKER.getName())));
        assertEquals(AIAssistantUtil.ChatPage.SEND_HISTORY.getDisplayName(), onEDT(box::getText));
        assertTrue(onEDT(box::isSelected));

        // the marked prompt's own icon takes it off too
        onEDT(() -> {
            ((JButton) all(panel, AIAssistantUtil.ChatBubble.MARK.getName()).get(0)).doClick(0);
            return null;
        });
        assertEquals(1, HistoryMarker.startOf(chat));
        onEDT(() -> {
            find(panel, JButton.class, AIAssistantUtil.ChatBubble.UNMARK.getName()).doClick(0);
            return null;
        });
        assertEquals(0, HistoryMarker.startOf(chat));

        // Start history here: after the last message, so the next prompt goes with nothing before it
        onEDT(() -> {
            startHere.doClick(0);
            return null;
        });
        assertEquals(3, HistoryMarker.startOf(chat));
        assertNotNull(onEDT(() -> find(panel, JLabel.class, AIAssistantUtil.ChatPage.HISTORY_MARKER.getName())), "the rule after the last message");
        assertFalse(onEDT(startHere::isEnabled), "already there");

        // Clear history: the marker and the tick, wherever the marker was
        onEDT(() -> {
            clear.doClick(0);
            return null;
        });
        assertEquals(0, HistoryMarker.startOf(chat));
        assertFalse(onEDT(box::isSelected));
        assertNull(onEDT(() -> find(panel, JLabel.class, AIAssistantUtil.ChatPage.HISTORY_MARKER.getName())));
        assertFalse(onEDT(clear::isEnabled));
        assertEquals(3, chat.getMessages().size(), "no message is deleted");
    }

    /**
     * After a restart (the maintainer, 2026-11-27: "it still shows that the history is coming
     * from 5 or 6 prompts before, but it's not active"): a chat opened with a saved marker has
     * Send history ticked, so the rule is true; unticking the box changes the rule's words, and
     * a chat without a marker opens with the box as it was.
     */
    @Test
    public void aChatOpenedWithASavedMarkerHasItInForce() throws Exception {
        AssistantContextTest.MemoryRepository repo = new AssistantContextTest.MemoryRepository();
        AssistantContext ctx = new AssistantContext(null, repo);
        AIChat marked = HistoryMarkerTest.chat(6);
        HistoryMarker.set(marked, 4);
        AIChat plain = HistoryMarkerTest.chat(2);
        ChatPanel panel = onEDT(() -> {
            ChatPanel p = new ChatPanel(ctx);
            ctx.setCurrentChat(repo.saveChat(plain));
            return p;
        });
        JCheckBox box = onEDT(() -> find(panel, JCheckBox.class, AIAssistantUtil.ChatPage.SEND_HISTORY.getName()));
        assertFalse(onEDT(box::isSelected), "a chat without a marker: the box as it starts, unticked");

        onEDT(() -> {
            ctx.setCurrentChat(repo.saveChat(marked));
            return null;
        });
        assertTrue(onEDT(box::isSelected), "a saved marker is in force when its chat opens");
        assertEquals(AIAssistantUtil.ChatPage.SEND_HISTORY_FROM_MARKER.getDisplayName(), onEDT(box::getText));
        assertNotNull(onEDT(() -> find(panel, JLabel.class, AIAssistantUtil.ChatPage.HISTORY_MARKER.getName())));
        assertNull(onEDT(() -> find(panel, JLabel.class, AIAssistantUtil.ChatPage.HISTORY_MARKER_OFF.getName())));

        // unticked by hand: the marker stays, and the rule says it is not in use
        onEDT(() -> {
            box.doClick(0);
            return null;
        });
        assertFalse(onEDT(box::isSelected));
        assertEquals(4, HistoryMarker.startOf(ctx.currentChat()));
        assertNull(onEDT(() -> find(panel, JLabel.class, AIAssistantUtil.ChatPage.HISTORY_MARKER.getName())));
        assertNotNull(onEDT(() -> find(panel, JLabel.class, AIAssistantUtil.ChatPage.HISTORY_MARKER_OFF.getName())), "the rule does not claim what is not sent");

        onEDT(() -> {
            box.doClick(0);
            return null;
        });
        assertNotNull(onEDT(() -> find(panel, JLabel.class, AIAssistantUtil.ChatPage.HISTORY_MARKER.getName())), "ticked again, in force again");
    }

    @Test
    public void rendersUnderTheThemes() throws Exception {
        if (System.getProperty("render.dir", System.getenv("RENDER_DIR")) == null) return;
        LookAndFeel before = UIManager.getLookAndFeel();
        try {
            com.formdev.flatlaf.fonts.roboto.FlatRobotoFont.install();
            com.formdev.flatlaf.FlatLaf.registerCustomDefaultsSource("themes");
            for (String theme : new String[]{"light", "dark"}) {
                ChatPanel panel = onEDT(() -> {
                    if (theme.equals("light")) com.formdev.flatlaf.FlatLightLaf.setup();
                    else com.formdev.flatlaf.themes.FlatMacDarkLaf.setup();
                    UIManager.put("defaultFont", com.formdev.flatlaf.util.FontUtils.getCompositeFont(com.formdev.flatlaf.fonts.roboto.FlatRobotoFont.FAMILY, Font.PLAIN, 13));
                    AssistantContextTest.MemoryRepository repo = new AssistantContextTest.MemoryRepository();
                    AssistantContext ctx = new AssistantContext(null, repo);
                    ChatPanel p = new ChatPanel(ctx);
                    AIChat chat = HistoryMarkerTest.chat(3);
                    HistoryMarker.set(chat, 2);
                    ctx.setCurrentChat(repo.saveChat(chat));
                    return p;
                });
                render(panel, "chat-history-marker-" + theme + ".png");
            }
        } finally {
            onEDT(() -> {
                UIManager.put("defaultFont", null);
                UIManager.setLookAndFeel(before);
                return null;
            });
        }
    }

    private static List<Component> all(Component root, String name) {
        List<Component> out = new ArrayList<>();
        collect(root, name, out);
        return out;
    }

    private static void collect(Component root, String name, List<Component> out) {
        if (name.equals(root.getName())) out.add(root);
        if (root instanceof Container c) for (Component child : c.getComponents()) collect(child, name, out);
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

    private static void await(Callable<Boolean> condition, String what) throws Exception {
        long deadline = System.currentTimeMillis() + 15_000;
        while (System.currentTimeMillis() < deadline) {
            if (Boolean.TRUE.equals(condition.call())) return;
            Thread.sleep(20);
        }
        fail("timed out: " + what);
    }

    private static void render(JComponent c, String file) throws Exception {
        String dir = System.getProperty("render.dir", System.getenv("RENDER_DIR"));
        if (dir == null) return;
        onEDT(() -> {
            c.setSize(1000, 640);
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
