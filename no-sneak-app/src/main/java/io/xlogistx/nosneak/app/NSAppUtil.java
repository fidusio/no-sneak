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
        HOWTO_NEW("probeGroups.howto.new", "New group", "Name it, select its probes in the checklist, Save."),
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
        ALL("probeGroupEditor.all", "All", "Select or unselect every probe of this section"),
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
        HEADER("probeMenu.groups", "GROUPS", "Saved groups: selecting one adds the group's probes, unselecting it removes them"),
        EMPTY("probeMenu.groups.empty", "No groups yet — save selected probes as a group", null),
        SAVE_AS("probeMenu.groups.saveAs", "Save selected as group…", "Keep the selected probes as a named group to select again in one go"),
        SAVE_AS_DIALOG("probeMenu.groups.saveAs.dialog", "Save selected probes as a group", null),
        SAVE_AS_NAME("probeMenu.groups.saveAs.name", "Name", "The group's name; a group of yours with the same name is updated"),
        SAVE_AS_NAME_FIELD("probeMenu.groups.saveAs.name.field", "web-tier, mail, everything-tls…", "The group's name; a group of yours with the same name is updated"),
        SAVE_AS_DESCRIPTION("probeMenu.groups.saveAs.description", "Description", "One line, optional"),
        SAVE_AS_DESCRIPTION_FIELD("probeMenu.groups.saveAs.description.field", "optional, one line", "One line, optional"),
        SAVE_AS_PROBES("probeMenu.groups.saveAs.probes", "Probes", "The selected probes, in catalog order, as the group will store them");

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
        WRITE_WITH_ASSISTANT("scripts.writeWithAssistant", "Write with the assistant", "Say what the script should do; the request is typed into the chat for you to send"),
        ASK_DIALOG("scripts.ask.dialog", "Write a script with the assistant", null),
        ASK_LABEL("scripts.ask.label", "What should the script do?", null),
        ASK_FIELD("scripts.ask.field", "show the disk usage and the ten largest folders", "What the script should do, in your own words"),
        ASK_HINT("scripts.ask.hint", "The request is typed into the open chat; you press Send. The reply carries a Save as script button that brings the script back here.", null),
        ASK_FAILED_DIALOG("scripts.ask.failed.dialog", "Write with the assistant", null),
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
        INSTALL_IN("scripts.installIn", "Install in folder", "Pick a folder on the server, then write the selected scripts there as files under their own file names. With several sessions selected, the folders of the first one are shown and the same folder is used on all"),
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
        NEW_GROUP("sshHosts.group.new", "New group", "Name a group and select the hosts that belong to it"),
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
        HOWTO_TEXT("sshHosts.howto.text", "A host is a label, an address and an SSH port, kept in your encrypted store. It is tied to no login: to connect you select a host, pick a login and press Connect, and the host accepts it or refuses it. A group is a name over hosts you selected, and a host can be in several: pick the group and a login, and Connect group signs in to all of its hosts after you confirm the list. Each host is tried once; nothing is tried by itself.", null),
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
        EDITOR("sshHostGroupEditor", "Edit group", "Name a group and select its hosts"),
        TITLE_NEW("sshHostGroupEditor.title.new", "New group", null),
        TITLE_EDIT("sshHostGroupEditor.title.edit", "Edit group", null),
        BACK("sshHostGroupEditor.back", "SSH Hosts", "Back to the hosts; what was changed here is not saved"),
        NAME("sshHostGroupEditor.name", "Name", null),
        NAME_FIELD("sshHostGroupEditor.name.field", "", "The group's name, unique among your groups"),
        HOSTS("sshHostGroupEditor.hosts", "Hosts", null),
        LIST("sshHostGroupEditor.list", "", "Your saved hosts; check the box of each one that belongs to this group"),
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

    /**
     * A display text with its values filled in (2026-12-04): the constant's display name is a
     * {@link String#format} template ({@code %s}, {@code %d}). Every message a page says —
     * a status line, a question, a refusal — is a constant here, like its labels.
     */
    public static String text(GetNameDescriptionDisplay template, Object... values) {
        return String.format(java.util.Locale.ROOT, template.getDisplayName(), values);
    }

    /** What the Scripts page says (2026-12-04): its refusals, its questions and its status lines. The description says when. */
    public enum ScriptsText implements GetNameDescriptionDisplay {
        CHAT_TARGET("scripts.text.chat.target", "script", "The word after Save as on an assistant reply"),
        CHAT_PROMPT("scripts.text.chat.prompt", "Write a shell script that does this: %s\n\nAnswer with the whole script in one fenced code block. Start it with #!/bin/sh, use only standard commands, and add a short comment at the top that says what it does.", "The request typed into the chat by Write with the assistant"),
        CHAT_EMPTY("scripts.text.chat.empty", "This reply has no text to save as a script.", "Save as script on an empty reply"),
        CHAT_REVIEW("scripts.text.chat.review", "From the assistant: read it, give it a name, then Save.", "The editor opened on a script from the chat"),
        NO_NAME("scripts.text.noName", "Give the script a name.", "A script saved with no name"),
        NAME_TOO_LONG("scripts.text.nameTooLong", "A script name is at most %d characters.", "A name over the limit"),
        NAME_TAKEN("scripts.text.nameTaken", "A script of yours already has the name \"%s\".", "A name another script has"),
        EMPTY("scripts.text.empty", "The script is empty.", "A script with no text"),
        TOO_BIG("scripts.text.tooBig", "A script is at most 1 MB.", "A script over the size limit"),
        BAD_PATH("scripts.text.badPath", "The install path must name a file, such as %s.", "An install path that is a folder"),
        NOT_OVER_KEYS("scripts.text.notOverKeys", "A script is not installed over authorized_keys: that would remove the keys already there.", "An install path that is authorized_keys"),
        BAD_PERMISSIONS("scripts.text.badPermissions", "Permissions are an octal mode such as 0755.", "Permissions that are not an octal mode"),
        SCRIPTS_ONE("scripts.text.one", "1 script", "A count of one"),
        SCRIPTS_MANY("scripts.text.many", "%d scripts", "A count of several"),
        SCRIPTS_SHOWN("scripts.text.shown", "%d of %d scripts", "The count while a search hides some"),
        SESSIONS_MANY("scripts.text.sessions", "%d sessions", "Several sessions, counted"),
        THIS_SCRIPT("scripts.text.thisScript", "this script", "One script, in a question"),
        THESE_SCRIPTS("scripts.text.theseScripts", "these %d scripts", "Several scripts, in a question"),
        CONFIRM_RUN_ONE("scripts.text.confirm.run.one", "Run %s in the terminal of %s?\nThe lines are typed into whatever that terminal is showing now.\n", "Asked before Run on one session"),
        CONFIRM_RUN_MANY("scripts.text.confirm.run.many", "Run %s in the terminals of these %d sessions, at the same time?\nThe lines are typed into whatever each terminal is showing now.\n", "Asked before Run on several sessions"),
        CONFIRM_INSTALL_ONE("scripts.text.confirm.install.one", "Install %s as files on %s?\nA file already at a path is replaced.\n", "Asked before Install on one session"),
        CONFIRM_INSTALL_MANY("scripts.text.confirm.install.many", "Install %s as files on these %d sessions, at the same time?\nA file already at a path is replaced.\n", "Asked before Install on several sessions"),
        CONFIRM_SCRIPT("scripts.text.confirm.script", "\n  %s", "A script named in the question"),
        CONFIRM_SCRIPT_PATH("scripts.text.confirm.scriptPath", "\n  %s  →  %s  (%s)", "A script named in the Install question, with its path and permissions"),
        CONFIRM_SESSIONS("scripts.text.confirm.sessions", "\n\nSessions:", "The head of the sessions named in the question"),
        CONFIRM_SESSION("scripts.text.confirm.session", "\n  %s", "A session named in the question"),
        SENDING("scripts.text.sending", "Sending to %s…", "While Run is at work"),
        BROWSING("scripts.text.browsing", "Reading the folders of %s…", "While the folder window of Install in folder opens"),
        BROWSE_FAILED("scripts.text.browse.failed", "The folders of %s could not be read: %s", "The folder window of Install in folder did not open"),
        INSTALLING("scripts.text.installing", "Installing on %s…", "While Install is at work"),
        NO_REASON("scripts.text.noReason", "no reason given", "A failure the SSH client gave no reason for"),
        FAILED_AT("scripts.text.failedAt", "%s: %s", "The script a send stopped at, and why"),
        SESSION_FAILED("scripts.text.sessionFailed", "%s at %s", "The session a send stopped on, and where"),
        SENT_ONE("scripts.text.sent.one", "%s sent to %s. The output is in its terminal.", "Run finished on one session"),
        INSTALLED_ONE("scripts.text.installed.one", "%s installed on %s.", "Install finished on one session"),
        STOPPED("scripts.text.stopped", "Stopped at %s", "A send to one session stopped at its first script"),
        STOPPED_AFTER_SENT("scripts.text.stopped.sent", "Stopped at %s (%s sent to %s before it)", "Run on one session stopped after some scripts"),
        STOPPED_AFTER_INSTALLED("scripts.text.stopped.installed", "Stopped at %s (%s installed on %s before it)", "Install on one session stopped after some scripts"),
        SENT_MANY("scripts.text.sent.many", "%s sent to %d sessions. The output is in their terminals.", "Run finished on several sessions"),
        INSTALLED_MANY("scripts.text.installed.many", "%s installed on %d sessions.", "Install finished on several sessions"),
        SENT_PARTLY("scripts.text.sent.partly", "Sent to %d of %d sessions. Stopped on %s", "Run stopped on some of several sessions"),
        INSTALLED_PARTLY("scripts.text.installed.partly", "Installed on %d of %d sessions. Stopped on %s", "Install stopped on some of several sessions"),
        DELETE_ONE("scripts.text.delete.one", "Delete the script \"%s\"?", "Asked before one script is deleted"),
        DELETE_MANY("scripts.text.delete.many", "Delete these %d scripts?", "Asked before several scripts are deleted"),
        DELETED_ONE("scripts.text.deleted.one", "1 script deleted.", "One script was deleted"),
        DELETED_MANY("scripts.text.deleted.many", "%d scripts deleted.", "Several scripts were deleted"),
        SIZE_BYTES("scripts.text.size.bytes", "%d B", "A script's size under 1 KB"),
        SIZE_KB("scripts.text.size.kb", "%.1f KB", "A script's size from 1 KB"),
        SKIP_TOO_BIG("scripts.text.skip.tooBig", "%s (over 1 MB)", "An imported file over the size limit"),
        SKIP_NOT_TEXT("scripts.text.skip.notText", "%s (not a text file)", "An imported file that is not text"),
        SKIP_UNREADABLE("scripts.text.skip.unreadable", "%s (cannot be read: %s)", "An imported file that cannot be read"),
        SKIP_REFUSED("scripts.text.skip.refused", "%s (%s)", "An imported file the script rules refuse, and why"),
        IMPORTED_ONE("scripts.text.imported.one", "1 script imported.", "One file was imported"),
        IMPORTED_MANY("scripts.text.imported.many", "%d scripts imported.", "Several files, or none, were imported"),
        IMPORTED_SKIPPED("scripts.text.imported.skipped", "%s Skipped: %s", "An import that left files out"),
        SAVED("scripts.text.saved", "Script \"%s\" saved.", "A script was saved");

        private final GetNameDescriptionDisplay gndd;

        ScriptsText(String name, String displayName, String description) {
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

    /** What the SSH Logins page and Open SSH say (2026-12-04): refusals, questions and status lines. The description says when. */
    public enum SshLoginsText implements GetNameDescriptionDisplay {
        NO_LABEL("sshLogins.text.noLabel", "Give the login a label.", "A login saved with no label"),
        LABEL_TOO_LONG("sshLogins.text.labelTooLong", "A label is at most %d characters.", "A label over the limit"),
        LABEL_TAKEN("sshLogins.text.labelTaken", "A login of yours already has the label \"%s\".", "A label another login has"),
        NO_LOGIN_NAME("sshLogins.text.noLoginName", "Give the login name used on the remote host.", "A login saved with no login name"),
        LOGIN_NAME_SPACES("sshLogins.text.loginNameSpaces", "A login name has no spaces.", "A login name with a space in it"),
        NO_HOST("sshLogins.text.noHost", "Type the host to connect to.", "Connect with no host typed"),
        HOST_SPACES("sshLogins.text.hostSpaces", "A host has no spaces.", "A host with a space in it"),
        BAD_PORT("sshLogins.text.badPort", "A port is a number from 1 to 65535.", "A port that is not one"),
        LOGINS_ONE("sshLogins.text.one", "1 login", "A count of one"),
        LOGINS_MANY("sshLogins.text.many", "%d logins", "A count of several"),
        LOGINS_SHOWN("sshLogins.text.shown", "%d of %d logins", "The count while a search hides some"),
        NO_PASSWORD("sshLogins.text.noPassword", "Type the password.", "A password login saved with no password"),
        NOT_PUBLIC_KEY("sshLogins.text.notPublicKey", "Not a public key line", "A public key line that cannot be published"),
        PASSPHRASE_OF("sshLogins.text.passphraseOf", "Passphrase of %s", "Asked for an encrypted key file"),
        KEY_UNREADABLE("sshLogins.text.keyUnreadable", "The public key of \"%s\" cannot be read: %s", "A stored key whose public line cannot be built"),
        CONNECTING("sshLogins.text.connecting", "Connecting to %s…", "While Connect is at work"),
        CONNECTED("sshLogins.text.connected", "Connected to %s.", "The host accepted the login"),
        FAILURE("sshLogins.text.failure", "%s: %s", "The host or the client refused: where, and the reason as it came"),
        NO_REASON("sshLogins.text.noReason", "no reason given", "A failure the SSH client gave no reason for"),
        NO_ANSWER("sshLogins.text.noAnswer", "no answer from the SSH client", "The SSH client returned nothing"),
        INTERRUPTED("sshLogins.text.interrupted", "interrupted", "The wait for the connection was interrupted"),
        LOGIN_GONE("sshLogins.text.loginGone", "The login is no longer in your store", "A login deleted since the list was read"),
        NO_SECRET("sshLogins.text.noSecret", "The login holds no secret", "A stored login with no password and no key"),
        PUBLISH_QUESTION("sshLogins.text.publish.question", "Add the public key of \"%s\" to the authorized keys of %s?\nOne line is typed into whatever that terminal is showing now. Keys already there are kept.\nFor a Linux or Unix server.", "Asked before Publish key"),
        NOT_PUBLISHED("sshLogins.text.publish.failed", "The key was not published to %s: %s", "Publish key failed"),
        PUBLISHED("sshLogins.text.published", "Public key of \"%s\" sent to %s. The next login with it tells whether the server took it.", "Publish key was sent"),
        DELETE_QUESTION("sshLogins.text.delete.question", "Delete the login \"%s\"?", "Asked before a login is deleted"),
        DELETE_KEY_NOTE("sshLogins.text.delete.keyNote", "\nIts private key is deleted with it and cannot be recovered.", "Added to the question for a key login"),
        DELETED("sshLogins.text.deleted", "Login \"%s\" deleted.", "A login was deleted"),
        SAVED("sshLogins.text.saved", "Login \"%s\" saved.", "A login was saved"),
        FILE_TOO_LARGE("sshLogins.text.file.tooLarge", "too large to be a private key", "A key file over 64 KB"),
        FILE_UNREADABLE("sshLogins.text.file.unreadable", "%s cannot be read: %s", "A key file that cannot be read"),
        FILE_NOT_KEY("sshLogins.text.file.notKey", "%s is not a private key SSH logins can hold: %s", "A file that is not a private key"),
        FILE_KEY_KIND("sshLogins.text.file.keyKind", "%s: a %s key is not one SSH logins hold.", "A key of a kind SSH does not use"),
        CHOOSE_AGAIN("sshLogins.text.chooseAgain", "The key file has to be chosen again", "An import saved after its key was dropped"),
        KEYGEN_FAILED("sshLogins.text.keygenFailed", "The key pair could not be generated: %s", "Generating a key pair failed");

        private final GetNameDescriptionDisplay gndd;

        SshLoginsText(String name, String displayName, String description) {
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

    /** What the SSH Hosts page says (2026-12-04): refusals, questions and status lines. The description says when. */
    public enum SshHostsText implements GetNameDescriptionDisplay {
        NO_HOST("sshHosts.text.noHost", "Give the host name or address.", "A host saved with no address"),
        LABEL_TOO_LONG("sshHosts.text.labelTooLong", "A label is at most %d characters.", "A label over the limit"),
        LABEL_TAKEN("sshHosts.text.labelTaken", "A host of yours already has the label \"%s\".", "A label another host has"),
        HOSTS_ONE("sshHosts.text.one", "1 host", "A count of one"),
        HOSTS_MANY("sshHosts.text.many", "%d hosts", "A count of several"),
        HOSTS_SHOWN("sshHosts.text.shown", "%d of %d hosts", "The count while a search or a group hides some"),
        ASKING_LOGIN("sshHosts.text.askingLogin", "The SSH client is asking for the login to %s.", "Connect with the login typed in the SSH client"),
        CONNECTING("sshHosts.text.connecting", "Connecting to %s…", "While Connect is at work"),
        CONNECTED("sshHosts.text.connected", "Connected to %s.", "The host accepted the login"),
        HOST_SAVED("sshHosts.text.host.saved", "Host \"%s\" saved.", "A host was saved"),
        HOST_DELETE_QUESTION("sshHosts.text.host.delete.question", "Delete the host \"%s\" from your list?", "Asked before a host is deleted"),
        HOST_DELETED("sshHosts.text.host.deleted", "Host \"%s\" deleted.", "A host was deleted"),
        GROUP_NO_NAME("sshHosts.text.group.noName", "Give the group a name.", "A group saved with no name"),
        GROUP_NAME_TOO_LONG("sshHosts.text.group.nameTooLong", "A group name is at most %d characters.", "A group name over the limit"),
        GROUP_NAME_TAKEN("sshHosts.text.group.nameTaken", "A group of yours already has the name \"%s\".", "A name another group has"),
        GROUP_NO_HOST("sshHosts.text.group.noHost", "Select at least one host for this group.", "A group saved with no host selected"),
        GROUP_SAVED("sshHosts.text.group.saved", "Group \"%s\" saved.", "A group was saved"),
        GROUP_DELETE_QUESTION("sshHosts.text.group.delete.question", "Delete the group \"%s\"? Its hosts stay in your list.", "Asked before a group is deleted"),
        GROUP_DELETED("sshHosts.text.group.deleted", "Group \"%s\" deleted.", "A group was deleted"),
        GROUP_CONFIRM("sshHosts.text.group.confirm", "Sign in with the login %s on the %s of the group \"%s\"?\nEach host is tried once, with this login only.\n\nHosts:", "Asked before Connect group"),
        GROUP_CONFIRM_HOST("sshHosts.text.group.confirm.host", "\n  %s  (%s)", "A host named in the Connect group question"),
        GROUP_CONNECTING("sshHosts.text.group.connecting", "Connecting to %s of \"%s\"…", "While Connect group is at work"),
        GROUP_CONNECTED("sshHosts.text.group.connected", "Connected to the %s of \"%s\" as %s.", "Every host of the group accepted the login"),
        GROUP_PARTLY("sshHosts.text.group.partly", "Connected to %d of %d hosts of \"%s\". Not connected: %s.", "Some hosts of the group refused, each with its reason");

        private final GetNameDescriptionDisplay gndd;

        SshHostsText(String name, String displayName, String description) {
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

    /** The Email page (2026-12-14): the mail servers a chat's PDF is sent through, zoxweb SMTPConfig rows kept per subject. */
    public enum MailPage implements GetNameDescriptionDisplay {
        PAGE("mail", "Email", "Mail servers you send email through: a host, a port, a user and a password, kept sealed under your account."),
        NEW("mail.new", "New mail server", "Add an SMTP server and its login"),
        COMPOSE("mail.compose", "New message", "Write an email and send it through one of your mail servers; files, scan results and probes can be attached"),
        SEARCH("mail.search", "Search label, host, user", "Filters the mail servers by label, host, port or user"),
        COUNT("mail.count", "", "How many mail servers are listed"),
        EMPTY("mail.empty", "No mail server yet", null),
        TABLE("mail.table", "Mail servers", "Your mail servers; select one for its details, double-click to edit it"),
        STATUS("mail.status", "", "What the last save, delete or test message did"),
        HOWTO_TITLE("mail.howto", "How sending by email works", null),
        HOWTO_TEXT("mail.howto.text", "A mail server is an SMTP host, a port, a user and a password, kept sealed in your encrypted store. On the Chat page, Send by email makes a PDF of the whole chat, of the messages you selected or of one reply, and sends it attached through the server you pick, after you confirm the recipients. New message on this page writes an email with no chat behind it; files, scan results and probes can be attached to either. The connection is always encrypted: port 465 uses TLS from the start, any other port must upgrade with STARTTLS. Nothing is sent by itself.", null),
        HOWTO_NEW("mail.howto.new", "New mail server", "The host, the port (587 when left empty), the user and the password your mail service gave you."),
        SERVER_TITLE("mail.server.title", "", "The selected mail server"),
        EDIT("mail.server.edit", "Edit", "Change the label, the host, the port, the user or the password"),
        DELETE("mail.server.delete", "Delete", "Delete the mail server and its password from your store"),
        DELETE_DIALOG("mail.server.delete.dialog", "Delete mail server", null),
        TEST("mail.server.test", "Send test message", "Send a short message through this server to an address you give, to check the settings"),
        TEST_DIALOG("mail.server.test.dialog", "Send test message", null),
        FACT_HOST("mail.server.host", "Host", null),
        FACT_PORT("mail.server.port", "Port", null),
        FACT_USER("mail.server.user", "User", null),
        FACT_SECURITY("mail.server.security", "Encryption", null),
        FACT_PASSWORD("mail.server.password", "Password", null),
        PASSWORD_HIDDEN("mail.server.password.hidden", "Stored sealed; never shown", null),
        FACT_TRUST("mail.server.trust", "Certificate", null),
        TRUST_CHECKED("mail.server.trust.checked", "Checked before the login", null),
        TRUST_ACCEPTED("mail.server.trust.accepted", "Accepted without a check: this host is trusted", null),
        // the Sent and Recipients tabs (2026-12-18)
        TABS("mail.tabs", "", null),
        TAB_SERVERS("mail.tab.servers", "Mail servers", "The SMTP servers you send through"),
        TAB_SENT("mail.tab.sent", "Sent", "The messages you sent from the chat. The attached PDF is not kept, only its name and size."),
        TAB_RECIPIENTS("mail.tab.recipients", "Recipients", "The addresses you sent to, offered while you type in To and Cc"),
        SENT_SEARCH("mail.sent.search", "Search date, recipient, subject", "Filters the sent messages by date, mail server, sender, recipient, subject or attachment"),
        SENT_COUNT("mail.sent.count", "", "How many sent messages are listed"),
        SENT_TABLE("mail.sent.table", "Sent messages", "The messages you sent; select one to read it, several to delete them"),
        SENT_DELETE("mail.sent.delete", "Delete", "Delete the selected messages from this list. Their addresses stay in Recipients."),
        SENT_DELETE_ALL("mail.sent.deleteAll", "Delete all", "Delete every message of this list. The addresses stay in Recipients."),
        SENT_DELETE_DIALOG("mail.sent.delete.dialog", "Delete sent messages", null),
        SENT_HOWTO("mail.sent.howto", "Every message you send from the chat is listed here once the mail server accepted it: when, through which server, from, to, the subject and the text. The attached PDF is not kept, only its name and size. Select a message to read it; select several to delete them.", null),
        SENT_TITLE("mail.sent.title", "", "The subject of the selected message"),
        FACT_SENT_WHEN("mail.sent.when", "Sent", null),
        FACT_SENT_SERVER("mail.sent.server", "Mail server", null),
        FACT_SENT_FROM("mail.sent.from", "From", null),
        FACT_SENT_TO("mail.sent.to", "To", null),
        FACT_SENT_CC("mail.sent.cc", "Cc", null),
        FACT_SENT_ATTACHMENT("mail.sent.attachment", "Attachment", null),
        SENT_TEXT("mail.sent.text", "", "The text of the selected message, as its recipients read it"),
        RECIPIENTS_NOTE("mail.recipients.note", "Every address you send to is remembered here and offered while you type in To and Cc. Deleting a sent message forgets no address; delete an address here to stop it being offered.", null),
        RECIPIENTS_COUNT("mail.recipients.count", "", "How many addresses are remembered"),
        RECIPIENTS_LIST("mail.recipients.list", "Recipients", "The remembered addresses; select one or several to delete them"),
        RECIPIENTS_DELETE("mail.recipients.delete", "Delete", "Forget the selected addresses"),
        RECIPIENTS_DELETE_DIALOG("mail.recipients.delete.dialog", "Delete addresses", null);

        private final GetNameDescriptionDisplay gndd;

        MailPage(String name, String displayName, String description) {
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


    /** The mail server editor of the Email page (2026-12-14). */
    public enum MailEditor implements GetNameDescriptionDisplay {
        EDITOR("mailEditor", "Edit mail server", "A mail server's label, host, port, user and password"),
        TITLE_NEW("mailEditor.title.new", "New mail server", null),
        TITLE_EDIT("mailEditor.title.edit", "Edit mail server", null),
        BACK("mailEditor.back", "Email", "Back to the mail servers; what was typed here is not saved"),
        LABEL("mailEditor.label", "Label", null),
        LABEL_FIELD("mailEditor.label.field", "", "A name for this server, unique among your mail servers; the host itself when left empty"),
        HOST("mailEditor.host", "Host", null),
        HOST_FIELD("mailEditor.host.field", "", "The SMTP server's host name, for example smtp.mailgun.org"),
        PORT("mailEditor.port", "Port", null),
        PORT_FIELD("mailEditor.port.field", "", "The SMTP port; empty means 587. Port 465 uses TLS from the start, any other port must upgrade with STARTTLS"),
        USER("mailEditor.user", "User", null),
        USER_FIELD("mailEditor.user.field", "", "The user name the server signs you in with, often an email address"),
        PASSWORD("mailEditor.password", "Password", null),
        PASSWORD_FIELD("mailEditor.password.field", "", "The server's password, kept sealed in your store. Editing a server: leave it empty to keep the stored one"),
        TRUST("mailEditor.trust", "Certificate", null),
        TRUST_BOX("mailEditor.trust.box", "Trust this host", "Selected, this host's certificate is accepted without being checked; the connection is still encrypted. For a server with a self-signed certificate, or when a security program on this computer inspects encrypted connections. Leave it unselected otherwise"),
        NOTE("mailEditor.note", "The connection is always encrypted: port 465 uses TLS from the start, any other port must upgrade with STARTTLS before the login. The password is stored sealed and never shown again.", null),
        MESSAGE("mailEditor.message", "", "Why the mail server cannot be saved yet"),
        SAVE("mailEditor.save", "Save", "Save the mail server in your store"),
        CANCEL("mailEditor.cancel", "Cancel", "Back to the mail servers without saving");

        private final GetNameDescriptionDisplay gndd;

        MailEditor(String name, String displayName, String description) {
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


    /** The columns of the Email page's table, in order; {@code MailModel} reads its headers here. */
    public enum MailColumn implements GetNameDescriptionDisplay {
        LABEL("mail.col.label", "Label", "The mail server's label"),
        HOST("mail.col.host", "Host", "The SMTP server's host name"),
        PORT("mail.col.port", "Port", "The SMTP port"),
        USER("mail.col.user", "User", "The user name the server signs you in with"),
        SECURITY("mail.col.security", "Encryption", "How the connection is encrypted, by the port");

        private final GetNameDescriptionDisplay gndd;

        MailColumn(String name, String displayName, String description) {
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


    /** The columns of the Email page's Sent table, in order (2026-12-18); {@code MailHistory} reads its headers here. */
    public enum MailSentColumn implements GetNameDescriptionDisplay {
        WHEN("mail.sent.col.when", "Sent", "When the mail server accepted the message"),
        TO("mail.sent.col.to", "To", "The recipients"),
        SUBJECT("mail.sent.col.subject", "Subject", "The message's subject"),
        SERVER("mail.sent.col.server", "Mail server", "The server it was sent through"),
        ATTACHMENT("mail.sent.col.attachment", "Attachment", "The attached file's name and size");

        private final GetNameDescriptionDisplay gndd;

        MailSentColumn(String name, String displayName, String description) {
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


    /** The Send by email form (2026-12-14): a PDF made from a chat, attached to a message the subject addresses and confirms. */
    public enum MailSendForm implements GetNameDescriptionDisplay {
        DIALOG("mailSend", "Send by email", "Send a PDF made from the chat, attached to an email, through one of your mail servers"),
        SERVER("mailSend.server", "Mail server", null),
        SERVER_BOX("mailSend.server.box", "", "The mail server the message goes through; add one on the Email page"),
        FROM("mailSend.from", "From", null),
        FROM_FIELD("mailSend.from.field", "", "The sender's address; the server's user when left empty. The last one you used is remembered"),
        TO("mailSend.to", "To", null),
        TO_FIELD("mailSend.to.field", "", "The recipients, separated by commas or spaces"),
        CC("mailSend.cc", "Cc", null),
        CC_FIELD("mailSend.cc.field", "", "Recipients in copy, separated by commas or spaces; may be empty"),
        SUBJECT("mailSend.subject", "Subject", null),
        SUBJECT_FIELD("mailSend.subject.field", "", "The message's subject"),
        NOTE("mailSend.note", "Message", null),
        NOTE_AREA("mailSend.note.area", "", "The message, written as it will be read; the PDF is attached to it"),
        TOOL_BOLD("mailSend.tool.bold", "", "Bold (Ctrl+B)"),
        TOOL_ITALIC("mailSend.tool.italic", "", "Italic (Ctrl+I)"),
        TOOL_UNDERLINE("mailSend.tool.underline", "", "Underline (Ctrl+U)"),
        TOOL_HEADING1("mailSend.tool.heading1", "", "Large heading"),
        TOOL_HEADING2("mailSend.tool.heading2", "", "Small heading"),
        TOOL_BULLETS("mailSend.tool.bullets", "", "Bullet list"),
        TOOL_NUMBERS("mailSend.tool.numbers", "", "Numbered list"),
        TOOL_LINK("mailSend.tool.link", "", "Link: make the selected text a link, or change or remove the link under the caret"),
        TOOL_COLOR("mailSend.tool.color", "", "Text colour"),
        TOOL_CLEAR("mailSend.tool.clear", "", "Clear the formatting of the selected text"),
        LINK_DIALOG("mailSend.link.dialog", "Link", null),
        CONFIRM_PREVIEW("mailSend.confirm.preview", "The message as it will arrive:", "The message's text, formatted as the recipients will read it"),
        ATTACHMENT("mailSend.attachment", "Attachment", null),
        ATTACHMENT_FIELD("mailSend.attachment.field", "", "The PDF's file name as the recipient sees it"),
        PREVIEW("mailSend.preview", "Preview PDF", "Show the PDF that will be attached"),
        PDF_INCLUDE("mailSend.pdf.include", "Attach the PDF", "Unselect to send the message without the chat's PDF"),
        EXTRAS("mailSend.extras", "Also attach", null),
        EXTRAS_FILES("mailSend.extras.files", "Add files", "Attach files from this computer"),
        EXTRAS_SCANS("mailSend.extras.scans", "Add scan results", "Attach scan results from your Scan history, one JSON file each"),
        EXTRAS_PROBES("mailSend.extras.probes", "Add probes", "Attach probe definitions from your Probe library, one JSON file each"),
        EXTRAS_REMOVE("mailSend.extras.remove", "Remove", "Take the selected files off the message"),
        EXTRAS_LIST("mailSend.extras.list", "", "The extra files that go with the message: select some and press Remove to take them off"),
        EXTRAS_FILES_DIALOG("mailSend.extras.files.dialog", "Attach files", null),
        EXTRAS_SCANS_DIALOG("mailSend.extras.scans.dialog", "Attach scan results", null),
        EXTRAS_PROBES_DIALOG("mailSend.extras.probes.dialog", "Attach probes", null),
        PREVIEW_DIALOG("mailSend.preview.dialog", "PDF to send", null),
        MESSAGE("mailSend.message", "", "Why the message cannot be sent yet, or what the send did"),
        SEND("mailSend.send", "Send", "Send the message with the PDF attached, after one confirmation that names the recipients"),
        CANCEL("mailSend.cancel", "Cancel", "Close without sending"),
        CONFIRM_DIALOG("mailSend.confirm.dialog", "Send by email", null),
        NO_SERVER_DIALOG("mailSend.noServer.dialog", "Send by email", null);

        private final GetNameDescriptionDisplay gndd;

        MailSendForm(String name, String displayName, String description) {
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


    /** What the Email page and the Send by email form say (2026-12-14): refusals, questions and status lines. The description says when. */
    public enum MailText implements GetNameDescriptionDisplay {
        NO_HOST("mail.text.noHost", "Give the mail server's host name.", "A server saved with no host"),
        BAD_PORT("mail.text.badPort", "A port is a number from 1 to 65535.", "A port that is not one"),
        NO_USER("mail.text.noUser", "Give the user name the server signs you in with.", "A server saved with no user"),
        NO_PASSWORD("mail.text.noPassword", "Give the server's password.", "A new server saved with no password"),
        LABEL_TOO_LONG("mail.text.labelTooLong", "A label is at most %d characters.", "A label over the limit"),
        LABEL_TAKEN("mail.text.labelTaken", "A mail server of yours already has the label \"%s\".", "A label another server has"),
        ONE("mail.text.one", "1 mail server", "A count of one"),
        MANY("mail.text.many", "%d mail servers", "A count of several"),
        SHOWN("mail.text.shown", "%d of %d mail servers", "The count while a search hides some"),
        SECURITY_TLS("mail.text.security.tls", "TLS from the start", "Port 465"),
        SECURITY_STARTTLS("mail.text.security.starttls", "STARTTLS required", "Any port but 465"),
        SAVED("mail.text.saved", "Mail server \"%s\" saved.", "A server was saved"),
        DELETE_QUESTION("mail.text.delete.question", "Delete the mail server \"%s\" and its password from your store?", "Asked before a server is deleted"),
        DELETED("mail.text.deleted", "Mail server \"%s\" deleted.", "A server was deleted"),
        GONE("mail.text.gone", "The mail server \"%s\" is no longer in your store.", "A server deleted meanwhile"),
        TEST_ASK("mail.text.test.ask", "Send a test message through \"%s\" to this address:", "Asked before a test message"),
        TEST_SENDING("mail.text.test.sending", "Sending a test message to %s…", "While the test message is sent"),
        TEST_SENT("mail.text.test.sent", "Test message sent to %s through %s. Check that mailbox.", "The server accepted the test message"),
        TEST_SUBJECT("mail.text.test.subject", "NoSneak test message", "The test message's subject"),
        TEST_BODY("mail.text.test.body", "This message was sent by NoSneak to check the mail server \"%s\" (%s). Nothing else follows.", "The test message's text"),
        NO_SERVER("mail.text.noServer", "You have no mail server yet. Add one on the Email page (Account > Email), then send again.", "Send by email with no server saved"),
        PICK_SERVER("mail.text.pickServer", "Pick the mail server to send through.", "Send with no server picked"),
        NO_TO("mail.text.noTo", "Give at least one recipient in To.", "Send with no recipient"),
        BAD_ADDRESS("mail.text.badAddress", "\"%s\" is not an email address.", "An address that is not one"),
        NO_SUBJECT("mail.text.noSubject", "Give the message a subject.", "Send with no subject"),
        NO_ATTACHMENT_NAME("mail.text.noAttachmentName", "Give the PDF a file name.", "Send with no attachment name"),
        DEFAULT_NOTE("mail.text.defaultNote", "The report is attached as a PDF.", "The message text the form starts with"),
        BUILDING("mail.text.building", "Building the PDF…", "While the PDF is made"),
        PDF_FAILED("mail.text.pdfFailed", "The PDF could not be made: %s", "The PDF conversion failed"),
        SENDING("mail.text.sending", "Sending to %s…", "While the message is sent"),
        SENT("mail.text.sent", "Sent to %s through %s.", "The server accepted the message"),
        CONFIRM("mail.text.confirm", "Send \"%s\" (%s) by email?\n\nThrough: %s\nFrom: %s\nTo: %s", "Asked before a send: the attachment, its size, the server, the sender, the recipients"),
        CONFIRM_CC("mail.text.confirm.cc", "\nCc: %s", "The copy recipients in the send question"),
        CONFIRM_NOTE("mail.text.confirm.note", "\n\nThe PDF leaves this computer and your encrypted store.", "The last line of the send question"),
        CONFIRM_NO_PDF("mail.text.confirm.noPdf", "Send this message by email?\n\nThrough: %s\nFrom: %s\nTo: %s", "Asked before a send with no PDF: the server, the sender, the recipients"),
        CONFIRM_NOTE_FILES("mail.text.confirm.note.files", "\n\nThese files leave this computer and your encrypted store.", "The last line of the send question for files with no PDF"),
        CONFIRM_NOTE_MESSAGE("mail.text.confirm.note.message", "\n\nThe message leaves this computer.", "The last line of the send question with no attachment"),
        CONFIRM_EXTRAS("mail.text.confirm.extras", "\n\nAlso attached:\n%s", "The extra files in the send question, one per line"),
        CONFIRM_NOTE_EXTRAS("mail.text.confirm.note.extras", "\n\nThe PDF and these files leave this computer and your encrypted store.", "The last line of the send question when extra files go with it"),
        EXTRA_LINE("mail.text.extra.line", "%s (%s)", "An extra attachment: its file name and size"),
        EXTRA_TOO_BIG("mail.text.extra.tooBig", "Not attached: the extra files would be over %s together.", "Extra attachments past the size limit"),
        EXTRA_UNREADABLE("mail.text.extra.unreadable", "%s could not be read (%s).", "A file from disk the system refused to read"),
        EXTRA_EMPTY("mail.text.extra.empty", "%s is empty and was not attached.", "A file with nothing in it"),
        EXTRA_NO_SCANS("mail.text.extra.noScans", "There is no scan in your history.", "Add scan results with an empty history"),
        EXTRA_NO_PROBES("mail.text.extra.noProbes", "There is no probe in your library.", "Add probes with an empty library"),
        EXTRA_READING("mail.text.extra.reading", "Reading\u2026", "While attachments are read"),
        EXTRA_FAILED("mail.text.extra.failed", "The attachments could not be read (%s).", "A store read that failed"),
        EXTRA_ADDED("mail.text.extra.added", "Attached: %s.", "The files just added, by name"),
        FAIL_AUTH("mail.text.fail.auth", "The mail server refused the user name or the password.", "A login the server refused"),
        FAIL_HOST("mail.text.fail.host", "The host %s was not found. Check the host name.", "A host name that does not resolve"),
        FAIL_CONNECT("mail.text.fail.connect", "No connection to %s. Check the host, the port and the network.", "A connection refused or unreachable"),
        FAIL_TIMEOUT("mail.text.fail.timeout", "%s did not answer in time.", "A connect or a read that timed out"),
        FAIL_TLS("mail.text.fail.tls", "The encrypted connection to %s could not be set up: %s", "A TLS failure: an untrusted certificate, or a server without STARTTLS"),
        FAIL_RECIPIENT("mail.text.fail.recipient", "The mail server refused the message: %s", "A sender or a recipient the server refused"),
        FAIL_OTHER("mail.text.fail.other", "The message was not sent: %s", "Any other failure, with the reason as it came"),
        SENT_ATTACHMENT("mail.text.sent.attachment", "%s (%s)", "An attachment in the Sent list: its file name and size"),
        SENT_EMPTY("mail.text.sent.empty", "No sent message yet", "The Sent list with nothing in it"),
        SENT_ONE("mail.text.sent.one", "1 sent message", "A count of one"),
        SENT_MANY("mail.text.sent.many", "%d sent messages", "A count of several"),
        SENT_SHOWN("mail.text.sent.shown", "%d of %d sent messages", "The count while a search hides some"),
        SENT_DELETE_QUESTION("mail.text.sent.delete.question", "Delete from the Sent list: %d selected?\n\nThe addresses stay in Recipients.", "Asked before sent messages are deleted"),
        SENT_DELETE_ALL_QUESTION("mail.text.sent.deleteAll.question", "Delete the whole Sent list (%d)?\n\nThe addresses stay in Recipients.", "Asked before every sent message is deleted"),
        SENT_DELETED("mail.text.sent.deleted", "Deleted from the Sent list: %d.", "Sent messages were deleted"),
        LINK_PROMPT("mail.text.linkPrompt", "The address the text opens (empty removes the link):", "Asked by the Link button of the message editor"),
        NOT_RECORDED("mail.text.notRecorded", "%s It could not be added to the Sent list: %s", "A message was sent but the history row could not be stored"),
        RECIPIENTS_EMPTY("mail.text.recipients.empty", "No address yet", "The Recipients list with nothing in it"),
        RECIPIENTS_ONE("mail.text.recipients.one", "1 address", "A count of one"),
        RECIPIENTS_MANY("mail.text.recipients.many", "%d addresses", "A count of several"),
        RECIPIENTS_DELETE_QUESTION("mail.text.recipients.delete.question", "Forget the selected addresses (%d)?\n\nThey will no longer be offered in To and Cc.", "Asked before addresses are deleted"),
        RECIPIENTS_DELETED("mail.text.recipients.deleted", "Addresses forgotten: %d.", "Addresses were deleted");

        private final GetNameDescriptionDisplay gndd;

        MailText(String name, String displayName, String description) {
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


    /** What the unlock screen says (2026-12-04): hints, refusals, progress and store failures. The description says when. */
    public enum UnlockText implements GetNameDescriptionDisplay {
        CREATE_HINT("unlock.text.hint.create", "No vault here: a new vault, database and operator account will be created.", "A location with no vault"),
        OPEN_HINT("unlock.text.hint.open", "Existing vault found: enter its password.", "A location with a vault"),
        NO_LOCATION("unlock.text.noLocation", "Please choose a location.", "Open with no location"),
        NO_VAULT_PASSWORD("unlock.text.noVaultPassword", "The vault password is required.", "Open with no vault password"),
        NO_OPERATOR("unlock.text.noOperator", "The operator's username and password are required to create the store.", "Create with no operator"),
        OPERATOR_MISMATCH("unlock.text.operatorMismatch", "The operator passwords do not match.", "Create with two different operator passwords"),
        OPERATOR_RULE("unlock.text.operatorRule", "Operator password: %s", "An operator password the rules refuse, and why"),
        NO_CREDENTIALS("unlock.text.noCredentials", "Username and password are required.", "Sign in with a blank field"),
        NO_USERNAME("unlock.text.noUsername", "A username is required.", "Register with no username"),
        NO_PASSWORD("unlock.text.noPassword", "A password is required.", "Register with no password"),
        PASSWORD_MISMATCH("unlock.text.passwordMismatch", "Passwords do not match.", "Register with two different passwords"),
        PASSWORD_RULES("unlock.text.passwordRules", "Password does not meet requirements.", "A password the rules refuse without a reason"),
        CREATING("unlock.text.creating", "Creating the vault, the database and the operator account…", "While a store is created"),
        OPENING("unlock.text.opening", "Opening the store…", "While a store is opened"),
        NOT_CREATED("unlock.text.notCreated", "The store could not be created.", "Creating the store failed"),
        NOT_OPENED("unlock.text.notOpened", "The store could not be opened.", "Opening the store failed"),
        NOT_STARTED("unlock.text.notStarted", "The store opened, but the application could not start on it.", "The application failed on an opened store"),
        DB_IN_USE("unlock.text.db.inUse", "The database file is in use by another program, most likely another NoSneak window on this store. Close it, then open the store again.", "The database file is locked"),
        DB_REFUSED("unlock.text.db.refused", "The database refused the user name and password kept in the vault. The vault and the database in this directory do not belong together.", "The database refused the vault credentials"),
        DB_NOT_DECRYPTED("unlock.text.db.notDecrypted", "The database could not be decrypted with the encryption password kept in the vault. The vault and the database in this directory do not belong together.", "The database encryption password is wrong"),
        DB_DAMAGED("unlock.text.db.damaged", "The database file is damaged and could not be read. Restore it from a backup.", "The database file is corrupted"),
        NO_REASON("unlock.text.noReason", "The reason was not given (%s).", "A failure with no message"),
        REST_IN_LOG("unlock.text.restInLog", "%s (the rest is in the log)", "A failure reason cut to fit"),
        OPEN_FIRST("unlock.text.openFirst", "Open the store first.", "Sign in before a store is open"),
        REGISTERED("unlock.text.registered", "Registered successfully. Sign in with the new account.", "A registration succeeded"),
        SIGNING_IN("unlock.text.signingIn", "Signing in…", "While a sign-in is checked");

        private final GetNameDescriptionDisplay gndd;

        UnlockText(String name, String displayName, String description) {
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

    /** What the Profile, API Keys and Settings pages say (2026-12-04): questions, refusals, results and status lines. The description says when. */
    public enum AccountText implements GetNameDescriptionDisplay {
        MEMORY_IN_USE("account.text.memory.inUse", "In use now: %s", "The memory the application holds, before Free memory was pressed"),
        MEMORY_FREEING("account.text.memory.freeing", "Freeing memory…", "Free memory is running"),
        MEMORY_FREED("account.text.memory.freed", "Freed %s: %s in use before, %s now.", "Free memory released something"),
        MEMORY_NOTHING("account.text.memory.nothing", "Nothing to free: %s in use.", "Free memory found nothing to release"),
        SYNC_FAILED("account.text.sync.failed", "Could not download the vendor list from wireshark.org: %s", "The MAC vendor sync failed"),
        SYNC_NONE("account.text.sync.none", "No stored list yet — it is downloaded at sign-in, or sync now.", "No MAC vendor list is stored"),
        SYNC_STORED("account.text.sync.stored", "%s vendors loaded · stored %s", "The stored MAC vendor list"),
        SYNC_LAST("account.text.sync.last", " · last sync %s", "Added when the list was synced after it was stored"),
        SIZE_B("account.text.size.b", "%d B", "A size under 1 KB"),
        SIZE_KB("account.text.size.kb", "%d KB", "A size under 1 MB"),
        SIZE_MB("account.text.size.mb", "%d MB", "A size from 1 MB"),
        IN_BRACKETS("account.text.inBrackets", " (%s)", "A size added after a file name"),
        PERCENT_OF("account.text.percentOf", "%d%% of %s", "A download with a known size"),
        NOT_RESTORABLE("account.text.restore.notPossible", "This data store cannot be restored.", "Restore on a store that has none"),
        RESTORE_WIPE("account.text.restore.wipe", "Every record in this store will be deleted and replaced with the contents of\n%s.\n\nThis cannot be undone. Continue?", "Asked before a restore that wipes the store"),
        RESTORE_MERGE("account.text.restore.merge", "Records from %s will be added to this store, overwriting\nany that share the same id.\n\nContinue?", "Asked before a restore that adds to the store"),
        RESTORE_DONE("account.text.restore.done", "Restore complete. You have been signed out — sign in again to use the restored data.", "A restore finished"),
        NOT_EXPORTABLE("account.text.export.notPossible", "This data store cannot be exported.", "Export on a store that has none"),
        EXPORT_REPLACE("account.text.export.replace", "%s already exists. Replace it?", "Asked before a backup file is overwritten"),
        EXPORT_SIZE("account.text.export.size", "%s %s — %d KB", "A backup was written: the word, the file, its size"),
        EXPORT_DONE("account.text.export.done", "Backup written to\n%s", "A backup was written"),
        KIND_EMAIL("account.text.identifier.email", "Email", "An identifier that is an email address"),
        KIND_USERNAME("account.text.identifier.username", "Username", "An identifier that is a username"),
        BAD_EMAIL("account.text.identifier.badEmail", "Enter a valid email address.", "An email identifier that is not one"),
        DELETE_NAMED("account.text.delete.named", "Delete '%s'? This permanently removes it.", "Asked before a named item is deleted"),
        DELETE_UNNAMED("account.text.delete.unnamed", "Delete this %s? This permanently removes it.", "Asked before an item with no name is deleted"),
        NOUN_IDENTIFIER("account.text.noun.identifier", "identifier", "The word for an identifier in a question"),
        NOUN_ADDRESS("account.text.noun.address", "address", "The word for an address in a question"),
        NOUN_API_KEY("account.text.noun.apiKey", "API key", "The word for an API key, and the label of a key with none"),
        ADDRESS("account.text.address", "Address", "The label of an address with none"),
        ADDRESS_DELETED("account.text.address.deleted", "Successfully deleted address", "An address was deleted"),
        ADDRESS_EMPTY("account.text.address.empty", "Enter at least a label or a street before saving.", "An address saved with nothing in it"),
        KEYS_ONE("account.text.keys.one", "1 key", "A count of one"),
        KEYS_MANY("account.text.keys.many", "%d keys", "A count of several"),
        KEYS_SHOWN("account.text.keys.shown", "%d of %d keys", "The count while a search hides some"),
        PASSWORD_SET("account.text.password.set", "Password — set", "A password with no date"),
        PASSWORD_TODAY("account.text.password.today", "Password — set · changed today", "A password changed today"),
        PASSWORD_ONE_DAY("account.text.password.oneDay", "Password — set · last changed 1 day ago", "A password changed yesterday"),
        PASSWORD_DAYS("account.text.password.days", "Password — set · last changed %d days ago", "A password changed days ago"),
        PASSWORD_MISMATCH("account.text.password.mismatch", "New passwords do not match.", "Two different new passwords"),
        PASSWORD_CHANGED("account.text.password.changed", "Password changed.", "The password was changed"),
        KEY_NO_LABEL("account.text.key.noLabel", "Label is required.", "A key saved with no label"),
        KEY_NO_KEY("account.text.key.noKey", "Enter the API key. Nothing is saved without one.", "A key added with no secret"),
        KEY_SCOPE("account.text.key.scope", "Provide both App ID and Domain ID, or leave both empty.", "A key with only one of the two scope fields"),
        KEY_ADDED("account.text.key.added", "API key added.", "A key was added"),
        KEY_UPDATED("account.text.key.updated", "API Key updated", "A key was changed"),
        KEY_ROTATE_QUESTION("account.text.key.rotate.question", "Rotate this key? The current secret stops working immediately.", "Asked before a key is rotated"),
        KEY_ROTATED("account.text.key.rotated", "Key rotated. Copy the new secret now.", "A key was rotated"),
        KEY_DELETED("account.text.key.deleted", "API key Deleted.", "A key was deleted");

        private final GetNameDescriptionDisplay gndd;

        AccountText(String name, String displayName, String description) {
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

    /** What the Scan, Scan history, Probe library and Probe groups pages say (2026-12-04): questions, refusals, counts, notes and verdicts. The description says when. */
    public enum ScanText implements GetNameDescriptionDisplay {
        STOPPED("scan.text.stopped", "Scan stopped", "A stopped scan with no line to show"),
        SESSION_ENDED("scan.text.sessionEnded", "The session that started this scan has ended; the report was not saved.", "A scan finished after its subject signed out"),
        AND_MORE("scan.text.andMore", " and %d more", "The made-up name of a scan with many targets"),
        NO_PROBES("scan.text.probes.none", "No probes", "A group with no member left"),
        PROBE_ONE("scan.text.probes.one", "1 probe", "One probe selected on the form"),
        PROBES("scan.text.probes.many", "%d probes", "A count of probes"),
        PROBES_SHOWN("scan.text.probes.shown", "%d of %d probes", "The probe count while a search hides some"),
        GROUPS("scan.text.groups.many", "%d groups", "A count of probe groups"),
        GROUPS_SHOWN("scan.text.groups.shown", "%d of %d groups", "The group count while a search hides some"),
        SCANS("scan.text.scans.many", "%d scans", "A count of scans"),
        SCANS_SHOWN("scan.text.scans.shown", "%d of %d scans", "The scan count while a search hides some"),
        TARGET_ONE("scan.text.targets.one", "1 target", "One target typed"),
        TARGETS("scan.text.targets.many", "%d targets", "Several targets typed"),
        TARGETS_REPLACED("scan.text.targets.replaced", "Targets replaced with the selected hosts (%d). Choose the probes and options, then Run scan.", "After Replace targets on a result"),
        TARGETS_ADDED("scan.text.targets.added", "Selected hosts added to Targets (%d). Choose the probes and options, then Run scan.", "After Add to targets on a result"),
        MEMBER_MISSING("scan.text.member.missing", "%s (missing)", "A group member that is no longer a probe"),
        COUNT_MISSING("scan.text.count.missing", "%d (%d missing)", "A group count with members that are gone"),
        GROUP_MISSING_ONE("scan.text.group.missing.one", "Group \"%s\": 1 probe no longer exists (%s)", "A group with one member gone"),
        GROUP_MISSING_MANY("scan.text.group.missing.many", "Group \"%s\": %d probes no longer exist (%s)", "A group with several members gone"),
        GROUP_NO_NAME("scan.text.group.noName", "Give the group a name.", "A group saved with no name"),
        GROUP_NO_PROBE("scan.text.group.noProbe", "Select at least one probe.", "A group saved with no probe"),
        GROUP_UPDATED("scan.text.group.updated", "Updated group \"%s\" — select it under Add probe › Groups.", "A group was changed from the form"),
        GROUP_SAVED("scan.text.group.saved", "Saved group \"%s\" — select it under Add probe › Groups.", "A group was saved from the form"),
        GROUP_DELETE_QUESTION("scan.text.group.delete.question", "Delete the group \"%s\"? Its probes stay.", "Asked before a group is deleted"),
        GROUP_EDIT_NONE("scan.text.group.edit.none", "no probe selected", "The group editor with no probe"),
        GROUP_EDIT_ONE("scan.text.group.edit.one", "1 probe selected", "The group editor with one probe"),
        GROUP_EDIT_MANY("scan.text.group.edit.many", "%d probes selected", "The group editor with several probes"),
        PROBE_DELETE_QUESTION("scan.text.probe.delete.question", "Delete the probe \"%s\"?", "Asked before a probe is deleted"),
        PROBES_SELECTED("scan.text.probes.selected", "%d probes selected", "The detail pane's title with several probes selected"),
        PROBES_DELETE_QUESTION("scan.text.probes.delete.question", "Delete the %d selected probes?\n\n%s", "Asked before several probes are deleted; the names follow"),
        PORT_SCOPED_YES("scan.text.probe.portScoped.yes", "yes, declared ports only", "A probe that runs on its declared ports only"),
        PORT_SCOPED_NO("scan.text.probe.portScoped.no", "no", "A probe that runs on any port"),
        SECONDS("scan.text.seconds", "%s s", "A number of seconds"),
        STATES_START("scan.text.probe.states", "%d, start at %s", "A probe's states and where it starts"),
        PROBE_BROKEN("scan.text.probe.broken", "This probe no longer loads: %s", "A stored probe that does not parse"),
        RESTORED_ONE("scan.text.probe.restored.one", "1 probe %s", "One bundled probe was restored"),
        RESTORED_MANY("scan.text.probe.restored.many", "%d probes %s", "Several bundled probes were restored"),
        ATTACH_DEFINITION("scan.text.attach.definition", "Probe definition", "The name of the probe definition sent to the chat"),
        ATTACH_RESULT("scan.text.attach.result", "scan result", "The name of an unnamed report sent to the chat"),
        PORTS_ANY("scan.text.probe.ports.any", "any", "A probe with no declared port"),
        PROBE_VALID_ONE("scan.text.probe.valid.one", "Valid: %s · %s %s · 1 state from %s", "A draft that parses, with one state"),
        PROBE_VALID_MANY("scan.text.probe.valid.many", "Valid: %s · %s %s · %d states from %s", "A draft that parses"),
        PROBE_NOT_VALID("scan.text.probe.notValid", "Probe '%s' is not valid: %s", "A selected probe that does not parse"),
        PROBE_SAVED("scan.text.probe.saved", "Saved probe \"%s\".", "A probe was saved"),
        PROBE_UPDATED("scan.text.probe.updated", "Updated probe \"%s\".", "A probe was changed"),
        PROBES_SAVED("scan.text.probes.saved", "%d probes saved: %s.", "Several probes of one assistant reply were saved; the names follow, an updated one marked"),
        PROBE_UPDATED_MARK("scan.text.probe.updatedMark", "%s (updated)", "In the list of saved probes: one that replaced a probe of the same name"),
        PROBE_IN_REPLY("scan.text.probe.inReply", "Probe %d of %d: %s", "Which probe of a reply was refused, and why; nothing of the reply is saved"),
        PROBE_SAME_NAME("scan.text.probe.sameName", "Two probes in this reply have the name \"%s\". Ask for a different name for each, for example %s-tcp and %s-udp. Nothing was saved.", "A reply with two probes of one name: the second would replace the first"),
        IMPORT_EMPTY("scan.text.import.empty", "The file is empty.", "An imported probe file with nothing in it"),
        IMPORT_TOO_BIG("scan.text.import.tooBig", "The file is over 1 MB.", "An imported probe file that is too large to be a probe"),
        IMPORT_UNREADABLE("scan.text.import.unreadable", "The file could not be read (%s).", "An imported probe file the system refused to read"),
        IMPORT_REFUSED("scan.text.import.refused", "%s: %s", "A file that was not imported: its name, then the reason"),
        IMPORT_DONE_NONE("scan.text.import.none", "No probe was imported.", "An import where every file was refused"),
        IMPORT_DONE_ONE("scan.text.import.one", "1 probe imported: %s.", "An import of one probe"),
        IMPORT_DONE_MANY("scan.text.import.many", "%d probes imported: %s.", "An import of several probes; the names follow"),
        IMPORT_NOT("scan.text.import.not", "%s\n\nNot imported:\n%s", "The import's outcome, then the files that were refused, one per line"),
        EXPORT_OVERWRITE("scan.text.export.overwrite", "%s already exists. Replace it?", "Asked before an export replaces a file"),
        EXPORT_DONE("scan.text.export.done", "Probe \"%s\" exported to %s.", "A probe was written to a file"),
        EXPORT_FAILED("scan.text.export.failed", "The probe could not be written to %s (%s).", "An export the system refused"),
        EXPORT_ALL_NONE("scan.text.exportAll.none", "There is no probe to export.", "Export all on an empty library"),
        EXPORT_ALL_OVERWRITE("scan.text.exportAll.overwrite", "%d of these probe files already exist in %s. Replace them?", "Asked before an export of the library replaces files"),
        EXPORT_ALL_DONE("scan.text.exportAll.done", "%d probes exported to %s.", "The library was written to a folder"),
        PROBE_NONE("scan.text.probe.none", "No probe definition was found in this reply.", "A reply with code blocks, none of them a JSON object"),
        PROBE_NAME_QUOTED("scan.text.probe.nameQuoted", "%s \"%s\".", "A refusal followed by the name it is about"),
        DRAFT_EMPTY("scan.text.probe.draftEmpty", "Paste or type the JSON first.", "Check on an empty draft"),
        PROMPT_SERVICE("scan.text.prompt.service", "the service", "The assistant prompt with no service typed"),
        PROMPT_PORT("scan.text.prompt.port", " on port %s", "The assistant prompt with a port typed"),
        PROMPT("scan.text.prompt", "Write a no-sneak probe for %s%s.\nReturn only one JSON object in a ```json fence, as section 13 of the attached probe definition says, with a one-line \"description\".\nIf the service runs over both TCP and UDP, return one JSON object for each, each in its own ```json fence and each with its own name (for example name-tcp and name-udp).", "The request sent to the assistant for a probe"),
        SCAN_DELETE_ONE("scan.text.scan.delete.one", "Delete the scan \"%s\"?", "Asked before one scan is deleted"),
        SCAN_DELETE_MANY("scan.text.scan.delete.many", "Delete the %d selected scans?", "Asked before several scans are deleted"),
        SCAN_DELETE_MANY_TITLE("scan.text.scan.delete.many.title", "Delete scans", "The title of the question for several scans"),
        SCAN_DELETE_ALL_ONE("scan.text.scan.delete.all.one", "Delete all 1 scan in your history? This cannot be undone.", "Asked before Delete all with one scan"),
        SCAN_EXPORT_OVERWRITE("scan.text.scan.export.overwrite", "%d of these scan files already exist in %s. Replace them?", "Asked before an export of scans replaces files"),
        SCAN_EXPORT_DONE("scan.text.scan.export.done", "Scans exported to %s: %d.", "Scans were written to a folder"),
        SCAN_EXPORT_FAILED("scan.text.scan.export.failed", "The scans could not be written to %s (%s).", "An export the system refused"),
        SCAN_IMPORT_TOO_BIG("scan.text.scan.import.tooBig", "The file is over 20 MB.", "An imported scan file that is too large"),
        SCAN_IMPORT_NOT_JSON("scan.text.scan.import.notJson", "The file is not a scan result: it is not JSON.", "An imported file that does not parse"),
        SCAN_IMPORT_NOT_REPORT("scan.text.scan.import.notReport", "The file is not a scan result: it has no hosts list.", "An imported JSON file that is not a report"),
        SCAN_IMPORTED_FROM("scan.text.scan.import.from", "imported from %s", "The description of an imported scan whose report records no command"),
        SCAN_IMPORT_NONE("scan.text.scan.import.none", "No scan was imported.", "An import where every file was refused"),
        SCAN_IMPORT_DONE("scan.text.scan.import.done", "Scans imported: %d (%s).", "An import of scans; the names follow"),
        SCAN_DELETE_ALL("scan.text.scan.delete.all", "Delete all %d scans in your history? This cannot be undone.", "Asked before Delete all"),
        NO_COMMAND("scan.text.scan.noCommand", "This report did not record its command.", "Scan again on a report with no command"),
        NOT_AVAILABLE("scan.text.scan.notAvailable", "That scan result is no longer available.", "A report deleted since the list was read"),
        SCANS_NOT_AVAILABLE("scan.text.scans.notAvailable", "%d of the %d selected scans are no longer available and were not attached.", "Reports deleted since the list was read, when several are sent to the chat"),
        NO_DISCOVERED("scan.text.scan.noDiscovered", "no discovered host to scan", "Discovered hosts only with none"),
        PORTS_OF_PROBES("scan.text.ports.ofProbes", "%s (selected probes)", "The ports the selected probes declare"),
        TIMED_OUT("scan.text.timedOut", "Scan timed out after %d s: %s\nThe scan was stopped; what completed is shown and nothing was saved. A narrower range, fewer ports, or -t with a longer per-connection timeout gives it room.", "The wait for a scan ran out"),
        CANCELLED("scan.text.cancelled", "%s\nWhat completed is shown; nothing was saved.", "A scan stopped by the subject"),
        NOT_A_REPORT("scan.text.report.not", "not a scan report", "Text that is not a scan report"),
        NOT_A_REPORT_WHY("scan.text.report.notWhy", "not a scan report: %s", "Text that is not a scan report, and why"),
        NO_TLS("scan.text.posture.noTls", "No TLS", "A host with no TLS port"),
        HYBRID_PQC("scan.text.posture.hybrid", "Hybrid PQC", "A host with a post-quantum key exchange"),
        CLASSICAL("scan.text.posture.classical", "Classical", "A host with a classical key exchange"),
        NOT_READY("scan.text.posture.notReady", "Not ready", "A host on TLS 1.2 or older"),
        NO_TARGET("scan.text.form.noTarget", "at least one target is required", "Run with no target"),
        PORTS_IGNORED("scan.text.form.portsIgnored", "Host discovery only (-sn): ports %s are not scanned. Unselect Host discovery only to scan them.", "Ports typed with host discovery only"),
        MAX_IN_FLIGHT("scan.text.form.maxInFlight", "Max in flight", "The name of the field, in a refusal"),
        MIN_RTT("scan.text.form.minRtt", "Min RTT timeout", "The name of the field, in a refusal"),
        NOT_A_NUMBER("scan.text.form.notANumber", "%s must be a number", "A number field with something else in it"),
        PORTS_TOOLTIP("scan.text.form.portsTooltip", "%s: %s. %s", "The Ports tooltip: what an empty field scans"),
        WITH_COUNT("scan.text.withCount", "%s (%d)", "A text followed by a count"),
        RESULT_COUNTS("scan.text.result.counts", "%d hosts up · %d open ports · %d TLS endpoints · %d PQC ready", "The totals under a result"),
        HOST_OPEN_PORTS("scan.text.host.openPorts", "%d open ports", "A host's open ports, counted"),
        HOST_LATENCY("scan.text.host.latency", " · %d ms", "A host's latency"),
        CERT_ISSUED_BY("scan.text.cert.issuedBy", "issued by %s", "A certificate's issuer"),
        CERT_EXPIRES("scan.text.cert.expires", "expires %s", "A certificate's end date"),
        VERDICT_PQC("scan.text.verdict.pqc", "Negotiates a hybrid post-quantum key exchange.", "An endpoint with a hybrid key exchange"),
        VERDICT_CLASSICAL("scan.text.verdict.classical", "TLS 1.3 with a classical key exchange: the server could offer a hybrid group, it does not.", "A TLS 1.3 endpoint without one"),
        VERDICT_NOT_READY("scan.text.verdict.notReady", "TLS 1.2 or older: no post-quantum key exchange is possible on this version.", "An endpoint on TLS 1.2 or older"),
        VERDICT_CERT("scan.text.verdict.cert", "Certificate: %s.", "A certificate that is not trusted, and how"),
        VERDICT_NONE("scan.text.verdict.none", "No further notes.", "An endpoint with nothing to add"),
        HOST_UP("scan.text.host.up", "up", "A host that answered"),
        HOST_DOWN("scan.text.host.down", "down", "A host that did not answer");

        private final GetNameDescriptionDisplay gndd;

        ScanText(String name, String displayName, String description) {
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

    /** What the window, its menu and the About card say (2026-12-04). The description says when. */
    public enum ShellText implements GetNameDescriptionDisplay {
        TAGLINE("shell.text.tagline", "Network exposure and post-quantum readiness, with an AI assistant", "Under the name on the About card and in the Help"),
        SUMMARY("shell.text.summary", "It looks, and it reports: host liveness, open ports, service banners, the MAC and vendor of each host, TLS handshakes and certificates, graded for post-quantum readiness. The assistant, on a provider you configure with your own API key, makes sense of the results. It does not exploit what it finds, guess passwords or flood a target; traffic leaves under this machine's own address. Point it at endpoints you own, administer, or have permission to test.", "The About card's paragraph"),
        STORE_NOTE("shell.text.storeNote", "The vault holds the encrypted H2 store, opened with your own credentials; every scan report, chat, capture and skill in it is kept under your account.", "The About card's Store row and the header chip's tooltip"),
        SIGN_OUT_QUESTION("shell.text.signOut.question", "Sign out of NoSneak?", "Asked before a sign out"),
        SUPER_ADMIN("shell.text.superAdmin", "super-admin", "Beside the name of a super-admin in the header"),
        ABOUT_TOOLTIP("shell.text.about.tooltip", "About %s: %s", "The tooltip of the version link"),
        SKILL_PROBE_DEFINITION("shell.text.skill.probeDefinition", "Probe definition", "The built-in skill offered in the chat"),
        SKILL_PROBE_DEFINITION_NOTE("shell.text.skill.probeDefinition.note", "PROBE-DEFINITION.md, the contract a probe file follows: attach it when asking for a probe", "What the built-in skill is"),
        MAC_LOADING("shell.text.mac.loading", "Loading MAC vendors…", "While the MAC vendor list is read after sign-in"),
        MAC_FAILED("shell.text.mac.failed", "The MAC vendor list could not be downloaded: %s\nScan reports will not name vendors until the next sign-in with a connection.", "The MAC vendor list could not be downloaded"),
        MAC_DIALOG("shell.text.mac.dialog", "MAC vendors", "The title of the MAC vendor warning");

        private final GetNameDescriptionDisplay gndd;

        ShellText(String name, String displayName, String description) {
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

    /** The reasons the session refuses an action with (2026-12-04), shown by the pages as they come. The description says when. */
    public enum SessionText implements GetNameDescriptionDisplay {
        INVALID_CREDENTIALS("session.text.invalidCredentials", "Invalid Credentials", "A sign-in that was refused"),
        NOT_SIGNED_IN("session.text.notSignedIn", "Not signed in", "An action that needs a signed-in subject"),
        USERNAME_TAKEN("session.text.usernameTaken", "That username is already taken", "A registration under a taken username"),
        KEY_NOT_GENERATED("session.text.key.notGenerated", "Could not generate a key", "An API key could not be generated"),
        KEY_EMPTY("session.text.key.empty", "Key cannot be empty", "An API key stored with no secret"),
        KEY_BAD_SCOPE("session.text.key.badScope", "Invalid domain or app ID", "An API key scoped to an app that does not exist"),
        KEY_NO_PROPERTIES("session.text.key.noProperties", "Key cannot store properties", "An API key of a kind with no properties"),
        KEY_NONE("session.text.key.none", "Empty Key", "An action on no API key"),
        KEY_EXTERNAL("session.text.key.external", "Cannot rotate external key", "Rotate on a provider key"),
        KEY_INVALID("session.text.key.invalid", "Invalid API Key", "An API key that is not one"),
        IDENTIFIER_EMPTY("session.text.identifier.empty", "Identifier cannot be empty", "An identifier removed with none picked"),
        IDENTIFIER_ONLY("session.text.identifier.only", "Cannot remove the only identifier", "The last identifier cannot be removed"),
        IDENTIFIER_NOT_REMOVED("session.text.identifier.notRemoved", "Could not remove identifier", "An identifier could not be removed"),
        PASSWORD_WRONG("session.text.password.wrong", "Current password is incorrect", "A password change with a wrong current password"),
        PASSWORD_RULES("session.text.password.rules", "New password does not meet requirements", "A new password the rules refuse"),
        ADDRESS_INVALID("session.text.address.invalid", "Invalid address", "An action on no address"),
        ADDRESS_NOT_FOUND("session.text.address.notFound", "Address not found", "An address that is no longer stored"),
        ADDRESS_NONE("session.text.address.none", "No addresses to delete", "A delete with no stored address"),
        NOT_A_SCRIPT("session.text.notAScript", "Not a script", "A row saved as a script that is not one"),
        NOT_A_HOST_GROUP("session.text.notAHostGroup", "Not a host group", "A row saved as a host group that is not one"),
        CREDENTIAL_NO_SECRET("session.text.credential.noSecret", "The credential has no secret", "A login saved with no password and no key"),
        MAIL_NO_PASSWORD("session.text.mail.noPassword", "The mail server has no password", "A mail server saved with no password"),
        REGISTRATION_FAILED("session.text.registrationFailed", "Registration failed: %s", "A registration the store refused, and why"),
        VENDOR_LIST_EMPTY("session.text.vendorListEmpty", "the vendor list from %s is empty or not a manuf file", "A MAC vendor download that is not the list"),
        NO_SCAN_SOCKET("session.text.noScanSocket", "Could not open the scanning socket: %s", "The scanner could not start");

        private final GetNameDescriptionDisplay gndd;

        SessionText(String name, String displayName, String description) {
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

    /** Why a store is not created or does not open (2026-12-04), shown on the unlock screen. The description says when. */
    public enum StoreText implements GetNameDescriptionDisplay {
        NO_VAULT_CHOOSE("store.text.noVault.choose", "no vault at %s: choose an existing installation, or create one here", "Open on a directory with no vault"),
        NO_OPERATOR("store.text.noOperator", "the operator's username is required", "Create with no operator"),
        OPERATOR_PASSWORD_RULES("store.text.operatorPasswordRules", "the operator's password does not meet the password rules", "Create with a weak operator password"),
        VAULT_PASSWORD_SHORT("store.text.vaultPasswordShort", "the vault password must have at least %d characters", "Create with a short vault password"),
        OPERATOR_ID_RULES("store.text.operatorIdRules", "the operator's username must be an email address, or have at least %d characters with no space", "Create with an operator username the store refuses"),
        DB_PASSWORD_SPACE("store.text.dbPasswordSpace", "the database password and the encryption password cannot contain a space", "Create with a space in a database password"),
        NOT_A_DIRECTORY("store.text.notADirectory", "%s is not a directory", "A location that is a file"),
        VAULT_EXISTS("store.text.vaultExists", "a vault already exists at %s: open it instead", "Create where a vault already is"),
        INI_EXISTS("store.text.iniExists", "a Shiro INI already exists at %s without a vault: move it away first", "Create where a stray INI is"),
        SETUP_FAILED("store.text.setupFailed", "the data store set-up failed (exit %d)", "The set-up tool failed"),
        SETUP_FAILED_WHY("store.text.setupFailed.why", "the data store set-up failed (exit %d): %s", "The set-up tool failed, and why"),
        SETUP_LEFT("store.text.setupLeft", "%s. These files of the failed set-up could not be removed, delete them before trying again: %s", "A failed set-up whose files stayed"),
        NO_REGISTRAR("store.text.noRegistrar", "app %s has no registrar", "The app has no registrar"),
        NO_APP("store.text.noApp", "the data store holds no %s app", "The store has no NoSneak app"),
        NO_VAULT("store.text.noVault", "no vault at %s", "Open with no vault file"),
        NO_INI("store.text.noIni", "no %s at %s: the installation was not set up by this version", "Open with no Shiro INI"),
        VAULT_OLD("store.text.vaultOld", "%s lacks the mandatory entries %s: the installation predates the current set-up model, create a new one", "A vault from an older version"),
        NO_APP_SETUP("store.text.noApp.setup", "the data store holds no %s app: run H2PSetup command=setup on its vault", "A store never set up for NoSneak"),
        NO_ROLE("store.text.noRole", "app %s has no %s role", "The app lacks its user role"),
        NOT_OPEN("store.text.notOpen", "The data store is not open: load the vault first", "An action before a store is open");

        private final GetNameDescriptionDisplay gndd;

        StoreText(String name, String displayName, String description) {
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

    /** The Statistics window (Help menu, 2026-12-04): the words of what NoSneak adds to it (its two big figures, its list, the sessions table). Memory, processor, the Application and Background tasks lists are gui-audio's own (2026-12-05). The description says when. */
    public enum Statistics implements GetNameDescriptionDisplay {
        WINDOW("statistics.window", "Statistics", "What the application is using right now, on this machine. Nothing is stored or sent."),
        TILE_SSH("statistics.tile.ssh", "SSH connections", "Sessions of the SSH client that are connected right now"),
        TILE_SCAN("statistics.tile.scan", "Scan", "Whether a scan is running"),
        SSH_OPEN("statistics.ssh.open", "%d open", "Under the SSH figure: sessions open, connected or not"),
        SCAN_IDLE("statistics.scan.idle", "Idle", "No scan is running"),
        SCAN_RUNNING("statistics.scan.running", "Running", "A scan is running"),
        SCAN_NONE("statistics.scan.none", "no scan in flight", "Under the scan figure when idle"),
        SCAN_RUNNING_NAMED("statistics.scan.running.named", "Running: %s", "The scan line of the NoSneak block while a scan runs"),
        NOT_AVAILABLE("statistics.notAvailable", "Not available", "A figure this machine does not report"),
        GROUP_NOSNEAK("statistics.group.nosneak", "NoSneak", "The application's own figures"),
        SCAN("statistics.scan", "Scan", "The scan line of the NoSneak block"),
        STORE_SIZE("statistics.store.size", "Store size on disk", "The size of the encrypted database file"),
        SIGNED_IN("statistics.signedIn", "Signed in for", "Time since sign-in"),
        NOT_SIGNED_IN("statistics.signedIn.none", "Not signed in", "Nobody is signed in"),
        SPEECH("statistics.speech", "Speech model", "The dictation model and whether it is in memory"),
        SPEECH_NONE("statistics.speech.none", "None set", "No speech model is chosen in Settings"),
        SPEECH_LOADED("statistics.speech.loaded", "%s (loaded)", "The speech model is in memory"),
        SPEECH_NOT_LOADED("statistics.speech.notLoaded", "%s (not loaded)", "The speech model is chosen but not in memory"),
        SESSIONS_NONE("statistics.sessions.table.empty", "none", "No session is open: what the count beside the table's title reads"),
        SESSIONS_TABLE("statistics.sessions.table", "Open SSH connections", "The sessions open in the SSH client; read-only"),
        COL_SESSION("statistics.col.session", "Session", "Column"),
        COL_HOST("statistics.col.host", "Host", "Column"),
        COL_PORT("statistics.col.port", "Port", "Column"),
        COL_USER("statistics.col.user", "User", "Column"),
        COL_STATE("statistics.col.state", "State", "Column"),
        CONNECTED("statistics.connected", "Connected", "A session with a live connection"),
        DISCONNECTED("statistics.disconnected", "Disconnected", "A session whose connection is gone");

        private final GetNameDescriptionDisplay gndd;

        Statistics(String name, String displayName, String description) {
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
        EMAIL("nav.email", "Email", "The mail servers a chat's PDF is sent through"),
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
        OPERATOR_FIELD("unlock.operator.field", "", "The store's super-admin(email or username min 8 chars): the account you sign in with from now on."),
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
        MESSAGE("scanForm.message", "", null),
        FOLDED_BAR("scanForm.folded", "", null),
        FOLDED_COMMAND("scanForm.folded.command", "", "The command Run scan will run. Read-only here: Show parameters brings the form back");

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
        TARGETS_REPLACE("scanResult.targets.replace", "Replace targets", "Make the hosts selected in the Hosts table the targets of the next scan. Select several with Ctrl or Shift. Nothing runs until Run scan."),
        TARGETS_ADD("scanResult.targets.add", "Add to targets", "Add the hosts selected in the Hosts table to the targets of the next scan. Select several with Ctrl or Shift. Nothing runs until Run scan."),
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
        VERSION("shell.version", "", "version, Java, platform, store"),
        SIDEBAR_RESIZE("shell.sidebar.resize", "", "Drag to make the sidebar wider or narrower; double-click for the usual width");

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
        VENDORS_PREFIX("statusBar.vendors.prefix", "MAC vendors:", null),
        STATISTICS("statusBar.statistics", "Statistics", "Show the Statistics window, or bring it back to the front: memory, processor, the open SSH connections and the scan, right now");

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
        EXIT("menu.file.exit", "Exit", "Close NoSneak: the SSH sessions and the store are closed, like closing the window"),
        VIEW_CHAT("menu.view.chat", "Assistant chat", null),
        TOOLS("menu.tools", "Tools", null),
        TOOLS_SSH("menu.tools.ssh", "SSH", "Open JSSH, the SSH client, with no host chosen: connect to any host from there"),
        ABOUT("menu.help.about", "About", "Name, version, Java, platform and the open vault"),
        HELP_ITEM("menu.help.help", "Help", "Every page, and what the tool will not do"),
        STATISTICS("menu.help.statistics", "Statistics", "Memory, processor, background tasks, the open SSH connections and the scan, right now"),
        STATISTICS_DIALOG("menu.statistics.dialog", "Statistics", null),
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
        ADD_MESSAGE("apiKeys.add.message", "", "Why the key was not created"),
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
        MEMORY_TITLE("settings.memory", "Memory", null),
        MEMORY_NOTE("settings.memory.note", """
                Java frees memory it no longer needs by itself, when it decides to. Free memory \
                asks it to do that now, for example after a large scan or a long chat. Nothing is \
                closed and nothing is lost: only memory that nothing uses any more is released. \
                The line below says how much was in use before and after.""", null),
        MEMORY_FREE("settings.memory.free", "Free memory", "Ask Java to release the memory nothing uses any more, now"),
        MEMORY_STATUS("settings.memory.status", "", null),
        ASSISTANT_TITLE("settings.assistant", "Assistant", null),
        ASSISTANT_NOTE("settings.assistant.note", """
                Reply timeout — how long a request to an AI provider may wait for its answer before \
                the send is given up and reported as failed. The default is 180 seconds; \
                stretch it when the endpoint you use is congested and sends time out, lower it \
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
        PARAMETERS("scanPage.parameters", "Hide parameters", "Fold the form to one line, so the result gets the room. Nothing is changed: Run scan uses the same parameters"),
        PARAMETERS_SHOW("scanPage.parameters.show", "Show parameters", "Bring the whole form back"),
        PROBES_AREA("scanPage.probes.area", "none · no probing", "The probes this scan runs. Read-only: select and unselect them under Add probe, or select Service detection for all"),
        PROBES_COUNT("scanPage.probes.count", "", null),
        ADD_PROBE("scanPage.probes.add", "Add probe", "Select or unselect probes and groups, or unselect all"),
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
        NONE("probeMenu.none", "Unselect all", "Unselect every probe");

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
        IMPORT("probeLibrary.import", "Import probes", "Add probes from JSON files on this computer. Each file is checked first: an invalid one, or one whose name you already have, is not imported"),
        IMPORT_DIALOG("probeLibrary.import.dialog", "Import probes", null),
        EXPORT_ALL("probeLibrary.exportAll", "Export all", "Save every probe of your library as a JSON file each, in a folder you choose"),
        EXPORT_ALL_DIALOG("probeLibrary.exportAll.dialog", "Export all probes", null),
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
        EXPORT("probeLibrary.probe.export", "Export", "Save this probe as a JSON file, to keep it or to import it in another installation"),
        EXPORT_DIALOG("probeLibrary.probe.export.dialog", "Export probe", null),
        DELETE("probeLibrary.probe.delete", "Delete", null),
        DELETE_DIALOG("probeLibrary.probe.delete.dialog", "Delete probe", null),
        SEVERAL_TITLE("probeLibrary.several.title", "", "How many probes are selected"),
        SEVERAL_DELETE("probeLibrary.several.delete", "Delete selected", "Delete every selected probe, after one question"),
        SEVERAL_NAMES("probeLibrary.several.names", "", "The selected probes, one name per line"),
        SEVERAL_DELETE_DIALOG("probeLibrary.several.delete.dialog", "Delete probes", null),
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
        EXPORT("scanHistory.export", "Export", "Save the selected scans as a JSON file each, in a folder you choose"),
        EXPORT_DIALOG("scanHistory.export.dialog", "Export scans", null),
        IMPORT("scanHistory.import", "Import scans", "Read scan result files (JSON) into your history; a file that is not a scan result is not imported"),
        IMPORT_DIALOG("scanHistory.import.dialog", "Import scans", null),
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
