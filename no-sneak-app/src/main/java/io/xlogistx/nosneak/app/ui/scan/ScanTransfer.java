package io.xlogistx.nosneak.app.ui.scan;

import io.xlogistx.nosneak.app.NSAppUtil;
import io.xlogistx.nosneak.app.NSAppUtil.ScanText;
import io.xlogistx.scan.data.ReportContent;
import org.zoxweb.server.util.GSONUtil;
import org.zoxweb.shared.util.NVGenericMap;
import org.zoxweb.shared.util.SharedBase64;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Scan results to and from files (2026-12-28; the maintainer: "can I export probe result to the
 * file system and import it as well?"). Pure rules, no store and no Swing: the file names an
 * export writes, and the check a file must pass to become a scan of the history.
 * <p>
 * A file is the report's JSON exactly as the engine rendered it, so an exported file is what
 * Import scans reads, and what the Raw JSON tab shows.
 */
public final class ScanTransfer {

    /** A report file larger than this is refused. */
    public static final long MAX_BYTES = 20L * 1024 * 1024;
    public static final String SUFFIX = ".json";

    private ScanTransfer() {
    }

    /** A scan's name as a file name without its suffix: other characters become {@code _}; never empty. */
    public static String safeName(String name) {
        String base = name == null ? "" : name.trim().replaceAll("[^A-Za-z0-9._ -]", "_").replaceAll("^[. ]+|[. ]+$", "");
        return base.isEmpty() ? "scan" : base;
    }

    /**
     * One file name per scan name, in order: {@code <name>.json}, and scans of one name told
     * apart with {@code -2}, {@code -3} (a name is not unique in the history; a file's is,
     * whatever the case).
     */
    public static List<String> fileNames(List<String> names) {
        List<String> out = new ArrayList<>();
        Set<String> taken = new LinkedHashSet<>();
        for (String name : names) {
            String base = safeName(name), file = base + SUFFIX;
            for (int n = 2; !taken.add(file.toLowerCase(Locale.ROOT)); n++) file = base + "-" + n + SUFFIX;
            out.add(file);
        }
        return out;
    }

    /**
     * The scan a report file becomes: named after the file (without {@code .json}, cut to the
     * length a scan's name may have), its command the one the report records, and the two
     * counts the history table shows. Nothing is stored here.
     *
     * @throws IllegalArgumentException with the reason, when the text is empty, is not JSON or
     *                                  has no {@code hosts} list
     */
    public static ReportContent importScan(String text, String fileName) {
        if (text == null || text.isBlank()) throw new IllegalArgumentException(ScanText.IMPORT_EMPTY.getDisplayName());
        NVGenericMap map;
        try {
            map = GSONUtil.fromJSONGenericMap(text, null, SharedBase64.Base64Type.DEFAULT);
        } catch (RuntimeException e) {
            throw new IllegalArgumentException(ScanText.SCAN_IMPORT_NOT_JSON.getDisplayName(), e);
        }
        if (map == null || map.get("hosts") == null) throw new IllegalArgumentException(ScanText.SCAN_IMPORT_NOT_REPORT.getDisplayName());
        ReportView.Report parsed = ReportView.parse(text);

        String name = fileName == null ? "" : fileName.trim();
        if (name.toLowerCase(Locale.ROOT).endsWith(SUFFIX)) name = name.substring(0, name.length() - SUFFIX.length()).trim();
        if (name.isEmpty()) name = "scan";
        if (name.length() > ScanFormPanel.NAME_MAX) name = name.substring(0, ScanFormPanel.NAME_MAX).trim();

        ReportContent r = new ReportContent();
        r.setName(name);
        String command = parsed.command() == null ? "" : parsed.command().trim();
        r.setDescription(command.isEmpty() ? NSAppUtil.text(ScanText.SCAN_IMPORTED_FROM, fileName) : command);
        r.setContent(text);
        if (!command.isEmpty()) r.getProperties().build("command", command);
        r.getProperties().build("hostsUp", Integer.toString(parsed.upHosts().size()));
        r.getProperties().build("openPorts", Integer.toString(parsed.openPortCount()));
        return r;
    }
}
