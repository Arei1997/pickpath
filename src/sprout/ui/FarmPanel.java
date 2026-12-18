package sprout.ui;

import sprout.api.Crop;
import sprout.api.Direction;
import sprout.game.FloatText;
import sprout.game.Progress;
import sprout.game.Tile;
import sprout.game.World;

import javax.swing.JPanel;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;

final class FarmPanel extends JPanel {
    private static final Color FRAME = new Color(0x2b, 0x22, 0x18);
    private static final Color SOIL = new Color(0x6a, 0x4b, 0x31);
    private static final Color SOIL_TILLED = new Color(0x52, 0x37, 0x22);
    private static final Color FURROW = new Color(0x3c, 0x27, 0x17);
    private static final Color WATER = new Color(0x4a, 0x86, 0xd6, 70);
    private static final Color BOT_BODY = new Color(0xd9, 0xe2, 0xe6);
    private static final Color BOT_EDGE = new Color(0x5b, 0x6b, 0x73);
    private static final Color BOT_VISOR = new Color(0x23, 0x2b, 0x30);

    private final World world;
    private final Progress progress;
    private double dispX = -1;
    private double dispY = -1;

    FarmPanel(World world, Progress progress) {
        this.world = world;
        this.progress = progress;
        setBackground(Theme.BG);
        setPreferredSize(new Dimension(560, 560));
    }

    /** Eases the drawn bot toward its real tile so moves animate smoothly. */
    void tick(double dt) {
        int tx = world.botX();
        int ty = world.botY();
        if (dispX < 0 || Math.abs(tx - dispX) + Math.abs(ty - dispY) > 3) {
            dispX = tx;
            dispY = ty;
        }
        double k = 1 - Math.exp(-dt * 22);
        dispX += (tx - dispX) * k;
        dispY += (ty - dispY) * k;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g0) {
        super.paintComponent(g0);
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

        int n;
        synchronized (world) {
            n = world.size();
            int pad = 44;
            int avail = Math.min(getWidth(), getHeight() - 30) - pad * 2;
            int cell = Math.max(12, avail / n);
            int grid = cell * n;
            int ox = (getWidth() - grid) / 2;
            int oy = (getHeight() - grid) / 2 + 12;

            g.setColor(FRAME);
            g.fillRoundRect(ox - 10, oy - 10, grid + 20, grid + 20, 22, 22);

            double pulse = 0.5 + 0.5 * Math.sin(System.nanoTime() / 1e9 * 4);
            for (int x = 0; x < n; x++) {
                for (int y = 0; y < n; y++) {
                    paintTile(g, world.tileAt(x, y), ox + x * cell, oy + (n - 1 - y) * cell, cell, pulse);
                }
            }

            g.setFont(Theme.MONO_SMALL);
            g.setColor(Theme.FAINT);
            FontMetrics fm = g.getFontMetrics();
            for (int i = 0; i < n; i++) {
                String s = Integer.toString(i);
                g.drawString(s, ox + i * cell + (cell - fm.stringWidth(s)) / 2, oy + grid + 28);
                g.drawString(s, ox - 26 - fm.stringWidth(s) / 2, oy + (n - 1 - i) * cell + (cell + fm.getAscent()) / 2 - 2);
            }

            paintBot(g, ox + dispX * cell, oy + (n - 1 - dispY) * cell, cell, world.facing());

            for (FloatText f : world.floats()) {
                if (f.x() >= n || f.y() >= n) continue;
                double age = f.age() / FloatText.LIFETIME;
                Font font = Theme.UI_BOLD.deriveFont(Math.max(12f, cell * 0.2f));
                g.setFont(font);
                FontMetrics ffm = g.getFontMetrics();
                Color c = f.good() ? Theme.GOLD : Theme.MUTED;
                g.setColor(Theme.alpha(c, (int) (255 * (1 - age))));
                int tx = ox + f.x() * cell + (cell - ffm.stringWidth(f.text())) / 2;
                int ty = (int) (oy + (n - 1 - f.y()) * cell + cell * 0.35 - age * cell * 0.5);
                g.drawString(f.text(), tx, ty);
            }
        }

        g.setFont(Theme.UI_SMALL);
        g.setColor(Theme.MUTED);
        g.drawString("Field " + n + "\u00d7" + n + "   \u00b7   " + progress.actionDelayMs() + " ms per action", 18, 26);
        g.dispose();
    }

    private void paintTile(Graphics2D g, Tile t, int sx, int sy, int cell, double pulse) {
        int m = Math.max(2, cell / 22);
        int x0 = sx + m, y0 = sy + m, s = cell - 2 * m;
        int arc = Math.max(6, s / 6);

        g.setColor(t.isTilled() ? SOIL_TILLED : SOIL);
        g.fillRoundRect(x0, y0, s, s, arc, arc);

        if (t.isTilled()) {
            g.setColor(FURROW);
            g.setStroke(new BasicStroke(Math.max(1.5f, s / 30f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            for (int i = 1; i <= 3; i++) {
                int yy = y0 + s * i / 4;
                g.drawLine(x0 + s / 6, yy, x0 + s - s / 6, yy);
            }
        }
        if (t.isWatered()) {
            g.setColor(WATER);
            g.fillRoundRect(x0, y0, s, s, arc, arc);
            g.setColor(new Color(0x8c, 0xbc, 0xf2, 160));
            double d = s * 0.09;
            g.fill(new Ellipse2D.Double(x0 + s - d * 2.2, y0 + d * 1.2, d, d * 1.3));
        }

        Crop crop = t.crop();
        if (crop != null) {
            paintCrop(g, crop, t.ripeness(), x0 + s / 2.0, y0 + s / 2.0, s);
            if (t.isRipe()) {
                g.setColor(Theme.alpha(Theme.GOLD, (int) (70 + 90 * pulse)));
                g.setStroke(new BasicStroke(2f));
                g.drawRoundRect(x0 + 1, y0 + 1, s - 2, s - 2, arc, arc);
            } else {
                double bw = s * 0.56;
                double bx = x0 + (s - bw) / 2, by = y0 + s - s * 0.12;
                g.setColor(new Color(0, 0, 0, 90));
                g.fill(new RoundRectangle2D.Double(bx, by, bw, 3, 3, 3));
                g.setColor(Theme.ACCENT);
                g.fill(new RoundRectangle2D.Double(bx, by, bw * t.ripeness(), 3, 3, 3));
            }
        }
    }

    private void paintCrop(Graphics2D g, Crop crop, double r, double cx, double cy, double s) {
        double k = 0.3 + 0.7 * r;
        switch (crop) {
            case CLOVER -> {
                Color leaf = Theme.mix(new Color(0x4c, 0x7a, 0x2e), new Color(0x8c, 0xd0, 0x4c), r);
                double lr = s * 0.15 * k;
                double d = lr * 0.95;
                g.setColor(Theme.mix(leaf, Color.BLACK, 0.35));
                g.setStroke(new BasicStroke((float) Math.max(1.2, s * 0.03), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.draw(new Line2D.Double(cx, cy, cx + lr * 0.4, cy + lr * 2.3));
                g.setColor(leaf);
                for (int i = 0; i < 3; i++) {
                    double a = Math.toRadians(-90 + 120 * i);
                    g.fill(new Ellipse2D.Double(cx + Math.cos(a) * d - lr, cy + Math.sin(a) * d - lr, lr * 2, lr * 2));
                }
                g.setColor(Theme.mix(leaf, Color.WHITE, 0.35));
                g.fill(new Ellipse2D.Double(cx - lr * 0.3, cy - lr * 0.3, lr * 0.6, lr * 0.6));
            }
            case TURNIP -> {
                double w = s * 0.42 * k, h = s * 0.38 * k;
                double by = cy + s * 0.08;
                g.setColor(Theme.mix(new Color(0x3f, 0x6e, 0x2a), new Color(0x6f, 0xb2, 0x3e), r));
                for (int deg : new int[]{-28, 0, 28}) {
                    Shape leafShape = new Ellipse2D.Double(-w * 0.13, -h * 1.3, w * 0.26, h * 1.0);
                    AffineTransform at = AffineTransform.getTranslateInstance(cx, by - h * 0.3);
                    at.rotate(Math.toRadians(deg));
                    g.fill(at.createTransformedShape(leafShape));
                }
                Ellipse2D bulb = new Ellipse2D.Double(cx - w / 2, by - h / 2, w, h);
                g.setColor(new Color(0xf1, 0xea, 0xe0));
                g.fill(bulb);
                Shape old = g.getClip();
                g.clip(new Rectangle2D.Double(cx - w / 2, by - h / 2, w, h * 0.5));
                g.setColor(Theme.mix(new Color(0xb9, 0x9b, 0xc6), new Color(0x8e, 0x4d, 0xb0), r));
                g.fill(bulb);
                g.setClip(old);
            }
            case PEPPER -> {
                double w = s * 0.22 * k, h = s * 0.5 * k;
                Color body = Theme.mix(new Color(0x5d, 0x9b, 0x3a), new Color(0xd9, 0x3f, 0x2f), r * r);
                AffineTransform at = AffineTransform.getRotateInstance(Math.toRadians(18), cx, cy);
                g.setColor(body);
                g.fill(at.createTransformedShape(new RoundRectangle2D.Double(cx - w / 2, cy - h / 2 + s * 0.04, w, h, w, w)));
                g.setColor(new Color(0x3d, 0x6b, 0x2a));
                g.fill(at.createTransformedShape(new RoundRectangle2D.Double(cx - w * 0.16, cy - h / 2 - s * 0.05, w * 0.32, s * 0.11, 3, 3)));
                g.setColor(new Color(255, 255, 255, 70));
                g.fill(at.createTransformedShape(new RoundRectangle2D.Double(cx - w * 0.3, cy - h * 0.3, w * 0.18, h * 0.45, w * 0.18, w * 0.18)));
            }
        }
    }

    private void paintBot(Graphics2D g, double x, double y, int cell, Direction facing) {
        double s = cell * 0.46;
        double cx = x + cell / 2.0, cy = y + cell / 2.0 - cell * 0.04;
        float stroke = (float) Math.max(1.5, s * 0.06);

        g.setColor(new Color(0, 0, 0, 80));
        g.fill(new Ellipse2D.Double(cx - s * 0.5, cy + s * 0.45, s, s * 0.22));

        g.setColor(BOT_EDGE);
        g.setStroke(new BasicStroke(stroke, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new Line2D.Double(cx, cy - s / 2, cx, cy - s * 0.74));
        g.setColor(Theme.GOLD);
        g.fill(new Ellipse2D.Double(cx - s * 0.08, cy - s * 0.84, s * 0.16, s * 0.16));

        RoundRectangle2D body = new RoundRectangle2D.Double(cx - s / 2, cy - s / 2, s, s, s * 0.42, s * 0.42);
        g.setColor(BOT_BODY);
        g.fill(body);
        g.setColor(BOT_EDGE);
        g.draw(body);

        double vx = facing.dx * s * 0.12, vy = -facing.dy * s * 0.1;
        g.setColor(BOT_VISOR);
        g.fill(new RoundRectangle2D.Double(cx - s * 0.32 + vx, cy - s * 0.22 + vy, s * 0.64, s * 0.32, s * 0.16, s * 0.16));
        g.setColor(Theme.ACCENT);
        double e = s * 0.13;
        g.fill(new Ellipse2D.Double(cx - e / 2 + vx * 1.6, cy - s * 0.06 - e / 2 + vy * 1.6, e, e));
    }
}
