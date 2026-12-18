package sprout.ui;

import javax.swing.BorderFactory;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.UIManager;
import javax.swing.plaf.basic.BasicSplitPaneDivider;
import javax.swing.plaf.basic.BasicSplitPaneUI;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.GraphicsEnvironment;
import java.util.Set;

final class Theme {
    static final Color BG = new Color(0x14, 0x18, 0x13);
    static final Color PANEL = new Color(0x1c, 0x22, 0x1a);
    static final Color PANEL_2 = new Color(0x27, 0x2f, 0x24);
    static final Color BORDER = new Color(0x33, 0x3c, 0x2f);
    static final Color TEXT = new Color(0xe4, 0xe8, 0xd6);
    static final Color MUTED = new Color(0x8b, 0x95, 0x82);
    static final Color FAINT = new Color(0x5a, 0x63, 0x55);
    static final Color ACCENT = new Color(0x9c, 0xcc, 0x5a);
    static final Color ACCENT_INK = new Color(0x15, 0x1d, 0x0e);
    static final Color GOLD = new Color(0xf2, 0xc1, 0x4e);
    static final Color DANGER = new Color(0xe0, 0x6c, 0x5a);
    static final Color EDITOR_BG = new Color(0x11, 0x14, 0x10);

    static final String UI_FAMILY = pick("Segoe UI", "Inter", "Helvetica Neue", "SansSerif");
    static final String MONO_FAMILY = pick("JetBrains Mono", "Cascadia Mono", "Cascadia Code", "Consolas", "Menlo", Font.MONOSPACED);

    static final Font UI = new Font(UI_FAMILY, Font.PLAIN, 13);
    static final Font UI_SMALL = new Font(UI_FAMILY, Font.PLAIN, 12);
    static final Font UI_BOLD = new Font(UI_FAMILY, Font.BOLD, 13);
    static final Font TITLE = new Font(UI_FAMILY, Font.BOLD, 17);
    static final Font MONO = new Font(MONO_FAMILY, Font.PLAIN, 14);
    static final Font MONO_SMALL = new Font(MONO_FAMILY, Font.PLAIN, 12);

    private Theme() {
    }

    private static String pick(String... families) {
        Set<String> available = Set.of(GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames());
        for (String f : families) if (available.contains(f)) return f;
        return families[families.length - 1];
    }

    static void install() {
        UIManager.put("swing.boldMetal", Boolean.FALSE);
        try {
            UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
        } catch (Exception ignored) {
        }
        UIManager.put("Panel.background", PANEL);
        UIManager.put("OptionPane.background", PANEL);
        UIManager.put("OptionPane.messageForeground", TEXT);
        UIManager.put("OptionPane.messageFont", UI);
        UIManager.put("Label.foreground", TEXT);
        UIManager.put("ToolTip.background", PANEL_2);
        UIManager.put("ToolTip.foreground", TEXT);
        UIManager.put("ToolTip.border", BorderFactory.createLineBorder(BORDER));
    }

    static Color mix(Color a, Color b, double t) {
        t = Math.max(0, Math.min(1, t));
        return new Color(
                (int) Math.round(a.getRed() + (b.getRed() - a.getRed()) * t),
                (int) Math.round(a.getGreen() + (b.getGreen() - a.getGreen()) * t),
                (int) Math.round(a.getBlue() + (b.getBlue() - a.getBlue()) * t));
    }

    static Color alpha(Color c, int a) {
        return new Color(c.getRed(), c.getGreen(), c.getBlue(), Math.max(0, Math.min(255, a)));
    }

    static String hex(Color c) {
        return String.format("#%02x%02x%02x", c.getRed(), c.getGreen(), c.getBlue());
    }

    static JScrollPane scroll(Component view, Color background) {
        JScrollPane sp = new JScrollPane(view);
        sp.setBorder(BorderFactory.createEmptyBorder());
        sp.getViewport().setBackground(background);
        sp.setBackground(background);
        ThinScrollBarUI.apply(sp, background);
        return sp;
    }

    static JSplitPane split(int orientation, Component a, Component b, double weight) {
        JSplitPane s = new JSplitPane(orientation, a, b);
        s.setBorder(null);
        s.setDividerSize(6);
        s.setContinuousLayout(true);
        s.setResizeWeight(weight);
        s.setUI(new BasicSplitPaneUI() {
            @Override
            public BasicSplitPaneDivider createDefaultDivider() {
                BasicSplitPaneDivider d = new BasicSplitPaneDivider(this) {
                    @Override
                    public void paint(Graphics g) {
                        g.setColor(BG);
                        g.fillRect(0, 0, getWidth(), getHeight());
                    }
                };
                d.setBorder(null);
                return d;
            }
        });
        s.setMinimumSize(new Dimension(0, 0));
        return s;
    }
}
