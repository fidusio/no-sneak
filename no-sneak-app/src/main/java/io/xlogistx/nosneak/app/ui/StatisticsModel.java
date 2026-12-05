package io.xlogistx.nosneak.app.ui;

import io.xlogistx.gui.StatisticsPanel;
import io.xlogistx.nosneak.app.NSAppUtil;
import io.xlogistx.nosneak.app.NSAppUtil.Statistics;
import org.zoxweb.server.util.AppStatistics;
import org.zoxweb.shared.data.VMInfo;
import org.zoxweb.shared.util.GetNameValue;
import org.zoxweb.shared.util.NVGenericMap;
import org.zoxweb.shared.util.NVGenericMapList;
import org.zoxweb.shared.util.NVPair;

import java.util.ArrayList;
import java.util.List;

/**
 * What NoSneak adds to the Statistics window (2026-12-04; the maintainer: "added SSH statistics
 * on SSH client. I want to do the same thing under no sneak"). The window is gui-audio's
 * {@code StatisticsPanel}, which draws the generic part by itself from the snapshot (memory,
 * processor, the Application and Background tasks lists; 2026-12-05, the maintainer: "the whole
 * idea of app statistics, so it have a NV generic map addition, is to add customization per
 * application"). The snapshot is the {@link VMInfo} JSSH's controller returns
 * ({@code statistics()}), with JSSH's {@code ssh} map in its properties. {@link #add} puts
 * NoSneak's own into those same properties: two big figures (SSH connections, the scan), one
 * list (NoSneak) and the table of open SSH sessions. Pure: no Swing component, no store, no clock.
 */
public final class StatisticsModel {

    /** The property names JSSH uses in the snapshot. */
    static final String SSH = "ssh", SESSIONS = "sessions", SESSIONS_OPEN = "sessions_open", SESSIONS_CONNECTED = "sessions_connected";

    /**
     * NoSneak's own figures.
     *
     * @param runningScan    the name of the scan in flight, null when none runs
     * @param storeBytes     the size of the database file, negative when it is not known
     * @param signedInMillis how long the subject has been signed in, negative when nobody is
     * @param speechModel    the speech model's file name, null when none is set
     * @param speechLoaded   whether that model is loaded in memory
     */
    public record Own(String runningScan, long storeBytes, long signedInMillis, String speechModel, boolean speechLoaded) {
    }

    private StatisticsModel() {
    }

    /**
     * Adds NoSneak's own to the snapshot's properties, for the panel to show after the generic
     * part: the SSH connections and Scan figures, the NoSneak list, the sessions table.
     *
     * @return {@code info}, or null when either source has nothing
     */
    public static VMInfo add(VMInfo info, Own own) {
        if (info == null || own == null) return null;
        NVGenericMap properties = info.getProperties();

        NVGenericMap ssh = map(properties, SSH);
        int open = ssh == null ? 0 : ssh.getValueAsInt(SESSIONS_OPEN, 0), connected = ssh == null ? 0 : ssh.getValueAsInt(SESSIONS_CONNECTED, 0);
        properties.add(StatisticsPanel.tile(Statistics.TILE_SSH.getName(), String.valueOf(connected), NSAppUtil.text(Statistics.SSH_OPEN, open), -1));

        boolean scanning = own.runningScan() != null;
        properties.add(StatisticsPanel.tile(Statistics.TILE_SCAN.getName(), (scanning ? Statistics.SCAN_RUNNING : Statistics.SCAN_IDLE).getDisplayName(),
                scanning ? own.runningScan() : Statistics.SCAN_NONE.getDisplayName(), -1));

        NVGenericMap mine = new NVGenericMap(Statistics.GROUP_NOSNEAK.getName());
        mine.add(new NVPair(Statistics.SCAN.getDisplayName(), own.runningScan() == null ? Statistics.SCAN_IDLE.getDisplayName()
                : NSAppUtil.text(Statistics.SCAN_RUNNING_NAMED, own.runningScan())));
        mine.add(new NVPair(Statistics.STORE_SIZE.getDisplayName(), own.storeBytes() < 0 ? Statistics.NOT_AVAILABLE.getDisplayName()
                : AppStatistics.formatBytes(own.storeBytes())));
        mine.add(new NVPair(Statistics.SIGNED_IN.getDisplayName(), own.signedInMillis() < 0 ? Statistics.NOT_SIGNED_IN.getDisplayName()
                : AppStatistics.formatDuration(own.signedInMillis())));
        mine.add(new NVPair(Statistics.SPEECH.getDisplayName(), own.speechModel() == null ? Statistics.SPEECH_NONE.getDisplayName()
                : NSAppUtil.text(own.speechLoaded() ? Statistics.SPEECH_LOADED : Statistics.SPEECH_NOT_LOADED, own.speechModel())));
        properties.add(mine);

        properties.add(sessionTable(info));
        return info;
    }

    /** The open SSH sessions, one line each: title, host, port, login name, state. */
    public static List<String[]> sessions(VMInfo info) {
        List<String[]> out = new ArrayList<>();
        NVGenericMap ssh = map(info.getProperties(), SSH);
        NVGenericMap sessions = ssh == null ? null : map(ssh, SESSIONS);
        if (sessions == null) return out;
        for (GetNameValue<?> p : sessions.values()) {
            if (!(p instanceof NVGenericMap s)) continue;
            int port = s.getValueAsInt("port", 0);
            out.add(new String[]{str(s.getValue("title")), str(s.getValue("host")), port > 0 ? String.valueOf(port) : "", str(s.getValue("subject")),
                    (s.getValueAsBoolean("connected", false) ? Statistics.CONNECTED : Statistics.DISCONNECTED).getDisplayName()});
        }
        return out;
    }

    /** The sessions as the panel's table: one map per session, a cell under each column constant's name. */
    static org.zoxweb.shared.util.NamedValue<NVGenericMapList> sessionTable(VMInfo info) {
        Statistics[] cols = {Statistics.COL_SESSION, Statistics.COL_HOST, Statistics.COL_PORT, Statistics.COL_USER, Statistics.COL_STATE};
        List<String> keys = new ArrayList<>();
        for (Statistics c : cols) keys.add(c.getName());
        List<NVGenericMap> rows = new ArrayList<>();
        for (String[] s : sessions(info)) {
            NVGenericMap row = new NVGenericMap();
            for (int i = 0; i < cols.length; i++) row.add(cols[i].getName(), s[i]);
            rows.add(row);
        }
        return StatisticsPanel.table(Statistics.SESSIONS_TABLE.getName(), keys, rows);
    }

    private static NVGenericMap map(NVGenericMap in, String name) {
        return in.get(name) instanceof NVGenericMap m ? m : null;
    }

    private static String str(Object o) {
        return o == null ? "" : String.valueOf(o);
    }
}
