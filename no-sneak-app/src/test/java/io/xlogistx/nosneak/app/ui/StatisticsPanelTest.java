package io.xlogistx.nosneak.app.ui;

import io.xlogistx.nosneak.app.NSAppUtil;
import io.xlogistx.nosneak.app.NSAppUtil.Statistics;
import io.xlogistx.nosneak.app.NoSneakMain;
import io.xlogistx.gui.StatisticsPanel;
import io.xlogistx.nosneak.app.ui.StatisticsModel.Own;
import org.junit.jupiter.api.Test;
import org.zoxweb.server.util.AppStatistics;
import org.zoxweb.shared.data.VMInfo;
import org.zoxweb.shared.util.NVBoolean;
import org.zoxweb.shared.util.NVDouble;
import org.zoxweb.shared.util.NVGenericMap;
import org.zoxweb.shared.util.NVInt;
import org.zoxweb.shared.util.NamedValue;

import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Help → Statistics (2026-12-04): the figures worked out from one snapshot shaped like the one
 * JSSH's controller returns, and the window showing them and following a second snapshot. With
 * {@code -Drender.dir} the window is painted in each theme. Since 2026-12-05 the window is
 * gui-audio's generic StatisticsPanel, fed by StatisticsModel.
 */
class StatisticsPanelTest {

    @org.junit.jupiter.api.BeforeAll
    static void theme() {
        System.setProperty("java.awt.headless", "true");
        com.formdev.flatlaf.FlatLaf.registerCustomDefaultsSource("themes");
    }

    /** A snapshot as {@code SSHClientController.statistics()} builds it, with fixed memory and load. */
    private static VMInfo snapshot(double load, String[]... sessions) {
        VMInfo info = AppStatistics.runtime();
        info.setCoreCount(8);
        info.setUsedMemory(512L * 1024 * 1024);
        info.setTotalMemory(1024L * 1024 * 1024);
        info.setMaxMemory(2048L * 1024 * 1024);
        info.getProperties().add(new NVDouble(AppStatistics.CPU_LOAD, load));
        NVGenericMap ssh = new NVGenericMap("ssh");
        NVGenericMap list = new NVGenericMap("sessions");
        int connected = 0;
        for (String[] s : sessions) {
            NVGenericMap one = new NVGenericMap(s[0]);
            one.add("host", s[1]);
            one.add(new NVInt("port", Integer.parseInt(s[2])));
            one.add("subject", s[3]);
            one.add("title", s[3] + "@" + s[1]);
            boolean up = "up".equals(s[4]);
            one.add(new NVBoolean("connected", up));
            if (up) connected++;
            list.add(one);
        }
        ssh.add(new NVInt("sessions_open", sessions.length));
        ssh.add(new NVInt("sessions_connected", connected));
        ssh.add(list);
        info.getProperties().add(ssh);
        return info;
    }

    private static List<String> lines(NVGenericMap list) {
        return java.util.Arrays.stream(list.values()).map(r -> r.getName() + "=" + r.getValue()).toList();
    }

    @Test
    void noSneakAddsItsOwnAfterTheGenericPart() {
        VMInfo info = snapshot(0.25, new String[]{"s1", "10.0.0.5", "22", "root", "up"}, new String[]{"s2", "10.0.0.6", "2222", "admin", "down"});
        Own own = new Own("office lan", 12L * 1024 * 1024, 185_000, "ggml-base.en.bin", true);
        List<String> labelled = java.util.Arrays.stream(Statistics.values()).map(Statistics::getName).toList();

        NVGenericMap reading = StatisticsPanel.reading(StatisticsModel.add(info, own), labelled);
        // the generic part is gui-audio's, then NoSneak's two figures; the lists; the table
        assertEquals(List.of(StatisticsPanel.MEMORY, StatisticsPanel.PROCESSOR, Statistics.TILE_SSH.getName(), Statistics.TILE_SCAN.getName(),
                        StatisticsPanel.APPLICATION, StatisticsPanel.TASKS, Statistics.GROUP_NOSNEAK.getName(), Statistics.SESSIONS_TABLE.getName()),
                List.of(reading.getAllNames()));
        NamedValue<String> ssh = reading.getNV(Statistics.TILE_SSH.getName());
        assertEquals("1", ssh.getValue(), "connected");
        assertEquals("2 open", ssh.getProperties().getValue(StatisticsPanel.NOTE));
        NamedValue<String> scan = reading.getNV(Statistics.TILE_SCAN.getName());
        assertEquals("Running", scan.getValue());
        assertEquals("office lan", scan.getProperties().getValue(StatisticsPanel.NOTE));
        assertEquals(List.of("Scan=Running: office lan", "Store size on disk=12.0 MB", "Signed in for=3 min 05 s", "Speech model=ggml-base.en.bin (loaded)"),
                lines(reading.getNV(Statistics.GROUP_NOSNEAK.getName())));
        NVGenericMap application = reading.getNV(StatisticsPanel.APPLICATION);
        assertNotNull(application.get("Memory in use"));
        assertTrue(java.util.Arrays.stream(application.getAllNames()).noneMatch(l -> l.startsWith("Task") || l.startsWith("SSH") || l.toLowerCase().contains("statistics")),
                "nothing NoSneak or JSSH added is repeated in the generic list: " + List.of(application.getAllNames()));

        List<String[]> sessions = StatisticsModel.sessions(info);
        assertEquals(2, sessions.size());
        assertArrayEquals(new String[]{"root@10.0.0.5", "10.0.0.5", "22", "root", "Connected"}, sessions.get(0));
        assertArrayEquals(new String[]{"admin@10.0.0.6", "10.0.0.6", "2222", "admin", "Disconnected"}, sessions.get(1));

        // nothing running, nobody signed in, nothing known, no session
        VMInfo bare = snapshot(-1);
        NVGenericMap idle = StatisticsPanel.reading(StatisticsModel.add(bare, new Own(null, -1, -1, null, false)), labelled);
        assertEquals("0", idle.<NamedValue<String>>getNV(Statistics.TILE_SSH.getName()).getValue());
        assertEquals("Idle", idle.<NamedValue<String>>getNV(Statistics.TILE_SCAN.getName()).getValue());
        assertEquals(List.of("Scan=Idle", "Store size on disk=Not available", "Signed in for=Not signed in", "Speech model=None set"),
                lines(idle.getNV(Statistics.GROUP_NOSNEAK.getName())));
        assertTrue(StatisticsModel.sessions(bare).isEmpty());
        NVGenericMap notLoaded = StatisticsPanel.reading(StatisticsModel.add(snapshot(-1), new Own(null, -1, -1, "tiny.bin", false)), labelled);
        assertEquals("Speech model=tiny.bin (not loaded)", lines(notLoaded.getNV(Statistics.GROUP_NOSNEAK.getName())).get(3));
        assertNull(StatisticsModel.add(null, own));
    }

    @Test
    void theWindowShowsTheFiguresAndFollowsTheNextReading() throws Exception {
        for (NSAppUtil.Theme theme : NSAppUtil.Theme.values()) {
            AtomicReference<VMInfo> info = new AtomicReference<>(snapshot(0.25, new String[]{"s1", "10.0.0.5", "22", "root", "up"},
                    new String[]{"s2", "10.0.0.6", "2222", "admin", "down"}));
            AtomicReference<Own> own = new AtomicReference<>(new Own("office lan", 12L * 1024 * 1024, 185_000, "ggml-base.en.bin", true));
            SwingUtilities.invokeAndWait(() -> {
                try {
                    NoSneakMain.installLookAndFeel(theme);
                    StatisticsPanel panel = new StatisticsPanel(Statistics.WINDOW, () -> StatisticsModel.add(info.get(), own.get()), Statistics.values());
                    assertEquals("512.0 MB", this.<JLabel>find(panel, StatisticsPanel.MEMORY).getText());
                    assertEquals("25%", this.<JLabel>find(panel, StatisticsPanel.PROCESSOR).getText());
                    assertEquals(250, this.<JProgressBar>find(panel, StatisticsPanel.PROCESSOR + ".bar").getValue());
                    assertEquals("Running", this.<JLabel>find(panel, Statistics.TILE_SCAN.getName()).getText());
                    assertEquals("office lan", this.<JLabel>find(panel, Statistics.TILE_SCAN.getName() + ".note").getText());
                    JTable table = find(panel, Statistics.SESSIONS_TABLE.getName());
                    assertEquals(2, table.getRowCount());
                    assertEquals("Disconnected", table.getValueAt(1, 4));
                    assertFalse(table.isCellEditable(0, 0));
                    assertEquals("2", this.<JLabel>find(panel, Statistics.SESSIONS_TABLE.getName() + ".count").getText());
                    render(panel, "statistics-" + theme.name().toLowerCase() + ".png");

                    // the next reading: the scan ended, one session closed, a source that fails changes nothing
                    info.set(snapshot(0.95, new String[]{"s1", "10.0.0.5", "22", "root", "up"}));
                    own.set(new Own(null, 12L * 1024 * 1024, 186_000, "ggml-base.en.bin", true));
                    panel.refresh();
                    assertEquals("Idle", this.<JLabel>find(panel, Statistics.TILE_SCAN.getName()).getText());
                    assertEquals("95%", this.<JLabel>find(panel, StatisticsPanel.PROCESSOR).getText());
                    assertEquals(1, table.getRowCount());
                    info.set(null);
                    panel.refresh();
                    assertEquals(1, table.getRowCount(), "no reading: the last figures stay");
                    info.set(snapshot(0.1));
                    panel.refresh();
                    assertEquals(0, table.getRowCount());
                    assertEquals("none", this.<JLabel>find(panel, Statistics.SESSIONS_TABLE.getName() + ".count").getText());
                    render(panel, "statistics-idle-" + theme.name().toLowerCase() + ".png");
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            });
        }
    }

    /** The Free memory button of the Statistics window (2026-12-07): gui-audio's own, on NoSneak's page. */
    @Test
    void freeMemoryRunsTheCollectionSaysWhatWasFreedAndReadsTheFiguresAgain() throws Exception {
        for (NSAppUtil.Theme theme : NSAppUtil.Theme.values()) {
            long mb = 1024L * 1024;
            AtomicReference<Long> used = new AtomicReference<>(210 * mb);
            java.util.concurrent.atomic.AtomicInteger collections = new java.util.concurrent.atomic.AtomicInteger();
            java.util.concurrent.atomic.AtomicInteger readings = new java.util.concurrent.atomic.AtomicInteger();
            AtomicReference<StatisticsPanel> built = new AtomicReference<>();
            SwingUtilities.invokeAndWait(() -> {
                try {
                    NoSneakMain.installLookAndFeel(theme);
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
                MenuBarFactory menus = new MenuBarFactory(null);
                menus.statisticsSource = () -> {
                    readings.incrementAndGet();
                    VMInfo info = snapshot(0.25);
                    info.setUsedMemory(used.get());
                    return info;
                };
                StatisticsPanel panel = menus.statisticsPanel(1000);
                panel.setMemoryActions(used::get, () -> {
                    collections.incrementAndGet();
                    used.set(170 * mb);
                });
                built.set(panel);
                JButton free = find(panel, Statistics.WINDOW.getName() + StatisticsPanel.FREE_MEMORY);
                assertEquals("Free memory", free.getText());
                assertNotNull(free.getToolTipText());
                assertEquals("", this.<JLabel>find(panel, Statistics.WINDOW.getName() + StatisticsPanel.FREE_MEMORY_STATUS).getText());
                assertEquals("210.0 MB", this.<JLabel>find(panel, StatisticsPanel.MEMORY).getText());
                free.doClick();
                assertFalse(free.isEnabled(), "disabled while the collection runs");
            });
            StatisticsPanel panel = built.get();
            JButton free = find(panel, Statistics.WINDOW.getName() + StatisticsPanel.FREE_MEMORY);
            long deadline = System.currentTimeMillis() + 5000;
            while (!free.isEnabled() && System.currentTimeMillis() < deadline) Thread.sleep(20);
            SwingUtilities.invokeAndWait(() -> {
                try {
                    assertTrue(free.isEnabled());
                    assertEquals(1, collections.get());
                    assertEquals("Freed 40.0 MB: 210.0 MB in use before, 170.0 MB now.",
                            this.<JLabel>find(panel, Statistics.WINDOW.getName() + StatisticsPanel.FREE_MEMORY_STATUS).getText());
                    assertEquals("170.0 MB", this.<JLabel>find(panel, StatisticsPanel.MEMORY).getText(), "read again at once");
                    assertTrue(readings.get() >= 2);
                    render(panel, "statistics-free-memory-" + theme.name().toLowerCase() + ".png");
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            });
        }
    }

    @Test
    void theHelpMenuOffersStatistics() {
        JMenuBar bar = new MenuBarFactory(null).buildMenu();
        JMenu help = bar.getMenu(3);
        assertEquals(List.of("Help", "Statistics", "About"), List.of(help.getItem(0).getText(), help.getItem(1).getText(), help.getItem(2).getText()));
        assertNotNull(help.getItem(1).getToolTipText());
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

    private static void render(JComponent c, String file) throws Exception {
        String out = System.getProperty("render.dir", System.getenv("RENDER_DIR"));
        if (out == null) return;
        c.setSize(1060, 720);
        layoutAll(c);
        layoutAll(c);
        BufferedImage img = new BufferedImage(c.getWidth(), c.getHeight(), BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        c.paint(g);
        g.dispose();
        ImageIO.write(img, "png", new File(out, file));
    }
}
