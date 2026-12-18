package pickpath.ui;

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
    static final Color BG = new Color(0x13, 0x16, 0x1b);
    static final Color PANEL = new Color(0x1a, 0x1e, 0x24);
    static final Color PANEL_2 = new Color(0x25, 0x2b, 0x33);
    static final Color BORDER = new Color(0x2f, 0x36, 0x40);
    static final Color TEXT = new Color(0xe3, 0xe7, 0xee);
    static final Color MUTED = new Color(0x8b, 0x94, 0xa3);
    static final Color FAINT = new Color(0x58, 0x61, 0x70);
    static final Color ACCENT = new Color(0xf2, 0xb1, 0x34);
    static final Color ACCENT_INK = new Color(0x1d, 0x16, 0x06);
    static final Color GOLD = new Color(0xff, 0xd1, 0x66);
    static final Color DANGER = new Color(0xe0, 0x6c, 0x5a);
    static final Color EDITOR_BG = new Color(0x10, 0x13, 0x17);
    static final Color TEAL = new Color(0x5c, 0xc8, 0xc8);
    static final Color GREEN = new Color(0x7b, 0xd8, 0x8f);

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
