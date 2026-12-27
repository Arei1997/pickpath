package pickpath;

import pickpath.ui.MainWindow;

import javax.swing.SwingUtilities;

public final class Main {
    private Main() {
    }

    public static void main(String[] args) {
        System.setProperty("awt.useSystemAAFontSettings", "on");
        SwingUtilities.invokeLater(() -> {
            MainWindow.installTheme();
            new MainWindow().show();
        });
    }
}
