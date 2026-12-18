package pickpath.ui;

import javax.swing.BorderFactory;
import javax.swing.ButtonModel;
import javax.swing.JButton;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.geom.Path2D;

final class FlatButton extends JButton {
    private Color base;
    private Color ink;

    FlatButton(String text, Color base, Color ink) {
        super(text);
        this.base = base;
        this.ink = ink;
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setOpaque(false);
        setFont(Theme.UI_BOLD);
        setRolloverEnabled(true);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setBorder(BorderFactory.createEmptyBorder(7, 16, 7, 16));
    }

    void setColors(Color base, Color ink) {
        this.base = base;
        this.ink = ink;
        repaint();
    }

    @Override
    public Dimension getPreferredSize() {
        FontMetrics fm = getFontMetrics(getFont());
        Insets in = getInsets();
        int iconW = icon == Icon.NONE ? 0 : ICON_SIZE + ICON_GAP;
        return new Dimension(fm.stringWidth(getText()) + iconW + in.left + in.right, fm.getHeight() + in.top + in.bottom);
    }

    @Override
    public Dimension getMaximumSize() {
        return getPreferredSize();
    }

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        ButtonModel m = getModel();
        Color fill;
        if (!isEnabled()) fill = Theme.PANEL_2;
        else if (m.isPressed()) fill = Theme.mix(base, Color.BLACK, 0.2);
        else if (m.isRollover()) fill = Theme.mix(base, Color.WHITE, 0.12);
        else fill = base;
        g.setColor(fill);
        g.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);

        g.setFont(getFont());
        FontMetrics fm = g.getFontMetrics();
        Color fg = isEnabled() ? ink : Theme.MUTED;
        String t = getText();
        int iconW = icon == Icon.NONE ? 0 : ICON_SIZE + ICON_GAP;
        int x = (getWidth() - fm.stringWidth(t) - iconW) / 2;
        int cy = getHeight() / 2;
        g.setColor(fg);
        if (icon == Icon.PLAY) {
            Path2D p = new Path2D.Double();
            p.moveTo(x + 1, cy - ICON_SIZE / 2.0);
            p.lineTo(x + ICON_SIZE, cy);
            p.lineTo(x + 1, cy + ICON_SIZE / 2.0);
            p.closePath();
            g.fill(p);
        } else if (icon == Icon.STOP) {
            int s = ICON_SIZE - 2;
            g.fillRoundRect(x + 1, cy - s / 2, s, s, 3, 3);
        }
        g.drawString(t, x + iconW, (getHeight() - fm.getHeight()) / 2 + fm.getAscent());
        g.dispose();
    }

    enum Icon { NONE, PLAY, STOP }

    private static final int ICON_SIZE = 11;
    private static final int ICON_GAP = 8;
    private Icon icon = Icon.NONE;

    FlatButton withIcon(Icon icon) {
        this.icon = icon;
        revalidate();
        return this;
    }
}
