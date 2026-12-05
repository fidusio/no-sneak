package io.xlogistx.nosneak.app.ui.ssh;

import io.xlogistx.nosneak.app.NSAppUtil;
import io.xlogistx.nosneak.app.NSAppUtil.SshLoginsText;
import org.zoxweb.shared.crypto.CryptoConst;
import org.zoxweb.shared.security.CredentialInfo;
import org.zoxweb.shared.security.SubjectCredential;

import javax.swing.table.AbstractTableModel;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * The pure rules of the SSH Logins page (2026-12-02, step 3 of the SSH control plan): which of a
 * subject's {@link SubjectCredential} rows SSH can use, the table over them, the checks before
 * a save, the script that publishes a public key, and the words the page says. No Swing
 * component, no store, no key material and no SSH here.
 * <p>
 * An SSH login is a {@code SubjectCredential}: {@code name} is its label (unique among the
 * subject's logins), {@code subject_id} the login name on the remote host, and either a
 * password or a key pair whose algorithm SSH knows (RSA, EC on a NIST curve, Ed25519).
 * <b>A login names no host</b>: the subject picks a host and a login each time, and the host
 * accepts it or refuses it.
 */
public final class SshLoginModel extends AbstractTableModel {

    public static final int LABEL_MAX = 60;
    public static final int DEFAULT_PORT = 22;

    /** The key types Generate offers, the usual first. */
    public static final List<CryptoConst.PKInfo> KEY_TYPES = List.of(
            CryptoConst.PKInfo.ED_25519,
            CryptoConst.PKInfo.RSA_3072, CryptoConst.PKInfo.RSA_4096, CryptoConst.PKInfo.RSA_2048,
            CryptoConst.PKInfo.EC_256, CryptoConst.PKInfo.EC_384, CryptoConst.PKInfo.EC_521);

    public static final int COL_LABEL = NSAppUtil.SshLoginColumn.LABEL.ordinal(),
            COL_LOGIN = NSAppUtil.SshLoginColumn.LOGIN.ordinal(),
            COL_KIND = NSAppUtil.SshLoginColumn.KIND.ordinal(),
            COL_ALGORITHM = NSAppUtil.SshLoginColumn.ALGORITHM.ordinal(),
            COL_DESCRIPTION = NSAppUtil.SshLoginColumn.DESCRIPTION.ordinal();

    /** A login as the page shows it. {@code login} is the list's row: it carries no secret. */
    public record Row(SubjectCredential login, String label, String loginName, boolean key, String algorithm,
                      String description) {
        public String kind() {
            return (key ? NSAppUtil.SshLoginsPage.KIND_KEY : NSAppUtil.SshLoginsPage.KIND_PASSWORD).getDisplayName();
        }

        public boolean matches(String query) {
            String q = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
            if (q.isEmpty()) return true;
            for (String s : new String[]{label, loginName, kind(), algorithm, description}) {
                if (s.toLowerCase(Locale.ROOT).contains(q)) return true;
            }
            return false;
        }

        /** {@code lab router · admin · password}: how a chooser names the login. */
        public String summary() {
            return label + " · " + loginName + " · " + (key ? algorithm : kind().toLowerCase(Locale.ROOT));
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
        return NSAppUtil.SshLoginColumn.values().length;
    }

    @Override
    public String getColumnName(int column) {
        return NSAppUtil.SshLoginColumn.values()[column].getDisplayName();
    }

    @Override
    public boolean isCellEditable(int rowIndex, int columnIndex) {
        return false;
    }

    @Override
    public Object getValueAt(int rowIndex, int columnIndex) {
        Row r = rows.get(rowIndex);
        return switch (NSAppUtil.SshLoginColumn.values()[columnIndex]) {
            case LABEL -> r.label();
            case LOGIN -> r.loginName();
            case KIND -> r.kind();
            case ALGORITHM -> r.key() ? r.algorithm() : "—";
            case DESCRIPTION -> r.description();
        };
    }

    // ── which credentials are SSH logins ────────────────────────────────────────────────────

    /** The rows SSH can use, sorted by label; a key pair of another algorithm (ML-KEM, ML-DSA) is left out. */
    public static List<Row> rows(List<SubjectCredential> credentials) {
        List<Row> out = new ArrayList<>();
        if (credentials != null) {
            for (SubjectCredential sc : credentials) {
                if (sshUsable(sc)) out.add(row(sc));
            }
        }
        out.sort(Comparator.comparing(Row::label, String.CASE_INSENSITIVE_ORDER));
        return out;
    }

    public static Row row(SubjectCredential sc) {
        boolean key = sc.getCredentialType() == CredentialInfo.Type.PUBLIC_KEY;
        return new Row(sc, str(sc.getName()), str(sc.getSubjectID()), key, key ? str(sc.getAlgorithm()) : "", str(sc.getDescription()));
    }

    public static boolean sshUsable(SubjectCredential sc) {
        if (sc == null || sc.getCredentialType() == null) return false;
        if (sc.getCredentialType() == CredentialInfo.Type.PASSWORD) return true;
        return sc.getCredentialType() == CredentialInfo.Type.PUBLIC_KEY && sshAlgorithm(sc.getAlgorithm());
    }

    /** RSA, EC on a NIST curve, or Ed25519, in the canonical form {@code type:name}. */
    public static boolean sshAlgorithm(String algorithm) {
        if (algorithm == null) return false;
        String a = algorithm.trim().toLowerCase(Locale.ROOT);
        return a.startsWith("rsa:") || a.equals("eddsa:ed25519")
                || a.equals("ec:secp256r1") || a.equals("ec:secp384r1") || a.equals("ec:secp521r1");
    }

    // ── checks ──────────────────────────────────────────────────────────────────────────────

    /** Why the label and the login name cannot be saved, or null: both given, the label free ({@code selfGuid} is the row being edited). */
    public static String validate(String label, String loginName, List<Row> existing, String selfGuid) {
        String l = label == null ? "" : label.trim();
        if (l.isEmpty()) return SshLoginsText.NO_LABEL.getDisplayName();
        if (l.length() > LABEL_MAX) return NSAppUtil.text(SshLoginsText.LABEL_TOO_LONG, LABEL_MAX);
        if (existing != null) {
            for (Row r : existing) {
                if (r.label().equalsIgnoreCase(l) && (selfGuid == null || !selfGuid.equals(r.login().getGUID())))
                    return NSAppUtil.text(SshLoginsText.LABEL_TAKEN, l);
            }
        }
        String n = loginName == null ? "" : loginName.trim();
        if (n.isEmpty()) return SshLoginsText.NO_LOGIN_NAME.getDisplayName();
        if (n.chars().anyMatch(c -> Character.isWhitespace(c) || Character.isISOControl(c)))
            return SshLoginsText.LOGIN_NAME_SPACES.getDisplayName();
        return null;
    }

    /** Why this host and port cannot be connected to, or null. */
    public static String validateEndpoint(String host, String port) {
        String h = host == null ? "" : host.trim();
        if (h.isEmpty()) return SshLoginsText.NO_HOST.getDisplayName();
        if (h.chars().anyMatch(c -> Character.isWhitespace(c) || Character.isISOControl(c))) return SshLoginsText.HOST_SPACES.getDisplayName();
        return parsePort(port) < 0 ? SshLoginsText.BAD_PORT.getDisplayName() : null;
    }

    /** The port typed, {@link #DEFAULT_PORT} for a blank field, -1 when it is not a port. */
    public static int parsePort(String port) {
        String p = port == null ? "" : port.trim();
        if (p.isEmpty()) return DEFAULT_PORT;
        try {
            int n = Integer.parseInt(p);
            return n >= 1 && n <= 65535 ? n : -1;
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    // ── publishing a public key ─────────────────────────────────────────────────────────────

    /** The comment at the end of a public key line: {@code nosneak-} and the label, in characters a shell leaves alone. */
    public static String keyComment(String label) {
        String l = label == null ? "" : label.trim().replaceAll("[^A-Za-z0-9._-]+", "-").replaceAll("^-+|-+$", "");
        return l.isEmpty() ? "nosneak" : "nosneak-" + l;
    }

    /**
     * The one line that adds {@code publicKeyLine} to the login's {@code authorized_keys} on a
     * Linux or Unix server, once: the folder and the file are created private when missing, and
     * a key already there is not added again. Nothing is replaced.
     *
     * @throws IllegalArgumentException when the line holds a character that is not part of a public key line
     */
    public static String publishScript(String publicKeyLine) {
        String line = publicKeyLine == null ? "" : publicKeyLine.trim();
        if (line.isEmpty() || !line.matches("[A-Za-z0-9+/=@._ -]+"))
            throw new IllegalArgumentException(SshLoginsText.NOT_PUBLIC_KEY.getDisplayName());
        return "umask 077; mkdir -p ~/.ssh && touch ~/.ssh/authorized_keys && { grep -qxF '" + line
                + "' ~/.ssh/authorized_keys || echo '" + line + "' >> ~/.ssh/authorized_keys; }";
    }

    // ── words ───────────────────────────────────────────────────────────────────────────────

    public static String countText(int shown, int all, String empty) {
        if (all == 0) return empty;
        if (shown != all) return NSAppUtil.text(SshLoginsText.LOGINS_SHOWN, shown, all);
        return all == 1 ? SshLoginsText.LOGINS_ONE.getDisplayName() : NSAppUtil.text(SshLoginsText.LOGINS_MANY, all);
    }

    public static String endpoint(String loginName, String host, int port) {
        return loginName + "@" + host.trim() + ":" + port;
    }

    private static String str(String s) {
        return s == null ? "" : s.trim();
    }
}
