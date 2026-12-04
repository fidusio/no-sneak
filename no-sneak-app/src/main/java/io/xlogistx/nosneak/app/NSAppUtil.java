package io.xlogistx.nosneak.app;

import com.formdev.flatlaf.themes.FlatMacDarkLaf;
import com.formdev.flatlaf.FlatLightLaf;
import org.zoxweb.shared.util.*;

import java.util.function.BooleanSupplier;

/**
 * The application's UI descriptors (maintainer's rule, 2026-11-01): every GUI component or panel
 * the app builds has a constant in one of the enums here, implementing zoxweb's {@link GetName}
 * (the AWT component name, dotted and stable — what a test or a script finds it by),
 * {@link GetDisplayName} (the text it shows: a button's or label's text, a field's placeholder, a
 * column header) and {@link GetDescription} (its tooltip). The panels render through those three
 * methods and carry no literal strings of their own; gui-audio's
 * {@code GUIUtil.applyProp(component, ref)} is the one place that maps them onto a component.
 */
public class NSAppUtil {
    private NSAppUtil() {
    }

    /**
     * The Probe groups page (2026-11-01): the card behind the Probe library's Groups button, its bar, how-to and detail pane.
     */
    public enum ProbeGroupsPage implements GetNameDescriptionDisplay {
        PAGE("probeGroups", "Probe groups", "Named sets of probes to run in one go when setting up a scan"),
        OPEN("probeGroups.open", "Probe groups manager", "Manage probes grouping"),
        TITLE("probeGroups.title", "Probe groups manager", null),
        SUBTITLE("probeGroups.subtitle", "In this section you can create probe groups. A probe group is a set of reusable probes that you can assign to a scan instead of adding them individually.", null),
        BACK("probeGroups.back", "Probe library", "Back to the probe library"),
        NEW_GROUP("probeGroups.new", "New group", "Name a group and select its probes in a checklist"),
        SEARCH("probeGroups.search", "Search name, description, probe", "Filters the groups by name, description or any member probe"),
        COUNT("probeGroups.count", "", "How many groups are listed"),
        TABLE("probeGroups.table", "Groups", "Your probe groups; select one to read it, double-click to edit it"),
        HOWTO_TITLE("probeGroups.howto", "What a group is", null),
        HOWTO_TEXT("probeGroups.howto.text", "A group is a named list of your probes that you select in one go "
                + "under Add probe on the Scan page. It stores the probes' names, so it keeps working when a probe "
                + "is renamed or re-saved, and it says which members no longer exist. The scan runs the probes; "
                + "the report records them, never the group. Two ways to make one:", null),
        HOWTO_NEW("probeGroups.howto.new", "New group", "Name it, tick its probes in the checklist, Save."),
        HOWTO_FROM_SCAN("probeGroups.howto.fromScan", "Save selected as group on the Scan page", "Select the probes you want, then Add probe › Save selected as group…"),
        GROUP_TITLE("probeGroups.group.title", "", "The selected group"),
        EDIT("probeGroups.group.edit", "Edit", "Change the group's name, description or probes"),
        DELETE("probeGroups.group.delete", "Delete", "Delete the group; its probes stay"),
        DELETE_DIALOG("probeGroups.group.delete.dialog", "Delete group", null),
        FACT_DESCRIPTION("probeGroups.group.description", "Description", null),
        FACT_PROBES("probeGroups.group.probes", "Probes", "How many members resolve to a probe now, and how many do not"),
        FACT_MISSING("probeGroups.group.missing", "Missing", "Members that match no probe any more"),
        FACT_SOURCE("probeGroups.group.source", "Source", null),
        SOURCE_MINE("probeGroups.group.source.mine", "mine, stored under your account", null),
        SOURCE_PRESET("probeGroups.group.source.preset", "bundled with no-sneak", null),
        MEMBERS("probeGroups.group.members", "Probes", "The members; one that no longer exists is marked missing"),
        MEMBER_LIST("probeGroups.group.members.list", "", "One line per member probe"),
        BADGE_MISSING("probeGroups.badge.missing", "missing", "No probe of this name exists any more; dropped when the group is saved again");

        private final GetNameDescriptionDisplay gndd;

        ProbeGroupsPage(String name, String displayName, String description) {
            gndd = new GetNameDescriptionDisplayImpl(name, description, displayName);
        }

        @Override
        public String getName() {
            return gndd.getName();
        }

        @Override
        public String getDisplayName() {
            return gndd.getDisplayName();
        }

        @Override
        public String getDescription() {
            return gndd.getDescription();
        }
    }

    /**
     * The group editor (2026-11-01): name, description, a searchable checklist of every probe, Save and Cancel.
     */
    public enum ProbeGroupEditor implements GetNameDescriptionDisplay {
        EDITOR("probeGroupEditor", "Group editor", "Name a group and select its probes"),
        BACK("probeGroupEditor.back", "", "Back to the groups"),
        TITLE_NEW("probeGroupEditor.title.new", "New group", null),
        TITLE_EDIT("probeGroupEditor.title.edit", "Edit group", null),
        NAME("probeGroupEditor.name", "Name", "The group's name; a group of yours with the same name is updated"),
        NAME_FIELD("probeGroupEditor.name.field", "web-tier, mail, everything-tls…", "The group's name; a group of yours with the same name is updated"),
        DESCRIPTION("probeGroupEditor.description", "Description", "One line, optional"),
        DESCRIPTION_FIELD("probeGroupEditor.description.field", "optional, one line", "One line, optional"),
        SEARCH("probeGroupEditor.search", "Search probes", "Narrows the checklist to probes whose name contains the text"),
        COUNT("probeGroupEditor.count", "", "How many probes are selected"),
        CHECK("probeGroupEditor.check", "", "Not in the library any more, dropped on save"),
        LIST("probeGroupEditor.list", "", "Every probe a scan can run; select the members"),
        SECTION_PROBES("probeGroupEditor.probes", "Probes", "Every probe stored under your account"),
        EMPTY_PROBES("probeGroupEditor.probes.empty", "No probes yet", null),
        ALL("probeGroupEditor.all", "All", "Tick or untick every probe of this section"),
        SAVE("probeGroupEditor.save", "Save", "Store the group and go back to the list"),
        CANCEL("probeGroupEditor.cancel", "Cancel", "Discard the changes");

        private final GetNameDescriptionDisplay gndd;

        ProbeGroupEditor(String name, String displayName, String description) {
            gndd = new GetNameDescriptionDisplayImpl(name, description, displayName);
        }

        @Override
        public String getName() {
            return gndd.getName();
        }

        @Override
        public String getDisplayName() {
            return gndd.getDisplayName();
        }

        @Override
        public String getDescription() {
            return gndd.getDescription();
        }
    }

    /**
     * The GROUPS section of the Scan page's Add probe popup, and its Save selected as group dialog (2026-11-01).
     */
    public enum ProbeGroupMenu implements GetNameDescriptionDisplay {
        HEADER("probeMenu.groups", "GROUPS", "Saved groups: a tick adds the group's probes, an untick removes them"),
        EMPTY("probeMenu.groups.empty", "No groups yet — save selected probes as a group", null),
        SAVE_AS("probeMenu.groups.saveAs", "Save selected as group…", "Keep the selected probes as a named group to tick again in one go"),
        SAVE_AS_DIALOG("probeMenu.groups.saveAs.dialog", "Save ticked probes as a group", null),
        SAVE_AS_NAME("probeMenu.groups.saveAs.name", "Name", "The group's name; a group of yours with the same name is updated"),
        SAVE_AS_NAME_FIELD("probeMenu.groups.saveAs.name.field", "web-tier, mail, everything-tls…", "The group's name; a group of yours with the same name is updated"),
        SAVE_AS_DESCRIPTION("probeMenu.groups.saveAs.description", "Description", "One line, optional"),
        SAVE_AS_DESCRIPTION_FIELD("probeMenu.groups.saveAs.description.field", "optional, one line", "One line, optional"),
        SAVE_AS_PROBES("probeMenu.groups.saveAs.probes", "Probes", "The ticked probes, in catalog order, as the group will store them");

        private final GetNameDescriptionDisplay gndd;

        ProbeGroupMenu(String name, String displayName, String description) {
            gndd = new GetNameDescriptionDisplayImpl(name, description, displayName);
        }

        @Override
        public String getName() {
            return gndd.getName();
        }

        @Override
        public String getDisplayName() {
            return gndd.getDisplayName();
        }

        @Override
        public String getDescription() {
            return gndd.getDescription();
        }
    }

    /**
     * The columns of the Probe groups table, in order; {@code ProbeGroupModel} reads its headers here.
     */
    public enum ProbeGroupColumn implements GetNameDescriptionDisplay {
        NAME("probeGroups.col.name", "Name", "The group's name"),
        PROBES("probeGroups.col.probes", "Probes", "How many members resolve to a probe now, and how many are missing"),
        DESCRIPTION("probeGroups.col.description", "Description", "The group's one-line description");

        private final GetNameDescriptionDisplay gndd;

        ProbeGroupColumn(String name, String displayName, String description) {
            gndd = new GetNameDescriptionDisplayImpl(name, description, displayName);
        }

        @Override
        public String getName() {
            return gndd.getName();
        }

        @Override
        public String getDisplayName() {
            return gndd.getDisplayName();
        }

        @Override
        public String getDescription() {
            return gndd.getDescription();
        }
    }

    /** The Scripts page (2026-12-02): the subject's SSH scripts, the session they are sent to, Run and Install. */
    public enum ScriptsPage implements GetNameDescriptionDisplay {
        PAGE("scripts", "Scripts", "Scripts kept under your account, to run or install on an SSH session you opened."),
        NEW("scripts.new", "New script", "Write a script in the editor"),
        IMPORT("scripts.import", "Import files", "Copy script files from this computer into your store"),
        IMPORT_DIALOG("scripts.import.dialog", "Import scripts", null),
        SEARCH("scripts.search", "Search name, path, description", "Filters the scripts by name, install path, description or source"),
        COUNT("scripts.count", "", "How many scripts are listed"),
        EMPTY("scripts.empty", "No scripts yet", null),
        TABLE("scripts.table", "Scripts", "Your scripts; select one or several to send, double-click to edit one"),
        SESSION_LABEL("scripts.session.label", "SSH sessions", null),
        SESSION("scripts.session", "", "The open SSH sessions. Select one, or several with Ctrl or Shift: the selected scripts are sent to all of them at the same time"),
        NO_SESSION("scripts.session.none", "No open SSH session", null),
        OPEN_SSH("scripts.openSsh", "Open SSH", "Open the SSH client to connect to a host; the session then shows in the list"),
        RUN("scripts.run", "Run", "Type the selected scripts into the terminal of every selected session, each line followed by Enter. The output stays in those terminals"),
        INSTALL("scripts.install", "Install", "Write the selected scripts as files on the server of every selected session, each at its install path"),
        RUN_DIALOG("scripts.run.dialog", "Run scripts", null),
        INSTALL_DIALOG("scripts.install.dialog", "Install scripts", null),
        STATUS("scripts.status", "", "What the last Run, Install or Import did"),
        HOWTO_TITLE("scripts.howto", "How scripts work", null),
        HOWTO_TEXT("scripts.howto.text", "A script is text you keep in your encrypted store. Nothing is sent by itself: you connect to a host and sign in, select the scripts, pick that session, or several sessions to send to all of them at once, and confirm. What the script prints stays in the SSH terminal; it is not read or kept here.", null),
        HOWTO_NEW("scripts.howto.new", "New script", "Write it in the editor and save it."),
        HOWTO_IMPORT("scripts.howto.import", "Import files", "Copy one or several script files from this computer."),
        HOWTO_SEND("scripts.howto.send", "Open SSH", "Connect and sign in, then Run or Install the selected scripts on that session."),
        SCRIPT_TITLE("scripts.script.title", "", "The selected script"),
        EDIT("scripts.script.edit", "Edit", "Change the script, its name, install path or permissions"),
        DELETE("scripts.script.delete", "Delete", "Delete the selected scripts from your store; files already installed on a server stay there"),
        DELETE_DIALOG("scripts.script.delete.dialog", "Delete scripts", null),
        FACT_DESCRIPTION("scripts.script.description", "Description", null),
        FACT_PATH("scripts.script.path", "Install path", "Where Install writes the file; a path that does not start with / is under the login's home folder"),
        FACT_PERMISSIONS("scripts.script.permissions", "Permissions", null),
        FACT_SOURCE("scripts.script.source", "Source", null),
        FACT_SIZE("scripts.script.size", "Size", null),
        SOURCE_EDITOR("scripts.script.source.editor", "written in NoSneak", null),
        SOURCE_FILE("scripts.script.source.file", "imported from", null),
        TEXT("scripts.script.text", "", "The script, read-only here; Edit changes it"),
        SEVERAL_TITLE("scripts.several", "scripts selected", null),
        ERROR_DIALOG("scripts.error.dialog", "Scripts", null);

        private final GetNameDescriptionDisplay gndd;

        ScriptsPage(String name, String displayName, String description) {
            gndd = new GetNameDescriptionDisplayImpl(name, description, displayName);
        }

        @Override
        public String getName() {
            return gndd.getName();
        }

        @Override
        public String getDisplayName() {
            return gndd.getDisplayName();
        }

        @Override
        public String getDescription() {
            return gndd.getDescription();
        }
    }

    /** The script editor (2026-12-02): name, description, install path, permissions and the text, Save and Cancel. */
    public enum ScriptEditor implements GetNameDescriptionDisplay {
        EDITOR("scriptEditor", "Edit script", "A script's name, where it is installed, and its text"),
        TITLE_NEW("scriptEditor.title.new", "New script", null),
        TITLE_EDIT("scriptEditor.title.edit", "Edit script", null),
        BACK("scriptEditor.back", "Scripts", "Back to the scripts; what was typed here is not saved"),
        NAME("scriptEditor.name", "Name", null),
        NAME_FIELD("scriptEditor.name.field", "", "The script's name, unique among your scripts"),
        DESCRIPTION("scriptEditor.description", "Description", null),
        DESCRIPTION_FIELD("scriptEditor.description.field", "", "One line about what the script does (optional)"),
        PATH("scriptEditor.path", "Install path", null),
        PATH_FIELD("scriptEditor.path.field", "scripts/name", "Where Install writes the file on the server. A path that does not start with / is under the login's home folder; empty means scripts/ and the script's name"),
        PERMISSIONS("scriptEditor.permissions", "Permissions", null),
        PERMISSIONS_FIELD("scriptEditor.permissions.field", "0755", "The installed file's mode in octal, such as 0755 (runnable) or 0644"),
        TEXT_LABEL("scriptEditor.text.label", "Script", null),
        TEXT("scriptEditor.text", "", "The script. Run types it line by line into the terminal; Install writes it as a file"),
        MESSAGE("scriptEditor.message", "", "Why the script cannot be saved yet"),
        SAVE("scriptEditor.save", "Save", "Save the script in your store"),
        CANCEL("scriptEditor.cancel", "Cancel", "Back to the scripts without saving");

        private final GetNameDescriptionDisplay gndd;

        ScriptEditor(String name, String displayName, String description) {
            gndd = new GetNameDescriptionDisplayImpl(name, description, displayName);
        }

        @Override
        public String getName() {
            return gndd.getName();
        }

        @Override
        public String getDisplayName() {
            return gndd.getDisplayName();
        }

        @Override
        public String getDescription() {
            return gndd.getDescription();
        }
    }

    /** The columns of the Scripts table, in order; {@code ScriptModel} reads its headers here. */
    public enum ScriptColumn implements GetNameDescriptionDisplay {
        NAME("scripts.col.name", "Name", "The script's name"),
        PATH("scripts.col.path", "Install path", "Where Install writes the file on the server"),
        PERMISSIONS("scripts.col.permissions", "Mode", "The installed file's permissions, in octal"),
        SIZE("scripts.col.size", "Size", "The size of the script's text"),
        DESCRIPTION("scripts.col.description", "Description", "The script's one-line description");

        private final GetNameDescriptionDisplay gndd;

        ScriptColumn(String name, String displayName, String description) {
            gndd = new GetNameDescriptionDisplayImpl(name, description, displayName);
        }

        @Override
        public String getName() {
            return gndd.getName();
        }

        @Override
        public String getDisplayName() {
            return gndd.getDisplayName();
        }

        @Override
        public String getDescription() {
            return gndd.getDescription();
        }
    }

    /** The SSH Logins page (2026-12-02): the subject's remote logins, the host to connect to, and publishing a public key. */
    public enum SshLoginsPage implements GetNameDescriptionDisplay {
        PAGE("sshLogins", "SSH Logins", "Logins you keep for remote hosts: a password or a key pair. You pick the host when you connect."),
        NEW_PASSWORD("sshLogins.newPassword", "New password login", "Store a login name and its password"),
        NEW_KEY("sshLogins.newKey", "Generate key pair", "Create a new key pair here; the private key stays sealed in your store"),
        IMPORT_KEY("sshLogins.importKey", "Import key", "Read an existing private key file (OpenSSH, PEM or PuTTY .ppk) into your store"),
        IMPORT_DIALOG("sshLogins.importKey.dialog", "Import private key", null),
        PASSPHRASE_DIALOG("sshLogins.passphrase.dialog", "Key passphrase", null),
        SEARCH("sshLogins.search", "Search label, login name, algorithm", "Filters the logins by label, login name, kind, algorithm or description"),
        COUNT("sshLogins.count", "", "How many logins are listed"),
        EMPTY("sshLogins.empty", "No SSH logins yet", null),
        TABLE("sshLogins.table", "SSH logins", "Your logins; select one to connect with it, double-click to edit it"),
        HOST_LABEL("sshLogins.host.label", "Host", null),
        HOST("sshLogins.host", "host or address", "The host to connect to with the selected login. A login is tied to no host: any host can be typed here"),
        PORT_LABEL("sshLogins.port.label", "Port", null),
        PORT("sshLogins.port", "22", "The SSH port; empty means 22"),
        CONNECT("sshLogins.connect", "Connect", "Open an SSH session to the host with the selected login. The host accepts the login or refuses it"),
        SESSION_LABEL("sshLogins.session.label", "SSH session", null),
        SESSION("sshLogins.session", "", "The open SSH session a public key is published to"),
        NO_SESSION("sshLogins.session.none", "No open SSH session", null),
        PUBLISH("sshLogins.publish", "Publish key", "Add the selected login's public key to the authorized keys of the account the picked session is signed in to, so that account then accepts the key"),
        PUBLISH_DIALOG("sshLogins.publish.dialog", "Publish key", null),
        STATUS("sshLogins.status", "", "What the last Connect, Publish or save did"),
        HOWTO_TITLE("sshLogins.howto", "How SSH logins work", null),
        HOWTO_TEXT("sshLogins.howto.text", "A login is a login name with a password or a key pair, sealed in your encrypted store. It is tied to no host: to connect you select a login, type a host and press Connect, and the host accepts it or refuses it. Nothing is tried by itself.", null),
        HOWTO_PASSWORD("sshLogins.howto.password", "New password login", "A login name and its password."),
        HOWTO_KEY("sshLogins.howto.key", "Generate key pair", "A new key pair made here. The server must be given its public key before it accepts it."),
        HOWTO_PUBLISH("sshLogins.howto.publish", "Publish key", "Sign in to the server once with a password, then select the key login, pick that session and press Publish key."),
        LOGIN_TITLE("sshLogins.login.title", "", "The selected login"),
        EDIT("sshLogins.login.edit", "Edit", "Change the label, the login name, the description or the password"),
        DELETE("sshLogins.login.delete", "Delete", "Delete the login from your store; a public key already on a server stays there"),
        DELETE_DIALOG("sshLogins.login.delete.dialog", "Delete login", null),
        FACT_LOGIN("sshLogins.login.name", "Login name", null),
        FACT_KIND("sshLogins.login.kind", "Kind", null),
        FACT_ALGORITHM("sshLogins.login.algorithm", "Algorithm", null),
        FACT_DESCRIPTION("sshLogins.login.description", "Description", null),
        FACT_SECRET("sshLogins.login.secret", "Secret", "Sealed in your store; never shown"),
        PUBLIC_KEY_LABEL("sshLogins.login.publicKey.label", "Public key", null),
        PUBLIC_KEY("sshLogins.login.publicKey", "", "The line a server's authorized_keys file takes; safe to share"),
        COPY_PUBLIC("sshLogins.login.publicKey.copy", "Copy public key", "Copy the public key line to the clipboard"),
        KIND_PASSWORD("sshLogins.kind.password", "Password", null),
        KIND_KEY("sshLogins.kind.key", "Key pair", null),
        ERROR_DIALOG("sshLogins.error.dialog", "SSH Logins", null);

        private final GetNameDescriptionDisplay gndd;

        SshLoginsPage(String name, String displayName, String description) {
            gndd = new GetNameDescriptionDisplayImpl(name, description, displayName);
        }

        @Override
        public String getName() {
            return gndd.getName();
        }

        @Override
        public String getDisplayName() {
            return gndd.getDisplayName();
        }

        @Override
        public String getDescription() {
            return gndd.getDescription();
        }
    }

    /** The SSH login editor (2026-12-02): label, login name, description, and the password or the key type. */
    public enum SshLoginEditor implements GetNameDescriptionDisplay {
        EDITOR("sshLoginEditor", "Edit login", "A login's label, its name on the remote host, and its password or key"),
        TITLE_PASSWORD("sshLoginEditor.title.password", "New password login", null),
        TITLE_KEY("sshLoginEditor.title.key", "Generate key pair", null),
        TITLE_IMPORT("sshLoginEditor.title.import", "Import key", null),
        TITLE_EDIT("sshLoginEditor.title.edit", "Edit login", null),
        BACK("sshLoginEditor.back", "SSH Logins", "Back to the logins; what was typed here is not saved"),
        LABEL("sshLoginEditor.label", "Label", null),
        LABEL_FIELD("sshLoginEditor.label.field", "", "A name for this login, unique among your logins"),
        LOGIN("sshLoginEditor.login", "Login name", null),
        LOGIN_FIELD("sshLoginEditor.login.field", "", "The user name on the remote host, such as root or admin"),
        DESCRIPTION("sshLoginEditor.description", "Description", null),
        DESCRIPTION_FIELD("sshLoginEditor.description.field", "", "One line about the login (optional)"),
        PASSWORD("sshLoginEditor.password", "Password", null),
        PASSWORD_FIELD("sshLoginEditor.password.field", "", "The password on the remote host; sealed in your store"),
        PASSWORD_KEEP("sshLoginEditor.password.keep", "Leave the password empty to keep the stored one.", null),
        KEY_TYPE("sshLoginEditor.keyType", "Key type", null),
        KEY_TYPE_FIELD("sshLoginEditor.keyType.field", "", "The algorithm of the new key pair. Ed25519 is the usual choice"),
        KEY_KEPT("sshLoginEditor.key.kept", "The key pair is kept as it is; the label, the login name and the description can change.", null),
        KEY_IMPORTED("sshLoginEditor.key.imported", "Key read from", null),
        MESSAGE("sshLoginEditor.message", "", "Why the login cannot be saved yet"),
        SAVE("sshLoginEditor.save", "Save", "Save the login in your store"),
        CANCEL("sshLoginEditor.cancel", "Cancel", "Back to the logins without saving");

        private final GetNameDescriptionDisplay gndd;

        SshLoginEditor(String name, String displayName, String description) {
            gndd = new GetNameDescriptionDisplayImpl(name, description, displayName);
        }

        @Override
        public String getName() {
            return gndd.getName();
        }

        @Override
        public String getDisplayName() {
            return gndd.getDisplayName();
        }

        @Override
        public String getDescription() {
            return gndd.getDescription();
        }
    }

    /** The columns of the SSH Logins table, in order; {@code SshLoginModel} reads its headers here. */
    public enum SshLoginColumn implements GetNameDescriptionDisplay {
        LABEL("sshLogins.col.label", "Label", "The login's label"),
        LOGIN("sshLogins.col.login", "Login name", "The user name on the remote host"),
        KIND("sshLogins.col.kind", "Kind", "A password or a key pair"),
        ALGORITHM("sshLogins.col.algorithm", "Algorithm", "The key pair's algorithm"),
        DESCRIPTION("sshLogins.col.description", "Description", "The login's one-line description");

        private final GetNameDescriptionDisplay gndd;

        SshLoginColumn(String name, String displayName, String description) {
            gndd = new GetNameDescriptionDisplayImpl(name, description, displayName);
        }

        @Override
        public String getName() {
            return gndd.getName();
        }

        @Override
        public String getDisplayName() {
            return gndd.getDisplayName();
        }

        @Override
        public String getDescription() {
            return gndd.getDescription();
        }
    }

    /** The SSH Hosts page (2026-12-02): the hosts the subject keeps to connect to, and connecting to one with a picked login. */
    public enum SshHostsPage implements GetNameDescriptionDisplay {
        PAGE("sshHosts", "SSH Hosts", "Hosts you keep to connect to: a label, a host and a port, and groups of them. You pick the login when you connect."),
        NEW("sshHosts.new", "New host", "Add a host and its SSH port to your list"),
        SEARCH("sshHosts.search", "Search label, host, port, group", "Filters the hosts by label, host, port or group"),
        GROUP("sshHosts.group", "", "Shows the hosts of one group, and picks the group that Connect group signs in to"),
        ALL_GROUPS("sshHosts.group.all", "All hosts", null),
        NEW_GROUP("sshHosts.group.new", "New group", "Name a group and tick the hosts that belong to it"),
        EDIT_GROUP("sshHosts.group.edit", "Edit group", "Rename the picked group or change its hosts"),
        DELETE_GROUP("sshHosts.group.delete", "Delete group", "Delete the picked group; its hosts stay in your list"),
        DELETE_GROUP_DIALOG("sshHosts.group.delete.dialog", "Delete group", null),
        CONNECT_GROUP("sshHosts.connectGroup", "Connect group", "Open an SSH session to every host of the picked group with the picked login, after one confirmation that names each host. Each host is tried once; needs a group and one of your logins"),
        CONNECT_GROUP_DIALOG("sshHosts.connectGroup.dialog", "Connect group", null),
        COUNT("sshHosts.count", "", "How many hosts are listed"),
        EMPTY("sshHosts.empty", "No SSH hosts yet", null),
        TABLE("sshHosts.table", "SSH hosts", "Your hosts; select one to connect to it, double-click to edit it"),
        LOGIN_LABEL("sshHosts.login.label", "Login", null),
        LOGIN("sshHosts.login", "", "The login to sign in with on the selected host. A host is tied to no login: pick any of yours, or type one in the SSH client"),
        BY_HAND("sshHosts.login.byHand", "Type the login in the SSH client", null),
        CONNECT("sshHosts.connect", "Connect", "Open an SSH session to the selected host with the picked login. The host accepts the login or refuses it"),
        STATUS("sshHosts.status", "", "What the last Connect or save did"),
        HOWTO_TITLE("sshHosts.howto", "How SSH hosts work", null),
        HOWTO_TEXT("sshHosts.howto.text", "A host is a label, an address and an SSH port, kept in your encrypted store. It is tied to no login: to connect you select a host, pick a login and press Connect, and the host accepts it or refuses it. A group is a name over hosts you ticked, and a host can be in several: pick the group and a login, and Connect group signs in to all of its hosts after you confirm the list. Each host is tried once; nothing is tried by itself.", null),
        HOWTO_NEW("sshHosts.howto.new", "New host", "A label, the host name or address, and the port (22 when left empty)."),
        HOST_TITLE("sshHosts.host.title", "", "The selected host"),
        EDIT("sshHosts.host.edit", "Edit", "Change the label, the host or the port"),
        DELETE("sshHosts.host.delete", "Delete", "Delete the host from your list"),
        DELETE_DIALOG("sshHosts.host.delete.dialog", "Delete host", null),
        FACT_HOST("sshHosts.host.address", "Host", null),
        FACT_PORT("sshHosts.host.port", "Port", null),
        FACT_GROUPS("sshHosts.host.groups", "Groups", null),
        NO_GROUP("sshHosts.host.groups.none", "None", null);

        private final GetNameDescriptionDisplay gndd;

        SshHostsPage(String name, String displayName, String description) {
            gndd = new GetNameDescriptionDisplayImpl(name, description, displayName);
        }

        @Override
        public String getName() {
            return gndd.getName();
        }

        @Override
        public String getDisplayName() {
            return gndd.getDisplayName();
        }

        @Override
        public String getDescription() {
            return gndd.getDescription();
        }
    }

    /** The SSH host group editor (2026-12-04): a name and a checklist of the subject's hosts. */
    public enum SshHostGroupEditor implements GetNameDescriptionDisplay {
        EDITOR("sshHostGroupEditor", "Edit group", "Name a group and tick its hosts"),
        TITLE_NEW("sshHostGroupEditor.title.new", "New group", null),
        TITLE_EDIT("sshHostGroupEditor.title.edit", "Edit group", null),
        BACK("sshHostGroupEditor.back", "SSH Hosts", "Back to the hosts; what was changed here is not saved"),
        NAME("sshHostGroupEditor.name", "Name", null),
        NAME_FIELD("sshHostGroupEditor.name.field", "", "The group's name, unique among your groups"),
        HOSTS("sshHostGroupEditor.hosts", "Hosts", null),
        LIST("sshHostGroupEditor.list", "", "Your saved hosts; tick the ones that belong to this group"),
        MESSAGE("sshHostGroupEditor.message", "", "Why the group cannot be saved yet"),
        SAVE("sshHostGroupEditor.save", "Save", "Save the group in your store"),
        CANCEL("sshHostGroupEditor.cancel", "Cancel", "Back to the hosts without saving");

        private final GetNameDescriptionDisplay gndd;

        SshHostGroupEditor(String name, String displayName, String description) {
            gndd = new GetNameDescriptionDisplayImpl(name, description, displayName);
        }

        @Override
        public String getName() {
            return gndd.getName();
        }

        @Override
        public String getDisplayName() {
            return gndd.getDisplayName();
        }

        @Override
        public String getDescription() {
            return gndd.getDescription();
        }
    }

    /** The SSH host editor (2026-12-02): label, host, port. */
    public enum SshHostEditor implements GetNameDescriptionDisplay {
        EDITOR("sshHostEditor", "Edit host", "A host's label, its name or address, and its SSH port"),
        TITLE_NEW("sshHostEditor.title.new", "New host", null),
        TITLE_EDIT("sshHostEditor.title.edit", "Edit host", null),
        BACK("sshHostEditor.back", "SSH Hosts", "Back to the hosts; what was typed here is not saved"),
        LABEL("sshHostEditor.label", "Label", null),
        LABEL_FIELD("sshHostEditor.label.field", "", "A name for this host, unique among your hosts; the host itself when left empty"),
        HOST("sshHostEditor.host", "Host", null),
        HOST_FIELD("sshHostEditor.host.field", "", "The host name or address"),
        PORT("sshHostEditor.port", "Port", null),
        PORT_FIELD("sshHostEditor.port.field", "", "The SSH port; empty means 22"),
        MESSAGE("sshHostEditor.message", "", "Why the host cannot be saved yet"),
        SAVE("sshHostEditor.save", "Save", "Save the host in your store"),
        CANCEL("sshHostEditor.cancel", "Cancel", "Back to the hosts without saving");

        private final GetNameDescriptionDisplay gndd;

        SshHostEditor(String name, String displayName, String description) {
            gndd = new GetNameDescriptionDisplayImpl(name, description, displayName);
        }

        @Override
        public String getName() {
            return gndd.getName();
        }

        @Override
        public String getDisplayName() {
            return gndd.getDisplayName();
        }

        @Override
        public String getDescription() {
            return gndd.getDescription();
        }
    }

    /** The columns of the SSH Hosts table, in order; {@code SshHostModel} reads its headers here. */
    public enum SshHostColumn implements GetNameDescriptionDisplay {
        LABEL("sshHosts.col.label", "Label", "The host's label"),
        HOST("sshHosts.col.host", "Host", "The host name or address"),
        PORT("sshHosts.col.port", "Port", "The SSH port"),
        GROUPS("sshHosts.col.groups", "Groups", "The groups the host belongs to");

        private final GetNameDescriptionDisplay gndd;

        SshHostColumn(String name, String displayName, String description) {
            gndd = new GetNameDescriptionDisplayImpl(name, description, displayName);
        }

        @Override
        public String getName() {
            return gndd.getName();
        }

        @Override
        public String getDisplayName() {
            return gndd.getDisplayName();
        }

        @Override
        public String getDescription() {
            return gndd.getDescription();
        }
    }

    /** Every page the sidebar offers, in sidebar order (moved here from {@code Navigator.Screen}, 2026-11-01): the display name is what the sidebar, the View menu and the page title show, the description their tooltip. */
    public enum Screen implements GetNameDescriptionDisplay {
        SCAN("nav.scan", "Scan", "Targets, ports and options; the hosts, services and raw report of the run"),
        SCAN_HISTORY("nav.scanHistory", "Scan History", "Every report you ran, kept under your account"),
        PROBES("nav.probes", "Probe Library", "The bundled service probes and yours, readable in full"),
        SCRIPTS("nav.scripts", "Scripts", "Scripts you keep and send to an SSH session you opened: run or install"),
        SSH_LOGINS("nav.sshLogins", "SSH Logins", "Logins you keep for remote hosts, a password or a key pair, and connecting with one"),
        SSH_HOSTS("nav.sshHosts", "SSH Hosts", "Hosts you keep to connect to, a host and its port, and connecting to one with a login you pick"),
        CHAT("nav.chat", "Chat", "Your chats with the assistant: open one, or start a new one"),
        CAPTURE("nav.capture", "Capture", "Screen areas shot at once, kept for the chat"),
        SKILLS("nav.skills", "Skills", "Instructions the assistant carries into a chat"),
        PROVIDERS("nav.providers", "Providers", "Which of your API keys the assistant may use, and their models"),
        PROFILE("nav.profile", "Profile", "Your name, password, identifiers and addresses"),
        API_KEYS("nav.apiKeys", "API Keys", "The third-party keys the assistant borrows"),
        SETTINGS("nav.settings", "Settings", "The look and text size, the MAC vendor list, the assistant's reply timeout, and the store's backup and restore"),
        ACL("nav.acl", "Access Control", "Subjects, permissions, roles and grants (super-admin only)");

        private final GetNameDescriptionDisplay gndd;

        Screen(String name, String displayName, String description) {
            gndd = new GetNameDescriptionDisplayImpl(name, description, displayName);
        }

        @Override
        public String getName() {
            return gndd.getName();
        }

        @Override
        public String getDisplayName() {
            return gndd.getDisplayName();
        }

        @Override
        public String getDescription() {
            return gndd.getDescription();
        }

        /** The screen whose component name is {@code key}: how the sidebar's selection finds its page. */
        public static Screen byName(String key) {
            for (Screen s : values()) if (s.getName().equals(key)) return s;
            throw new IllegalArgumentException("no screen named " + key);
        }
    }

    /** The scan result's three tabs (2026-10-27, moved here from {@code ScanResultView.Tab}): the display name is the tab's title, the description its tooltip. */
    public enum ScanResultTab implements GetNameDescriptionDisplay {
        HOSTS("scanResult.tab.hosts", "Hosts", "Every host of the run: address, MAC and vendor, status, open ports, services, TLS and PQC readiness; select one for its detail"),
        SERVICES("scanResult.tab.services", "Services", "Every open port of the run, flat: host, port, service, version and what it said"),
        RAW("scanResult.tab.raw", "Raw JSON", "The report exactly as the engine wrote it");

        private final GetNameDescriptionDisplay gndd;

        ScanResultTab(String name, String displayName, String description) {
            gndd = new GetNameDescriptionDisplayImpl(name, description, displayName);
        }

        @Override
        public String getName() {
            return gndd.getName();
        }

        @Override
        public String getDisplayName() {
            return gndd.getDisplayName();
        }

        @Override
        public String getDescription() {
            return gndd.getDescription();
        }
    }

    /** The Access Control page's five views (2026-10-27, moved here from {@code SubjectSecManagerPanel.View}): the display name is the tab's title, the description its tooltip and the view's subtitle. */
    public enum AclView implements GetNameDescriptionDisplay {
        SUBJECTS("acl.view.subjects", "Subjects", "Security subjects and their principals, credentials and grants"),
        PERMISSIONS("acl.view.permissions", "Permissions", "Permission definitions, scoped by application"),
        ROLES("acl.view.roles", "Roles", "Named bundles of permissions"),
        ROLE_GROUPS("acl.view.roleGroups", "Role groups", "Bundles of roles granted together"),
        GRANTS("acl.view.grants", "Grants", "Permission, role and role-group grants bound to subjects");

        private final GetNameDescriptionDisplay gndd;

        AclView(String name, String displayName, String description) {
            gndd = new GetNameDescriptionDisplayImpl(name, description, displayName);
        }

        @Override
        public String getName() {
            return gndd.getName();
        }

        @Override
        public String getDisplayName() {
            return gndd.getDisplayName();
        }

        @Override
        public String getDescription() {
            return gndd.getDescription();
        }
    }

    /** The columns of the Probe library table, in order; {@code ProbeLibraryModel} reads its headers here and its {@code COL_*} are the ordinals. */
    public enum ProbeLibraryColumn implements GetNameDescriptionDisplay {
        NAME("probeLibrary.col.name", "Name", "The probe's name"),
        SERVICE("probeLibrary.col.service", "Service", "The service the probe identifies"),
        PORTS("probeLibrary.col.ports", "Ports", "The ports the probe declares"),
        TRANSPORT("probeLibrary.col.transport", "Transport", "tcp or udp"),
        PRIORITY("probeLibrary.col.priority", "Priority", "Higher runs first on an open port"),
        SOURCE("probeLibrary.col.source", "Origin", "a copy of a bundled probe, or written here");

        private final GetNameDescriptionDisplay gndd;

        ProbeLibraryColumn(String name, String displayName, String description) {
            gndd = new GetNameDescriptionDisplayImpl(name, description, displayName);
        }

        @Override
        public String getName() {
            return gndd.getName();
        }

        @Override
        public String getDisplayName() {
            return gndd.getDisplayName();
        }

        @Override
        public String getDescription() {
            return gndd.getDescription();
        }
    }

    /**
     * The unlock screen (2026-10-24, descriptors 2026-11-01): the splash on the left, step 1 (Open store: the
     * directory, the vault password, the first-run rows) and its texts. Step 2 is {@link SignInForm}.
     * A {@code *_FIELD} constant names an input and carries its tooltip; the constant without the suffix is
     * the form label beside it.
     */
    public enum UnlockPage implements GetNameDescriptionDisplay {
        PAGE("unlock", "", "The screen shown until a subject is signed in: open the store, then sign in"),
        SPLASH_BRAND("unlock.splash.brand", "NoSneak", null),
        SPLASH_TITLE("unlock.splash.title", "What does your network expose, and how good is its posture?", null),
        SPLASH_TAGLINE("unlock.splash.tagline", "TLS and certificate trust, running services, live hosts with their MAC and vendor. It looks and reports; it never breaks in.", null),
        SPLASH_POINT_SCANS("unlock.splash.point.scans", "Scans run from this machine under its own address. Nothing hides, nothing floods, nothing breaks in.", null),
        SPLASH_POINT_STORE("unlock.splash.point.store", "Reports, chats, captures and skills stay in a local encrypted store, opened with your own vault password and kept under your account.", null),
        SPLASH_POINT_ASSISTANT("unlock.splash.point.assistant", "The assistant runs on a provider you configure with your own API key, and sees a report only when you attach it.", null),
        FIRST_RUN_NOTE("unlock.firstRunNote", "First time here? Pick an empty folder in step 1 and NoSneak creates the vault, the encrypted database "
                + "and your operator account in one go. Installations made before October 2026 cannot be opened and say why.", null),
        STEP_OPEN("unlock.step.open", "Open store", "The directory NoSneak keeps its vault and encrypted database in"),
        STEP_SIGN_IN("unlock.step.signIn", "Sign in", "Your account in this store"),
        STORE_FORM("unlock.storeForm", "", "Step 1: where the store is and how to unlock it"),
        LOCATION("unlock.location", "Location", null),
        LOCATION_FIELD("unlock.location.field", "", "The directory NoSneak keeps its vault and encrypted database in. "
                + "An empty folder creates a new store; a folder that already holds a vault opens it."),
        LOCATION_PLACEHOLDER("unlock.location.placeholder", "No directory chosen", null),
        LOCATION_DIALOG("unlock.location.dialog", "Choose the no-sneak directory", null),
        LOCATION_CHOOSE("unlock.location.choose", "", "Choose the directory"),
        VAULT_PASSWORD("unlock.vaultPassword", "Vault password", null),
        VAULT_PASSWORD_FIELD("unlock.vaultPassword.field", "", "Unlocks the vault that holds every other secret of this store. "
                + "It is never written anywhere and it cannot be recovered or reset: keep it safe."),
        VAULT_PASSWORD_HINT("unlock.vaultPassword.hint", "The one secret every later run needs. It is never written anywhere.", null),
        VAULT_PASSWORD_WARNING("unlock.vaultPassword.warning", "Keep the vault password safe. IT IS NOT RECOVERABLE: "
                + "there is no reset, no recovery and nobody who can retrieve it. Lose it and the vault, the database "
                + "and everything they hold are gone for good.", null),
        OPERATOR("unlock.operator", "Operator username", null),
        OPERATOR_FIELD("unlock.operator.field", "", "The store's super-admin: the account you sign in with from now on."),
        OPERATOR_PASSWORD("unlock.operatorPassword", "Operator password", null),
        OPERATOR_PASSWORD_FIELD("unlock.operatorPassword.field", "", "The operator's sign-in password; different from the vault password. "
                + "It can be changed later from Account → Profile."),
        OPERATOR_CONFIRM("unlock.operatorConfirm", "Confirm operator password", null),
        OPERATOR_CONFIRM_FIELD("unlock.operatorConfirm.field", "", "Type the operator password again."),
        DB_USER("unlock.dbUser", "Database username", null),
        DB_USER_FIELD("unlock.dbUser.field", "", "The H2 database account; leave the default unless you have a reason."),
        DB_PASSWORD("unlock.dbPassword", "Database password", null),
        DB_PASSWORD_FIELD("unlock.dbPassword.field", "", "The H2 database password. Empty = generated and kept only in the vault."),
        DB_ENCRYPTION("unlock.dbEncryption", "Database encryption password", null),
        DB_ENCRYPTION_FIELD("unlock.dbEncryption.field", "", "The password that encrypts the H2 file on disk. Empty = generated and kept only in the vault."),
        DB_GENERATED_HINT("unlock.db.generatedHint", "Empty = generated and kept only in the vault.", null),
        OPEN("unlock.open", "Open", "Open the vault in the chosen directory"),
        CREATE("unlock.create", "Create", "Create the vault, the database and the operator account in the chosen directory"),
        VAULT_UNLOCKED("unlock.vaultUnlocked", "vault unlocked", "The store is open for the life of the process"),
        STORE_FAILURE("unlock.storeFailure", "", "Why the store could not be opened"),
        TEXT_SIZE_LABEL("unlock.textSize.label", "Font size", null),
        TEXT_SIZE("unlock.textSize", "", "Text size of the controls (menus, buttons, labels), in points; applies at once and is remembered"),
        TEXT_SIZE_RESET("unlock.textSize.reset", "Reset", "Back to 13 points, the size no-sneak ships with");

        private final GetNameDescriptionDisplay gndd;

        UnlockPage(String name, String displayName, String description) {
            gndd = new GetNameDescriptionDisplayImpl(name, description, displayName);
        }

        @Override
        public String getName() {
            return gndd.getName();
        }

        @Override
        public String getDisplayName() {
            return gndd.getDisplayName();
        }

        @Override
        public String getDescription() {
            return gndd.getDescription();
        }
    }

    /** Step 2 of the unlock screen: username and password, the register mode and the link that flips it (2026-11-01). */
    public enum SignInForm implements GetNameDescriptionDisplay {
        FORM("signIn", "", "Step 2: your account in this store"),
        USERNAME("signIn.username", "Username", null),
        USERNAME_FIELD("signIn.username.field", "", null),
        PASSWORD("signIn.password", "Password", null),
        PASSWORD_FIELD("signIn.password.field", "", null),
        CONFIRM("signIn.confirm", "Confirm password", null),
        CONFIRM_FIELD("signIn.confirm.field", "", null),
        SIGN_IN("signIn.signIn", "Sign in", null),
        REGISTER("signIn.register", "Register", null),
        TO_REGISTER("signIn.toRegister", "Create another account in this store", null),
        TO_SIGN_IN("signIn.toSignIn", "Already have an account? Sign in", null);

        private final GetNameDescriptionDisplay gndd;

        SignInForm(String name, String displayName, String description) {
            gndd = new GetNameDescriptionDisplayImpl(name, description, displayName);
        }

        @Override
        public String getName() {
            return gndd.getName();
        }

        @Override
        public String getDisplayName() {
            return gndd.getDisplayName();
        }

        @Override
        public String getDescription() {
            return gndd.getDescription();
        }
    }

    /** The application frame ({@code NoSneakMain.AppFrame}): its title. */
    public enum MainWindow implements GetNameDescriptionDisplay {
        WINDOW("app.window", "NoSneak", null);

        private final GetNameDescriptionDisplay gndd;

        MainWindow(String name, String displayName, String description) {
            gndd = new GetNameDescriptionDisplayImpl(name, description, displayName);
        }

        @Override
        public String getName() {
            return gndd.getName();
        }

        @Override
        public String getDisplayName() {
            return gndd.getDisplayName();
        }

        @Override
        public String getDescription() {
            return gndd.getDescription();
        }
    }

    /** The PQC registry placeholder screen ({@code PQCRegistryPanel}): two toggles over an empty card, honestly unbuilt. */
    public enum PQCRegistryPage implements GetNameDescriptionDisplay {
        PAGE("pqcRegistry", "", "A placeholder: no specification was ever settled for this screen"),
        PLACEHOLDER_LEFT("pqcRegistry.placeholder.left", "PLACEHOLDER", null),
        PLACEHOLDER_RIGHT("pqcRegistry.placeholder.right", "PLACEHOLDER", null);

        private final GetNameDescriptionDisplay gndd;

        PQCRegistryPage(String name, String displayName, String description) {
            gndd = new GetNameDescriptionDisplayImpl(name, description, displayName);
        }

        @Override
        public String getName() {
            return gndd.getName();
        }

        @Override
        public String getDisplayName() {
            return gndd.getDisplayName();
        }

        @Override
        public String getDescription() {
            return gndd.getDescription();
        }
    }

    /** The scan set-up form ({@code ScanFormPanel}, 2026-11-01): its labels, fields, check boxes, flag hints, buttons. */
    public enum ScanForm implements GetNameDescriptionDisplay {
        PANEL("scanForm", "", null),
        TARGET_CARD("scanForm.targetCard", "", null),
        SETUP_CARD("scanForm.setupCard", "", null),
        TARGETS_CLEAR("scanForm.targets.clear", "Clear", "Empty the targets"),
        TARGETS_COUNT("scanForm.targets.count", "", "How many targets are typed; a range or a CIDR block counts as one"),
        TARGETS("scanForm.targets", "Targets", null),
        TARGETS_FIELD("scanForm.targets.field", "10.0.0.0/24  host.example.com  10.0.0.5-9", "Hosts, ranges or CIDR blocks, separated by spaces or lines. Enter runs the scan, Shift+Enter starts a new line."),
        TARGETS_HINT("scanForm.targets.hint", "Hosts, ranges or CIDR blocks you own or are authorised to assess.", null),
        NETWORKS("scanForm.networks", "Local networks", "Add one of this machine's IPv4 networks to the targets"),
        NETWORKS_EMPTY("scanForm.networks.empty", "No IPv4 network on this machine", null),
        NETWORKS_FAILED("scanForm.networks.failed", "Could not read the network interfaces: ", null),
        NETWORKS_REFRESH("scanForm.networks.refresh", "Refresh", "Read the interfaces again, for a network that came up since"),
        PORTS("scanForm.ports", "Ports", null),
        PORTS_FIELD("scanForm.ports.field", "1-1024 (default when empty)", "Type a -p spec to scan other ports."),
        PORTS_EMPTY("scanForm.ports.empty", "Empty", null),
        NAME("scanForm.name", "Name (optional)", null),
        NAME_FIELD("scanForm.name.field", "e.g. Office segment, weekly", null),
        OPTIONS("scanForm.options", "Options", null),
        SERVICE_DETECTION("scanForm.serviceDetection", "Service detection", null),
        SERVICE_DETECTION_FLAG("scanForm.serviceDetection.flag", "-sV", null),
        DISCOVERY_ONLY("scanForm.discoveryOnly", "Host discovery only", null),
        DISCOVERY_ONLY_FLAG("scanForm.discoveryOnly.flag", "-sn", null),
        SKIP_PING("scanForm.skipPing", "Skip ping", null),
        SKIP_PING_FLAG("scanForm.skipPing.flag", "-Pn", null),
        UP_ONLY("scanForm.upOnly", "Live hosts only", null),
        UP_ONLY_FLAG("scanForm.upOnly.flag", "--up-only", null),
        OPEN_ONLY("scanForm.openOnly", "Open ports only", null),
        OPEN_ONLY_FLAG("scanForm.openOnly.flag", "--open", null),
        DISCOVERED_ONLY("scanForm.discoveredOnly", "Discovered hosts only", "Scan only the hosts the result below found up: they become the targets and each is checked again before it is scanned"),
        DISCOVERED_ONLY_NONE("scanForm.discoveredOnly.none", "No discovered host yet: run a scan first", null),
        TIMING("scanForm.timing", "Timing", null),
        TIMING_CONTROL("scanForm.timing.control", "", null),
        MAX_IN_FLIGHT("scanForm.maxInFlight", "Max in flight", null),
        MAX_IN_FLIGHT_FIELD("scanForm.maxInFlight.field", "", null),
        MIN_RTT("scanForm.minRtt", "Min RTT timeout (ms)", null),
        MIN_RTT_FIELD("scanForm.minRtt.field", "", null),
        PROBES("scanForm.probes", "Probes", null),
        PROBE_SLOT("scanForm.probes.slot", "", null),
        MATCH("scanForm.match", "Match", null),
        MATCH_CONTROL("scanForm.match.control", "", null),
        COMMAND("scanForm.command", "Command", null),
        COMMAND_HINT("scanForm.command.hint", "generated from the form · edit it and the form follows", null),
        COMMAND_FIELD("scanForm.command.field", "", "The command the form builds; edit it and the form follows. Enter runs the scan, Shift+Enter starts a new line."),
        COPY("scanForm.copy", "Copy", null),
        HELP("scanForm.help", "", "Command-line reference"),
        RUN("scanForm.run", "Run scan", null),
        STOP("scanForm.stop", "Stop", "Stop the running scan; what completed so far is shown, nothing is saved"),
        MESSAGE("scanForm.message", "", null);

        private final GetNameDescriptionDisplay gndd;

        ScanForm(String name, String displayName, String description) {
            gndd = new GetNameDescriptionDisplayImpl(name, description, displayName);
        }

        @Override
        public String getName() {
            return gndd.getName();
        }

        @Override
        public String getDisplayName() {
            return gndd.getDisplayName();
        }

        @Override
        public String getDescription() {
            return gndd.getDescription();
        }
    }

    /** The scan result ({@code ScanResultView}, 2026-11-01): header, state badge, buttons, tabs' contents; the tabs are {@link ScanResultTab}. */
    public enum ScanResult implements GetNameDescriptionDisplay {
        VIEW("scanResult", "", null),
        EMPTY("scanResult.empty", "Run a scan to see its hosts, services and raw report here.", null),
        TITLE("scanResult.title", "", null),
        TITLE_DEFAULT("scanResult.title.default", "Result", null),
        META("scanResult.meta", "", null),
        STATE("scanResult.state", "", null),
        STATE_STOPPED("scanResult.state.stopped", "stopped · not saved", null),
        STATE_SAVED("scanResult.state.saved", "saved to history", null),
        STATE_NOT_SAVED("scanResult.state.notSaved", "not saved", null),
        COUNTS("scanResult.counts", "", null),
        COPY("scanResult.copy", "", "Copy the raw report to the clipboard"),
        SEND("scanResult.send", "Send to assistant", null),
        RERUN("scanResult.rerun", "Scan again", "Load this scan's command, probes and name into New scan"),
        TABS("scanResult.tabs", "", null),
        HOSTS_TABLE("scanResult.hosts.table", "", null),
        SERVICES_TABLE("scanResult.services.table", "", null),
        RAW_TEXT("scanResult.raw.text", "", null);

        private final GetNameDescriptionDisplay gndd;

        ScanResult(String name, String displayName, String description) {
            gndd = new GetNameDescriptionDisplayImpl(name, description, displayName);
        }

        @Override
        public String getName() {
            return gndd.getName();
        }

        @Override
        public String getDisplayName() {
            return gndd.getDisplayName();
        }

        @Override
        public String getDescription() {
            return gndd.getDescription();
        }
    }

    /** The columns of the result's Hosts table, in order; the model's {@code COL_*} are the ordinals. */
    public enum ScanResultHostColumn implements GetNameDescriptionDisplay {
        HOST("scanResult.hosts.col.host", "Host", null),
        MAC("scanResult.hosts.col.mac", "MAC", null),
        VENDOR("scanResult.hosts.col.vendor", "Vendor", null),
        STATUS("scanResult.hosts.col.status", "Status", null),
        OPEN("scanResult.hosts.col.open", "Open", null),
        SERVICES("scanResult.hosts.col.services", "Services", null),
        TLS("scanResult.hosts.col.tls", "TLS", null),
        POSTURE("scanResult.hosts.col.posture", "PQC readiness", null);

        private final GetNameDescriptionDisplay gndd;

        ScanResultHostColumn(String name, String displayName, String description) {
            gndd = new GetNameDescriptionDisplayImpl(name, description, displayName);
        }

        @Override
        public String getName() {
            return gndd.getName();
        }

        @Override
        public String getDisplayName() {
            return gndd.getDisplayName();
        }

        @Override
        public String getDescription() {
            return gndd.getDescription();
        }
    }

    /** The columns of the result's Services table, in order. */
    public enum ScanResultServiceColumn implements GetNameDescriptionDisplay {
        HOST("scanResult.services.col.host", "Host", null),
        PORT("scanResult.services.col.port", "Port", null),
        SERVICE("scanResult.services.col.service", "Service", null),
        VERSION("scanResult.services.col.version", "Version · probe", null),
        TLS("scanResult.services.col.tls", "TLS", null);

        private final GetNameDescriptionDisplay gndd;

        ScanResultServiceColumn(String name, String displayName, String description) {
            gndd = new GetNameDescriptionDisplayImpl(name, description, displayName);
        }

        @Override
        public String getName() {
            return gndd.getName();
        }

        @Override
        public String getDisplayName() {
            return gndd.getDisplayName();
        }

        @Override
        public String getDescription() {
            return gndd.getDescription();
        }
    }

    /** The host detail pane of the result's Hosts tab (2026-11-01): its sections, key-value keys and the ports table's columns. */
    public enum HostDetail implements GetNameDescriptionDisplay {
        PANE("hostDetail", "", null),
        ADDRESS("hostDetail.address", "", null),
        SUBTITLE("hostDetail.subtitle", "", null),
        HEAD("hostDetail.head", "", null),
        SSH_OPEN("hostDetail.ssh.open", "Open SSH", "Open an SSH session to this host, on the SSH port the scan found: with one of your SSH logins, or by typing the login in the SSH client"),
        SSH_MENU("hostDetail.ssh.menu", "", null),
        SSH_CHOOSE_DIALOG("hostDetail.ssh.choose.dialog", "Open SSH", null),
        SSH_CHOOSE_TEXT("hostDetail.ssh.choose.text", "Sign in to", null),
        SSH_BY_HAND("hostDetail.ssh.byHand", "Type the login in the SSH client", null),
        SSH_FAILED_DIALOG("hostDetail.ssh.failed.dialog", "SSH login", null),
        ADAPTER("hostDetail.adapter", "Network adapter", null),
        ADAPTER_MAC("hostDetail.adapter.mac", "MAC", null),
        ADAPTER_VENDOR("hostDetail.adapter.vendor", "Vendor", null),
        PORTS("hostDetail.ports", "Ports", null),
        PORTS_TABLE("hostDetail.ports.table", "", null),
        PORT_COL_PORT("hostDetail.ports.col.port", "Port", null),
        PORT_COL_SERVICE("hostDetail.ports.col.service", "Service", null),
        PORT_COL_VERSION("hostDetail.ports.col.version", "Version · probe", null),
        IDENTIFICATIONS("hostDetail.identifications", "Identifications", null),
        TLS("hostDetail.tls", "TLS posture", null),
        TLS_PROTOCOL("hostDetail.tls.protocol", "Protocol", null),
        TLS_KEY_EXCHANGE("hostDetail.tls.keyExchange", "Key exchange", null),
        TLS_CIPHER("hostDetail.tls.cipher", "Cipher", null),
        TLS_CERTIFICATE("hostDetail.tls.certificate", "Certificate", null),
        TLS_CHAIN("hostDetail.tls.chain", "Chain", null),
        TLS_GROUPS("hostDetail.tls.groups", "Groups offered", null),
        TLS_VERSIONS("hostDetail.tls.versions", "Versions", null),
        TLS_NONE("hostDetail.tls.none", "No TLS endpoint answered on this host, so there is no posture to grade.", null),
        VERDICT("hostDetail.verdict", "", null),
        VERDICT_BADGE("hostDetail.verdict.badge", "", null),
        VERDICT_TEXT("hostDetail.verdict.text", "", null);

        private final GetNameDescriptionDisplay gndd;

        HostDetail(String name, String displayName, String description) {
            gndd = new GetNameDescriptionDisplayImpl(name, description, displayName);
        }

        @Override
        public String getName() {
            return gndd.getName();
        }

        @Override
        public String getDisplayName() {
            return gndd.getDisplayName();
        }

        @Override
        public String getDescription() {
            return gndd.getDescription();
        }
    }

    /** The signed-in window's shell (2026-11-01): the header bar, the Sign out action, the sidebar's sections and footer. */
    public enum Shell implements GetNameDescriptionDisplay {
        PANEL("shell", "", "The signed-in application: header, sidebar, one card per page, status bar"),
        BRAND("shell.brand", "NoSneak", null),
        STORE_CHIP("shell.store", "vault open", "Settings > Backup saves a copy."),
        STORE_UNKNOWN("shell.store.unknown", "store", null),
        SIGN_OUT("shell.signOut", "Sign out", "Sign out of NoSneak and return to the unlock screen"),
        SIGN_OUT_DIALOG("shell.signOut.dialog", "Sign out", null),
        SECTION_SCAN("shell.section.scan", "Scan", null),
        SECTION_SSH("shell.section.ssh", "SSH", null),
        SECTION_ASSISTANT("shell.section.assistant", "Assistant", null),
        SECTION_ACCOUNT("shell.section.account", "Account", null),
        SECTION_ADMIN("shell.section.admin", "Admin", null),
        HELP("shell.help", "Help", "Every page, and what the tool will not do"),
        VERSION("shell.version", "", "version, Java, platform, store");

        private final GetNameDescriptionDisplay gndd;

        Shell(String name, String displayName, String description) {
            gndd = new GetNameDescriptionDisplayImpl(name, description, displayName);
        }

        @Override
        public String getName() {
            return gndd.getName();
        }

        @Override
        public String getDisplayName() {
            return gndd.getDisplayName();
        }

        @Override
        public String getDescription() {
            return gndd.getDescription();
        }
    }

    /** The status bar under the pages (2026-10-27): who is signed in on the left, the MAC vendor list's state on the right. */
    public enum StatusBar implements GetNameDescriptionDisplay {
        BAR("statusBar", "", null),
        SESSION("statusBar.session", "Signed out", null),
        SIGNED_IN("statusBar.session.signedIn", "Signed in as", null),
        VENDORS("statusBar.vendors", "", "The Wireshark manufacturer list that names each host's vendor in scan reports. Settings > Sync refreshes it."),
        VENDORS_LOADING("statusBar.vendors.loading", "MAC vendors: loading…", null),
        VENDORS_PREFIX("statusBar.vendors.prefix", "MAC vendors:", null);

        private final GetNameDescriptionDisplay gndd;

        StatusBar(String name, String displayName, String description) {
            gndd = new GetNameDescriptionDisplayImpl(name, description, displayName);
        }

        @Override
        public String getName() {
            return gndd.getName();
        }

        @Override
        public String getDisplayName() {
            return gndd.getDisplayName();
        }

        @Override
        public String getDescription() {
            return gndd.getDescription();
        }
    }

    /** The menu bar of the signed-in window (File / View / Help), its dialogs and the About card (2026-11-01). */
    public enum MenuBar implements GetNameDescriptionDisplay {
        BAR("menu", "", null),
        FILE("menu.file", "File", null),
        VIEW("menu.view", "View", null),
        HELP("menu.help", "Help", null),
        SIGN_OUT("menu.file.signOut", "Sign out", "Sign out of NoSneak and return to the unlock screen"),
        SIGN_OUT_DIALOG("menu.file.signOut.dialog", "Sign out", null),
        VIEW_CHAT("menu.view.chat", "Assistant chat", null),
        TOOLS("menu.tools", "Tools", null),
        TOOLS_SSH("menu.tools.ssh", "SSH", "Open JSSH, the SSH client, with no host chosen: connect to any host from there"),
        ABOUT("menu.help.about", "About", "Name, version, Java, platform and the open vault"),
        HELP_ITEM("menu.help.help", "Help", "Every page, and what the tool will not do"),
        ABOUT_DIALOG("menu.about.dialog", "About", null),
        HELP_DIALOG("menu.help.dialog", "Help", null),
        ABOUT_CARD("menu.about", "", null),
        ABOUT_NAME("menu.about.name", "", null),
        ABOUT_TAGLINE("menu.about.tagline", "", null),
        ABOUT_SUMMARY("menu.about.summary", "", null),
        ABOUT_FACTS("menu.about.facts", "", null),
        FACT_VERSION("menu.about.version", "Version", null),
        FACT_JAVA("menu.about.java", "Java", null),
        FACT_PLATFORM("menu.about.platform", "Platform", null),
        FACT_VAULT("menu.about.vault", "Vault", null),
        VAULT_NOT_OPEN("menu.about.vault.notOpen", "(not open)", null),
        FACT_STORE("menu.about.store", "Store", null),
        ABOUT_TIPS("menu.about.tips", "Rest the pointer on any page, button, option or tab for a line on what it does.", null),
        ABOUT_HELP_LINK("menu.about.helpLink", "Help: every page, and what the tool will not do", "Open the page-by-page description");

        private final GetNameDescriptionDisplay gndd;

        MenuBar(String name, String displayName, String description) {
            gndd = new GetNameDescriptionDisplayImpl(name, description, displayName);
        }

        @Override
        public String getName() {
            return gndd.getName();
        }

        @Override
        public String getDisplayName() {
            return gndd.getDisplayName();
        }

        @Override
        public String getDescription() {
            return gndd.getDescription();
        }
    }

    /** The Access Control page (super-admin only): the tab host, and per view a search bar, a subtitle and a placeholder table; the views themselves are {@link AclView}. */
    public enum AclPage implements GetNameDescriptionDisplay {
        PAGE("acl", "", "Every subject in this store, with its permissions, roles, role groups and grants. Super-admin only."),
        TABS("acl.tabs", "", null),
        SUBJECTS_SEARCH_FIELD("acl.subjects.search.field", "", null),
        SUBJECTS_SEARCH("acl.subjects.search", "", "Search"),
        SUBJECTS_SUBTITLE("acl.subjects.subtitle", "", null),
        SUBJECTS_TABLE("acl.subjects.table", "", null),
        SUBJECTS_COL_NAME("acl.subjects.col.name", "Name", null),
        SUBJECTS_COL_PRINCIPAL("acl.subjects.col.principal", "Primary principal", null),
        SUBJECTS_COL_OWNS("acl.subjects.col.owns", "Owns", null),
        SUBJECTS_COL_ACTIONS("acl.subjects.col.actions", "", null),
        PERMISSIONS_SEARCH_FIELD("acl.permissions.search.field", "", null),
        PERMISSIONS_SEARCH("acl.permissions.search", "", "Search"),
        PERMISSIONS_SUBTITLE("acl.permissions.subtitle", "", null),
        PERMISSIONS_TABLE("acl.permissions.table", "", null),
        PERMISSIONS_COL_PERMISSION("acl.permissions.col.permission", "Permission", null),
        PERMISSIONS_COL_DESCRIPTION("acl.permissions.col.description", "Description", null),
        PERMISSIONS_COL_ACTIONS("acl.permissions.col.actions", "", null),
        ROLES_SEARCH_FIELD("acl.roles.search.field", "", null),
        ROLES_SEARCH("acl.roles.search", "", "Search"),
        ROLES_SUBTITLE("acl.roles.subtitle", "", null),
        ROLES_TABLE("acl.roles.table", "", null),
        ROLES_COL_ROLE("acl.roles.col.role", "Role", null),
        ROLES_COL_DESCRIPTION("acl.roles.col.description", "Description", null),
        ROLES_COL_ACTIONS("acl.roles.col.actions", "", null),
        ROLE_GROUPS_SEARCH_FIELD("acl.roleGroups.search.field", "", null),
        ROLE_GROUPS_SEARCH("acl.roleGroups.search", "", "Search"),
        ROLE_GROUPS_SUBTITLE("acl.roleGroups.subtitle", "", null),
        ROLE_GROUPS_TABLE("acl.roleGroups.table", "", null),
        ROLE_GROUPS_COL_GROUP("acl.roleGroups.col.group", "Role Group", null),
        ROLE_GROUPS_COL_ROLES("acl.roleGroups.col.roles", "Roles", null),
        ROLE_GROUPS_COL_ACTIONS("acl.roleGroups.col.actions", "", null),
        GRANTS_SEARCH_FIELD("acl.grants.search.field", "", null),
        GRANTS_SEARCH("acl.grants.search", "", "Search"),
        GRANTS_SUBTITLE("acl.grants.subtitle", "", null),
        GRANTS_TABLE("acl.grants.table", "", null),
        GRANTS_COL_SUBJECT("acl.grants.col.subject", "Subject", null),
        GRANTS_COL_TYPE("acl.grants.col.type", "Grant Type", null),
        GRANTS_COL_GRANTED("acl.grants.col.granted", "Granted", null),
        GRANTS_COL_ACTIONS("acl.grants.col.actions", "", null);

        private final GetNameDescriptionDisplay gndd;

        AclPage(String name, String displayName, String description) {
            gndd = new GetNameDescriptionDisplayImpl(name, description, displayName);
        }

        @Override
        public String getName() {
            return gndd.getName();
        }

        @Override
        public String getDisplayName() {
            return gndd.getDisplayName();
        }

        @Override
        public String getDescription() {
            return gndd.getDescription();
        }
    }

    /** The columns of the API keys table, in order (2026-11-04); the table model reads its headers here. */
    public enum ApiKeyColumn implements GetNameDescriptionDisplay {
        LABEL("apiKeys.col.label", "Label", "The key's label"),
        PROVIDER("apiKeys.col.provider", "Provider", "The provider the key belongs to"),
        BASE_URL("apiKeys.col.baseUrl", "Base URL", "The endpoint the key is sent to"),
        SCOPE("apiKeys.col.scope", "Scope", "The vendor's domain and app id, when the key carries them"),
        DESCRIPTION("apiKeys.col.description", "Description", "What the key is for");

        private final GetNameDescriptionDisplay gndd;

        ApiKeyColumn(String name, String displayName, String description) {
            gndd = new GetNameDescriptionDisplayImpl(name, description, displayName);
        }

        @Override
        public String getName() {
            return gndd.getName();
        }

        @Override
        public String getDisplayName() {
            return gndd.getDisplayName();
        }

        @Override
        public String getDescription() {
            return gndd.getDescription();
        }
    }

    /** The Profile page (2026-11-01 conversion): the Name block, the Password row (since 2026-11-04), the Identifiers and Addresses lists and their dialogs. */
    public enum ProfilePage implements GetNameDescriptionDisplay {
        PAGE("profile", "Profile", "Your account: name, date of birth, password, identifiers and addresses."),
        NAME_TITLE("profile.name", "Name", null),
        NAME_NOTE("profile.name.note", "How the account is shown; kept in this store under your account and nowhere else.", null),
        FIRST_NAME("profile.firstName", "First name", null),
        FIRST_NAME_FIELD("profile.firstName.field", "", null),
        LAST_NAME("profile.lastName", "Last name", null),
        LAST_NAME_FIELD("profile.lastName.field", "", null),
        DOB("profile.dob", "Date of birth", "Optional, as yyyy-mm-dd."),
        DOB_FIELD("profile.dob.field", "", "Optional, as yyyy-mm-dd."),
        SAVE("profile.save", "Save changes", null),
        STATUS("profile.status", "", null),
        SAVING("profile.status.saving", "Saving…", null),
        SAVED("profile.status.saved", "Saved.", null),
        PASSWORD("profile.password", "Password", "The password you sign in with. The vault password is a different one and is not kept here."),
        IDENTIFIERS("profile.identifiers", "Identifiers", "The names you can sign in with: usernames and email addresses. Deleting the one "
                + "you signed in with moves your account to another of them."),
        IDENTIFIERS_ADD("profile.identifiers.add", "+ Add identifier", null),
        ADD_IDENTIFIER_DIALOG("profile.identifiers.add.dialog", "Add identifier", null),
        ADD_IDENTIFIER_KIND("profile.identifiers.add.kind", "Kind", null),
        ADD_IDENTIFIER_VALUE("profile.identifiers.add.value", "Value", null),
        ADD_IDENTIFIER_VALUE_FIELD("profile.identifiers.add.value.field", "", null),
        INVALID_EMAIL_DIALOG("profile.identifiers.add.invalid.dialog", "Invalid email", null),
        DELETE_IDENTIFIER_DIALOG("profile.identifiers.delete.dialog", "Delete identifier", null),
        ADDRESSES("profile.addresses", "Addresses", "Postal addresses kept with your account, for your own records; nothing reads them."),
        ADDRESSES_ADD("profile.addresses.add", "+ Add address", null),
        ADDRESSES_EMPTY("profile.addresses.empty", "No addresses yet", null),
        DELETE_ADDRESS_DIALOG("profile.addresses.delete.dialog", "Delete address", null);

        private final GetNameDescriptionDisplay gndd;

        ProfilePage(String name, String displayName, String description) {
            gndd = new GetNameDescriptionDisplayImpl(name, description, displayName);
        }

        @Override
        public String getName() {
            return gndd.getName();
        }

        @Override
        public String getDisplayName() {
            return gndd.getDisplayName();
        }

        @Override
        public String getDescription() {
            return gndd.getDescription();
        }
    }

    /** The address detail card of the Profile page (2026-11-01 conversion): its fields, note and Save. */
    public enum AddressEditor implements GetNameDescriptionDisplay {
        EDITOR("address", "Address", null),
        NOTE("address.note", "A label or a street is enough to save it.", null),
        LABEL("address.label", "Label", "A name for it: Home, Work…"),
        LABEL_FIELD("address.label.field", "", "A name for it: Home, Work…"),
        STREET("address.street", "Street", null),
        STREET_FIELD("address.street.field", "", null),
        CITY("address.city", "City", null),
        CITY_FIELD("address.city.field", "", null),
        REGION("address.region", "State / region", null),
        REGION_FIELD("address.region.field", "", null),
        POSTAL("address.postal", "Postal code", null),
        POSTAL_FIELD("address.postal.field", "", null),
        COUNTRY("address.country", "Country", null),
        COUNTRY_FIELD("address.country.field", "", null),
        SAVE("address.save", "Save address", null),
        MISSING_DIALOG("address.missing.dialog", "Missing information", null);

        private final GetNameDescriptionDisplay gndd;

        AddressEditor(String name, String displayName, String description) {
            gndd = new GetNameDescriptionDisplayImpl(name, description, displayName);
        }

        @Override
        public String getName() {
            return gndd.getName();
        }

        @Override
        public String getDisplayName() {
            return gndd.getDisplayName();
        }

        @Override
        public String getDescription() {
            return gndd.getDescription();
        }
    }

    /** The change-password card of the Profile page (2026-11-01 conversion; on the API Keys page until 2026-11-04). */
    public enum PasswordEditor implements GetNameDescriptionDisplay {
        EDITOR("password", "Change password", null),
        NOTE("password.note", "The password you sign in with. The vault password is changed outside the app.", null),
        CURRENT("password.current", "Current password", null),
        CURRENT_FIELD("password.current.field", "", null),
        NEW("password.new", "New password", null),
        NEW_FIELD("password.new.field", "", null),
        CONFIRM("password.confirm", "Confirm new password", "Type the new password again."),
        CONFIRM_FIELD("password.confirm.field", "", "Type the new password again."),
        SUBMIT("password.submit", "Change password", null),
        ERROR_DIALOG("password.error.dialog", "Error", null);

        private final GetNameDescriptionDisplay gndd;

        PasswordEditor(String name, String displayName, String description) {
            gndd = new GetNameDescriptionDisplayImpl(name, description, displayName);
        }

        @Override
        public String getName() {
            return gndd.getName();
        }

        @Override
        public String getDisplayName() {
            return gndd.getDisplayName();
        }

        @Override
        public String getDescription() {
            return gndd.getDescription();
        }
    }

    /**
     * The API Keys page (2026-11-01 conversion; a table page in the Probe groups' shape since 2026-11-04):
     * the head, the bar, the keys table, the how-to and detail panes, the add dialog and the key editor.
     */
    public enum ApiKeysPage implements GetNameDescriptionDisplay {
        PAGE("apiKeys", "API Keys", "Keys of third-party AI providers the assistant borrows, kept sealed under your account."),
        ADD("apiKeys.add", "Add API key", "Enter a key of a third-party AI provider"),
        SEARCH("apiKeys.search", "Search label, provider, URL", "Filters the keys by label, description, provider or base URL"),
        COUNT("apiKeys.count", "", "How many keys are listed"),
        TABLE("apiKeys.table", "API keys", "Your API keys; select one to read it, double-click to edit it"),
        KEYS_EMPTY("apiKeys.keys.empty", "No API keys yet", null),
        HOWTO_TITLE("apiKeys.howto", "What a key is for", null),
        HOWTO_TEXT("apiKeys.howto.text", "An API key lets the assistant talk to a provider on your behalf. It is sealed in this "
                + "store under your account, shown in clear only to you, and sent nowhere but to its own provider. "
                + "One key can back several providers. Select a key to read it; two steps to use one:", null),
        HOWTO_ADD("apiKeys.howto.add", "Add API key", "Paste the key, give it a label, pick its provider and base URL."),
        HOWTO_PROVIDERS("apiKeys.howto.providers", "Link it on the Providers page", "The assistant uses a key only once a provider is set up with it."),
        KEY_TITLE("apiKeys.key.title", "", "The selected key"),
        EDIT("apiKeys.key.edit", "Edit", "Change the key's label, description, scope, provider or base URL"),
        FACT_DESCRIPTION("apiKeys.key.description", "Description", null),
        FACT_PROVIDER("apiKeys.key.provider", "Provider", null),
        FACT_BASE_URL("apiKeys.key.baseUrl", "Base URL", null),
        FACT_SCOPE("apiKeys.key.scope", "Scope", "The vendor's domain and app id, when the key carries them"),
        FACT_AUTH("apiKeys.key.auth", "Auth", "The auth scheme and header name the key is sent with"),
        FACT_KIND("apiKeys.key.kind", "Kind", null),
        KIND_EXTERNAL("apiKeys.key.kind.external", "third-party, sent only to its provider", null),
        KIND_INTERNAL("apiKeys.key.kind.internal", "issued here, scoped to no-sneak", null),
        FACT_SECRET("apiKeys.key.secret", "Secret", "Hidden here; Edit shows or copies it"),
        ADD_DIALOG("apiKeys.add.dialog", "Add API key", null),
        ADD_CREATE("apiKeys.add.create", "Create key", null),
        ADD_CANCEL("apiKeys.add.cancel", "Cancel", null),
        ADD_TITLE("apiKeys.add.title", "Add a third-party API key", null),
        ADD_NOTE("apiKeys.add.note", "The key is sealed in this store under your account and sent only to its own provider.", null),
        SECTION_KEY("apiKeys.section.key", "Key", null),
        SECTION_SCOPE("apiKeys.section.scope", "Scope", null),
        SECTION_ENDPOINT("apiKeys.section.endpoint", "Provider endpoint", null),
        LABEL("apiKeys.label", "Label", null),
        LABEL_EDIT_FIELD("apiKeys.label.edit.field", "", null),
        LABEL_FIELD("apiKeys.label.field", "e.g. Claude prod", null),
        DESCRIPTION("apiKeys.description", "Description", null),
        DESCRIPTION_EDIT_FIELD("apiKeys.description.edit.field", "", null),
        DESCRIPTION_FIELD("apiKeys.description.field", "What this key is for", null),
        KEY("apiKeys.key", "API key", null),
        KEY_FIELD("apiKeys.key.field", "Your API key", null),
        APP_ID("apiKeys.appId", "App ID", null),
        APP_ID_EDIT_FIELD("apiKeys.appId.edit.field", "", null),
        APP_ID_FIELD("apiKeys.appId.field", "e.g. nosneak", null),
        DOMAIN_ID("apiKeys.domainId", "Domain ID", "Both, or neither."),
        DOMAIN_ID_EDIT_FIELD("apiKeys.domainId.edit.field", "", "Both, or neither."),
        DOMAIN_ID_FIELD("apiKeys.domainId.field", "e.g. xlogistx.io", null),
        PROVIDER("apiKeys.provider", "Provider", "Pick one, or type the name of another."),
        PROVIDER_FIELD("apiKeys.provider.field", "Select or type a provider", null),
        BASE_URL("apiKeys.baseUrl", "Base URL", null),
        BASE_URL_EDIT_FIELD("apiKeys.baseUrl.edit.field", "", null),
        BASE_URL_FIELD("apiKeys.baseUrl.field", "e.g. https://api.anthropic.com", null),
        AUTH_SCHEME_FIELD("apiKeys.authScheme.field", "e.g. Bearer Token", null),
        HEADER_NAME_FIELD("apiKeys.headerName.field", "e.g. x-api-key", null),
        GENERATE_LABEL_FIELD("apiKeys.generate.label.field", "e.g Claude prod", null),
        GENERATE_KEY("apiKeys.generate.key", "API Key", null),
        GENERATE_COPY("apiKeys.generate.copy", "", "Copy"),
        GENERATE_REFRESH("apiKeys.generate.refresh", "", "Refresh"),
        COPIED("apiKeys.copied", "", "Copied (cleared from the clipboard after 60 s)"),
        EDITOR("apiKeys.edit", "Edit API key", null),
        EDIT_KEY("apiKeys.edit.key", "API key", "Copy it, or show it; it cannot be edited here. Delete the key and add the new one instead."),
        SAVE("apiKeys.edit.save", "Save", "Save"),
        ROTATE("apiKeys.edit.rotate", "", "Rotate"),
        ROTATE_EXTERNAL("apiKeys.edit.rotate.external", "", "External keys can't be rotated"),
        COPY_KEY("apiKeys.edit.copy", "", "Copy"),
        SHOW_KEY("apiKeys.edit.show", "", "Show"),
        HIDE_KEY("apiKeys.edit.hide", "", "Hide"),
        DELETE("apiKeys.edit.delete", "Delete", "Permanently delete this API key"),
        MISSING_DIALOG("apiKeys.missing.dialog", "Missing information", null),
        ERROR_DIALOG("apiKeys.error.dialog", "Error", null),
        ROTATE_DIALOG("apiKeys.rotate.dialog", "Rotate API key", null),
        DELETE_DIALOG("apiKeys.delete.dialog", "Delete API key", null);

        private final GetNameDescriptionDisplay gndd;

        ApiKeysPage(String name, String displayName, String description) {
            gndd = new GetNameDescriptionDisplayImpl(name, description, displayName);
        }

        @Override
        public String getName() {
            return gndd.getName();
        }

        @Override
        public String getDisplayName() {
            return gndd.getDisplayName();
        }

        @Override
        public String getDescription() {
            return gndd.getDescription();
        }
    }

    /** The Settings page (2026-11-01 conversion): the Appearance (2026-11-02), Sync, Assistant, Backup and Restore blocks. */
    public enum SettingsPage implements GetNameDescriptionDisplay {
        PAGE("settings", "Settings", "The look and text size, reference data this installation keeps up to date, the assistant's reply timeout and speech model, and the store's backup."),
        APPEARANCE_TITLE("settings.appearance", "Appearance", null),
        APPEARANCE_NOTE("settings.appearance.note", """
                Theme — Light or Dark, FlatLaf's own looks. A choice applies at once: the \
                pages are rebuilt on your session, so an unsent chat draft or an unsaved probe is \
                lost, and a scan in progress blocks the switch. Text size — the size of the controls' \
                text (menus, buttons, labels, fields), in points; 13 is the size no-sneak ships with. \
                Both are kept for this installation and restored before the unlock screen.""", null),
        THEME_LABEL("settings.appearance.theme.label", "Theme", null),
        THEME("settings.appearance.theme", "", "The look of every page; applies at once"),
        THEME_STATUS("settings.appearance.theme.status", "", null),
        THEME_NOTE("settings.appearance.theme.note", "Switching the theme reloads the pages", null),
        THEME_BUSY("settings.appearance.theme.busy", "Finish or stop the scan first", null),
        TEXT_SIZE_LABEL("settings.appearance.textSize.label", "Font size", null),
        TEXT_SIZE("settings.appearance.textSize", "", "Text size of the controls (menus, buttons, labels), in points; applies at once"),
        TEXT_SIZE_RESET("settings.appearance.textSize.reset", "Reset", "Back to 13 points, the size no-sneak ships with"),
        SYNC_TITLE("settings.sync", "Sync", null),
        SYNC_NOTE("settings.sync.note", """
                MAC vendors — the Wireshark manufacturer list (wireshark.org, manuf) names the vendor \
                of each host's network adapter in scan reports: the MAC and Vendor columns of the Hosts \
                tab and the Network adapter block of the host detail. It is downloaded once at the \
                first sign-in and kept in this store for every account; the status bar at the bottom \
                of the window shows its state.

                Sync downloads the current list and replaces the stored copy. Wireshark publishes a \
                new one about once a week.""", null),
        SYNC("settings.sync.button", "Sync MAC vendors", null),
        SYNC_STATUS("settings.sync.status", "", null),
        SYNC_DOWNLOADING("settings.sync.status.downloading", "Downloading the vendor list…", null),
        SYNC_LOADING("settings.sync.status.loading", "Loading the vendor list…", null),
        ASSISTANT_TITLE("settings.assistant", "Assistant", null),
        ASSISTANT_NOTE("settings.assistant.note", """
                Reply timeout — how long a request to an AI provider may wait for its answer before \
                the send is given up and reported as failed. 40 seconds is right for a responsive \
                endpoint; stretch it when the one you use is congested and sends time out, lower it \
                to fail faster. It applies to the next request of every provider and is kept for \
                this installation.""", null),
        REPLY_TIMEOUT("settings.assistant.replyTimeout", "", "Seconds a provider may take to answer one request, "
                + io.xlogistx.nosneak.app.ui.utility.AppPrefs.AI_TIMEOUT_MIN + " to " + io.xlogistx.nosneak.app.ui.utility.AppPrefs.AI_TIMEOUT_MAX
                + "; the default is " + io.xlogistx.nosneak.app.ui.utility.AppPrefs.AI_TIMEOUT_DEFAULT + "."),
        REPLY_TIMEOUT_LABEL("settings.assistant.replyTimeout.label", "Reply timeout", null),
        REPLY_TIMEOUT_UNIT("settings.assistant.replyTimeout.unit", "seconds", null),
        SPEECH_NOTE("settings.assistant.speech.note", """
                Speech model — the microphone in the chat's input box turns what you say into text \
                on this machine, with a whisper model file; nothing you say is sent anywhere. Pick a \
                model in the list: one marked not downloaded is fetched by Download and kept in the \
                speech-models folder beside your store, a downloaded one is used as soon as you pick it. Smaller \
                models are faster, larger ones more accurate. Choose file uses a model file you \
                already have. Language is English unless you pick Auto, which lets the engine detect \
                it and needs a multilingual model.""", null),
        SPEECH_MODEL_LABEL("settings.assistant.speech.label", "Speech model", null),
        SPEECH_MODEL("settings.assistant.speech.model", "",
                "The whisper model the chat's microphone uses: one of the models offered for download, or a file of yours"),
        SPEECH_LANGUAGE_LABEL("settings.assistant.speech.language.label", "Language", null),
        SPEECH_LANGUAGE("settings.assistant.speech.language", "",
                "English, or Auto to let the engine detect the language of what you say (Auto needs a multilingual model, not an English-only .en one)"),
        SPEECH_LANGUAGE_ENGLISH("settings.assistant.speech.language.english", "English", null),
        SPEECH_LANGUAGE_AUTO("settings.assistant.speech.language.auto", "Auto", null),
        SPEECH_DOWNLOAD("settings.assistant.speech.download", "Download", "Fetch the picked model into the speech-models folder beside your store and use it"),
        SPEECH_CHOOSE("settings.assistant.speech.choose", "Choose file", "Use a model file you already have on this machine"),
        SPEECH_STATUS("settings.assistant.speech.status", "", null),
        SPEECH_CHOOSE_DIALOG("settings.assistant.speech.choose.dialog", "Speech model", null),
        SPEECH_CHOICE_NONE("settings.assistant.speech.choice.none", "None", null),
        SPEECH_TAG_ENGLISH("settings.assistant.speech.tag.english", "English only", null),
        SPEECH_TAG_MULTILINGUAL("settings.assistant.speech.tag.multilingual", "multilingual", null),
        SPEECH_TAG_DOWNLOADED("settings.assistant.speech.tag.downloaded", "downloaded", null),
        SPEECH_TAG_NOT_DOWNLOADED("settings.assistant.speech.tag.notDownloaded", "not downloaded", null),
        SPEECH_TAG_FOLDER("settings.assistant.speech.tag.folder", "in the models folder", null),
        SPEECH_TAG_FILE("settings.assistant.speech.tag.file", "your file", null),
        SPEECH_TAG_MISSING("settings.assistant.speech.tag.missing", "not found", null),
        SPEECH_NONE("settings.assistant.speech.none", "No model set: the microphone in the chat says so when clicked", null),
        SPEECH_READY("settings.assistant.speech.ready", "In use:", null),
        SPEECH_MISSING("settings.assistant.speech.missing", "Not downloaded yet: press Download to fetch it into", null),
        SPEECH_DOWNLOADING("settings.assistant.speech.downloading", "Downloading…", null),
        BACKUP_TITLE("settings.backup", "Backup", null),
        BACKUP_NOTE("settings.backup.note", """
                Exports every record in this store — accounts and their API keys, scan reports, chats, \
                captures, skills, probes and the MAC vendor list — as one zip archive.

                The archive itself is not encrypted; the sealed values in it (API keys and other \
                secrets) can only be opened again with this installation's vault, so keep the file \
                somewhere you would keep the vault, and keep the vault. Scan reports in it carry \
                your network's layout, so treat it as sensitive.""", null),
        EXPORT("settings.backup.export", "Export backup", null),
        BACKUP_STATUS("settings.backup.status", "", null),
        EXPORTING("settings.backup.status.exporting", "Exporting…", null),
        EXPORTED("settings.backup.status.exported", "Exported", null),
        EXPORT_DIALOG("settings.backup.export.dialog", "Export backup", null),
        BACKUP_ERROR_DIALOG("settings.backup.error.dialog", "Backup", null),
        RESTORE_TITLE("settings.restore", "Restore", null),
        RESTORE_NOTE("settings.restore.note", """
                Loads a backup archive back into this store: accounts and their API keys, scan reports, \
                chats, captures, skills, probes and the MAC vendor list, all under the accounts that \
                owned them. The vault is not touched; sealed values in the archive open only with the \
                vault they were exported under.

                Merge keeps what is already here and adds or overwrites records from the archive. \
                Replace clears the store first, so it ends up holding exactly what the archive holds.

                You are signed out when the restore finishes — the account you are signed in as may \
                have been rewritten or removed by it. Sign in again to carry on.""", null),
        RESTORE_MODE("settings.restore.mode", "", null),
        RESTORE_MODE_MERGE("settings.restore.mode.merge", "Merge into this store", null),
        RESTORE_MODE_REPLACE("settings.restore.mode.replace", "Replace this store", null),
        RESTORE("settings.restore.button", "Restore backup", null),
        RESTORE_STATUS("settings.restore.status", "", null),
        RESTORING("settings.restore.status.restoring", "Restoring…", null),
        RESTORED("settings.restore.status.restored", "Restored", null),
        RESTORE_DIALOG("settings.restore.dialog", "Restore backup", null),
        RESTORE_ERROR_DIALOG("settings.restore.error.dialog", "Restore", null);

        private final GetNameDescriptionDisplay gndd;

        SettingsPage(String name, String displayName, String description) {
            gndd = new GetNameDescriptionDisplayImpl(name, description, displayName);
        }

        @Override
        public String getName() {
            return gndd.getName();
        }

        @Override
        public String getDisplayName() {
            return gndd.getDisplayName();
        }

        @Override
        public String getDescription() {
            return gndd.getDescription();
        }
    }

    /** The Scan page (2026-11-01): the head under the sidebar's Scan item, the probe chips and their Add probe action, and the page's dialog titles. */
    public enum ScanPage implements GetNameDescriptionDisplay {
        PAGE("scanPage", "", "The scan set-up, its probes and the run's result"),
        SUBTITLE("scanPage.subtitle", "Scan the targets hosts and see which ports and services are exposed.", null),
        NEW_SCAN("scanPage.newScan", "New scan", "Start over: clear the targets, ports, name, options, probes and the last result"),
        PROBES_AREA("scanPage.probes.area", "none · no probing", "The probes this scan runs. Read-only: tick and untick them under Add probe, or tick Service detection for all"),
        PROBES_COUNT("scanPage.probes.count", "", null),
        ADD_PROBE("scanPage.probes.add", "Add probe", "Tick or untick probes and groups, or unselect all"),
        SESSION_ENDED_DIALOG("scanPage.sessionEnded.dialog", "Scan", null),
        USAGE_DIALOG("scanPage.usage.dialog", "Usage", null),
        SEND_TO_CHAT_DIALOG("scanPage.sendToChat.dialog", "Send to chat", null);

        private final GetNameDescriptionDisplay gndd;

        ScanPage(String name, String displayName, String description) {
            gndd = new GetNameDescriptionDisplayImpl(name, description, displayName);
        }

        @Override
        public String getName() {
            return gndd.getName();
        }

        @Override
        public String getDisplayName() {
            return gndd.getDisplayName();
        }

        @Override
        public String getDescription() {
            return gndd.getDescription();
        }
    }

    /** The Add probe popup's probe sections (the GROUPS section is {@link ProbeGroupMenu}): a header, an empty text and an All item per section. */
    public enum ProbeMenu implements GetNameDescriptionDisplay {
        MENU("probeMenu", "", null),
        SECTION_PROBES("probeMenu.probes", "Probes", null),
        EMPTY_PROBES("probeMenu.probes.empty", "No probes yet", null),
        ALL("probeMenu.all", "All", null),
        NONE("probeMenu.none", "Unselect all", "Untick every probe");

        private final GetNameDescriptionDisplay gndd;

        ProbeMenu(String name, String displayName, String description) {
            gndd = new GetNameDescriptionDisplayImpl(name, description, displayName);
        }

        @Override
        public String getName() {
            return gndd.getName();
        }

        @Override
        public String getDisplayName() {
            return gndd.getDisplayName();
        }

        @Override
        public String getDescription() {
            return gndd.getDescription();
        }
    }

    /** The Probe library page (2026-10-26): head, bar, table, the how-to card with nothing selected and the selected probe's card; the columns are {@link ProbeLibraryColumn} (the All / Bundled / Mine segment went on 2026-11-02 with the one probe source). */
    public enum ProbeLibraryPage implements GetNameDescriptionDisplay {
        PAGE("probeLibrary", "Probe library", "Every probe a scan can run, stored under your account"),
        TITLE("probeLibrary.title", "Probe library", null),
        SUBTITLE("probeLibrary.subtitle", "The service probes a scan can run. The bundled set was copied to your account at your first sign-in, so every probe is yours to edit. Select one to read it.", null),
        WRITE_WITH_ASSISTANT("probeLibrary.writeWithAssistant", "Write with the assistant", "Hand the assistant the probe definition and ask it for a probe"),
        NEW_PROBE("probeLibrary.newProbe", "New probe", null),
        SEARCH("probeLibrary.search", "Search name, service, port", null),
        COUNT("probeLibrary.count", "", null),
        TABLE("probeLibrary.table", "", null),
        DEFINITION("probeLibrary.definition", "Probe definition", "The contract a probe file follows, with examples"),
        RESTORE("probeLibrary.restore", "Restore bundled probes", "Add back any bundled probe you no longer have; nothing you changed is touched"),
        RESTORE_DIALOG("probeLibrary.restore.dialog", "Restore bundled probes", null),
        RESTORE_NONE("probeLibrary.restore.none", "Nothing to restore: every bundled probe is in your library.", null),
        RESTORE_DONE("probeLibrary.restore.done", "restored.", null),
        HOWTO_TITLE("probeLibrary.howto", "How to add a probe", null),
        HOWTO_TEXT("probeLibrary.howto.text", "A probe is one JSON file: a small state machine that connects, sends the minimum the protocol needs, matches the reply and records the service. Select a probe on the left to read it. Three ways to add one:", null),
        HOWTO_EDIT("probeLibrary.howto.edit", "Edit any probe", "Pick one on the left and Edit; the bundled copies are yours to change, and Restore bundled probes brings an original back."),
        HOWTO_ASK("probeLibrary.howto.ask", "Write with the assistant", "It gets the probe definition and returns the JSON; one click on the reply saves it here."),
        HOWTO_NEW("probeLibrary.howto.new", "New probe", "Start from an empty editor, with the Probe definition one click away."),
        PROBE_TITLE("probeLibrary.probe.title", "", null),
        EDIT("probeLibrary.probe.edit", "Edit", null),
        DELETE("probeLibrary.probe.delete", "Delete", null),
        DELETE_DIALOG("probeLibrary.probe.delete.dialog", "Delete probe", null),
        SOURCE("probeLibrary.probe.source", "", null),
        FACT_DESCRIPTION("probeLibrary.probe.fact.description", "Description", null),
        FACT_SERVICE("probeLibrary.probe.fact.service", "Service", null),
        FACT_TRANSPORT("probeLibrary.probe.fact.transport", "Transport", null),
        FACT_PORTS("probeLibrary.probe.fact.ports", "Ports", null),
        FACT_PRIORITY("probeLibrary.probe.fact.priority", "Priority", null),
        FACT_PORT_SCOPED("probeLibrary.probe.fact.portScoped", "Port-scoped", null),
        FACT_WATCHDOG("probeLibrary.probe.fact.watchdog", "Watchdog", null),
        FACT_STATES("probeLibrary.probe.fact.states", "States", null),
        FACT_SOURCE("probeLibrary.probe.fact.source", "Origin", null),
        SOURCE_MINE("probeLibrary.probe.source.mine", "written here, stored under your account", null),
        SOURCE_BUNDLED("probeLibrary.probe.source.bundled", "a copy of the probe bundled with no-sneak, stored under your account", null),
        BADGE_BUNDLED("probeLibrary.badge.bundled", "bundled copy", null),
        BADGE_MINE("probeLibrary.badge.mine", "mine", null);

        private final GetNameDescriptionDisplay gndd;

        ProbeLibraryPage(String name, String displayName, String description) {
            gndd = new GetNameDescriptionDisplayImpl(name, description, displayName);
        }

        @Override
        public String getName() {
            return gndd.getName();
        }

        @Override
        public String getDisplayName() {
            return gndd.getDisplayName();
        }

        @Override
        public String getDescription() {
            return gndd.getDescription();
        }
    }

    /** The Probe definition card: PROBE-DEFINITION.md rendered in the app, behind the library bar's Probe definition button. */
    public enum ProbeDefinitionPage implements GetNameDescriptionDisplay {
        PAGE("probeDefinition", "Probe definition", null),
        SUBTITLE("probeDefinition.subtitle", "no-sneak-core/PROBE-DEFINITION.md: what a probe.json may contain, every action, the validation rules and worked examples.", null);

        private final GetNameDescriptionDisplay gndd;

        ProbeDefinitionPage(String name, String displayName, String description) {
            gndd = new GetNameDescriptionDisplayImpl(name, description, displayName);
        }

        @Override
        public String getName() {
            return gndd.getName();
        }

        @Override
        public String getDisplayName() {
            return gndd.getDisplayName();
        }

        @Override
        public String getDescription() {
            return gndd.getDescription();
        }
    }

    /** The Write a probe with the assistant dialog (2026-10-26): what to detect and where, then the Chat page opens with the request typed. */
    public enum AskProbe implements GetNameDescriptionDisplay {
        DIALOG("askProbe.dialog", "Write a probe with the assistant", null),
        SERVICE("askProbe.service", "Service", null),
        SERVICE_FIELD("askProbe.service.field", "", null),
        PORT("askProbe.port", "Port", null),
        PORT_FIELD("askProbe.port.field", "", null),
        HINT("askProbe.hint", "The assistant gets PROBE-DEFINITION.md with the request and answers with one JSON object; the reply carries a Save as probe button.", null),
        FAILED_DIALOG("askProbe.failed.dialog", "Write with the assistant", null);

        private final GetNameDescriptionDisplay gndd;

        AskProbe(String name, String displayName, String description) {
            gndd = new GetNameDescriptionDisplayImpl(name, description, displayName);
        }

        @Override
        public String getName() {
            return gndd.getName();
        }

        @Override
        public String getDisplayName() {
            return gndd.getDisplayName();
        }

        @Override
        public String getDescription() {
            return gndd.getDescription();
        }
    }

    /** The Scan history page (2026-10-24): head, search and count, the row actions, and the dialog titles; the columns are {@link ScanHistoryColumn}. */
    public enum ScanHistoryPage implements GetNameDescriptionDisplay {
        PAGE("scanHistory", "Scan history", "Every completed scan you ran, kept under your account"),
        TITLE("scanHistory.title", "Scan history", null),
        SUBTITLE("scanHistory.subtitle", "Every completed scan you ran, kept in this store under your account only. Stopped scans are not saved.", null),
        NEW_SCAN("scanHistory.newScan", "New scan", null),
        SEARCH("scanHistory.search", "Search by name, target or command", null),
        COUNT("scanHistory.count", "", null),
        COUNT_EMPTY("scanHistory.count.empty", "No scans yet", null),
        TABLE("scanHistory.table", "", null),
        VIEW("scanHistory.view", "View", null),
        AGAIN("scanHistory.again", "Scan again", "Load this scan's command, probes and name into New scan"),
        AGAIN_DIALOG("scanHistory.again.dialog", "Scan again", null),
        DISCOVERED_ONLY("scanHistory.discoveredOnly", "Discovered hosts only", "Scan again targets only the hosts this scan found up; each is checked again before it is scanned"),
        DISCOVERED_NONE("scanHistory.discoveredOnly.none", "This scan found no host up, so there is nothing to scan again.", null),
        COPY_COMMAND("scanHistory.copyCommand", "Copy command", null),
        COPY_RESULT("scanHistory.copyResult", "Copy result", null),
        SEND("scanHistory.send", "Send to assistant", null),
        DELETE("scanHistory.delete", "Delete", null),
        DELETE_DIALOG("scanHistory.delete.dialog", "Delete scan", null),
        DELETE_ALL("scanHistory.deleteAll", "Delete all", "Delete every scan in your history"),
        DELETE_ALL_DIALOG("scanHistory.deleteAll.dialog", "Delete all scans", null),
        NOT_FOUND_DIALOG("scanHistory.notFound.dialog", "Not found", null);

        private final GetNameDescriptionDisplay gndd;

        ScanHistoryPage(String name, String displayName, String description) {
            gndd = new GetNameDescriptionDisplayImpl(name, description, displayName);
        }

        @Override
        public String getName() {
            return gndd.getName();
        }

        @Override
        public String getDisplayName() {
            return gndd.getDisplayName();
        }

        @Override
        public String getDescription() {
            return gndd.getDescription();
        }
    }

    /** The columns of the Scan history table, in order; {@code ScanPanel.HistoryModel} reads its headers here. */
    public enum ScanHistoryColumn implements GetNameDescriptionDisplay {
        SCAN("scanHistory.col.scan", "Scan", "The scan's name, or its targets"),
        COMMAND("scanHistory.col.command", "Command", "The command the scan ran with"),
        WHEN("scanHistory.col.when", "When", "When the scan was run"),
        HOSTS_UP("scanHistory.col.hostsUp", "Hosts up", "Hosts that answered"),
        OPEN_PORTS("scanHistory.col.openPorts", "Open ports", "Open ports found across the hosts");

        private final GetNameDescriptionDisplay gndd;

        ScanHistoryColumn(String name, String displayName, String description) {
            gndd = new GetNameDescriptionDisplayImpl(name, description, displayName);
        }

        @Override
        public String getName() {
            return gndd.getName();
        }

        @Override
        public String getDisplayName() {
            return gndd.getDisplayName();
        }

        @Override
        public String getDescription() {
            return gndd.getDescription();
        }
    }

    /** The card that shows a stored report opened from the history, with its way back. */
    public enum ViewScanPage implements GetNameDescriptionDisplay {
        PAGE("viewScan", "", "A stored report, in the same tables as a fresh run"),
        BACK("viewScan.back", "Back to history", null);

        private final GetNameDescriptionDisplay gndd;

        ViewScanPage(String name, String displayName, String description) {
            gndd = new GetNameDescriptionDisplayImpl(name, description, displayName);
        }

        @Override
        public String getName() {
            return gndd.getName();
        }

        @Override
        public String getDisplayName() {
            return gndd.getDisplayName();
        }

        @Override
        public String getDescription() {
            return gndd.getDescription();
        }
    }

    /** The probe editor card (2026-10-26): the JSON draft, Check, Save, the name read from the JSON, and the help line. */
    public enum ProbeEditor implements GetNameDescriptionDisplay {
        PAGE("probeEditor", "Probe editor", null),
        BACK("probeEditor.back", "", "Back to the library"),
        TITLE("probeEditor.title", "", null),
        TITLE_NEW("probeEditor.title.new", "New probe", null),
        TITLE_EDIT("probeEditor.title.edit", "Edit probe", null),
        HELP_ONE("probeEditor.help.one", "One JSON object. See the", null),
        HELP_DEFINITION("probeEditor.help.definition", "Probe definition", null),
        HELP_OR("probeEditor.help.or", ", or let the", null),
        HELP_ASK("probeEditor.help.ask", "assistant write it", null),
        SAVE("probeEditor.save", "Save", null),
        CHECK("probeEditor.check", "Check", "Validate the draft the way the engine will"),
        NAME("probeEditor.name", "", null),
        NAME_PENDING("probeEditor.name.pending", "Name: taken from the JSON once it is valid", null),
        NAME_PREFIX("probeEditor.name.prefix", "Name:", null),
        NAME_TAKEN("probeEditor.name.taken", "A probe of yours already has the name", null),
        NAME_FORM("probeEditor.name.form", "Probe names are lower-case and trimmed: name it", null),
        SOURCE("probeEditor.source", "", null),
        INVALID_DIALOG("probeEditor.invalid.dialog", "Not a valid probe", null),
        SAVED_DIALOG("probeEditor.saved.dialog", "Probe", null);

        private final GetNameDescriptionDisplay gndd;

        ProbeEditor(String name, String displayName, String description) {
            gndd = new GetNameDescriptionDisplayImpl(name, description, displayName);
        }

        @Override
        public String getName() {
            return gndd.getName();
        }

        @Override
        public String getDisplayName() {
            return gndd.getDisplayName();
        }

        @Override
        public String getDescription() {
            return gndd.getDescription();
        }
    }

    /**
     * The look (2026-11-02, the Appearance block of the Settings page): FlatLaf's own cores,
     * chosen per installation ({@code AppPrefs.theme()}, stored by {@link #getName()}), installed
     * before the unlock screen ({@code NoSneakMain.installLookAndFeel}) and switched live by
     * rebuilding the pages ({@code NoSneakMain.AppFrame.applyTheme}). Dark is FlatLaf's macOS Dark
     * palette ({@code FlatMacDarkLaf extends FlatDarkLaf}, a near-black ground that works on every
     * system; the grey FlatDark and Darcula were tried first on 2026-11-02 and dropped, the maintainer
     * wanting one dark look), so {@code themes/FlatDarkLaf.properties} gives the {@code xlogistx.*}
     * tokens their dark values.
     */
    public enum Theme implements GetNameDescriptionDisplay {
        LIGHT("light", "Light", "The look no-sneak ships with", false, FlatLightLaf::setup),
        DARK("dark", "Dark", "A near-black ground with light text (FlatLaf's macOS Dark palette, on every system)", true, FlatMacDarkLaf::setup);

        private final GetNameDescriptionDisplay gndd;
        private final boolean dark;
        private final BooleanSupplier installer;

        Theme(String name, String displayName, String description, boolean dark, BooleanSupplier installer) {
            gndd = new GetNameDescriptionDisplayImpl(name, description, displayName);
            this.dark = dark;
            this.installer = installer;
        }

        /** Whether the look is a dark one (light text on dark surfaces). */
        public boolean isDark() {
            return dark;
        }

        /** Installs the look and feel (FlatLaf's {@code setup}); the caller refreshes open windows. */
        public boolean setup() {
            return installer.getAsBoolean();
        }

        /** The theme stored under {@code name}; {@link #LIGHT} for null or an unknown name. */
        public static Theme of(String name) {
            for (Theme t : values()) {
                if (t.getName().equalsIgnoreCase(name)) return t;
            }
            return LIGHT;
        }

        @Override
        public String getName() {
            return gndd.getName();
        }

        @Override
        public String getDisplayName() {
            return gndd.getDisplayName();
        }

        @Override
        public String getDescription() {
            return gndd.getDescription();
        }
    }

    // ---- enums are added above this line; one per panel or feature ----
}
