package io.xlogistx.nosneak.ai.assistant;

import io.xlogistx.nosneak.ai.assistant.panels.ChatPanel;
import io.xlogistx.nosneak.ai.assistant.panels.HistoryMarkerTest;
import io.xlogistx.nosneak.ai.model.AIChat;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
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
 * Select messages and Send by email on the chat page (2026-12-14). A real {@link ChatPanel} on
 * the in-memory repository and a recording mailer, so nothing is sent. Without a mailer the
 * chat offers no mail button; with one, the whole chat, the selected messages and one reply are
 * each handed over as a PDF to build, under the chat's title. <i>Select messages</i> puts a box
 * on every prompt; the PDF of a selection holds the selected messages only; <i>Done</i> and a
 * change of chat forget the selection. With {@code -Drender.dir} the page is painted while
 * selecting, under both FlatLaf themes.
 */
@Timeout(120)
public class ChatPanelSelectAndMailTest {

    /** What the chat handed the mailer. */
    private record Handed(String title, Callable<byte[]> pdf) {
    }

    @Test
    public void withoutAMailerTheChatOffersNoMailButton() throws Exception {
        AssistantContextTest.MemoryRepository repo = new AssistantContextTest.MemoryRepository();
        AssistantContext ctx = new AssistantContext(null, repo);
        ChatPanel panel = onEDT(() -> {
            ChatPanel p = new ChatPanel(ctx);
            ctx.setCurrentChat(repo.saveChat(HistoryMarkerTest.chat(2)));
            return p;
        });
        assertFalse(onEDT(() -> find(panel, JButton.class, AIAssistantUtil.ChatPage.CHAT_BY_EMAIL.getName()).isVisible()));
        assertTrue(onEDT(() -> all(panel, AIAssistantUtil.ChatBubble.EMAIL.getName()).isEmpty()), "no mail icon on a reply");
        // the selection still serves the PDF
        onEDT(() -> {
            find(panel, JToggleButton.class, AIAssistantUtil.ChatPage.SELECT_MESSAGES.getName()).doClick(0);
            return null;
        });
        assertEquals(2, onEDT(() -> boxes(panel).size()));
        assertFalse(onEDT(() -> find(panel, JButton.class, AIAssistantUtil.ChatPage.SELECTION_EMAIL.getName()).isVisible()));
        assertTrue(onEDT(() -> find(panel, JButton.class, AIAssistantUtil.ChatPage.SELECTION_PDF.getName()).isVisible()));
    }

    @Test
    public void theChatASelectionAndAReplyAreHandedToTheMailer() throws Exception {
        AssistantContextTest.MemoryRepository repo = new AssistantContextTest.MemoryRepository();
        AssistantContext ctx = new AssistantContext(null, repo);
        List<Handed> handed = new ArrayList<>();
        ctx.setReportMailer((owner, title, pdf) -> handed.add(new Handed(title, pdf)));
        ChatPanel panel = onEDT(() -> {
            ChatPanel p = new ChatPanel(ctx);
            ctx.setCurrentChat(repo.saveChat(HistoryMarkerTest.chat(3)));
            return p;
        });
        JButton chatByEmail = onEDT(() -> find(panel, JButton.class, AIAssistantUtil.ChatPage.CHAT_BY_EMAIL.getName()));
        JToggleButton select = onEDT(() -> find(panel, JToggleButton.class, AIAssistantUtil.ChatPage.SELECT_MESSAGES.getName()));
        JLabel count = onEDT(() -> find(panel, JLabel.class, AIAssistantUtil.ChatPage.SELECTION_COUNT.getName()));
        JButton selectionEmail = onEDT(() -> find(panel, JButton.class, AIAssistantUtil.ChatPage.SELECTION_EMAIL.getName()));
        JButton selectionPDF = onEDT(() -> find(panel, JButton.class, AIAssistantUtil.ChatPage.SELECTION_PDF.getName()));
        assertTrue(onEDT(chatByEmail::isVisible));
        assertFalse(onEDT(() -> count.getParent().isVisible()), "the selection's line shows only while selecting");
        assertTrue(onEDT(() -> boxes(panel).isEmpty()), "no box until Select messages");

        // the whole chat
        onEDT(() -> {
            chatByEmail.doClick(0);
            return null;
        });
        assertEquals(1, handed.size());
        assertEquals("posture", handed.getFirst().title());
        String whole = text(handed.getFirst().pdf().call());
        assertTrue(whole.contains("q1") && whole.contains("a1") && whole.contains("q3") && whole.contains("a3"), whole);

        // one reply, from its bubble
        assertEquals(3, onEDT(() -> all(panel, AIAssistantUtil.ChatBubble.EMAIL.getName()).size()), "a mail icon on every reply");
        onEDT(() -> {
            ((JButton) all(panel, AIAssistantUtil.ChatBubble.EMAIL.getName()).get(1)).doClick(0);
            return null;
        });
        assertEquals(2, handed.size());
        String reply = text(handed.get(1).pdf().call());
        assertTrue(reply.contains("a2") && !reply.contains("q2") && !reply.contains("a1"), reply);

        // Select messages: a box on every prompt, nothing selected yet
        onEDT(() -> {
            select.doClick(0);
            return null;
        });
        assertEquals(3, onEDT(() -> boxes(panel).size()));
        assertTrue(onEDT(() -> count.getParent().isVisible()));
        assertEquals("0 messages selected", onEDT(count::getText));
        assertFalse(onEDT(selectionEmail::isEnabled), "nothing selected, nothing to send");
        assertFalse(onEDT(selectionPDF::isEnabled));
        onEDT(() -> {
            selectionEmail.doClick(0);
            return null;
        });
        assertEquals(2, handed.size());

        // the second message selected: its prompt and its reply, and only them
        onEDT(() -> {
            boxes(panel).get(1).doClick(0);
            return null;
        });
        assertEquals("1 message selected", onEDT(count::getText));
        assertTrue(onEDT(selectionEmail::isEnabled));
        render(panel, "chat-select.png");
        onEDT(() -> {
            selectionEmail.doClick(0);
            return null;
        });
        assertEquals(3, handed.size());
        assertEquals("posture (selection)", handed.get(2).title());
        String part = text(handed.get(2).pdf().call());
        assertTrue(part.contains("q2") && part.contains("a2"), part);
        assertFalse(part.contains("q1") || part.contains("a1") || part.contains("q3") || part.contains("a3"), part);

        // Select all, then Unselect all
        onEDT(() -> {
            find(panel, JButton.class, AIAssistantUtil.ChatPage.SELECTION_ALL.getName()).doClick(0);
            return null;
        });
        assertEquals("3 messages selected", onEDT(count::getText));
        assertEquals(3, onEDT(() -> boxes(panel).stream().filter(JCheckBox::isSelected).count()));
        onEDT(() -> {
            find(panel, JButton.class, AIAssistantUtil.ChatPage.SELECTION_NONE.getName()).doClick(0);
            return null;
        });
        assertEquals("0 messages selected", onEDT(count::getText));

        // Done: the boxes go and the selection is forgotten
        onEDT(() -> {
            boxes(panel).get(0).doClick(0);
            find(panel, JButton.class, AIAssistantUtil.ChatPage.SELECTION_DONE.getName()).doClick(0);
            return null;
        });
        assertTrue(onEDT(() -> boxes(panel).isEmpty()));
        assertFalse(onEDT(select::isSelected));
        assertFalse(onEDT(() -> count.getParent().isVisible()));
        onEDT(() -> {
            select.doClick(0);
            return null;
        });
        assertEquals("0 messages selected", onEDT(count::getText), "a new selection starts empty");

        // another chat: the selection was about the chat it was made in
        onEDT(() -> {
            boxes(panel).get(2).doClick(0);
            ctx.setCurrentChat(repo.saveChat(HistoryMarkerTest.chat(1)));
            return null;
        });
        assertTrue(onEDT(() -> boxes(panel).isEmpty()));
        assertFalse(onEDT(select::isSelected));
        assertEquals(3, ((AIChat) repo.getChat(ctx.currentChat().getGUID())).getMessages().size() + 2, "no message was changed");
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
                    ctx.setReportMailer((owner, title, pdf) -> {
                    });
                    ChatPanel p = new ChatPanel(ctx);
                    ctx.setCurrentChat(repo.saveChat(HistoryMarkerTest.chat(3)));
                    find(p, JToggleButton.class, AIAssistantUtil.ChatPage.SELECT_MESSAGES.getName()).doClick(0);
                    boxes(p).get(1).doClick(0);
                    return p;
                });
                render(panel, "chat-select-" + theme + ".png");
            }
        } finally {
            onEDT(() -> {
                UIManager.put("defaultFont", null);
                UIManager.setLookAndFeel(before);
                return null;
            });
        }
    }

    /** The text of a PDF, to see which messages it holds. */
    private static String text(byte[] pdf) throws Exception {
        assertTrue(pdf.length > 4 && pdf[0] == '%' && pdf[1] == 'P' && pdf[2] == 'D' && pdf[3] == 'F', "a PDF document");
        try (PDDocument doc = Loader.loadPDF(pdf)) {
            return new PDFTextStripper().getText(doc);
        }
    }

    /** The selection boxes of the transcript, in the chat's order. */
    private static List<JCheckBox> boxes(Component root) {
        List<JCheckBox> out = new ArrayList<>();
        collectBoxes(root, out);
        return out;
    }

    private static void collectBoxes(Component root, List<JCheckBox> out) {
        if (root instanceof JCheckBox box && box.getName() != null
                && box.getName().startsWith(AIAssistantUtil.ChatPage.SELECTION_BOX.getName() + ".")) out.add(box);
        if (root instanceof Container c) for (Component child : c.getComponents()) collectBoxes(child, out);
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
