package io.xlogistx.nosneak.app.ui.ssh;

import io.xlogistx.nosneak.app.NSAppUtil;
import org.junit.jupiter.api.Test;
import org.zoxweb.shared.data.DataContent;
import org.zoxweb.shared.session.SessionInfo;

import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The pure rules of the Scripts page (2026-12-02): a script as a {@code DataContent} row, the
 * table, the checks before a save, and the confirmation's words.
 */
class ScriptModelTest {

    private static DataContent script(String name, String text) {
        return ScriptModel.fill(null, name, "about " + name, null, null, null, text);
    }

    private static SessionInfo session(String id, String host, int port, String subject) {
        return new SessionInfo() {
            public String sessionId() {
                return id;
            }

            public String host() {
                return host;
            }

            public int port() {
                return port;
            }

            public String subject() {
                return subject;
            }

            public String title() {
                return subject + "@" + host;
            }
        };
    }

    @Test
    void aScriptIsADataContentMarkedAsOne() {
        DataContent dc = ScriptModel.fill(null, " check disk ", " free space ", "", "755", "", "df -h\n");
        assertEquals(ScriptModel.CANONICAL_ID, dc.getCanonicalID());
        assertEquals("check disk", dc.getName());
        assertEquals("free space", dc.getDescription());
        assertEquals("scripts/check-disk", dc.getFullName(), "no path: scripts/ and the name");
        assertEquals(ScriptModel.SOURCE_EDITOR, dc.getSourceID());
        assertArrayEquals("df -h\n".getBytes(StandardCharsets.UTF_8), dc.getData());
        assertEquals("0755", ScriptModel.permissionsOf(dc));

        ScriptModel.Row row = ScriptModel.row(dc);
        assertEquals("df -h\n", row.text());
        assertEquals(6, row.size());
        assertEquals("0755", row.permissions());

        // an edit keeps the row and replaces every field
        DataContent same = ScriptModel.fill(dc, "check disk", null, "/opt/x.sh", "0644", "x.sh", "df\n");
        assertSame(dc, same);
        assertNull(same.getDescription());
        assertEquals("/opt/x.sh", same.getFullName());
        assertEquals("x.sh", same.getSourceID());
        assertEquals("0644", ScriptModel.permissionsOf(same));
    }

    @Test
    void theTableListsOnlyScriptsSortedByName() {
        DataContent other = new DataContent();
        other.setName("Mac-Vendor-Content");
        List<ScriptModel.Row> rows = ScriptModel.rows(List.of(script("zeta", "z"), other, script("Alpha", "a")));
        assertEquals(List.of("Alpha", "zeta"), rows.stream().map(ScriptModel.Row::name).toList());

        ScriptModel model = new ScriptModel();
        model.setRows(rows);
        assertEquals(NSAppUtil.ScriptColumn.values().length, model.getColumnCount());
        assertEquals("Alpha", model.getValueAt(0, ScriptModel.COL_NAME));
        assertEquals("scripts/Alpha", model.getValueAt(0, ScriptModel.COL_PATH));
        assertEquals("0755", model.getValueAt(0, ScriptModel.COL_PERMISSIONS));
        assertEquals("1 B", model.getValueAt(0, ScriptModel.COL_SIZE));
        assertEquals("Install path", model.getColumnName(ScriptModel.COL_PATH));

        assertTrue(rows.getFirst().matches(""));
        assertTrue(rows.getFirst().matches("ALPH"));
        assertTrue(rows.getFirst().matches("about"));
        assertFalse(rows.getFirst().matches("zeta"));
    }

    @Test
    void aSaveIsRefusedWithTheReason() {
        List<ScriptModel.Row> existing = ScriptModel.rows(List.of(script("backup", "tar")));
        existing.getFirst().script().setGUID("guid-1");
        assertNull(ScriptModel.validate("new", "", "0755", "echo", existing, null));
        assertEquals("Give the script a name.", ScriptModel.validate(" ", "", "", "echo", existing, null));
        assertTrue(ScriptModel.validate("BACKUP", "", "", "echo", existing, null).contains("already has the name"));
        assertNull(ScriptModel.validate("backup", "", "", "echo", existing, "guid-1"), "its own name is not taken");
        assertEquals("The script is empty.", ScriptModel.validate("x", "", "", "  \n", existing, null));
        assertTrue(ScriptModel.validate("x", "scripts/", "", "echo", existing, null).contains("must name a file"));
        assertTrue(ScriptModel.validate("x", "", "rwx", "echo", existing, null).contains("octal"));
        assertTrue(ScriptModel.validate("x", ".ssh/authorized_keys", "", "echo", existing, null).contains("authorized_keys"));
        assertNull(ScriptModel.validate("x", "scripts/authorized_keys.bak", "", "echo", existing, null));
        assertTrue(ScriptModel.validate("n".repeat(61), "", "", "echo", existing, null).contains("at most 60"));
    }

    @Test
    void installInFolderKeepsTheFileNameAndLeavesTheRowAlone() {
        ScriptModel.Row a = ScriptModel.row(ScriptModel.fill(null, "backup", null, "scripts/tools/backup.sh", "0700", null, "tar c\n"));
        ScriptModel.Row b = ScriptModel.row(ScriptModel.fill(null, "plain", null, null, null, null, "ls\n"));
        assertEquals("backup.sh", ScriptModel.fileName(a.path()));
        List<ScriptModel.Row> moved = ScriptModel.inFolder(List.of(a, b), "/opt/tools/");
        assertEquals("/opt/tools/backup.sh", moved.get(0).path());
        assertEquals("/opt/tools/plain", moved.get(1).path());
        assertEquals("0700", moved.get(0).permissions());
        assertEquals("tar c\n", moved.get(0).text());
        assertEquals("scripts/tools/backup.sh", a.path(), "the stored path stays");
        assertEquals("/backup.sh", ScriptModel.inFolder(List.of(a), "/").getFirst().path());
    }

    @Test
    void theScriptOfAnAssistantReplyIsItsCode() {
        String reply = "Here is the script:\n\n```bash\n#!/bin/sh\r\ndf -h\nuptime\n```\n\nRun it with:\n\n```\nsh disk.sh\n```\n";
        assertEquals("#!/bin/sh\ndf -h\nuptime\n", ScriptModel.fromReply(reply), "the longest block, LF, one line break at the end");
        assertEquals("echo hi\n", ScriptModel.fromReply("  echo hi  "), "no fence: the whole reply");
        assertEquals("", ScriptModel.fromReply("   "));
        assertEquals("", ScriptModel.fromReply(null));
    }

    @Test
    void permissionsAreOctal() {
        assertEquals(0755, ScriptModel.parsePermissions("0755"));
        assertEquals(0644, ScriptModel.parsePermissions(" 644 "));
        assertEquals(-1, ScriptModel.parsePermissions(""));
        assertEquals(-1, ScriptModel.parsePermissions("0855"));
        assertEquals(-1, ScriptModel.parsePermissions("07555"));
        assertEquals("0644", ScriptModel.normalizePermissions("644"));
        assertEquals(ScriptModel.DEFAULT_PERMISSIONS, ScriptModel.normalizePermissions("nope"));
    }

    @Test
    void theWordsNameTheScriptsAndTheSession() {
        SessionInfo s = session("s1", "10.0.0.5", 22, "root");
        assertEquals("root@10.0.0.5:22", ScriptModel.sessionLabel(s));
        assertEquals("10.0.0.5:2222", ScriptModel.sessionLabel(session("s2", "10.0.0.5", 2222, null)));

        List<ScriptModel.Row> two = ScriptModel.rows(List.of(script("a", "1"), script("b", "2")));
        String run = ScriptModel.confirmText(false, two, s);
        assertTrue(run.startsWith("Run these 2 scripts in the terminal of root@10.0.0.5:22?"), run);
        assertTrue(run.contains("\n  a") && run.contains("\n  b"), run);
        assertTrue(run.contains("whatever that terminal is showing"), run);
        String install = ScriptModel.confirmText(true, two.subList(0, 1), s);
        assertTrue(install.startsWith("Install this script as files on root@10.0.0.5:22?"), install);
        assertTrue(install.contains("scripts/a") && install.contains("(0755)"), install);

        List<SessionInfo> both = List.of(s, session("s2", "10.0.0.6", 22, "admin"));
        String many = ScriptModel.confirmText(false, two, both);
        assertTrue(many.startsWith("Run these 2 scripts in the terminals of these 2 sessions, at the same time?"), many);
        assertTrue(many.contains("Sessions:\n  root@10.0.0.5:22\n  admin@10.0.0.6:22"), many);
        assertEquals("2 sessions", ScriptModel.sessionsLabel(both));
        assertEquals("root@10.0.0.5:22", ScriptModel.sessionsLabel(List.of(s)));

        assertEquals("none", ScriptModel.countText(0, 0, "none"));
        assertEquals("1 script", ScriptModel.countText(1, 1, "none"));
        assertEquals("2 of 3 scripts", ScriptModel.countText(2, 3, "none"));
        assertEquals("1.5 KB", ScriptModel.sizeText(1536));
    }
}
