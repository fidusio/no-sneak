package io.xlogistx.nosneak.app.ui;

import com.formdev.flatlaf.FlatLaf;
import io.xlogistx.jssh.control.SSHClientController;
import io.xlogistx.nosneak.app.NSAppUtil;
import io.xlogistx.nosneak.app.NoSneakMain;
import io.xlogistx.nosneak.app.NoSneakStore;
import io.xlogistx.nosneak.app.ui.ssh.ScriptModel;
import io.xlogistx.nosneak.app.ui.utility.AppContext;
import io.xlogistx.nosneak.app.ui.utility.Session;
import io.xlogistx.shiro.ds.ShiroDSDomainSecurityManager;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.zoxweb.shared.data.DataContent;
import org.zoxweb.shared.io.BytesArray;
import org.zoxweb.shared.session.SessionActionResult;
import org.zoxweb.shared.session.SessionInfo;
import org.zoxweb.shared.session.SessionListener;

import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

/**
 * <b>The Scripts page</b> (2026-12-02; the maintainer: "copy the script from the file system
 * into the no sneak DB, so we can select 1 or 2 or 3 scripts to inject into the SSH session"),
 * on a real encrypted store and a recording {@link SSHClientController}, so no SSH window opens
 * and nothing leaves the machine: scripts are stored per subject as {@code DataContent} rows,
 * files are imported, the editor saves and refuses, Run and Install send exactly the selected
 * scripts to the picked session after the confirmation, a failure stops the rest, and a sign
 * out empties the page. With {@code -Drender.dir} (or {@code RENDER_DIR}) the page is painted
 * in each theme.
 */
class ScriptsPanelTest {

    private static final String OPERATOR = "operator.local", OPERATOR_PWD = "Operat0r-pass!";
    private static final String OTHER = "other.local", OTHER_PWD = "0ther-Pass!!";
    private static ShiroDSDomainSecurityManager dsm;
    private static File dir;

    @BeforeAll
    static void createStore() throws Exception {
        System.setProperty("java.awt.headless", "true");
        FlatLaf.registerCustomDefaultsSource("themes");
        dir = new File("target/no-sneak-setup-test/" + UUID.randomUUID().toString().substring(0, 8)).getAbsoluteFile();
        assertTrue(dir.mkdirs() || dir.isDirectory(), "cannot create " + dir);
        dsm = NoSneakStore.create(dir.getPath(), "V4ult-pass!".toCharArray(),
                new NoSneakStore.FirstRun(OPERATOR, OPERATOR_PWD.toCharArray(), "", null, null));
        new Session(dsm).registerUsernamePassword(OTHER, OTHER_PWD.toCharArray());
    }

    @AfterAll
    static void closeStore() {
        if (dsm != null) dsm.getDataStore().close();
    }

    /** Records every call; a session whose id is in {@code failing} refuses. */
    static class FakeController implements SSHClientController {
        final List<SessionInfo> open = new ArrayList<>();
        final List<String> calls = new ArrayList<>();
        final List<SessionListener> listeners = new ArrayList<>();
        String failOnScriptContaining;
        String failingSession;
        int opened;

        SessionInfo add(String id, String host, int port, String subject) {
            SessionInfo s = new SessionInfo() {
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
            open.add(s);
            for (SessionListener l : List.copyOf(listeners)) l.sessionOpened(s);
            return s;
        }

        private CompletableFuture<SessionActionResult> result(String sessionId, String text) {
            boolean fail = failOnScriptContaining != null && text.contains(failOnScriptContaining) || sessionId.equals(failingSession);
            return CompletableFuture.completedFuture(new SessionActionResult() {
                public String sessionId() {
                    return sessionId;
                }

                public boolean success() {
                    return !fail;
                }

                public String message() {
                    return fail ? "the session is closed" : "ok";
                }

                public Throwable error() {
                    return null;
                }
            });
        }

        public void open() {
            opened++;
        }

        public void open(String host, int port, String subject) {
            opened++;
        }

        public CompletableFuture<SessionActionResult> connect(String host, int port, String subject, char[] password) {
            throw new AssertionError("the Scripts page never connects");
        }

        public CompletableFuture<SessionActionResult> connect(String host, int port, String subject, BytesArray privateKey, char[] passphrase) {
            throw new AssertionError("the Scripts page never connects");
        }

        public void close() {
        }

        public List<SessionInfo> sessions() {
            return List.copyOf(open);
        }

        public SessionInfo currentSession() {
            return open.isEmpty() ? null : open.getLast();
        }

        public void addSessionListener(SessionListener listener) {
            listeners.add(listener);
        }

        public void removeSessionListener(SessionListener listener) {
            listeners.remove(listener);
        }

        public CompletableFuture<SessionActionResult> run(String sessionId, String script) {
            calls.add("run " + sessionId + " " + script.trim());
            return result(sessionId, script);
        }

        public CompletableFuture<SessionActionResult> install(String sessionId, String text, String remotePath, int permissions) {
            calls.add("install " + sessionId + " " + remotePath + " " + Integer.toOctalString(permissions) + " " + text.trim());
            return result(sessionId, text);
        }

        public CompletableFuture<SessionActionResult> install(String sessionId, BytesArray content, String remotePath, int permissions) {
            throw new AssertionError("scripts are installed as text");
        }

        public CompletableFuture<SessionActionResult> install(String sessionId, InputStream content, String remotePath, int permissions) {
            throw new AssertionError("scripts are installed as text");
        }

        public org.zoxweb.shared.data.VMInfo statistics() {
            throw new AssertionError("the Scripts page reads no statistics");
        }

        /** What the folder window answers: a path, null for Cancel. */
        String chosenFolder;
        String chooseFailure;

        public CompletableFuture<String> chooseDirectory(String sessionId, String startPath, java.awt.Window owner) {
            calls.add("choose " + sessionId);
            return chooseFailure != null ? CompletableFuture.failedFuture(new java.io.IOException(chooseFailure))
                    : CompletableFuture.completedFuture(chosenFolder);
        }
    }

    @Test
    void scriptsAreStoredPerSubjectAndOnlyAScriptIsSaved() throws Exception {
        Session s = new Session(dsm);
        assertTrue(s.getAllScripts().isEmpty(), "signed out: nothing");
        s.loginUsernamePassword(OTHER, OTHER_PWD.toCharArray());
        try {
            DataContent saved = s.saveScript(ScriptModel.fill(null, "theirs", null, null, null, null, "id\n"));
            assertNotNull(saved.getGUID());
            assertEquals(s.getSubjectGUID(), saved.getSubjectGUID());
            assertEquals(1, s.getAllScripts().size(), "theirs alone, whatever the operator holds");

            // an edit updates the row
            DataContent read = s.getAllScripts().getFirst();
            assertEquals("id\n", ScriptModel.text(read));
            s.saveScript(ScriptModel.fill(read, "theirs", "who am i", "/tmp/id.sh", "0700", null, "id -a\n"));
            List<DataContent> after = s.getAllScripts();
            assertEquals(1, after.size(), "an edit does not duplicate the row");
            assertEquals("id -a\n", ScriptModel.text(after.getFirst()));
            assertEquals("/tmp/id.sh", after.getFirst().getFullName());
            assertEquals("0700", ScriptModel.permissionsOf(after.getFirst()));

            DataContent notAScript = new DataContent();
            notAScript.setName("x");
            assertThrows(org.zoxweb.shared.security.AccessSecurityException.class, () -> s.saveScript(notAScript));
        } finally {
            s.logout();
        }
        Session operator = new Session(dsm);
        operator.loginUsernamePassword(OPERATOR, OPERATOR_PWD.toCharArray());
        try {
            // the other test of this class may have left the operator's own scripts in the store
            for (DataContent dc : operator.getAllScripts()) {
                assertEquals(operator.getSubjectGUID(), dc.getSubjectGUID(), "only the operator's own rows");
                assertNotEquals("theirs", dc.getName(), "another subject's script is not the operator's");
            }
        } finally {
            operator.logout();
        }
    }

    @Test
    void thePageImportsEditsAndSendsTheSelectedScripts() throws Exception {
        AppContext ctx = new AppContext(dsm);
        ctx.session().loginUsernamePassword(OPERATOR, OPERATOR_PWD.toCharArray());
        try {
            for (NSAppUtil.Theme theme : NSAppUtil.Theme.values()) {
                String tag = theme.name().toLowerCase();
                for (DataContent old : ctx.session().getAllScripts()) ctx.session().deleteScript(old);
                FakeController controller = new FakeController();
                List<String> asked = new ArrayList<>();
                ScriptsPanel panel = onEDT(() -> {
                    NoSneakMain.installLookAndFeel(theme);
                    ctx.session().removeListeners();
                    ScriptsPanel p = new ScriptsPanel(ctx, controller);
                    p.confirm = (title, question) -> {
                        asked.add(title + "|" + question);
                        return true;
                    };
                    p.showPage();
                    return p;
                });
                JButton run = find(panel, NSAppUtil.ScriptsPage.RUN.getName());
                JButton install = find(panel, NSAppUtil.ScriptsPage.INSTALL.getName());
                JList<?> sessions = find(panel, NSAppUtil.ScriptsPage.SESSION.getName());
                JLabel count = find(panel, NSAppUtil.ScriptsPage.COUNT.getName());
                await(() -> NSAppUtil.ScriptsPage.EMPTY.getDisplayName().equals(count.getText()), "the empty list");
                assertFalse(run.isEnabled(), "nothing selected, no session");
                assertFalse(sessions.isEnabled(), "no open session");
                render(panel, "scripts-empty-" + tag + ".png");

                // import: two files in, a binary and a duplicate skipped
                File a = new File(dir, "check-disk.sh"), b = new File(dir, "uptime.sh"), bin = new File(dir, "blob.bin");
                Files.writeString(a.toPath(), "#!/bin/sh\r\ndf -h\r\n");
                Files.writeString(b.toPath(), "uptime\n");
                Files.write(bin.toPath(), new byte[]{1, 0, 2});
                onEDT(() -> {
                    panel.importFiles(List.of(a, b, bin));
                    return null;
                });
                await(() -> panel.scriptCount() == 2, "two scripts imported");
                await(() -> panel.statusText().startsWith("2 scripts imported."), "the import is reported");
                assertTrue(panel.statusText().contains("blob.bin (not a text file)"), panel.statusText());
                assertEquals("2 scripts", count.getText());
                onEDT(() -> {
                    panel.importFiles(List.of(a));
                    return null;
                });
                await(() -> panel.statusText().startsWith("0 scripts imported."), "the duplicate is skipped");
                assertTrue(panel.statusText().contains("already has the name"), panel.statusText());
                assertEquals(2, ctx.session().getAllScripts().size(), "nothing is overwritten");

                // the editor: a refusal stays on the editor, a save lands in the list
                onEDT(() -> {
                    panel.openEditor(null);
                    this.<JTextField>find(panel, NSAppUtil.ScriptEditor.NAME_FIELD.getName()).setText("uptime.sh");
                    this.<JTextArea>find(panel, NSAppUtil.ScriptEditor.TEXT.getName()).setText("echo hi");
                    panel.saveEditor();
                    return null;
                });
                assertEquals(2, ctx.session().getAllScripts().size(), "a taken name is refused");
                render(panel, "scripts-editor-" + tag + ".png");
                onEDT(() -> {
                    this.<JTextField>find(panel, NSAppUtil.ScriptEditor.NAME_FIELD.getName()).setText("hello");
                    this.<JTextField>find(panel, NSAppUtil.ScriptEditor.PATH_FIELD.getName()).setText("/opt/hello.sh");
                    this.<JTextField>find(panel, NSAppUtil.ScriptEditor.PERMISSIONS_FIELD.getName()).setText("700");
                    panel.saveEditor();
                    return null;
                });
                await(() -> panel.scriptCount() == 3, "the new script is listed");
                await(() -> panel.selectedRows().size() == 1 && "hello".equals(panel.selectedRows().getFirst().name()), "and selected");

                // a session opens in JSSH: the combo follows, Run is offered
                assertFalse(run.isEnabled(), "a script selected, still no session");
                onEDT(() -> {
                    controller.add("s1", "10.0.0.5", 22, "root");
                    panel.refreshSessions();
                    return null;
                });
                assertTrue(sessions.isEnabled());
                assertTrue(run.isEnabled() && install.isEnabled());

                // Run two selected scripts: one confirmation, exactly those two, in order
                onEDT(() -> {
                    panel.selectByName(List.of("check-disk.sh", "uptime.sh"));
                    return null;
                });
                render(panel, "scripts-selected-" + tag + ".png");
                onEDT(() -> {
                    panel.send(false);
                    return null;
                });
                await(() -> panel.statusText().startsWith("2 scripts sent to root@10.0.0.5:22"), "the run is reported");
                assertEquals(1, asked.size());
                assertTrue(asked.getFirst().startsWith(NSAppUtil.ScriptsPage.RUN_DIALOG.getDisplayName() + "|Run these 2 scripts"), asked.getFirst());
                assertEquals(2, controller.calls.size(), controller.calls.toString());
                assertTrue(controller.calls.get(0).startsWith("run s1 #!/bin/sh"), controller.calls.get(0));
                assertEquals("run s1 uptime", controller.calls.get(1));

                // Install one: its path and mode go with it
                controller.calls.clear();
                onEDT(() -> {
                    panel.selectByName(List.of("hello"));
                    panel.send(true);
                    return null;
                });
                await(() -> panel.statusText().startsWith("1 script installed on root@10.0.0.5:22"), "the install is reported");
                assertEquals(List.of("install s1 /opt/hello.sh 700 echo hi"), controller.calls);
                render(panel, "scripts-sent-" + tag + ".png");

                // Install in folder: the folder picked on the session replaces the path's folder, for this install
                JButton installIn = find(panel, NSAppUtil.ScriptsPage.INSTALL_IN.getName());
                assertTrue(installIn.isEnabled());
                controller.calls.clear();
                asked.clear();
                onEDT(() -> {
                    controller.chosenFolder = "/srv/tools";
                    panel.installInFolder();
                    return null;
                });
                await(() -> controller.calls.size() == 2 && panel.statusText().startsWith("1 script installed on root@10.0.0.5:22"), "the install in the folder is reported");
                assertEquals(List.of("choose s1", "install s1 /srv/tools/hello.sh 700 echo hi"), controller.calls);
                assertEquals(1, asked.size());
                assertTrue(asked.getFirst().contains("/srv/tools/hello.sh"), "the confirmation names the new path: " + asked.getFirst());
                assertEquals("/opt/hello.sh", panel.selectedRows().getFirst().path(), "the stored path stays");
                // Cancel in the folder window: nothing asked, nothing installed
                controller.calls.clear();
                asked.clear();
                onEDT(() -> {
                    controller.chosenFolder = null;
                    panel.installInFolder();
                    return null;
                });
                await(() -> installIn.isEnabled() && panel.statusText().isEmpty(), "the page is back as it was");
                assertEquals(List.of("choose s1"), controller.calls);
                assertTrue(asked.isEmpty());
                // the folders cannot be read: said, nothing installed
                controller.calls.clear();
                onEDT(() -> {
                    controller.chooseFailure = "The session is not connected";
                    panel.installInFolder();
                    return null;
                });
                await(() -> panel.statusText().equals("The folders of root@10.0.0.5:22 could not be read: The session is not connected"), "the reason is said");
                assertEquals(List.of("choose s1"), controller.calls);
                controller.chooseFailure = null;

                // several sessions picked: one confirmation that names them all, every script to each
                controller.calls.clear();
                asked.clear();
                onEDT(() -> {
                    controller.add("s2", "10.0.0.6", 22, "admin");
                    controller.add("s3", "10.0.0.7", 2222, "root");
                    panel.refreshSessions();
                    return null;
                });
                assertEquals(1, sessions.getSelectedIndices().length, "a new session is not picked by itself");
                onEDT(() -> {
                    panel.pickSessions(List.of("s1", "s2", "s3"));
                    panel.selectByName(List.of("check-disk.sh", "uptime.sh"));
                    return null;
                });
                render(panel, "scripts-multi-" + tag + ".png");
                onEDT(() -> {
                    panel.send(false);
                    return null;
                });
                await(() -> panel.statusText().startsWith("2 scripts sent to 3 sessions."), "the run on three sessions is reported");
                assertEquals(1, asked.size(), "one confirmation for the three");
                assertTrue(asked.getFirst().contains("these 3 sessions, at the same time") && asked.getFirst().contains("\n  root@10.0.0.5:22")
                        && asked.getFirst().contains("\n  admin@10.0.0.6:22") && asked.getFirst().contains("\n  root@10.0.0.7:2222"), asked.getFirst());
                assertEquals(6, controller.calls.size(), controller.calls.toString());
                for (String id : List.of("s1", "s2", "s3")) {
                    List<String> mine = controller.calls.stream().filter(c -> c.startsWith("run " + id + " ")).toList();
                    assertEquals(2, mine.size(), id + ": " + controller.calls);
                    assertTrue(mine.get(0).contains("df -h") && mine.get(1).endsWith("uptime"), id + " in order: " + mine);
                }
                // one session refuses: the others still get everything, and the status says which
                controller.calls.clear();
                onEDT(() -> {
                    controller.failingSession = "s2";
                    panel.send(false);
                    return null;
                });
                await(() -> panel.statusText().startsWith("Sent to 2 of 3 sessions. Stopped on admin@10.0.0.6:22 at check-disk.sh"), "the refusing session is named");
                assertEquals(5, controller.calls.size(), "two each for s1 and s3, one try on s2: " + controller.calls);
                onEDT(() -> {
                    controller.failingSession = null;
                    panel.pickSessions(List.of("s1"));
                    return null;
                });

                // a refusal to confirm sends nothing
                controller.calls.clear();
                onEDT(() -> {
                    panel.confirm = (t, q) -> false;
                    panel.send(false);
                    return null;
                });
                assertTrue(controller.calls.isEmpty(), "not confirmed, nothing sent");

                // a failure stops the rest and is said
                onEDT(() -> {
                    panel.confirm = (t, q) -> true;
                    controller.failOnScriptContaining = "df -h";
                    panel.selectByName(List.of("check-disk.sh", "uptime.sh"));
                    panel.send(false);
                    return null;
                });
                await(() -> panel.statusText().startsWith("Stopped at check-disk.sh: the session is closed"), "the failure is reported");
                assertEquals(1, controller.calls.size(), "the script after the failure is not sent");
                assertEquals(0, controller.opened, "the page opened no SSH window by itself");
            }

            // sign out: nothing of the subject stays on the page
            FakeController controller = new FakeController();
            ScriptsPanel panel = onEDT(() -> {
                ctx.session().removeListeners();
                ScriptsPanel p = new ScriptsPanel(ctx, controller);
                p.showPage();
                return p;
            });
            await(() -> panel.scriptCount() == 3, "the scripts are loaded");

            // a reply of the assistant opens the editor on its code; nothing is stored or sent by that
            onEDT(() -> {
                panel.newScriptFromChat("", "Use this:\n\n```sh\n#!/bin/sh\nfree -m\n```\n");
                return null;
            });
            assertEquals("#!/bin/sh\nfree -m\n", onEDT(() -> this.<JTextArea>find(panel, NSAppUtil.ScriptEditor.TEXT.getName()).getText()));
            assertEquals("", onEDT(() -> this.<JTextField>find(panel, NSAppUtil.ScriptEditor.NAME_FIELD.getName()).getText()));
            assertThrows(IllegalArgumentException.class, () -> panel.newScriptFromChat("", "  "), "an empty reply is refused");
            assertEquals(3, ctx.session().getAllScripts().size(), "nothing is stored until Save");
            assertTrue(controller.calls.isEmpty(), "nothing is sent");
            render(panel, "scripts-from-chat.png");

            // Write with the assistant: the request goes to the chat hook, and only when something was asked
            List<String> asked = new java.util.ArrayList<>();
            onEDT(() -> {
                panel.showPage();
                panel.setAskAssistant(asked::add);
                assertNotNull(this.<JButton>find(panel, NSAppUtil.ScriptsPage.WRITE_WITH_ASSISTANT.getName()));
                panel.askWhat = () -> null;
                panel.onWriteWithAssistant();
                panel.askWhat = () -> "  ";
                panel.onWriteWithAssistant();
                panel.askWhat = () -> "show the disk usage";
                panel.onWriteWithAssistant();
                return null;
            });
            assertEquals(1, asked.size(), "cancelled or blank asks nothing");
            assertTrue(asked.get(0).contains("show the disk usage") && asked.get(0).contains("one fenced code block"));
            render(panel, "scripts-list-with-assistant.png");
            ctx.session().logout();
            await(() -> panel.scriptCount() == 0, "signed out: the table is empty");
            assertEquals("", panel.statusText());
        } finally {
            if (ctx.session().isAuthenticated()) ctx.session().logout();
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
