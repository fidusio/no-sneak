package io.xlogistx.nosneak.app.ui;

import com.formdev.flatlaf.FlatLaf;
import io.xlogistx.nosneak.app.NSAppUtil;
import io.xlogistx.nosneak.app.NoSneakMain;
import io.xlogistx.nosneak.app.NoSneakStore;
import io.xlogistx.nosneak.app.ui.ssh.SshHostModel;
import io.xlogistx.nosneak.app.ui.ssh.SshLauncher;
import io.xlogistx.nosneak.app.ui.utility.AppContext;
import io.xlogistx.nosneak.app.ui.utility.Session;
import io.xlogistx.shiro.ds.ShiroDSDomainSecurityManager;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.zoxweb.shared.data.DataContent;
import org.zoxweb.shared.net.IPAddress;
import org.zoxweb.shared.security.CredentialInfo;
import org.zoxweb.shared.security.SubjectCredential;

import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

/**
 * <b>The SSH Hosts page</b> (2026-12-02), on a real encrypted store and a recording SSH client,
 * so no window opens and nothing leaves the machine. A host is stored per subject; the editor
 * refuses a host with no address or a taken label and saves a good one; <b>Connect</b> hands the
 * selected host to the picked login, or opens the client's own dialog for a login typed there,
 * one host at a time; an edit changes the row in place; a sign out empties the page. With
 * {@code -Drender.dir} (or {@code RENDER_DIR}) the page is painted in each theme.
 */
class SshHostsPanelTest {

    private static final String OPERATOR = "operator.local", OPERATOR_PWD = "Operat0r-pass!";
    private static final String OTHER = "other.local", OTHER_PWD = "0ther-Pass!!";
    private static ShiroDSDomainSecurityManager dsm;

    @BeforeAll
    static void createStore() throws Exception {
        System.setProperty("java.awt.headless", "true");
        FlatLaf.registerCustomDefaultsSource("themes");
        File dir = new File("target/no-sneak-setup-test/" + UUID.randomUUID().toString().substring(0, 8)).getAbsoluteFile();
        assertTrue(dir.mkdirs() || dir.isDirectory(), "cannot create " + dir);
        dsm = NoSneakStore.create(dir.getPath(), "V4ult-pass!".toCharArray(),
                new NoSneakStore.FirstRun(OPERATOR, OPERATOR_PWD.toCharArray(), "", null, null));
        new Session(dsm).registerUsernamePassword(OTHER, OTHER_PWD.toCharArray());
    }

    @AfterAll
    static void closeStore() {
        if (dsm != null) dsm.getDataStore().close();
    }

    @Test
    void theRulesOfAHost() {
        assertNotNull(SshHostModel.validate("lab", "", "22", List.of(), null), "no host");
        assertNotNull(SshHostModel.validate("lab", "10.0.0.5", "99999", List.of(), null), "not a port");
        assertNull(SshHostModel.validate("", "10.0.0.5", "", List.of(), null), "the label and the port are optional");
        assertEquals("10.0.0.5", SshHostModel.labelFor(" ", "10.0.0.5"));

        IPAddress stored = new IPAddress("10.0.0.5", 2222);
        stored.setName("Lab");
        stored.setGUID("g1");
        IPAddress bare = new IPAddress("example.org", -1);
        List<SshHostModel.Row> rows = SshHostModel.rows(List.of(stored, bare, new IPAddress()));
        assertEquals(2, rows.size(), "a row with no address is left out");
        assertEquals("example.org", rows.getFirst().label(), "no label: the host");
        assertEquals("example.org:22", rows.getFirst().endpoint(), "no port: 22");
        assertEquals("10.0.0.5:2222", rows.get(1).endpoint());
        assertNotNull(SshHostModel.validate("lab", "10.0.0.6", "22", rows, null), "a taken label");
        assertNull(SshHostModel.validate("lab", "10.0.0.6", "22", rows, "g1"), "its own label while edited");
        assertTrue(rows.get(1).matches("2222") && rows.get(1).matches("LAB") && !rows.get(1).matches("example"));
        assertEquals("1 of 2 hosts", SshHostModel.countText(1, 2, "none"));
    }

    @Test
    void aHostIsKeptPerSubject() {
        Session s = new Session(dsm);
        assertTrue(s.getAllSshHosts().isEmpty(), "signed out: nothing");
        s.loginUsernamePassword(OTHER, OTHER_PWD.toCharArray());
        try {
            IPAddress host = new IPAddress("172.16.0.9", 2200);
            host.setName("theirs");
            IPAddress saved = s.saveSshHost(host);
            assertNotNull(saved.getGUID());
            assertEquals(s.getSubjectGUID(), saved.getSubjectGUID());
            List<IPAddress> list = s.getAllSshHosts();
            assertEquals(1, list.size());
            assertEquals("theirs", list.getFirst().getName());
            assertEquals("172.16.0.9", list.getFirst().getInetAddress());
            assertEquals(2200, list.getFirst().getPort());
        } finally {
            s.logout();
        }
        Session operator = new Session(dsm);
        operator.loginUsernamePassword(OPERATOR, OPERATOR_PWD.toCharArray());
        try {
            for (IPAddress h : operator.getAllSshHosts()) assertNotEquals("theirs", h.getName(), "another subject's host");
        } finally {
            operator.logout();
        }
    }

    @Test
    void thePageKeepsHostsAndConnectsTheSelectedOneWithThePickedLogin() throws Exception {
        AppContext ctx = new AppContext(dsm);
        ctx.session().loginUsernamePassword(OPERATOR, OPERATOR_PWD.toCharArray());
        try {
            for (SubjectCredential old : ctx.session().getAllSubjectCredentials()) ctx.session().deleteSubjectCredential(old);
            SubjectCredential login = new SubjectCredential();
            login.setName("lab router");
            login.setSubjectID("admin");
            login.setCredentialType(CredentialInfo.Type.PASSWORD);
            login.setSecret("r0uter-pass".getBytes(StandardCharsets.UTF_8));
            ctx.session().saveSubjectCredential(login);

            for (NSAppUtil.Theme theme : NSAppUtil.Theme.values()) {
                String tag = theme.name().toLowerCase();
                for (IPAddress old : ctx.session().getAllSshHosts()) ctx.session().deleteSshHost(old);
                SshLoginsPanelTest.LoginController controller = new SshLoginsPanelTest.LoginController();
                SshHostsPanel panel = onEDT(() -> {
                    NoSneakMain.installLookAndFeel(theme);
                    ctx.session().removeListeners();
                    SshHostsPanel p = new SshHostsPanel(ctx, controller, new SshLauncher(ctx.session(), controller));
                    p.confirm = (title, question) -> true;
                    p.showPage();
                    return p;
                });
                JButton connect = find(panel, NSAppUtil.SshHostsPage.CONNECT.getName());
                JLabel count = find(panel, NSAppUtil.SshHostsPage.COUNT.getName());
                await(() -> NSAppUtil.SshHostsPage.EMPTY.getDisplayName().equals(count.getText()) && panel.loginChoices() == 2,
                        "the empty list, and the login beside 'type the login'");
                assertFalse(connect.isEnabled(), "no host selected");
                render(panel, "hosts-empty-" + tag + ".png");

                // the editor: refused without a host, then saved; the label is the host when none is typed
                onEDT(() -> {
                    panel.openEditor(null);
                    panel.saveEditor();
                    return null;
                });
                assertEquals(0, ctx.session().getAllSshHosts().size(), "no host, no save");
                render(panel, "hosts-editor-" + tag + ".png");
                onEDT(() -> {
                    this.<JTextField>find(panel, NSAppUtil.SshHostEditor.HOST_FIELD.getName()).setText("10.0.0.5");
                    panel.saveEditor();
                    return null;
                });
                await(() -> panel.hostCount() == 1, "the host is listed");
                await(() -> panel.selectedRow() != null && "10.0.0.5".equals(panel.selectedRow().label()), "and selected");
                assertEquals("10.0.0.5:22", panel.selectedRow().endpoint());

                onEDT(() -> {
                    panel.openEditor(null);
                    this.<JTextField>find(panel, NSAppUtil.SshHostEditor.LABEL_FIELD.getName()).setText("core switch");
                    this.<JTextField>find(panel, NSAppUtil.SshHostEditor.HOST_FIELD.getName()).setText("switch.lab");
                    this.<JTextField>find(panel, NSAppUtil.SshHostEditor.PORT_FIELD.getName()).setText("2222");
                    panel.saveEditor();
                    return null;
                });
                await(() -> panel.hostCount() == 2, "the second host is listed");
                await(() -> panel.selectedRow() != null && "core switch".equals(panel.selectedRow().label()), "and selected");
                render(panel, "hosts-selected-" + tag + ".png");

                // Connect: the selected host with the picked login, and only that host
                onEDT(() -> {
                    panel.pickLogin("lab router");
                    panel.connectSelected();
                    return null;
                });
                await(() -> panel.statusText().equals("Connected to admin@switch.lab:2222."), "the connection is reported");
                assertEquals(List.of("password admin@switch.lab:2222 r0uter-pass"), controller.connects, "one host, one login");

                // the same login on the other host: a refusal is shown as it came, with no second try
                controller.connects.clear();
                controller.refuse = "admin";
                onEDT(() -> {
                    panel.selectByLabel("10.0.0.5");
                    panel.connectSelected();
                    return null;
                });
                await(() -> panel.statusText().equals("admin@10.0.0.5:22: Login failed: Permission denied"), "the refusal is reported");
                assertEquals(1, controller.connects.size());

                // "type the login in the SSH client": the client's own dialog on that host
                controller.connects.clear();
                onEDT(() -> {
                    panel.pickLogin(null);
                    panel.connectSelected();
                    return null;
                });
                assertEquals(List.of("dialog 10.0.0.5:22"), controller.connects);

                // an edit changes the row in place
                onEDT(() -> {
                    panel.openEditor(panel.selectedRow());
                    this.<JTextField>find(panel, NSAppUtil.SshHostEditor.LABEL_FIELD.getName()).setText("lab box");
                    this.<JTextField>find(panel, NSAppUtil.SshHostEditor.PORT_FIELD.getName()).setText("22022");
                    panel.saveEditor();
                    return null;
                });
                await(() -> panel.selectedRow() != null && "lab box".equals(panel.selectedRow().label()), "the label changed");
                assertEquals("10.0.0.5:22022", panel.selectedRow().endpoint());
                assertEquals(2, ctx.session().getAllSshHosts().size(), "an edit does not duplicate the row");

                // delete
                onEDT(() -> {
                    this.<JButton>find(panel, NSAppUtil.SshHostsPage.DELETE.getName()).doClick();
                    return null;
                });
                await(() -> panel.hostCount() == 1, "the host is deleted");
            }

            // sign out: nothing of the subject stays on the page
            SshLoginsPanelTest.LoginController controller = new SshLoginsPanelTest.LoginController();
            SshHostsPanel panel = onEDT(() -> {
                ctx.session().removeListeners();
                SshHostsPanel p = new SshHostsPanel(ctx, controller, new SshLauncher(ctx.session(), controller));
                p.showPage();
                return p;
            });
            await(() -> panel.hostCount() == 1 && panel.loginChoices() == 2, "the host and the login are loaded");
            ctx.session().logout();
            await(() -> panel.hostCount() == 0 && panel.loginChoices() == 1, "signed out: no host and no login");
            assertEquals("", panel.statusText());
        } finally {
            if (ctx.session().isAuthenticated()) ctx.session().logout();
        }
    }

    @Test
    void theRulesOfAGroup() {
        IPAddress a = new IPAddress("10.0.0.5", 22);
        a.setName("web 1");
        IPAddress b = new IPAddress("10.0.0.6", 2222);
        b.setName("web 2");
        IPAddress c = new IPAddress("10.0.0.7", 22);
        c.setName("db");
        DataContent web = SshHostModel.fillGroup(null, " web ", List.of("web 1", "WEB 2", "gone", " "));
        web.setGUID("w1");
        DataContent all = SshHostModel.fillGroup(null, "all", List.of("db", "web 1"));
        DataContent script = new DataContent();
        script.setCanonicalID("ssh-script");
        List<SshHostModel.Group> groups = SshHostModel.groups(List.of(web, all, script));
        assertEquals(2, groups.size(), "a row that is not a host group is left out");
        assertEquals("all", groups.getFirst().name(), "sorted by name");
        SshHostModel.Group g = groups.get(1);
        assertEquals("web", g.name());
        assertEquals(List.of("web 1", "WEB 2", "gone"), g.members());

        List<SshHostModel.Row> rows = SshHostModel.rows(List.of(a, b, c), groups);
        assertEquals("all", rows.getFirst().groups(), "db is in one group");
        assertEquals("all, web", rows.get(1).groups(), "a host can be in several");
        assertEquals(2, SshHostModel.hostsOf(g, rows).size(), "a member that is no longer a host is not connected");
        assertTrue(SshHostModel.hostsOf(null, rows).isEmpty(), "no group picks no host");
        assertTrue(rows.get(2).matches("web") && !rows.getFirst().matches("web"), "the search reads the groups");

        assertEquals(List.of("web 1", "edge", "gone"), SshHostModel.membersAfter(g, "web 2", "edge"), "a renamed host");
        assertEquals(List.of("WEB 2", "gone"), SshHostModel.membersAfter(g, "web 1", null), "a deleted host");
        assertNull(SshHostModel.membersAfter(g, "db", "x"), "not a member: nothing to change");

        assertNotNull(SshHostModel.validateGroup(" ", 1, groups, null), "no name");
        assertNotNull(SshHostModel.validateGroup("WEB", 1, groups, null), "a taken name");
        assertNull(SshHostModel.validateGroup("WEB", 1, groups, "w1"), "its own name while edited");
        assertNotNull(SshHostModel.validateGroup("lab", 0, groups, null), "no host ticked");
        assertNull(SshHostModel.validateGroup("lab", 1, groups, null));

        String ask = SshHostModel.confirmConnect("lab router (admin)", "web", SshHostModel.hostsOf(g, rows));
        assertTrue(ask.contains("2 hosts") && ask.contains("\"web\"") && ask.contains("lab router (admin)"), ask);
        assertTrue(ask.contains("web 1  (10.0.0.5:22)") && ask.contains("web 2  (10.0.0.6:2222)") && !ask.contains("10.0.0.7"), ask);
        assertEquals("Connected to the 2 hosts of \"web\" as admin.", SshHostModel.groupResult("web", "admin", 2, List.of()));
        assertEquals("Connected to 1 of 2 hosts of \"web\". Not connected: admin@10.0.0.6:2222: refused.",
                SshHostModel.groupResult("web", "admin", 2, List.of("admin@10.0.0.6:2222: refused")));
    }

    @Test
    void aGroupHoldsHostsAndConnectsAllOfThemAfterOneConfirmation() throws Exception {
        AppContext ctx = new AppContext(dsm);
        ctx.session().loginUsernamePassword(OTHER, OTHER_PWD.toCharArray());
        try {
            for (IPAddress old : ctx.session().getAllSshHosts()) ctx.session().deleteSshHost(old);
            for (DataContent old : ctx.session().getAllSshHostGroups()) ctx.session().deleteSshHostGroup(old);
            for (SubjectCredential old : ctx.session().getAllSubjectCredentials()) ctx.session().deleteSubjectCredential(old);
            SubjectCredential login = new SubjectCredential();
            login.setName("web admin");
            login.setSubjectID("admin");
            login.setCredentialType(CredentialInfo.Type.PASSWORD);
            login.setSecret("w3b-pass".getBytes(StandardCharsets.UTF_8));
            ctx.session().saveSubjectCredential(login);

            SshLoginsPanelTest.LoginController controller = new SshLoginsPanelTest.LoginController();
            List<String> asked = new ArrayList<>();
            boolean[] answer = {false};
            SshHostsPanel panel = onEDT(() -> {
                NoSneakMain.installLookAndFeel(NSAppUtil.Theme.LIGHT);
                ctx.session().removeListeners();
                SshHostsPanel p = new SshHostsPanel(ctx, controller, new SshLauncher(ctx.session(), controller));
                p.confirm = (title, question) -> {
                    asked.add(question);
                    return answer[0];
                };
                p.showPage();
                return p;
            });
            JButton connectGroup = find(panel, NSAppUtil.SshHostsPage.CONNECT_GROUP.getName());
            await(() -> panel.loginChoices() == 2, "the login is loaded");

            String[][] hosts = {{"web 1", "10.0.0.5", "22"}, {"web 2", "10.0.0.6", "2222"}, {"db", "10.0.0.7", "22"}};
            for (int i = 0; i < hosts.length; i++) {
                String[] h = hosts[i];
                int expected = i + 1;
                onEDT(() -> {
                    panel.openEditor(null);
                    this.<JTextField>find(panel, NSAppUtil.SshHostEditor.LABEL_FIELD.getName()).setText(h[0]);
                    this.<JTextField>find(panel, NSAppUtil.SshHostEditor.HOST_FIELD.getName()).setText(h[1]);
                    this.<JTextField>find(panel, NSAppUtil.SshHostEditor.PORT_FIELD.getName()).setText(h[2]);
                    panel.saveEditor();
                    return null;
                });
                await(() -> panel.hostCount() == expected, h[0] + " is listed");
            }
            assertFalse(connectGroup.isEnabled(), "all hosts: no group connect");

            // the group editor: refused without a name or a host, then saved with two of the three
            onEDT(() -> {
                panel.openGroupEditor(null);
                panel.saveGroupEditor();
                return null;
            });
            assertTrue(ctx.session().getAllSshHostGroups().isEmpty(), "no name, no save");
            onEDT(() -> {
                this.<JTextField>find(panel, NSAppUtil.SshHostGroupEditor.NAME_FIELD.getName()).setText("web");
                panel.saveGroupEditor();
                return null;
            });
            assertTrue(ctx.session().getAllSshHostGroups().isEmpty(), "no host ticked, no save");
            onEDT(() -> {
                panel.tickGroupHost("web 1", true);
                panel.tickGroupHost("web 2", true);
                return null;
            });
            render(panel, "hosts-group-editor-light.png");
            onEDT(() -> {
                panel.saveGroupEditor();
                return null;
            });
            await(() -> panel.groupCount() == 1 && panel.pickedGroup() != null, "the group is listed and picked");
            assertTrue(ctx.session().getAllScripts().isEmpty(), "a group row is not a script");
            assertEquals(2, (int) onEDT(panel::shownHosts), "the table shows the group's hosts");

            // a second group over one of the same hosts: a host can be in several
            onEDT(() -> {
                panel.openGroupEditor(null);
                this.<JTextField>find(panel, NSAppUtil.SshHostGroupEditor.NAME_FIELD.getName()).setText("data");
                panel.tickGroupHost("db", true);
                panel.tickGroupHost("web 1", true);
                panel.saveGroupEditor();
                return null;
            });
            await(() -> panel.groupCount() == 2, "the second group is listed");
            onEDT(() -> {
                panel.pickLogin("web admin");
                panel.pickGroup("web");
                return null;
            });
            assertTrue(connectGroup.isEnabled());
            render(panel, "hosts-group-light.png");

            // "type the login" opens a dialog per host: not offered for a group
            onEDT(() -> {
                panel.pickLogin(null);
                return null;
            });
            assertFalse(connectGroup.isEnabled(), "a group needs a stored login");

            // declined: nothing is sent
            onEDT(() -> {
                panel.pickLogin("web admin");
                panel.connectGroup();
                return null;
            });
            assertEquals(1, asked.size(), "asked once");
            assertTrue(asked.getFirst().contains("10.0.0.5:22") && asked.getFirst().contains("10.0.0.6:2222")
                    && !asked.getFirst().contains("10.0.0.7"), asked.getFirst());
            assertTrue(controller.connects.isEmpty(), "declined: no connection");

            // confirmed: each host of the group once, the host outside it never
            answer[0] = true;
            onEDT(() -> {
                panel.connectGroup();
                return null;
            });
            await(() -> panel.statusText().equals("Connected to the 2 hosts of \"web\" as admin."), "both connections are reported");
            List<String> sent = new ArrayList<>(controller.connects);
            sent.sort(null);
            assertEquals(List.of("password admin@10.0.0.5:22 w3b-pass", "password admin@10.0.0.6:2222 w3b-pass"), sent);

            // one host refuses: it is named with its reason and not tried again; the other still connects
            controller.connects.clear();
            controller.refuseHost = "10.0.0.6";
            onEDT(() -> {
                panel.connectGroup();
                return null;
            });
            await(() -> panel.statusText().equals("Connected to 1 of 2 hosts of \"web\". Not connected: "
                    + "admin@10.0.0.6:2222: Login failed: Permission denied."), "the refusal is reported");
            assertEquals(2, controller.connects.size(), "each host once, no second try");
            render(panel, "hosts-group-refused-light.png");

            // a renamed host is renamed in its groups; a deleted host leaves them
            onEDT(() -> {
                panel.pickGroup(null);
                panel.selectByLabel("web 2");
                panel.openEditor(panel.selectedRow());
                this.<JTextField>find(panel, NSAppUtil.SshHostEditor.LABEL_FIELD.getName()).setText("edge");
                panel.saveEditor();
                return null;
            });
            await(() -> panel.selectedRow() != null && "edge".equals(panel.selectedRow().label()), "the host is renamed");
            await(() -> "web".equals(panel.selectedRow().groups()), "and still in its group");
            onEDT(() -> {
                panel.selectByLabel("web 1");
                this.<JButton>find(panel, NSAppUtil.SshHostsPage.DELETE.getName()).doClick();
                return null;
            });
            await(() -> panel.hostCount() == 2, "web 1 is deleted");
            List<SshHostModel.Group> stored = SshHostModel.groups(ctx.session().getAllSshHostGroups());
            assertEquals(List.of("db"), stored.getFirst().members(), "data lost web 1");
            assertEquals(List.of("edge"), stored.get(1).members(), "web holds the renamed host only");

            // a deleted group leaves its hosts
            onEDT(() -> {
                panel.pickGroup("data");
                this.<JButton>find(panel, NSAppUtil.SshHostsPage.DELETE_GROUP.getName()).doClick();
                return null;
            });
            await(() -> panel.groupCount() == 1 && panel.pickedGroup() == null, "the group is deleted");
            assertEquals(2, ctx.session().getAllSshHosts().size(), "its hosts stay");

            // sign out: no group of the subject stays on the page
            ctx.session().logout();
            await(() -> panel.groupCount() == 0 && panel.hostCount() == 0, "signed out: no host and no group");
            ctx.session().loginUsernamePassword(OTHER, OTHER_PWD.toCharArray());
        } finally {
            if (!ctx.session().isAuthenticated()) ctx.session().loginUsernamePassword(OTHER, OTHER_PWD.toCharArray());
            for (IPAddress left : ctx.session().getAllSshHosts()) ctx.session().deleteSshHost(left);
            for (DataContent left : ctx.session().getAllSshHostGroups()) ctx.session().deleteSshHostGroup(left);
            ctx.session().logout();
        }
    }

    private static void render(JComponent c, String file) throws Exception {
        String out = System.getProperty("render.dir", System.getenv("RENDER_DIR"));
        if (out == null) return;
        onEDT(() -> {
            c.setSize(Integer.getInteger("render.width", 1100), 700);
            layoutAll(c);
            layoutAll(c);
            BufferedImage img = new BufferedImage(c.getWidth(), c.getHeight(), BufferedImage.TYPE_INT_RGB);
            Graphics2D g = img.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            c.paint(g);
            g.dispose();
            ImageIO.write(img, "png", new File(out, file));
            return null;
        });
    }

    private static void layoutAll(Component c) {
        c.invalidate();
        if (c instanceof Container k) {
            for (Component child : k.getComponents()) layoutAll(child);
            k.doLayout();
            for (Component child : k.getComponents()) layoutAll(child);
        }
    }

    private static void await(Callable<Boolean> condition, String what) throws Exception {
        long deadline = System.currentTimeMillis() + 15_000;
        while (System.currentTimeMillis() < deadline) {
            if (Boolean.TRUE.equals(onEDT(condition))) return;
            Thread.sleep(50);
        }
        fail("timed out: " + what);
    }

    @SuppressWarnings("unchecked")
    private <T extends Component> T find(Container root, String name) {
        for (Component c : root.getComponents()) {
            if (name.equals(c.getName())) return (T) c;
            if (c instanceof Container k) {
                T hit = find(k, name);
                if (hit != null) return hit;
            }
        }
        return null;
    }

    private static <T> T onEDT(Callable<T> work) throws Exception {
        AtomicReference<T> out = new AtomicReference<>();
        AtomicReference<Exception> failure = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            try {
                out.set(work.call());
            } catch (Exception e) {
                failure.set(e);
            }
        });
        if (failure.get() != null) throw failure.get();
        return out.get();
    }
}
