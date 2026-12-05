package io.xlogistx.nosneak.app.ui.ssh;

import io.xlogistx.nosneak.app.NSAppUtil;
import io.xlogistx.nosneak.app.NSAppUtil.SshHostsText;
import io.xlogistx.nosneak.app.NSAppUtil.SshLoginsText;
import org.zoxweb.shared.data.DataContent;
import org.zoxweb.shared.net.IPAddress;

import javax.swing.table.AbstractTableModel;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * The pure rules of the SSH Hosts page (2026-12-02): the table over the subject's saved hosts,
 * the checks before a save, and the words the page says. No Swing component, no store, no SSH.
 * <p>
 * A saved host is zoxweb-core's {@link IPAddress}: {@code name} is its label (unique among the
 * subject's hosts), {@code inet_address} the host name or address, {@code port} the SSH port.
 * <b>A host names no login</b>: the subject picks a host and a login each time.
 * <p>
 * <b>Groups</b> (2026-12-04; the maintainer: "we did similar grouping inside the probes. It's the
 * same concept. We're going to create a group of hosts"). A group is a name over host labels, and
 * a host can be in several. It is a subject-owned {@code DataContent} row marked
 * {@link #GROUP_ID}: {@code name} the group's name, its data one host label per line. No entity
 * changed; like a probe group it holds names, so a host renamed is renamed in its groups.
 */
public final class SshHostModel extends AbstractTableModel {

    public static final int LABEL_MAX = 60, GROUP_NAME_MAX = 40;
    /** {@code canonical_id} of every host group row: what tells one from any other {@code DataContent}. */
    public static final String GROUP_ID = "ssh-host-group";

    public static final int COL_LABEL = NSAppUtil.SshHostColumn.LABEL.ordinal(),
            COL_HOST = NSAppUtil.SshHostColumn.HOST.ordinal(),
            COL_PORT = NSAppUtil.SshHostColumn.PORT.ordinal(),
            COL_GROUPS = NSAppUtil.SshHostColumn.GROUPS.ordinal();

    /** A host as the page shows it; {@code groups} is the names of its groups, comma separated, empty for none. */
    public record Row(IPAddress host, String label, String address, int port, String groups) {
        public boolean matches(String query) {
            String q = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
            if (q.isEmpty()) return true;
            return label.toLowerCase(Locale.ROOT).contains(q) || address.toLowerCase(Locale.ROOT).contains(q)
                    || String.valueOf(port).contains(q) || groups.toLowerCase(Locale.ROOT).contains(q);
        }

        /** {@code 10.0.0.5:22}. */
        public String endpoint() {
            return address + ":" + port;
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
        return NSAppUtil.SshHostColumn.values().length;
    }

    @Override
    public String getColumnName(int column) {
        return NSAppUtil.SshHostColumn.values()[column].getDisplayName();
    }

    @Override
    public boolean isCellEditable(int rowIndex, int columnIndex) {
        return false;
    }

    @Override
    public Object getValueAt(int rowIndex, int columnIndex) {
        Row r = rows.get(rowIndex);
        return switch (NSAppUtil.SshHostColumn.values()[columnIndex]) {
            case LABEL -> r.label();
            case HOST -> r.address();
            case PORT -> String.valueOf(r.port());
            case GROUPS -> r.groups();
        };
    }

    /** The saved hosts, in no group, sorted by label; a row with no address is left out. */
    public static List<Row> rows(List<IPAddress> hosts) {
        return rows(hosts, List.of());
    }

    /** The saved hosts, each with the names of the {@code groups} it is in, sorted by label. */
    public static List<Row> rows(List<IPAddress> hosts, List<Group> groups) {
        List<Row> out = new ArrayList<>();
        if (hosts != null) {
            for (IPAddress h : hosts) {
                String address = str(h.getInetAddress());
                if (address.isEmpty()) continue;
                String label = str(h.getName());
                String shown = label.isEmpty() ? address : label;
                List<String> in = new ArrayList<>();
                if (groups != null) {
                    for (Group g : groups) if (g.has(shown)) in.add(g.name());
                }
                out.add(new Row(h, shown, address, h.getPort() > 0 ? h.getPort() : SshLoginModel.DEFAULT_PORT, String.join(", ", in)));
            }
        }
        out.sort(Comparator.comparing(Row::label, String.CASE_INSENSITIVE_ORDER));
        return out;
    }

    /** The label a host is saved under: the one typed, or the host itself when none was. */
    public static String labelFor(String label, String address) {
        String l = str(label);
        return l.isEmpty() ? str(address) : l;
    }

    /** Why this host cannot be saved, or null: a host, a port, a free label ({@code selfGuid} is the row being edited). */
    public static String validate(String label, String address, String port, List<Row> existing, String selfGuid) {
        String why = SshLoginModel.validateEndpoint(address, port);
        if (why != null) return why.replace(SshLoginsText.NO_HOST.getDisplayName(), SshHostsText.NO_HOST.getDisplayName());
        String l = labelFor(label, address);
        if (l.length() > LABEL_MAX) return NSAppUtil.text(SshHostsText.LABEL_TOO_LONG, LABEL_MAX);
        if (existing != null) {
            for (Row r : existing) {
                if (r.label().equalsIgnoreCase(l) && (selfGuid == null || !selfGuid.equals(r.host().getGUID())))
                    return NSAppUtil.text(SshHostsText.LABEL_TAKEN, l);
            }
        }
        return null;
    }

    // ── groups ──────────────────────────────────────────────────────────────────────────────

    /** A group as the page shows it: its row, its name and the labels of its hosts. */
    public record Group(DataContent row, String name, List<String> members) {
        public boolean has(String label) {
            for (String m : members) if (m.equalsIgnoreCase(label)) return true;
            return false;
        }

        @Override
        public String toString() {
            return name;
        }
    }

    /** The stored groups, sorted by name; a row that is not a host group is left out. */
    public static List<Group> groups(List<DataContent> stored) {
        List<Group> out = new ArrayList<>();
        if (stored != null) {
            for (DataContent dc : stored) {
                if (dc == null || !GROUP_ID.equals(dc.getCanonicalID())) continue;
                List<String> members = new ArrayList<>();
                byte[] data = dc.getData();
                if (data != null) {
                    for (String line : new String(data, StandardCharsets.UTF_8).split("\n")) {
                        if (!line.isBlank()) members.add(line.trim());
                    }
                }
                out.add(new Group(dc, str(dc.getName()), List.copyOf(members)));
            }
        }
        out.sort(Comparator.comparing(Group::name, String.CASE_INSENSITIVE_ORDER));
        return out;
    }

    /** Lays a group over {@code target} (a new row when null): the name and one host label per line. */
    public static DataContent fillGroup(DataContent target, String name, Collection<String> members) {
        DataContent dc = target != null ? target : new DataContent();
        dc.setCanonicalID(GROUP_ID);
        dc.setName(name.trim());
        StringBuilder sb = new StringBuilder();
        for (String m : members) if (!str(m).isEmpty()) sb.append(m.trim()).append('\n');
        dc.setData(sb.toString().getBytes(StandardCharsets.UTF_8));
        return dc;
    }

    /** The hosts of {@code group} that are still in the list, in the list's order. */
    public static List<Row> hostsOf(Group group, List<Row> rows) {
        List<Row> out = new ArrayList<>();
        if (group != null && rows != null) {
            for (Row r : rows) if (group.has(r.label())) out.add(r);
        }
        return out;
    }

    /** The members of {@code group} with {@code oldLabel} replaced (or dropped for a null {@code newLabel}); null when it is not a member. */
    public static List<String> membersAfter(Group group, String oldLabel, String newLabel) {
        if (!group.has(oldLabel)) return null;
        List<String> out = new ArrayList<>();
        for (String m : group.members()) {
            if (!m.equalsIgnoreCase(oldLabel)) out.add(m);
            else if (newLabel != null) out.add(newLabel);
        }
        return out;
    }

    /** Why this group cannot be saved, or null: a name, free among the groups ({@code selfGuid} is the one edited), and a host. */
    public static String validateGroup(String name, int ticked, List<Group> existing, String selfGuid) {
        String n = str(name);
        if (n.isEmpty()) return SshHostsText.GROUP_NO_NAME.getDisplayName();
        if (n.length() > GROUP_NAME_MAX) return NSAppUtil.text(SshHostsText.GROUP_NAME_TOO_LONG, GROUP_NAME_MAX);
        if (existing != null) {
            for (Group g : existing) {
                if (g.name().equalsIgnoreCase(n) && (selfGuid == null || !selfGuid.equals(g.row().getGUID())))
                    return NSAppUtil.text(SshHostsText.GROUP_NAME_TAKEN, n);
            }
        }
        if (ticked == 0) return SshHostsText.GROUP_NO_HOST.getDisplayName();
        return null;
    }

    /** What the subject is asked before Connect group: the login, the group, every host by name. */
    public static String confirmConnect(String loginSummary, String group, List<Row> hosts) {
        StringBuilder sb = new StringBuilder(NSAppUtil.text(SshHostsText.GROUP_CONFIRM, loginSummary, hostsText(hosts.size()), group));
        for (Row r : hosts) sb.append(NSAppUtil.text(SshHostsText.GROUP_CONFIRM_HOST, r.label(), r.endpoint()));
        return sb.toString();
    }

    /** What Connect group reports: all connected, or how many and each host that was not, with its reason. */
    public static String groupResult(String group, String loginName, int total, List<String> failures) {
        if (failures == null || failures.isEmpty())
            return NSAppUtil.text(SshHostsText.GROUP_CONNECTED, hostsText(total), group, loginName);
        return NSAppUtil.text(SshHostsText.GROUP_PARTLY, total - failures.size(), total, group, String.join("; ", failures));
    }

    /** {@code 1 host} / {@code 3 hosts}. */
    public static String hostsText(int n) {
        return n == 1 ? SshHostsText.HOSTS_ONE.getDisplayName() : NSAppUtil.text(SshHostsText.HOSTS_MANY, n);
    }

    public static String countText(int shown, int all, String empty) {
        if (all == 0) return empty;
        return shown == all ? hostsText(all) : NSAppUtil.text(SshHostsText.HOSTS_SHOWN, shown, all);
    }

    private static String str(String s) {
        return s == null ? "" : s.trim();
    }
}
