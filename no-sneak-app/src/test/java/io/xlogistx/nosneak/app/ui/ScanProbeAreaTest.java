package io.xlogistx.nosneak.app.ui;

import com.formdev.flatlaf.FlatLaf;
import io.xlogistx.gui.TextAreaWidget;
import io.xlogistx.nosneak.app.NSAppUtil;
import io.xlogistx.nosneak.app.NoSneakMain;
import io.xlogistx.nosneak.app.NoSneakStore;
import io.xlogistx.nosneak.app.ui.scan.ScanFormPanel;
import io.xlogistx.nosneak.app.ui.utility.AppContext;
import io.xlogistx.nosneak.app.ui.utility.Navigator;
import io.xlogistx.scan.data.ProbeType;
import io.xlogistx.shiro.ds.ShiroDSDomainSecurityManager;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

/**
 * <b>The ticked probes are a small read-only area</b> (2026-11-25; the maintainer: "when I select
 * too many probes … it's taking a lot of space in the GUI … replace it with a small read-only
 * text area … and inside the selection I want unselect all"). On a real store: the area lists
 * the ticked probes' names, cannot be typed in, keeps its height with every probe ticked, and
 * Unselect all leaves no probe ticked, so the run probes nothing.
 * With {@code -Drender.dir} (or the environment variable {@code RENDER_DIR}) the Scan page is
 * painted with every probe ticked, in each theme.
 */
class ScanProbeAreaTest {

    private static final String OPERATOR = "operator.local", OPERATOR_PWD = "Operat0r-pass!";
    private static ShiroDSDomainSecurityManager dsm;

    @BeforeAll
    static void createStore() throws Exception {
        System.setProperty("java.awt.headless", "true");
        FlatLaf.registerCustomDefaultsSource("themes");
        File dir = new File("target/no-sneak-setup-test/" + UUID.randomUUID().toString().substring(0, 8)).getAbsoluteFile();
        assertTrue(dir.mkdirs() || dir.isDirectory(), "cannot create " + dir);
        dsm = NoSneakStore.create(dir.getPath(), "V4ult-pass!".toCharArray(),
                new NoSneakStore.FirstRun(OPERATOR, OPERATOR_PWD.toCharArray(), "", null, null));
    }

    @AfterAll
    static void closeStore() {
        if (dsm != null) dsm.getDataStore().close();
    }

    @Test
    void theAreaListsTheTicksAndUnselectAllEmptiesIt() throws Exception {
        AppContext ctx = new AppContext(dsm);
        ctx.session().loginUsernamePassword(OPERATOR, OPERATOR_PWD.toCharArray());
        try {
            List<String> all = new ArrayList<>();
            for (ProbeType p : ctx.session().getAllProbes()) all.add(p.getName());
            assertTrue(all.size() >= 10, "the seeded probes");

            for (NSAppUtil.Theme theme : NSAppUtil.Theme.values()) {
                ScanPanel panel = onEDT(() -> {
                    NoSneakMain.installLookAndFeel(theme);
                    CardLayout cards = new CardLayout();
                    JPanel host = new JPanel(cards);
                    Navigator nav = new Navigator(cards, host);
                    ctx.setNavigator(nav);
                    ctx.session().removeListeners();
                    ScanPanel p = new ScanPanel(ctx, (t, n, c) -> {});
                    nav.register(NSAppUtil.Screen.SCAN, p, () -> p.show(ScanPanel.SECTION_SCAN));
                    ctx.session().replayAuthenticated();
                    return p;
                });
                TextAreaWidget area = find(panel, NSAppUtil.ScanPage.PROBES_AREA.getName());
                JLabel count = find(panel, NSAppUtil.ScanPage.PROBES_COUNT.getName());
                JButton add = find(panel, NSAppUtil.ScanPage.ADD_PROBE.getName());
                JCheckBox serviceDetection = find(panel, NSAppUtil.ScanForm.SERVICE_DETECTION.getName());
                assertNotNull(area, "the probes area");
                assertNotNull(add, "Add probe");
                await(() -> panel.probeCount() > 0, "the probes are loaded");
                ScanFormPanel form = find(panel, NSAppUtil.ScanForm.PANEL.getName());
                onEDT(() -> {
                    form.setCommand("10.0.0.5");
                    return null;
                });

                // nothing ticked: an empty area with the placeholder, no probing
                assertFalse(area.getTextArea().isEditable(), "read-only");
                assertEquals("", onEDT(panel::tickedProbesText));
                assertEquals(NSAppUtil.ScanPage.PROBES_AREA.getDisplayName(), area.getPlaceholder());
                render(panel, "scan-probes-none-" + theme.name().toLowerCase() + ".png");
                int emptyHeight = onEDT(() -> area.getPreferredSize().height);

                // two ticked
                String two = all.get(0) + "," + all.get(1);
                onEDT(() -> {
                    panel.tickProbes(two);
                    return null;
                });
                String text = onEDT(panel::tickedProbesText);
                assertTrue(text.contains(all.get(0)) && text.contains(all.get(1)), text);
                assertEquals("2 probes", count.getText());
                assertTrue(serviceDetection.isSelected(), "-sV follows the ticks");

                // every probe ticked: every name listed, the area no higher than when empty
                onEDT(() -> {
                    panel.tickProbes(String.join(",", all));
                    return null;
                });
                String everything = onEDT(panel::tickedProbesText);
                for (String name : all) assertTrue(everything.contains(name), name + " in " + everything);
                assertEquals(all.size() + " probes", count.getText());
                render(panel, "scan-probes-all-" + theme.name().toLowerCase() + ".png");
                assertEquals(emptyHeight, (int) onEDT(() -> area.getPreferredSize().height), "the area keeps its height");
                assertEquals(all.size(), onEDT(() -> panel.prepareRun().cfg().probeNames.size()).intValue(), "every tick reaches the run");

                // Unselect all
                onEDT(() -> {
                    panel.untickAllProbes();
                    return null;
                });
                assertEquals("", onEDT(panel::tickedProbesText));
                assertEquals("", count.getText());
                assertFalse(serviceDetection.isSelected(), "no tick, no -sV");
                assertEquals(0, onEDT(() -> panel.prepareRun().cfg().probeNames.size()).intValue(), "no tick, no probing");
            }
        } finally {
            ctx.session().logout();
        }
    }

    /** Paints the panel's visible card to {@code render.dir/file}; nothing without the property. */
    private static void render(JComponent c, String file) throws Exception {
        String dir = System.getProperty("render.dir", System.getenv("RENDER_DIR"));
        if (dir == null) return;
        onEDT(() -> {
            c.setSize(Integer.getInteger("render.width", 1000), 760);
            layoutAll(c);
            layoutAll(c);
            BufferedImage img = new BufferedImage(c.getWidth(), c.getHeight(), BufferedImage.TYPE_INT_RGB);
            Graphics2D g = img.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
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

    private static void await(Callable<Boolean> condition, String what) throws Exception {
        long deadline = System.currentTimeMillis() + 15_000;
        while (System.currentTimeMillis() < deadline) {
            if (Boolean.TRUE.equals(onEDT(condition))) return;
            Thread.sleep(50);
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
