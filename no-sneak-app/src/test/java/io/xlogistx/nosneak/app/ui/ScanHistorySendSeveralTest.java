package io.xlogistx.nosneak.app.ui;

import io.xlogistx.nosneak.app.NSAppUtil;
import io.xlogistx.nosneak.app.NoSneakStore;
import io.xlogistx.nosneak.app.ui.utility.AppContext;
import io.xlogistx.nosneak.app.ui.utility.Navigator;
import io.xlogistx.scan.data.ReportContent;
import io.xlogistx.shiro.ds.ShiroDSDomainSecurityManager;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import javax.swing.*;
import java.awt.*;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

/**
 * <b>Several scans of the history sent to the chat together</b> (2026-12-28; the maintainer:
 * "select multiple scans and send the result to the AI chat … you put them one after the
 * other"). On a real store: with several rows selected the Send to assistant button stays
 * enabled and says how many, and a press hands each selected report to the chat as its own
 * attachment, whole, in the table's order, and no other.
 */
class ScanHistorySendSeveralTest {

    private static final String OPERATOR = "operator.local", OPERATOR_PWD = "Operat0r-pass!";
    private static ShiroDSDomainSecurityManager dsm;

    @BeforeAll
    static void createStore() throws Exception {
        System.setProperty("java.awt.headless", "true");
        File dir = new File("target/no-sneak-setup-test/" + UUID.randomUUID().toString().substring(0, 8)).getAbsoluteFile();
        assertTrue(dir.mkdirs() || dir.isDirectory(), "cannot create " + dir);
        dsm = NoSneakStore.create(dir.getPath(), "V4ult-pass!".toCharArray(),
                new NoSneakStore.FirstRun(OPERATOR, OPERATOR_PWD.toCharArray(), "", null, null));
    }

    @AfterAll
    static void closeStore() {
        if (dsm != null) dsm.getDataStore().close();
    }

    private static String report(String host) {
        return "{\"command\": \"" + host + "\", \"durationMs\": 10, \"targets\": 1, \"up\": 1, \"hosts\": ["
                + "{\"address\": \"" + host + "\", \"status\": \"up\", \"ports\": []}]}";
    }

    @Test
    void theSelectedScansAreAttachedOneAfterTheOther() throws Exception {
        AppContext ctx = new AppContext(dsm);
        ctx.session().loginUsernamePassword(OPERATOR, OPERATOR_PWD.toCharArray());
        try {
            ctx.session().deleteAllScanResults();
            for (String name : new String[]{"alpha", "bravo", "charlie", "delta"}) {
                ReportContent r = new ReportContent();
                r.setName(name);
                r.setDescription(name + ".example");
                r.setContent(report(name + ".example"));
                ctx.session().saveScanResult(r);
            }

            List<String[]> sent = new ArrayList<>();
            ScanPanel panel = onEDT(() -> {
                CardLayout cards = new CardLayout();
                JPanel host = new JPanel(cards);
                Navigator nav = new Navigator(cards, host);
                ctx.setNavigator(nav);
                ScanPanel p = new ScanPanel(ctx, (text, name, composer) -> sent.add(new String[]{name, text, composer}));
                nav.register(NSAppUtil.Screen.SCAN, p, () -> p.show(ScanPanel.SECTION_SCAN));
                nav.register(NSAppUtil.Screen.SCAN_HISTORY, p, () -> p.show(ScanPanel.SECTION_HISTORY));
                nav.register(NSAppUtil.Screen.CHAT, new JPanel(), () -> {});
                ctx.session().replayAuthenticated();
                return p;
            });
            JTable table = find(panel, NSAppUtil.ScanHistoryPage.TABLE.getName());
            JButton send = find(panel, NSAppUtil.ScanHistoryPage.SEND.getName());
            JButton view = find(panel, NSAppUtil.ScanHistoryPage.VIEW.getName());
            await(() -> table.getRowCount() == 4, "the four stored scans are listed");
            assertFalse(onEDT(send::isEnabled), "nothing selected, nothing to send");

            // three rows, two of them apart; the table's order is what the chat gets
            List<String> expected = onEDT(() -> {
                panel.show(ScanPanel.SECTION_HISTORY);
                table.setRowSelectionInterval(0, 1);
                table.addRowSelectionInterval(3, 3);
                List<String> names = new ArrayList<>();
                for (int row : table.getSelectedRows()) names.add(String.valueOf(table.getValueAt(row, 0)));
                return names;
            });
            assertEquals(3, expected.size());
            assertTrue(onEDT(send::isEnabled), "Send takes several scans");
            assertFalse(onEDT(view::isEnabled), "View still needs exactly one");
            assertEquals(NSAppUtil.ScanHistoryPage.SEND.getDisplayName() + " 3", onEDT(send::getText));

            onEDT(() -> { send.doClick(); return null; });
            await(() -> sent.size() == 3, "three attachments handed to the chat");
            for (int i = 0; i < 3; i++) {
                String name = expected.get(i);
                assertEquals(name, sent.get(i)[0], "attachment " + i + " in the table's order");
                assertEquals(report(name + ".example"), sent.get(i)[1], "the whole stored report");
                assertNull(sent.get(i)[2], "nothing is typed into the prompt");
            }

            // one row: the button reads as before and sends that one
            sent.clear();
            onEDT(() -> { table.setRowSelectionInterval(2, 2); return null; });
            assertEquals(NSAppUtil.ScanHistoryPage.SEND.getDisplayName(), onEDT(send::getText));
            onEDT(() -> { send.doClick(); return null; });
            await(() -> sent.size() == 1, "one attachment");
        } finally {
            ctx.session().logout();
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
