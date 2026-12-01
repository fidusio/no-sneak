package io.xlogistx.nosneak.app.ui.scan;

import io.xlogistx.nosneak.app.NSAppUtil;
import org.junit.jupiter.api.Test;

import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Open SSH on a scan result (2026-11-30, "if one of the scans has an SSH port open, I want to be
 * able to run it using JSSH"): the button is there only on a host the scan found an SSH port on,
 * and the launcher is handed that host and the port the scan detected. The launcher is a
 * recorder here, so no window opens.
 */
public class ScanResultViewSshTest {

    private static final String REPORT = """
            {"command": "10.0.0.0/29 -sV", "durationMs": 1000, "targets": 3, "up": 3,
             "hosts": [
               {"host": "10.0.0.1", "ip": "10.0.0.1", "up": true, "ports": [
                 {"port": 2222, "protocol": "tcp", "state": "open", "service": "ssh",
                  "probe": {"probe": "ssh", "service": "ssh"}},
                 {"port": 443, "protocol": "tcp", "state": "open", "service": "https"}
               ]},
               {"host": "10.0.0.2", "ip": "10.0.0.2", "up": true, "ports": [
                 {"port": 80, "protocol": "tcp", "state": "open", "service": "http"}
               ]},
               {"host": "10.0.0.3", "ip": "10.0.0.3", "up": true, "ports": [
                 {"port": 22, "protocol": "tcp", "state": "open", "service": "ssh"},
                 {"port": 2022, "protocol": "tcp", "state": "open", "service": "ssh"}
               ]}
             ]}
            """;

    private final List<String> opened = new ArrayList<>();

    private ScanResultView view(boolean withLauncher) {
        ScanResultView v = new ScanResultView(_ -> {
        }, (_, _) -> {
        });
        if (withLauncher) v.onOpenSsh((host, port) -> opened.add(host + ":" + port));
        v.setReport("test", REPORT, null, true);
        return v;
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

    private static JButton sshButton(ScanResultView v) {
        return find(v, NSAppUtil.HostDetail.SSH_OPEN.getName(), JButton.class);
    }

    private static void selectHost(ScanResultView v, int row) {
        find(v, NSAppUtil.ScanResult.HOSTS_TABLE.getName(), JTable.class).setRowSelectionInterval(row, row);
    }

    @Test
    void theButtonOpensThePortTheScanFound() {
        ScanResultView v = view(true);
        JButton ssh = sshButton(v);
        assertNotNull(ssh, "the first host has an SSH port");
        assertEquals("Open SSH", ssh.getText());
        ssh.doClick();
        assertEquals(List.of("10.0.0.1:2222"), opened);
    }

    @Test
    void aHostWithoutSshHasNoButton() {
        ScanResultView v = view(true);
        selectHost(v, 1);
        assertNull(sshButton(v));
        assertNotNull(find(v, NSAppUtil.HostDetail.ADDRESS.getName(), JLabel.class), "the address is still shown");
    }

    @Test
    void aHostWithSeveralSshPortsOffersEachOfThem() {
        ScanResultView v = view(true);
        ReportView.Host h = ReportView.parse(REPORT).hosts().get(2);
        JPopupMenu menu = v.sshMenu(h, h.sshPorts());
        assertEquals(2, menu.getComponentCount());
        JMenuItem second = (JMenuItem) menu.getComponent(1);
        assertEquals("2022/tcp", second.getText());
        second.doClick();
        assertEquals(List.of("10.0.0.3:2022"), opened);
    }

    @Test
    void aPortThatIsNotSshOpensNothing() {
        ScanResultView v = view(true);
        ReportView.Host h = ReportView.parse(REPORT).hosts().get(0);
        v.openSsh(h, h.openPorts().get(1)); // https, as a double-click on that row would ask
        assertTrue(opened.isEmpty());
        v.openSsh(h, h.openPorts().get(0));
        assertEquals(List.of("10.0.0.1:2222"), opened);
    }

    @Test
    void withoutALauncherNothingIsOffered() {
        assertNull(sshButton(view(false)));
    }
}
