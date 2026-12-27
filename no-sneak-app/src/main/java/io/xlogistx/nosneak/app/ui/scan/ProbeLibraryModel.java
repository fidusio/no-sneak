package io.xlogistx.nosneak.app.ui.scan;

import io.xlogistx.nosneak.app.NSAppUtil;
import io.xlogistx.scan.data.ProbeType;
import io.xlogistx.scan.model.ProbeDefinition;
import io.xlogistx.scan.model.ProbeDefinitionLoader;

import javax.swing.table.AbstractTableModel;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * The Probe library's table (2026-10-26): every probe a scan can run — the subject's own rows,
 * the one source of probes since 2026-11-02 (the bundled set was copied in at their first
 * login) — one row each, in the engine's order (priority first, then name). Pure and
 * Swing-free apart from the table-model contract, so {@code ProbeLibraryModelTest} pins the
 * rows, the filter and the editor's check message without a display.
 * <p>
 * A stored probe whose JSON no longer parses still gets a row — named after the stored row, with
 * {@link Row#error()} carrying the loader's reason — so the subject can find it and fix or delete
 * it rather than wonder where it went.
 */
public final class ProbeLibraryModel extends AbstractTableModel {

    /**
     * One probe. {@code def} is null only for a probe that fails to parse; then {@code error}
     * says why. {@code source} is the JSON text as the reader sees it (the stored content).
     */
    public record Row(ProbeDefinition def, String source, ProbeType content, String error) {
        /** {@code bundled} for a copy the seed made of a bundled probe, else {@code mine}; the Origin column. */
        public String origin() {
            return ProbeSelection.isBundledCopy(content) ? ProbeSelection.ORIGIN_BUNDLED : "mine";
        }

        public String name() {
            return def != null ? def.getName() : content != null ? String.valueOf(content.getName()) : "";
        }

        public String service() {
            return def != null && def.getService() != null ? def.getService() : "";
        }

        public String description() {
            return def != null ? def.getDescription() : null;
        }

        public int priority() {
            return def != null ? def.getPriority() : 0;
        }
    }

    /** The columns are {@link NSAppUtil.ProbeLibraryColumn}, in its order; the header is the constant's display name. */
    public static final int COL_NAME = NSAppUtil.ProbeLibraryColumn.NAME.ordinal(),
            COL_SERVICE = NSAppUtil.ProbeLibraryColumn.SERVICE.ordinal(),
            COL_PORTS = NSAppUtil.ProbeLibraryColumn.PORTS.ordinal(),
            COL_TRANSPORT = NSAppUtil.ProbeLibraryColumn.TRANSPORT.ordinal(),
            COL_PRIORITY = NSAppUtil.ProbeLibraryColumn.PRIORITY.ordinal(),
            COL_SOURCE = NSAppUtil.ProbeLibraryColumn.SOURCE.ordinal();

    private List<Row> rows = List.of();

    /**
     * The rows for a library: the subject's stored probes (parsed here; an unparsable one keeps
     * its row with the reason), sorted by priority descending then name, as the engine orders
     * its catalog.
     */
    public static List<Row> rows(List<ProbeType> stored) {
        List<Row> out = new ArrayList<>();
        for (ProbeType p : stored) {
            String json = p.getDefinition() == null ? "" : p.getDefinition();
            try {
                out.add(new Row(ProbeDefinitionLoader.parse(json, String.valueOf(p.getName())), json, p, null));
            } catch (IllegalArgumentException e) {
                out.add(new Row(null, json, p, e.getMessage()));
            }
        }
        out.sort(Comparator.comparingInt(Row::priority).reversed()
                .thenComparing(Row::name, String.CASE_INSENSITIVE_ORDER));
        return out;
    }

    /** "22, 2222"; "any" for a probe with no declared port (the fallback tier). */
    public static String ports(ProbeDefinition def) {
        if (def == null || def.getPorts() == null || def.getPorts().length == 0) return NSAppUtil.ScanText.PORTS_ANY.getDisplayName();
        StringBuilder sb = new StringBuilder();
        for (int p : def.getPorts()) {
            if (sb.length() > 0) sb.append(", ");
            sb.append(p);
        }
        return sb.toString();
    }

    /**
     * The row filter: a free-text query matched case-insensitively against the name, the
     * service, the description and every declared port (so "22" finds ssh).
     */
    public static boolean matches(Row row, String query) {
        String q = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        if (q.isEmpty()) return true;
        if (row.name().toLowerCase(Locale.ROOT).contains(q)) return true;
        if (row.service().toLowerCase(Locale.ROOT).contains(q)) return true;
        String desc = row.description();
        if (desc != null && desc.toLowerCase(Locale.ROOT).contains(q)) return true;
        if (row.def() != null && row.def().getPorts() != null) {
            for (int p : row.def().getPorts()) {
                if (String.valueOf(p).equals(q)) return true;
            }
        }
        return false;
    }

    /**
     * What the editor's Check button says about a draft: the parsed probe in one line, or the
     * loader's reason as an {@link IllegalArgumentException}. A markdown fence around the JSON
     * is tolerated, as the save path tolerates it.
     */
    public static String checkMessage(String draft) {
        ProbeDefinition def = ProbeDefinitionLoader.parse(unfence(draft), "draft");
        String form = ProbeSelection.nameForm(def.getName());
        if (form != null) {
            throw new IllegalArgumentException(NSAppUtil.text(NSAppUtil.ScanText.PROBE_NAME_QUOTED, NSAppUtil.ProbeEditor.NAME_FORM.getDisplayName(), form));
        }
        int states = def.getStates() == null ? 0 : def.getStates().size();
        return states == 1 ? NSAppUtil.text(NSAppUtil.ScanText.PROBE_VALID_ONE, def.getName(), def.getTransport(), ports(def), def.getStart())
                : NSAppUtil.text(NSAppUtil.ScanText.PROBE_VALID_MANY, def.getName(), def.getTransport(), ports(def), states, def.getStart());
    }

    /**
     * The request the Probe library types into the assistant's composer, alongside the probe
     * definition it attaches; §13 of that document is the output contract the request cites.
     */
    public static String assistantPrompt(String service, String port) {
        String what = service == null || service.isBlank() ? NSAppUtil.ScanText.PROMPT_SERVICE.getDisplayName() : service.trim();
        String where = port == null || port.isBlank() ? "" : NSAppUtil.text(NSAppUtil.ScanText.PROMPT_PORT, port.trim());
        return NSAppUtil.text(NSAppUtil.ScanText.PROMPT, what, where);
    }

    /**
     * The probe definitions of an assistant reply, one JSON object each (2026-12-05; the
     * maintainer: "it returned two probes, one for TCP and one for UDP … it only added UDP").
     * Every fenced block is read: a block that is a JSON object is one definition, a block that
     * is a JSON array gives one per object in it, and any other block (a shell example, prose)
     * is skipped. A reply with no fence at all is one definition, as before. Nothing is
     * validated here: the caller parses each and reports the one that is not a probe.
     *
     * @return the JSON texts in the reply's order; empty when the reply has fences and none holds a JSON object
     */
    public static List<String> probeBlocks(String reply) {
        List<String> out = new ArrayList<>();
        if (reply == null) return out;
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("```[a-zA-Z]*\\s*\\n(.*?)```", java.util.regex.Pattern.DOTALL).matcher(reply);
        boolean fenced = false;
        while (m.find()) {
            fenced = true;
            String block = m.group(1).trim();
            if (block.startsWith("{")) {
                out.add(block);
            } else if (block.startsWith("[")) {
                try {
                    com.google.gson.Gson pretty = new com.google.gson.GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
                    for (com.google.gson.JsonElement e : com.google.gson.JsonParser.parseString(block).getAsJsonArray()) {
                        if (e.isJsonObject()) out.add(pretty.toJson(e));
                    }
                } catch (RuntimeException notJson) {
                    // not a JSON array: not a probe, skipped like any other block
                }
            }
        }
        if (!fenced && !reply.isBlank()) out.add(reply.trim());
        return out;
    }

    /**
     * The row an imported probe file becomes (2026-12-24; the maintainer: "import a probe from
     * the file system … it has to be validated. If it's invalid, you do not import it"). The
     * text goes through the same loader the engine and the editor use; the name must be in the
     * stored form; and a file never replaces a probe the subject already has.
     *
     * @param stored the subject's probes, and the files already imported in this run
     * @throws IllegalArgumentException with the reason the file is not imported
     */
    public static ProbeType importProbe(String fileText, List<ProbeType> stored) {
        if (fileText == null || fileText.isBlank()) {
            throw new IllegalArgumentException(NSAppUtil.ScanText.IMPORT_EMPTY.getDisplayName());
        }
        String json = unfence(fileText).trim();
        ProbeDefinition def = ProbeDefinitionLoader.parse(json, "import");
        String form = ProbeSelection.nameForm(def.getName());
        if (form != null) {
            throw new IllegalArgumentException(NSAppUtil.text(NSAppUtil.ScanText.PROBE_NAME_QUOTED, NSAppUtil.ProbeEditor.NAME_FORM.getDisplayName(), form));
        }
        if (ProbeSelection.existingByName(stored, def.getName()) != null) {
            throw new IllegalArgumentException(NSAppUtil.text(NSAppUtil.ScanText.PROBE_NAME_QUOTED, NSAppUtil.ProbeEditor.NAME_TAKEN.getDisplayName(), def.getName()));
        }
        ProbeType row = new ProbeType();
        row.setName(def.getName());
        row.setDefinition(json);
        return row;
    }

    /**
     * The files an export of the whole library writes (2026-12-24; the maintainer: "add export
     * all probes to a folder"): one per probe, {@code <name>.json} → its stored JSON, in the
     * rows' order. A character a file name cannot carry becomes {@code _}, and two probes that
     * would then share a file name are told apart with {@code -2}, {@code -3}.
     */
    public static java.util.Map<String, String> exportFiles(List<Row> rows) {
        java.util.Map<String, String> out = new java.util.LinkedHashMap<>();
        for (Row r : rows) {
            String base = r.name() == null ? "" : r.name().replaceAll("[^A-Za-z0-9._-]", "_");
            if (base.isEmpty() || base.startsWith(".")) base = "probe" + base;
            String file = base + ".json";
            for (int n = 2; out.containsKey(file); n++) file = base + "-" + n + ".json";
            out.put(file, r.source() == null ? "" : r.source());
        }
        return out;
    }

    static String unfence(String text) {
        if (text == null) return "";
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("```[a-zA-Z]*\\s*\\n(.*?)```", java.util.regex.Pattern.DOTALL).matcher(text);
        return m.find() ? m.group(1) : text.trim();
    }

    public void setRows(List<Row> rows) {
        this.rows = rows == null ? List.of() : rows;
        fireTableDataChanged();
    }

    public Row at(int modelRow) {
        return rows.get(modelRow);
    }

    public List<Row> rows() {
        return rows;
    }

    @Override
    public int getRowCount() {
        return rows.size();
    }

    @Override
    public int getColumnCount() {
        return NSAppUtil.ProbeLibraryColumn.values().length;
    }

    @Override
    public String getColumnName(int column) {
        return NSAppUtil.ProbeLibraryColumn.values()[column].getDisplayName();
    }

    @Override
    public Class<?> getColumnClass(int column) {
        return column == COL_PRIORITY ? Integer.class : String.class;
    }

    @Override
    public Object getValueAt(int rowIndex, int columnIndex) {
        Row r = rows.get(rowIndex);
        return switch (NSAppUtil.ProbeLibraryColumn.values()[columnIndex]) {
            case NAME -> r.name();
            case SERVICE -> r.def() != null ? r.service() : "?";
            case PORTS -> r.def() != null ? ports(r.def()) : "";
            case TRANSPORT -> r.def() != null ? r.def().getTransport() : "";
            case PRIORITY -> r.priority();
            case SOURCE -> r.origin();
        };
    }
}
