package io.xlogistx.nosneak.app.ui.ssh;

import io.xlogistx.nosneak.app.NSAppUtil;
import io.xlogistx.nosneak.app.NSAppUtil.ScriptsText;
import org.zoxweb.shared.data.DataContent;
import org.zoxweb.shared.session.SessionInfo;

import javax.swing.table.AbstractTableModel;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * The pure rules of the Scripts page (2026-12-02, step 2 of the SSH control plan): how a script
 * is laid out in a {@link DataContent} row, the table over the subject's scripts, the checks
 * before a save, and the words the page says. No Swing component, no store and no SSH here, so
 * {@code ScriptModelTest} can pin every rule.
 * <p>
 * A script is a subject-owned {@code DataContent}: {@code canonical_id} = {@link #CANONICAL_ID}
 * on every one (what a read filters on), {@code name} its name (unique among the subject's
 * scripts), {@code description} one optional line, {@code data} the text as UTF-8 bytes,
 * {@code full_name} the path it is installed at, {@code source_id} where it came from (the
 * imported file's name, or {@link #SOURCE_EDITOR}), and the property {@link #PERMISSIONS} the
 * POSIX mode of the installed file.
 */
public final class ScriptModel extends AbstractTableModel {

    /** {@code canonical_id} of every script row: what tells a script from any other {@code DataContent}. */
    public static final String CANONICAL_ID = "ssh-script";
    /** {@code source_id} of a script written in the editor. */
    public static final String SOURCE_EDITOR = "nosneak";
    /** The property that holds the installed file's POSIX mode, as octal text. */
    public static final String PERMISSIONS = "permissions";
    public static final String DEFAULT_PERMISSIONS = "0755";
    /** The folder, under the login's home, a script is installed in unless its path says otherwise. */
    public static final String DEFAULT_FOLDER = "scripts/";
    /** A file larger than this is not a script: the import refuses it. */
    public static final int MAX_BYTES = 1024 * 1024;
    public static final int NAME_MAX = 60;

    public static final int COL_NAME = NSAppUtil.ScriptColumn.NAME.ordinal(),
            COL_PATH = NSAppUtil.ScriptColumn.PATH.ordinal(),
            COL_PERMISSIONS = NSAppUtil.ScriptColumn.PERMISSIONS.ordinal(),
            COL_SIZE = NSAppUtil.ScriptColumn.SIZE.ordinal(),
            COL_DESCRIPTION = NSAppUtil.ScriptColumn.DESCRIPTION.ordinal();

    /** A script as the page shows it; {@code script} is the stored row, body included. */
    public record Row(DataContent script, String name, String description, String path, String permissions,
                      String source, int size) {
        public boolean matches(String query) {
            String q = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
            if (q.isEmpty()) return true;
            for (String s : new String[]{name, description, path, source}) {
                if (s.toLowerCase(Locale.ROOT).contains(q)) return true;
            }
            return false;
        }

        public String text() {
            return ScriptModel.text(script);
        }
    }

    private final List<Row> rows = new ArrayList<>();

    public void setRows(List<Row> fresh) {
        rows.clear();
        rows.addAll(fresh);
        fireTableDataChanged();
    }

    public Row at(int modelRow) {
        return rows.get(modelRow);
    }

    public List<Row> all() {
        return List.copyOf(rows);
    }

    @Override
    public int getRowCount() {
        return rows.size();
    }

    @Override
    public int getColumnCount() {
        return NSAppUtil.ScriptColumn.values().length;
    }

    @Override
    public String getColumnName(int column) {
        return NSAppUtil.ScriptColumn.values()[column].getDisplayName();
    }

    @Override
    public boolean isCellEditable(int rowIndex, int columnIndex) {
        return false;
    }

    @Override
    public Object getValueAt(int rowIndex, int columnIndex) {
        Row r = rows.get(rowIndex);
        return switch (NSAppUtil.ScriptColumn.values()[columnIndex]) {
            case NAME -> r.name();
            case PATH -> r.path();
            case PERMISSIONS -> r.permissions();
            case SIZE -> sizeText(r.size());
            case DESCRIPTION -> r.description();
        };
    }

    // ── a script as a DataContent row ───────────────────────────────────────────────────────

    /** The rows of the stored scripts, sorted by name; a row that is not a script is left out. */
    public static List<Row> rows(List<DataContent> scripts) {
        List<Row> out = new ArrayList<>();
        if (scripts != null) {
            for (DataContent dc : scripts) {
                if (dc != null && CANONICAL_ID.equals(dc.getCanonicalID())) out.add(row(dc));
            }
        }
        out.sort(Comparator.comparing(Row::name, String.CASE_INSENSITIVE_ORDER));
        return out;
    }

    public static Row row(DataContent dc) {
        byte[] data = dc.getData();
        return new Row(dc, str(dc.getName()), str(dc.getDescription()), str(dc.getFullName()),
                permissionsOf(dc), str(dc.getSourceID()), data == null ? 0 : data.length);
    }

    /**
     * Lays the fields over {@code target} (a new row when null) as a script. The caller has run
     * {@link #validate} first; the name and the path are stored trimmed, line breaks as typed.
     */
    public static DataContent fill(DataContent target, String name, String description, String path,
                                   String permissions, String source, String text) {
        DataContent dc = target != null ? target : new DataContent();
        dc.setCanonicalID(CANONICAL_ID);
        dc.setName(name.trim());
        dc.setDescription(description == null || description.isBlank() ? null : description.trim());
        dc.setFullName(path == null || path.isBlank() ? defaultPath(name) : path.trim());
        dc.setSourceID(source == null || source.isBlank() ? SOURCE_EDITOR : source.trim());
        dc.setData(text.getBytes(StandardCharsets.UTF_8));
        dc.getProperties().build(PERMISSIONS, normalizePermissions(permissions));
        return dc;
    }

    public static String text(DataContent dc) {
        byte[] data = dc == null ? null : dc.getData();
        return data == null ? "" : new String(data, StandardCharsets.UTF_8);
    }

    public static String permissionsOf(DataContent dc) {
        String p = dc.getProperties().getValue(PERMISSIONS);
        return p == null || p.isBlank() ? DEFAULT_PERMISSIONS : p;
    }

    /** Where a script named {@code name} is installed when no path is given: {@code scripts/<name>}. */
    public static String defaultPath(String name) {
        return DEFAULT_FOLDER + (name == null ? "" : name.trim().replace(' ', '-'));
    }

    // ── checks ──────────────────────────────────────────────────────────────────────────────

    /**
     * Why these fields cannot be saved, or null when they can: a name, at most
     * {@link #NAME_MAX} characters, no other script of that name ({@code selfGuid} is the row
     * being edited, null for a new one), a text, a path that is a file, an octal mode.
     */
    public static String validate(String name, String path, String permissions, String text,
                                  List<Row> existing, String selfGuid) {
        String n = name == null ? "" : name.trim();
        if (n.isEmpty()) return ScriptsText.NO_NAME.getDisplayName();
        if (n.length() > NAME_MAX) return NSAppUtil.text(ScriptsText.NAME_TOO_LONG, NAME_MAX);
        if (nameTaken(n, existing, selfGuid)) return NSAppUtil.text(ScriptsText.NAME_TAKEN, n);
        if (text == null || text.isBlank()) return ScriptsText.EMPTY.getDisplayName();
        if (text.getBytes(StandardCharsets.UTF_8).length > MAX_BYTES) return ScriptsText.TOO_BIG.getDisplayName();
        String p = path == null ? "" : path.trim();
        if (!p.isEmpty() && (p.endsWith("/") || p.indexOf('\n') >= 0 || p.indexOf('\r') >= 0))
            return NSAppUtil.text(ScriptsText.BAD_PATH, defaultPath(n));
        // Install replaces the file: on authorized_keys it would drop every key already there
        if (p.equals("authorized_keys") || p.endsWith("/authorized_keys"))
            return ScriptsText.NOT_OVER_KEYS.getDisplayName();
        if (parsePermissions(permissions) < 0 && permissions != null && !permissions.isBlank())
            return ScriptsText.BAD_PERMISSIONS.getDisplayName();
        return null;
    }

    public static boolean nameTaken(String name, List<Row> existing, String selfGuid) {
        if (name == null || existing == null) return false;
        for (Row r : existing) {
            if (r.name().equalsIgnoreCase(name.trim())
                    && (selfGuid == null || !selfGuid.equals(r.script().getGUID()))) return true;
        }
        return false;
    }

    /** The POSIX mode of octal text such as {@code 0755} or {@code 644}; -1 when it is not one (or blank). */
    public static int parsePermissions(String permissions) {
        String p = permissions == null ? "" : permissions.trim();
        if (p.isEmpty() || p.length() > 4 || !p.chars().allMatch(c -> c >= '0' && c <= '7')) return -1;
        return Integer.parseInt(p, 8);
    }

    /** Octal text in four digits; anything that is not a mode becomes {@link #DEFAULT_PERMISSIONS}. */
    public static String normalizePermissions(String permissions) {
        int mode = parsePermissions(permissions);
        return mode < 0 ? DEFAULT_PERMISSIONS : String.format("%04o", mode);
    }

    // ── words ───────────────────────────────────────────────────────────────────────────────

    /** A session as the page names it: {@code root@10.0.0.5:22}. */
    public static String sessionLabel(SessionInfo s) {
        if (s == null) return "";
        String who = s.subject() == null || s.subject().isBlank() ? "" : s.subject() + "@";
        return who + s.host() + ":" + s.port();
    }

    public static String sizeText(int bytes) {
        return bytes < 1024 ? NSAppUtil.text(ScriptsText.SIZE_BYTES, bytes) : NSAppUtil.text(ScriptsText.SIZE_KB, bytes / 1024.0);
    }

    /** {@code 1 script} / {@code 3 scripts} / {@code 2 of 3 scripts}; the empty text for none. */
    public static String countText(int shown, int all, String empty) {
        if (all == 0) return empty;
        return shown == all ? scriptsText(all) : NSAppUtil.text(ScriptsText.SCRIPTS_SHOWN, shown, all);
    }

    /** {@code 1 script} / {@code 3 scripts}. */
    /**
     * The script inside an assistant reply (2026-12-04): its fenced code block, the longest when
     * there are several (the others are usually one-line usage examples), or the whole reply when
     * it has none. Line breaks are LF and the text ends with one. Empty when there is nothing.
     */
    public static String fromReply(String reply) {
        if (reply == null) return "";
        String text = "";
        for (String block : io.xlogistx.nosneak.ai.assistant.AssistantMDDecoder.codeBlocks(reply)) {
            if (block != null && block.trim().length() > text.trim().length()) text = block;
        }
        if (text.trim().isEmpty()) text = reply;
        text = text.replace("\r\n", "\n").strip();
        return text.isEmpty() ? "" : text + "\n";
    }

    /** The file name of an install path: what follows its last {@code /}. */
    public static String fileName(String path) {
        String p = str(path);
        return p.substring(p.lastIndexOf('/') + 1);
    }

    /**
     * The same scripts, each to be installed in {@code folder} under its own file name
     * (<i>Install in folder</i>): {@code scripts/backup.sh} in {@code /opt/tools} is
     * {@code /opt/tools/backup.sh}. The stored rows are not changed.
     */
    public static List<Row> inFolder(List<Row> scripts, String folder) {
        String f = str(folder);
        while (f.length() > 1 && f.endsWith("/")) f = f.substring(0, f.length() - 1);
        String base = f.endsWith("/") ? f : f + "/";
        List<Row> out = new ArrayList<>();
        for (Row r : scripts) {
            out.add(new Row(r.script(), r.name(), r.description(), base + fileName(r.path()), r.permissions(), r.source(), r.size()));
        }
        return out;
    }

    /** The request <i>Write with the assistant</i> types into the chat for {@code what}; null when nothing was asked. */
    public static String assistantPrompt(String what) {
        String w = what == null ? "" : what.strip();
        return w.isEmpty() ? null : NSAppUtil.text(ScriptsText.CHAT_PROMPT, w);
    }

    public static String scriptsText(int n) {
        return n == 1 ? ScriptsText.SCRIPTS_ONE.getDisplayName() : NSAppUtil.text(ScriptsText.SCRIPTS_MANY, n);
    }

    /** The question asked before anything is sent: what, how many, and to which session. */
    public static String confirmText(boolean install, List<Row> scripts, SessionInfo session) {
        return confirmText(install, scripts, List.of(session));
    }

    /** The question before a send: the scripts, and every session they go to, by name. */
    public static String confirmText(boolean install, List<Row> scripts, List<SessionInfo> sessions) {
        boolean one = sessions.size() == 1;
        String what = scripts.size() == 1 ? ScriptsText.THIS_SCRIPT.getDisplayName() : NSAppUtil.text(ScriptsText.THESE_SCRIPTS, scripts.size());
        StringBuilder sb = new StringBuilder(one
                ? NSAppUtil.text(install ? ScriptsText.CONFIRM_INSTALL_ONE : ScriptsText.CONFIRM_RUN_ONE, what, sessionLabel(sessions.getFirst()))
                : NSAppUtil.text(install ? ScriptsText.CONFIRM_INSTALL_MANY : ScriptsText.CONFIRM_RUN_MANY, what, sessions.size()));
        for (Row r : scripts) {
            sb.append(install ? NSAppUtil.text(ScriptsText.CONFIRM_SCRIPT_PATH, r.name(), r.path(), r.permissions())
                    : NSAppUtil.text(ScriptsText.CONFIRM_SCRIPT, r.name()));
        }
        if (!one) {
            sb.append(ScriptsText.CONFIRM_SESSIONS.getDisplayName());
            for (SessionInfo s : sessions) sb.append(NSAppUtil.text(ScriptsText.CONFIRM_SESSION, sessionLabel(s)));
        }
        return sb.toString();
    }

    /** {@code root@10.0.0.5:22} for one session, {@code 3 sessions} for several. */
    public static String sessionsLabel(List<SessionInfo> sessions) {
        return sessions.size() == 1 ? sessionLabel(sessions.getFirst()) : NSAppUtil.text(ScriptsText.SESSIONS_MANY, sessions.size());
    }

    private static String str(String s) {
        return s == null ? "" : s.trim();
    }
}
