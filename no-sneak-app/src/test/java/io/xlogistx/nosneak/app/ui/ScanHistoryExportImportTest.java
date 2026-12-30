package io.xlogistx.nosneak.app.ui;

import io.xlogistx.nosneak.app.NoSneakStore;
import io.xlogistx.nosneak.app.ui.scan.ScanTransfer;
import io.xlogistx.nosneak.app.ui.utility.AppContext;
import io.xlogistx.scan.data.ReportContent;
import io.xlogistx.shiro.ds.ShiroDSDomainSecurityManager;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * <b>Scan results to files and back</b> (2026-12-28; the maintainer: "can I export probe result
 * to the file system and import it as well?"). On a real store: the selected scans are written
 * as one JSON file each, exactly as stored; those files, imported, are scans of the history
 * again with their command and counts; a file that is not a scan result is refused with its
 * reason and stores nothing.
 */
class ScanHistoryExportImportTest {

    private static final String OPERATOR = "operator.local", OPERATOR_PWD = "Operat0r-pass!";
    private static ShiroDSDomainSecurityManager dsm;
    private static File dir;

    @BeforeAll
    static void createStore() throws Exception {
        System.setProperty("java.awt.headless", "true");
        dir = new File("target/no-sneak-setup-test/" + UUID.randomUUID().toString().substring(0, 8)).getAbsoluteFile();
        assertTrue(dir.mkdirs() || dir.isDirectory(), "cannot create " + dir);
        dsm = NoSneakStore.create(dir.getPath(), "V4ult-pass!".toCharArray(),
                new NoSneakStore.FirstRun(OPERATOR, OPERATOR_PWD.toCharArray(), "", null, null));
    }

    @AfterAll
    static void closeStore() {
        if (dsm != null) dsm.getDataStore().close();
    }

    private static String report(String host, int openPorts) {
        StringBuilder ports = new StringBuilder();
        for (int i = 0; i < openPorts; i++) {
            ports.append(i == 0 ? "" : ",").append("{\"port\": ").append(22 + i).append(", \"protocol\": \"tcp\", \"state\": \"open\"}");
        }
        return "{\"command\": \"" + host + " -p 22-23\", \"durationMs\": 10, \"targets\": 1, \"up\": 1, \"hosts\": ["
                + "{\"host\": \"" + host + "\", \"up\": true, \"ports\": [" + ports + "]}]}";
    }

    @Test
    void theFileNamesAndTheCheckOfAnImportedFile() {
        assertEquals(List.of("Office.json", "office-2.json", "a_b.json", "scan.json"),
                ScanTransfer.fileNames(java.util.Arrays.asList("Office", "office", "a/b", " ")));

        ReportContent r = ScanTransfer.importScan(report("10.0.0.5", 2), "Office segment.json");
        assertEquals("Office segment", r.getName());
        assertEquals("10.0.0.5 -p 22-23", r.getDescription());
        assertEquals("10.0.0.5 -p 22-23", r.getProperties().getValue("command"));
        assertEquals("1", r.getProperties().getValue("hostsUp"));
        assertEquals("2", r.getProperties().getValue("openPorts"));
        assertEquals(30, ScanTransfer.importScan(report("h", 0), "a-very-long-file-name-that-goes-past-the-limit.json").getName().length());

        assertEquals("The file is empty.", assertThrows(IllegalArgumentException.class, () -> ScanTransfer.importScan(" ", "x.json")).getMessage());
        assertEquals("The file is not a scan result: it is not JSON.",
                assertThrows(IllegalArgumentException.class, () -> ScanTransfer.importScan("not json at all {", "x.json")).getMessage());
        assertEquals("The file is not a scan result: it has no hosts list.",
                assertThrows(IllegalArgumentException.class, () -> ScanTransfer.importScan("{\"name\": \"ssh\", \"states\": {}}", "ssh.json")).getMessage());
    }

    @Test
    void exportedScansComeBackWholeAndOtherFilesAreRefused() throws Exception {
        AppContext ctx = new AppContext(dsm);
        ctx.session().loginUsernamePassword(OPERATOR, OPERATOR_PWD.toCharArray());
        try {
            ctx.session().deleteAllScanResults();
            String[][] scans = {{"alpha", report("alpha.example", 1)}, {"bravo", report("bravo.example", 2)}, {"alpha", report("other.example", 0)}};
            for (String[] s : scans) {
                ReportContent r = new ReportContent();
                r.setName(s[0]);
                r.setContent(s[1]);
                ctx.session().saveScanResult(r);
            }
            ScanPanel panel = new ScanPanel(ctx, (t, n, c) -> {});
            List<ReportContent> rows = new ArrayList<>(ctx.session().getAllScanResults()); // projected: no content
            rows.sort((a, b) -> Long.compare(a.getCreationTime(), b.getCreationTime()));

            File folder = new File(dir, "export");
            List<File> written = panel.exportScans(rows, folder);
            assertEquals(3, written.size());
            List<String> names = new ArrayList<>();
            for (File f : written) names.add(f.getName());
            assertTrue(names.containsAll(List.of("alpha.json", "alpha-2.json", "bravo.json")), names.toString());
            List<String> stored = new ArrayList<>();
            for (String[] s : scans) stored.add(s[1]);
            for (File f : written) {
                assertTrue(stored.contains(Files.readString(f.toPath(), StandardCharsets.UTF_8)), f.getName() + " is a stored report, unchanged");
            }

            ctx.session().deleteAllScanResults();
            File notReport = new File(folder, "ssh.json"), notJson = new File(folder, "notes.txt"), empty = new File(folder, "blank.json");
            Files.writeString(notReport.toPath(), "{\"name\": \"ssh\", \"states\": {}}", StandardCharsets.UTF_8);
            Files.writeString(notJson.toPath(), "this is not a scan", StandardCharsets.UTF_8);
            Files.writeString(empty.toPath(), "", StandardCharsets.UTF_8);
            List<File> files = new ArrayList<>(written);
            files.addAll(List.of(notReport, notJson, empty, new File(folder, "gone.json")));

            ScanPanel.ImportOutcome outcome = panel.importScans(files);
            assertEquals(3, outcome.imported().size(), outcome.scanText());
            assertEquals(4, outcome.refused().size(), outcome.scanText());
            assertTrue(outcome.refused().get(0).startsWith("ssh.json: The file is not a scan result"), outcome.scanText());
            assertTrue(outcome.refused().get(1).startsWith("notes.txt: "), outcome.scanText());
            assertEquals("blank.json: The file is empty.", outcome.refused().get(2));
            assertTrue(outcome.scanText().startsWith("Scans imported: 3 ("), outcome.scanText());
            assertTrue(outcome.scanText().contains("Not imported:"), outcome.scanText());

            List<ReportContent> back = ctx.session().getAllScanResults();
            assertEquals(3, back.size(), "only the three reports were stored");
            List<String> contents = new ArrayList<>();
            for (ReportContent row : back) {
                ReportContent whole = ctx.session().getScanResult(row.getGUID());
                contents.add(whole.getContent());
                if ("bravo".equals(whole.getName())) {
                    assertEquals("bravo.example -p 22-23", whole.getProperties().getValue("command"));
                    assertEquals("2", whole.getProperties().getValue("openPorts"));
                }
            }
            assertTrue(contents.containsAll(stored), "every report came back whole");
        } finally {
            ctx.session().logout();
        }
    }
}
