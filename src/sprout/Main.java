package sprout;

import sprout.ui.MainWindow;

import javax.swing.SwingUtilities;

public final class Main {
    public static void main(String[] args) {
        System.setProperty("awt.useSystemAAFontSettings", "on");
        System.setProperty("sun.java2d.uiScale.enabled", "true");
        SwingUtilities.invokeLater(() -> {
            sprout.ui.MainWindow.installTheme();
            new MainWindow().show();
        });
    }
}
