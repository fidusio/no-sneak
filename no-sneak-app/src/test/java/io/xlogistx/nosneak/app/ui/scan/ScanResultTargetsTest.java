package io.xlogistx.nosneak.app.ui.scan;

import com.formdev.flatlaf.FlatLaf;
import io.xlogistx.nosneak.app.NSAppUtil;
import io.xlogistx.nosneak.app.NoSneakMain;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Hosts selected in a result become the next scan's targets (the maintainer, 2026-12-18: "I want
 * to be able to select like some hosts from that list … make those hosts available for the next
 * scan", then "we should give option, add or replace"): several rows of the Hosts table can be
 * selected, Replace targets and Add to targets hand over their addresses, and the form takes
 * them with Discovered hosts only and Skip ping unselected and every other field as it was.
 */
class ScanResultTargetsTest {

    private static final String REPORT = """
            {"command": "10.0.0.0/29 -sV", "durationMs": 1000, "targets": 3, "up": 3,
             "hosts": [
               {"host": "10.0.0.1", "ip": "10.0.0.1", "up": true, "ports": [
                 {"port": 22, "protocol": "tcp", "state": "open", "service": "ssh"}]},
               {"host": "10.0.0.2", "ip": "10.0.0.2", "up": true, "ports": [
                 {"port": 80, "protocol": "tcp", "state": "open", "service": "http"}]},
               {"host": "10.0.0.3", "ip": "10.0.0.3", "up": true, "ports": [
                 {"port": 443, "protocol": "tcp", "state": "open", "service": "https"}]}
             ]}
            """;

    @BeforeAll
    static void headless() {
        System.setProperty("java.awt.headless", "true");
        FlatLaf.registerCustomDefaultsSource("themes");
    }

    private static <C extends Component> C find(Container root, String name, Class<C> type) {
        for (Component c : root.getComponents()) {
            if (type.isInstance(c) && name.equals(c.getName())) return type.cast(c);
            if (c instanceof Container sub) {
                C hit = find(sub, name, type);
                if (hit != null) return hit;
            }
        }
        return null;
    }

    private static void layout(Container c) {
        c.doLayout();
        for (Component child : c.getComponents()) if (child instanceof Container sub) layout(sub);
    }

    private static ScanResultView view() {
        ScanResultView v = new ScanResultView(_ -> {
        }, (_, _) -> {
        });
        v.setReport("Office segment", REPORT, null, true);
        return v;
    }

    @Test
    void theButtonsHandOverTheSelectedHostsAndTheLastClickedIsTheOneDetailed() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            ScanResultView v = view();
            JButton replace = find(v, NSAppUtil.ScanResult.TARGETS_REPLACE.getName(), JButton.class);
            JButton add = find(v, NSAppUtil.ScanResult.TARGETS_ADD.getName(), JButton.class);
            assertFalse(replace.getParent().isVisible(), "no button without something to do");

            List<String> got = new ArrayList<>();
            v.onUseTargets((hosts, r) -> got.add((r ? "replace " : "add ") + hosts));
            assertTrue(replace.getParent().isVisible());
            assertEquals("Replace targets", replace.getText());
            assertEquals("Add to targets", add.getText());

            JTable hosts = find(v, NSAppUtil.ScanResult.HOSTS_TABLE.getName(), JTable.class);
            hosts.clearSelection();
            assertFalse(replace.isEnabled(), "nothing selected, nothing to hand over");
            assertFalse(add.isEnabled());

            hosts.setRowSelectionInterval(0, 0);
            hosts.addRowSelectionInterval(2, 2);
            assertTrue(replace.isEnabled());
            assertEquals("10.0.0.3", find(v, NSAppUtil.HostDetail.ADDRESS.getName(), JLabel.class).getText(),
                    "the detail pane shows the last host clicked");
            replace.doClick();
            add.doClick();
            assertEquals(List.of("replace [10.0.0.1, 10.0.0.3]", "add [10.0.0.1, 10.0.0.3]"), got);
        });
    }

    @Test
    void theFormReplacesOrAddsAndKeepsTheRest() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            ScanFormPanel form = new ScanFormPanel();
            form.setCommand("-p 22,443 -T4 192.168.1.0/24");
            form.setDiscoveredHosts(List.of("10.0.0.1", "10.0.0.2", "10.0.0.3"));
            form.discoveredOnlyBox().doClick();
            assertTrue(form.discoveredOnlyBox().isSelected());
            form.skipPingBox().setSelected(true);

            form.useTargets(List.of("10.0.0.1", "10.0.0.3"), true);
            assertEquals("10.0.0.1 10.0.0.3", form.targetsField().getText().trim());
            assertFalse(form.discoveredOnlyBox().isSelected(), "Run would put every discovered host back");
            assertFalse(form.skipPingBox().isSelected(), "each host is checked alive first");
            assertEquals("22,443", form.portsField().getText().trim(), "the ports stand");
            assertEquals(List.of("10.0.0.1", "10.0.0.3"), form.toRunConfig().targets, "Run scans the selected hosts only");
            assertTrue(form.getCommand().contains("10.0.0.1 10.0.0.3"), form.getCommand());
            assertTrue(form.getCommand().contains("-T4"), form.getCommand());
            assertFalse(form.getCommand().contains("10.0.0.2"), form.getCommand());

            form.useTargets(List.of("10.0.0.3", "10.0.0.2"), false);
            assertEquals("10.0.0.1 10.0.0.3 10.0.0.2", form.targetsField().getText().trim(), "added once each");
            assertEquals(List.of("10.0.0.1", "10.0.0.3", "10.0.0.2"), form.toRunConfig().targets);

            form.useTargets(List.of(), true);
            assertEquals("10.0.0.1 10.0.0.3 10.0.0.2", form.targetsField().getText().trim(), "no host, no change");
        });
    }

    @Test
    void theButtonsSitOnTheTabsLineAndAreWhole() throws Exception {
        List<String> problems = new ArrayList<>();
        SwingUtilities.invokeAndWait(() -> {
            try {
                for (NSAppUtil.Theme theme : new NSAppUtil.Theme[]{NSAppUtil.Theme.LIGHT, NSAppUtil.Theme.DARK}) {
                    NoSneakMain.installLookAndFeel(theme);
                    for (int width : new int[]{1300, 700}) {
                        ScanResultView v = view();
                        v.onUseTargets((_, _) -> {
                        });
                        v.onRerun(() -> {
                        });
                        JTable hosts = find(v, NSAppUtil.ScanResult.HOSTS_TABLE.getName(), JTable.class);
                        hosts.addRowSelectionInterval(2, 2);
                        v.setSize(width, 420);
                        for (int pass = 0; pass < 3; pass++) {
                            v.invalidate();
                            layout(v);
                        }
                        String at = theme + ", " + width + " wide: ";
                        for (NSAppUtil.ScanResult ref : new NSAppUtil.ScanResult[]{NSAppUtil.ScanResult.TARGETS_REPLACE, NSAppUtil.ScanResult.TARGETS_ADD}) {
                            JButton b = find(v, ref.getName(), JButton.class);
                            if (b.getWidth() < b.getPreferredSize().width) problems.add(at + ref.getName() + " is cut");
                            Point in = SwingUtilities.convertPoint(b.getParent(), b.getLocation(), v);
                            JTabbedPane tabs = find(v, NSAppUtil.ScanResult.TABS.getName(), JTabbedPane.class);
                            if (in.x < 0 || in.x + b.getWidth() > v.getWidth()) problems.add(at + ref.getName() + " runs out of the result");
                            // after the tabs, from the left: not at the line's right end
                            if (width >= 1300 && in.x > v.getWidth() / 2) problems.add(at + ref.getName() + " is not on the left, x=" + in.x);
                            // on the tabs' line, so the table under the tabs loses no height
                            int tabsTop = SwingUtilities.convertPoint(tabs.getParent(), tabs.getLocation(), v).y;
                            if (in.y < tabsTop || in.y + b.getHeight() > tabsTop + 40) problems.add(at + ref.getName() + " is not on the tabs' line");
                        }
                        String dir = System.getProperty("nosneak.render.dir", System.getenv("NOSNEAK_RENDER_DIR"));
                        if (dir != null && !dir.isBlank()) {
                            BufferedImage image = new BufferedImage(v.getWidth(), v.getHeight(), BufferedImage.TYPE_INT_RGB);
                            Graphics2D g = image.createGraphics();
                            v.paint(g);
                            g.dispose();
                            javax.imageio.ImageIO.write(image, "png", new File(dir, "result-targets-" + theme.name().toLowerCase() + "-" + width + ".png"));
                        }
                    }
                }
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });
        assertTrue(problems.isEmpty(), String.join("\n", problems));
    }
}
