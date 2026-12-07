package io.xlogistx.nosneak.app.ui;

import io.xlogistx.nosneak.app.NSAppUtil;
import org.junit.jupiter.api.Test;

import javax.swing.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 * File → Exit (2026-12-06, "add to the file menu item exit option. It has only sign out now"):
 * the File menu is Sign out, a separator, Exit, and Exit runs the exit action. The action is a
 * recorder here, so no window is closed.
 */
class MenuBarFileExitTest {

    @Test
    void fileExitRunsTheExitAction() {
        MenuBarFactory factory = new MenuBarFactory(null);
        int[] exits = {0};
        factory.exitAction = () -> exits[0]++;
        JMenuBar bar = factory.buildMenu();

        JMenu file = bar.getMenu(0);
        assertEquals("File", file.getText());
        // Sign out, the separator (a null item), Exit
        assertEquals(3, file.getItemCount());
        assertEquals("Sign out", file.getItem(0).getText());
        assertNull(file.getItem(1));
        JMenuItem exit = file.getItem(2);
        assertEquals(NSAppUtil.MenuBar.EXIT.getName(), exit.getName());
        assertEquals("Exit", exit.getText());
        assertNotNull(exit.getToolTipText());

        exit.doClick();
        assertEquals(1, exits[0]);
    }

    @Test
    void exitWithNoWindowDoesNothing() {
        // the real action on a menu bar that is in no window: nothing to close, no failure
        MenuBarFactory factory = new MenuBarFactory(null);
        JMenuBar bar = factory.buildMenu();
        assertDoesNotThrow(() -> bar.getMenu(0).getItem(2).doClick());
    }
}
