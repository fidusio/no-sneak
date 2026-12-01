package io.xlogistx.nosneak.app.ui;

import io.xlogistx.nosneak.app.NSAppUtil;
import org.junit.jupiter.api.Test;

import javax.swing.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tools → SSH (2026-11-30, "from the menu item, like tools and SSH there, so we can start it
 * directly"): the menu sits between View and Help and its SSH item starts the SSH client with no
 * host. The launcher is a recorder here, so no window opens.
 */
class MenuBarToolsSshTest {

    @Test
    void toolsSshStartsTheClient() {
        MenuBarFactory factory = new MenuBarFactory(null);
        int[] started = {0};
        factory.sshLauncher = () -> started[0]++;
        JMenuBar bar = factory.buildMenu();

        assertEquals(4, bar.getMenuCount());
        JMenu tools = bar.getMenu(2);
        assertEquals(NSAppUtil.MenuBar.TOOLS.getName(), tools.getName());
        assertEquals("Tools", tools.getText());
        assertEquals("Help", bar.getMenu(3).getText());

        assertEquals(1, tools.getItemCount());
        JMenuItem ssh = tools.getItem(0);
        assertEquals("SSH", ssh.getText());
        assertNotNull(ssh.getToolTipText());
        ssh.doClick();
        assertEquals(1, started[0]);
    }
}
