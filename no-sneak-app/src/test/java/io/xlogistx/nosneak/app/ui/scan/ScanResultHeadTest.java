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
 * The head of a scan result (the maintainer, 2026-12-06: "put the command in a read-only text
 * box … it will not wrap. It will have fixed size, and the user could click on it and move the
 * cursor forward, so it doesn't shrink. And all the buttons after it, you make them left
 * aligned"): the command is a read-only field of one fixed width whatever the command's length
 * and the window's width, the badge, the counts and the buttons follow it from the left at
 * their own widths, and in a window too narrow for one line they take a second line instead of
 * leaving the page.
 */
class ScanResultHeadTest {

    private static final String LONG_COMMAND = "-sV --probe ssh,https-scan,https-pqc,http,smtp,imap,pop3,ftp,mysql,postgres-tls,redis,mongodb,rdp,dns,ntp,snmp,openvpn,telnet 192.168.1.0/24";

    private static String report(String command) {
        return "{\"command\": \"" + command + "\", \"durationMs\": 1000, \"targets\": 1, \"up\": 1, \"hosts\": ["
                + "{\"host\": \"10.0.0.1\", \"ip\": \"10.0.0.1\", \"up\": true, \"ports\": ["
                + "{\"port\": 22, \"protocol\": \"tcp\", \"state\": \"open\", \"service\": \"ssh\"}]}]}";
    }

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

    private static ScanResultView view(String command, int width) {
        ScanResultView v = new ScanResultView(_ -> {
        }, (_, _) -> {
        });
        v.setReport("Office segment", report(command), null, true);
        v.setSize(width, 420);
        // a wrapping head knows its height only after a first pass at its width
        for (int pass = 0; pass < 3; pass++) {
            v.invalidate();
            layout(v);
        }
        return v;
    }

    private static void paint(ScanResultView v, String file) throws Exception {
        // only when asked: -Dnosneak.render.dir or NOSNEAK_RENDER_DIR names a folder for the pictures
        String dir = System.getProperty("nosneak.render.dir", System.getenv("NOSNEAK_RENDER_DIR"));
        if (dir == null || dir.isBlank()) return;
        BufferedImage image = new BufferedImage(v.getWidth(), v.getHeight(), BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        v.paint(g);
        g.dispose();
        javax.imageio.ImageIO.write(image, "png", new File(dir, file));
    }

    @Test
    void theCommandIsAReadOnlyFieldOfOneWidthAndTheRestFollowsFromTheLeft() throws Exception {
        List<String> problems = new ArrayList<>();
        SwingUtilities.invokeAndWait(() -> {
            try {
                NoSneakMain.installLookAndFeel(NSAppUtil.Theme.LIGHT);
                int fieldWidth = -1;
                for (String command : new String[]{"10.0.0.1", LONG_COMMAND}) {
                    for (int width : new int[]{1300, 620}) {
                        ScanResultView v = view(command, width);
                        paint(v, "result-head-" + (command.length() > 20 ? "long" : "short") + "-" + width + ".png");
                        String at = (command.length() > 20 ? "long" : "short") + " command, " + width + " wide: ";
                        JTextField meta = find(v, NSAppUtil.ScanResult.META.getName(), JTextField.class);
                        assertNotNull(meta, at + "the command is a text field");
                        if (meta.isEditable()) problems.add(at + "the command field is editable");
                        if (!meta.getText().startsWith(command)) problems.add(at + "the field does not hold the whole command");
                        if (meta.getCaretPosition() != 0) problems.add(at + "the field is not shown from its beginning");
                        if (fieldWidth < 0) fieldWidth = meta.getWidth();
                        if (meta.getWidth() != fieldWidth || meta.getWidth() != meta.getPreferredSize().width)
                            problems.add(at + "the field is " + meta.getWidth() + " wide, not the fixed " + fieldWidth);

                        Container head = meta.getParent();
                        Component[] parts = head.getComponents();
                        for (Component part : parts) {
                            if (!part.isVisible()) continue;
                            if (part.getWidth() != part.getPreferredSize().width)
                                problems.add(at + part.getName() + " is " + part.getWidth() + " wide, it asked for " + part.getPreferredSize().width);
                            if (part.getX() + part.getWidth() > head.getWidth())
                                problems.add(at + part.getName() + " runs past the head's right edge");
                            if (part.getY() + part.getHeight() > head.getHeight())
                                problems.add(at + part.getName() + " runs under the head's bottom edge");
                        }
                        if (width == 1300) {
                            // one line, and nothing pushed to the right end: each piece starts where the previous ends
                            Component previous = null;
                            for (Component part : parts) {
                                if (!part.isVisible()) continue;
                                if (previous != null) {
                                    int gap = part.getX() - (previous.getX() + previous.getWidth());
                                    if (gap < 0 || gap > 16) problems.add(at + part.getName() + " is " + gap + " points after " + previous.getName());
                                }
                                previous = part;
                            }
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
