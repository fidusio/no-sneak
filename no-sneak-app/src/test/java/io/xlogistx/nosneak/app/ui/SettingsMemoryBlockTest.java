package io.xlogistx.nosneak.app.ui;

import io.xlogistx.nosneak.app.NSAppUtil;
import io.xlogistx.nosneak.app.NSAppUtil.SettingsPage;
import io.xlogistx.nosneak.app.NoSneakMain;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Settings, Memory (2026-12-05; the maintainer: "add a section to do memory clear … if you click
 * on the button, you do it manually"): the button runs the collection once, off the event
 * thread, and the status line says what was in use before and after. The collection and the
 * memory reading are handed in, so nothing here depends on what the JVM really frees.
 */
class SettingsMemoryBlockTest {

    @BeforeAll
    static void theme() {
        System.setProperty("java.awt.headless", "true");
        com.formdev.flatlaf.FlatLaf.registerCustomDefaultsSource("themes");
    }

    private static final long MB = 1024L * 1024;

    @Test
    void theButtonCollectsOnceAndSaysWhatWasFreed() throws Exception {
        AtomicLong used = new AtomicLong(210 * MB);
        AtomicInteger runs = new AtomicInteger();
        AtomicInteger onEventThread = new AtomicInteger();
        JPanel[] block = new JPanel[1];
        SwingUtilities.invokeAndWait(() -> {
            NoSneakMain.installLookAndFeel(NSAppUtil.Theme.LIGHT);
            block[0] = SubjectPanel.memoryBlock(used::get, () -> {
                runs.incrementAndGet();
                if (SwingUtilities.isEventDispatchThread()) onEventThread.incrementAndGet();
                used.set(170 * MB);
            });
            assertEquals("In use now: 210.0 MB", this.<JLabel>find(block[0], SettingsPage.MEMORY_STATUS.getName()).getText());
            JButton free = find(block[0], SettingsPage.MEMORY_FREE.getName());
            assertEquals("Free memory", free.getText());
            assertNotNull(free.getToolTipText());
            free.doClick();
        });
        waitFor(() -> runs.get() == 1 && this.<JButton>find(block[0], SettingsPage.MEMORY_FREE.getName()).isEnabled());
        SwingUtilities.invokeAndWait(() -> {
            assertEquals(0, onEventThread.get(), "the collection does not run on the event thread");
            assertEquals("Freed 40.0 MB: 210.0 MB in use before, 170.0 MB now.", this.<JLabel>find(block[0], SettingsPage.MEMORY_STATUS.getName()).getText());
            render(block[0], "settings-memory.png");
            // a second press with nothing left to free
            this.<JButton>find(block[0], SettingsPage.MEMORY_FREE.getName()).doClick();
        });
        waitFor(() -> runs.get() == 2 && this.<JButton>find(block[0], SettingsPage.MEMORY_FREE.getName()).isEnabled());
        SwingUtilities.invokeAndWait(() -> assertEquals("Nothing to free: 170.0 MB in use.",
                this.<JLabel>find(block[0], SettingsPage.MEMORY_STATUS.getName()).getText()));

        // memory in use that grew meanwhile is not reported as freed
        assertEquals("Nothing to free: 220.0 MB in use.", SubjectPanel.memoryResult(210 * MB, 220 * MB));
    }

    private static void waitFor(java.util.function.BooleanSupplier done) throws Exception {
        long end = System.currentTimeMillis() + 5000;
        boolean[] ok = new boolean[1];
        while (System.currentTimeMillis() < end) {
            SwingUtilities.invokeAndWait(() -> ok[0] = done.getAsBoolean());
            if (ok[0]) return;
            Thread.sleep(20);
        }
        fail("the collection did not finish");
    }

    @SuppressWarnings("unchecked")
    private <T extends JComponent> T find(Container root, String name) {
        for (Component c : root.getComponents()) {
            if (name.equals(c.getName())) return (T) c;
            if (c instanceof Container k) {
                T hit = find(k, name);
                if (hit != null) return hit;
            }
        }
        return null;
    }

    private static void layoutAll(Component c) {
        c.invalidate();
        if (c instanceof Container k) {
            for (Component child : k.getComponents()) layoutAll(child);
            k.doLayout();
            for (Component child : k.getComponents()) layoutAll(child);
        }
    }

    private static void render(JComponent c, String file) {
        String out = System.getProperty("render.dir", System.getenv("RENDER_DIR"));
        if (out == null) return;
        try {
            c.setSize(560, 200);
            layoutAll(c);
            layoutAll(c);
            BufferedImage img = new BufferedImage(c.getWidth(), c.getHeight(), BufferedImage.TYPE_INT_RGB);
            Graphics2D g = img.createGraphics();
            g.setColor(Color.WHITE);
            g.fillRect(0, 0, c.getWidth(), c.getHeight());
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            c.paint(g);
            g.dispose();
            ImageIO.write(img, "png", new File(out, file));
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}
