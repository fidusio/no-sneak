package io.xlogistx.nosneak.app.ui;

import com.formdev.flatlaf.FlatLaf;
import io.xlogistx.nosneak.app.NSAppUtil;
import io.xlogistx.nosneak.app.NoSneakMain;
import io.xlogistx.nosneak.app.NoSneakStore;
import io.xlogistx.nosneak.app.ui.scan.ProbeLibraryModel;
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
 * <b>Several probes selected and deleted together</b> (2026-12-28; the maintainer: "In the probe
 * library, I would like to be able to select multiple probes and delete them"). On a real
 * store: the table takes several rows, the detail pane then names them with one Delete
 * selected button, Edit / Export stay single-probe actions, and the delete removes exactly
 * the selected probes. With {@code -Drender.dir} (or {@code RENDER_DIR}) the page is painted
 * with three rows selected, in each theme.
 */
class ProbeLibraryMultiDeleteTest {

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
    void severalSelectedProbesAreDeletedTogetherAndNoOther() throws Exception {
        AppContext ctx = new AppContext(dsm);
        ctx.session().loginUsernamePassword(OPERATOR, OPERATOR_PWD.toCharArray());
        try {
            int seeded = ctx.session().getAllProbes().size();
            assertTrue(seeded >= 10, "the seeded probes");

            for (NSAppUtil.Theme theme : NSAppUtil.Theme.values()) {
                ScanPanel panel = onEDT(() -> {
                    NoSneakMain.installLookAndFeel(theme);
                    CardLayout cards = new CardLayout();
                    JPanel host = new JPanel(cards);
                    Navigator nav = new Navigator(cards, host);
                    ctx.setNavigator(nav);
                    ctx.session().removeListeners();
                    ScanPanel p = new ScanPanel(ctx, (t, n, c) -> {});
                    nav.register(NSAppUtil.Screen.PROBES, p, () -> p.show(ScanPanel.SECTION_PROBES));
                    ctx.session().replayAuthenticated();
                    p.show(ScanPanel.SECTION_PROBES);
                    return p;
                });
                JTable table = find(panel, NSAppUtil.ProbeLibraryPage.TABLE.getName());
                JLabel title = find(panel, NSAppUtil.ProbeLibraryPage.SEVERAL_TITLE.getName());
                JTextArea names = find(panel, NSAppUtil.ProbeLibraryPage.SEVERAL_NAMES.getName());
                JButton delete = find(panel, NSAppUtil.ProbeLibraryPage.SEVERAL_DELETE.getName());
                assertNotNull(table); assertNotNull(title); assertNotNull(names); assertNotNull(delete);
                int rows = ctx.session().getAllProbes().size();
                await(() -> table.getRowCount() == rows, "the library's rows");

                // one row: the single-probe pane, nothing to delete together
                onEDT(() -> { table.setRowSelectionInterval(0, 0); return null; });
                assertEquals(1, onEDT(panel::selectedLibraryRows).size());

                // three rows, two of them apart (Ctrl-click)
                List<ProbeLibraryModel.Row> picked = onEDT(() -> {
                    table.setRowSelectionInterval(1, 2);
                    table.addRowSelectionInterval(4, 4);
                    return panel.selectedLibraryRows();
                });
                assertEquals(3, picked.size());
                List<String> gone = new ArrayList<>();
                for (ProbeLibraryModel.Row r : picked) gone.add(r.name());
                assertEquals("3 probes selected", onEDT(title::getText));
                assertEquals(String.join("\n", gone), onEDT(names::getText));
                String question = ScanPanel.deleteQuestion(picked);
                assertTrue(question.startsWith("Delete the 3 selected probes?"), question);
                for (String n : gone) assertTrue(question.contains(n), question);
                onEDT(() -> { panel.show(ScanPanel.SECTION_PROBES); return null; });
                assertEquals(3, onEDT(panel::selectedLibraryRows).size(), "showing the page keeps the selection");
                render(panel, "probes-several-" + theme.name().toLowerCase() + ".png");

                onEDT(() -> { panel.removeProbes(picked); return null; });
                await(() -> table.getRowCount() == rows - 3, "three rows fewer");
                List<String> left = new ArrayList<>();
                for (ProbeType p : ctx.session().getAllProbes()) left.add(p.getName());
                assertEquals(rows - 3, left.size());
                for (String n : gone) assertFalse(left.contains(n), n + " is deleted");
                assertEquals(0, onEDT(table::getSelectedRowCount), "nothing stays selected");
            }
            assertEquals(seeded - 6, ctx.session().getAllProbes().size(), "three per theme, no other");
        } finally {
            ctx.session().logout();
        }
    }

    private static void render(JComponent c, String file) throws Exception {
        String dir = System.getProperty("render.dir", System.getenv("RENDER_DIR"));
        if (dir == null) return;
        onEDT(() -> {
            c.setSize(Integer.getInteger("render.width", 1100), 760);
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
