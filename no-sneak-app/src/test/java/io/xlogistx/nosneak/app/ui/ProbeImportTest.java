package io.xlogistx.nosneak.app.ui;

import io.xlogistx.nosneak.app.NoSneakStore;
import io.xlogistx.nosneak.app.ui.utility.AppContext;
import io.xlogistx.scan.data.ProbeType;
import io.xlogistx.shiro.ds.ShiroDSDomainSecurityManager;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * <b>Import probes</b> (2026-12-24; the maintainer: "import a probe from the file system … it
 * has to be validated. If it's invalid, you do not import it"). On a real store: a valid file
 * becomes a probe of the subject, and a file that is not a probe, is empty, is not in the name
 * form, or is named like a probe the subject already has is refused with its reason and stores
 * nothing.
 */
class ProbeImportTest {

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

    @Test
    void validFilesAreImportedAndEveryOtherIsRefusedWithItsReason() throws Exception {
        AppContext ctx = new AppContext(dsm);
        ctx.session().loginUsernamePassword(OPERATOR, OPERATOR_PWD.toCharArray());
        try {
            ScanPanel panel = new ScanPanel(ctx, (t, n, c) -> {});
            String ssh;
            try (InputStream in = getClass().getResourceAsStream("/probes/ssh.json")) {
                assertNotNull(in, "the bundled ssh probe");
                ssh = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            }
            assertTrue(ssh.contains("\"ssh\""), "the bundled probe names itself ssh");
            int before = ctx.session().getAllProbes().size();

            File files = new File(dir, "import");
            assertTrue(files.mkdirs());
            File good = write(files, "my-ssh.json", ssh.replaceFirst("\"ssh\"", "\"my-ssh\""));
            File again = write(files, "my-ssh-copy.json", ssh.replaceFirst("\"ssh\"", "\"my-ssh\""));
            File taken = write(files, "ssh.json", ssh);
            File notJson = write(files, "notes.txt", "this is not a probe");
            File noStates = write(files, "empty-object.json", "{}");
            File upper = write(files, "upper.json", ssh.replaceFirst("\"ssh\"", "\"My-SSH\""));
            File empty = write(files, "blank.json", "  \n");
            File missing = new File(files, "gone.json");

            ScanPanel.ImportOutcome outcome = panel.importProbes(List.of(good, again, taken, notJson, noStates, upper, empty, missing));
            assertEquals(List.of("my-ssh"), outcome.imported(), outcome.text());
            assertEquals(7, outcome.refused().size(), outcome.text());
            for (String line : outcome.refused()) {
                assertTrue(line.length() > line.indexOf(": ") + 2, "a reason follows the file name: " + line);
            }
            assertTrue(outcome.refused().get(0).startsWith("my-ssh-copy.json: "), "the same name twice in one run");
            assertTrue(outcome.refused().get(1).startsWith("ssh.json: "), "a probe the subject already has is not replaced");
            assertTrue(outcome.text().contains("1 probe imported: my-ssh."), outcome.text());
            assertTrue(outcome.text().contains("Not imported:"), outcome.text());

            List<ProbeType> after = ctx.session().getAllProbes();
            assertEquals(before + 1, after.size(), "one probe more, nothing else stored");
            ProbeType stored = after.stream().filter(p -> "my-ssh".equals(p.getName())).findFirst().orElseThrow();
            assertTrue(stored.getDefinition().contains("\"my-ssh\""), "the file's JSON is the definition");
            ProbeType original = after.stream().filter(p -> "ssh".equals(p.getName())).findFirst().orElseThrow();
            assertFalse(original.getDefinition().contains("my-ssh"), "the subject's own ssh probe is untouched");

            // Export writes the stored JSON, and that file is what Import reads (2026-12-24)
            File exported = new File(files, "exported" + ScanPanel.EXPORT_SUFFIX);
            ScanPanel.exportProbe(stored.getDefinition(), exported);
            assertEquals(stored.getDefinition(), Files.readString(exported.toPath(), StandardCharsets.UTF_8), "the file is the definition");
            assertEquals(1, panel.importProbes(List.of(exported)).refused().size(), "still in the library: not imported twice");
            ctx.session().deleteProbe(stored);
            assertEquals(List.of("my-ssh"), panel.importProbes(List.of(exported)).imported(), "deleted, then back from its exported file");
            assertEquals(before + 1, ctx.session().getAllProbes().size());

            // Export all: one <name>.json per probe in a folder, each of them a file Import reads
            List<ProbeType> library = ctx.session().getAllProbes();
            java.util.Map<String, String> names = io.xlogistx.nosneak.app.ui.scan.ProbeLibraryModel.exportFiles(
                    io.xlogistx.nosneak.app.ui.scan.ProbeLibraryModel.rows(library));
            assertEquals(library.size(), names.size(), "one file per probe");
            assertTrue(names.containsKey("ssh.json") && names.containsKey("my-ssh.json"), names.keySet().toString());
            File folder = new File(files, "all/probes");
            assertEquals(library.size(), ScanPanel.exportProbes(names, folder), "the folder is created and every file written");
            assertEquals(library.size(), folder.list().length);
            assertEquals(library.size(), ScanPanel.exportProbes(names, folder), "a second export replaces the files");
            for (ProbeType p : library) ctx.session().deleteProbe(p);
            assertEquals(0, ctx.session().getAllProbes().size());
            ScanPanel.ImportOutcome back = panel.importProbes(List.of(folder.listFiles()));
            assertEquals(library.size(), back.imported().size(), back.text());
            assertTrue(back.refused().isEmpty(), "every exported file is a valid probe: " + back.text());
        } finally {
            ctx.session().logout();
        }
    }

    private static File write(File dir, String name, String text) throws Exception {
        File f = new File(dir, name);
        Files.writeString(f.toPath(), text, StandardCharsets.UTF_8);
        return f;
    }
}
