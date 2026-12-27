package pickpath.render;

import pickpath.api.Direction;
import pickpath.api.Item;
import pickpath.api.TileType;
import pickpath.sim.Layout;
import pickpath.sim.Snapshot;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.RoundRectangle2D;
import java.util.List;

/**
 * Draws the warehouse in isometric projection, entirely from shapes.
 *
 * <p>Grid space: a tile's column is its x and its row is {@code height - 1 - y}, so
 * NORTH points up-right on screen and EAST points down-right. Heights (z) are in
 * tile-widths. Objects are painted back to front by {@code column + row}; the robot
 * is painted before any object at its own depth, so it can drive under shelves.
 */
public final class IsoRenderer {
    public record Pose(double x, double y, Direction facing) {
    }

    public record FloatText(double x, double y, String text, Color color, long bornNanos) {
        public static final double LIFETIME = 1.1;

        public double age() {
            return (System.nanoTime() - bornNanos) / 1e9;
        }
    }

    private static final double HEADROOM = 1.0;
    private static final double SLAB = 0.12;

    private double tw;
    private double ox;
    private double oy;
    private int rows;

    /** Fits the warehouse into the given area, leaving {@code top} pixels free for the HUD. */
    public void layout(Layout layout, int width, int height, int top, int bottom) {
        int w = layout.width();
        int h = layout.height();
        rows = h;
        double availH = height - top - bottom;
        tw = Math.min((width - 60) * 2.0 / (w + h), availH / ((w + h) / 4.0 + HEADROOM + SLAB));
        tw = Math.max(20, Math.min(130, tw));
        double drawnH = (w + h) * tw / 4.0 + HEADROOM * tw;
        ox = width / 2.0 - (w - h) * tw / 4.0;
        oy = top + HEADROOM * tw + (availH - drawnH - SLAB * tw) / 2.0;
    }

    private Point2D.Double p(double col, double row, double z) {
        return new Point2D.Double(ox + (col - row) * tw / 2.0, oy + (col + row) * tw / 4.0 - z * tw);
    }

    /** Screen point above the centre of grid tile (x, y) at height z. */
    public Point2D.Double screenOf(double x, double y, double z) {
        return p(x + 0.5, rows - 1 - y + 0.5, z);
    }

    public void paint(Graphics2D g, Snapshot s, Pose robot, List<FloatText> texts, double time) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        Layout layout = s.layout();
        int w = layout.width();
        int h = layout.height();

        paintSlab(g, w, h);
        for (int col = 0; col < w; col++)
            for (int row = 0; row < h; row++)
                paintFloor(g, layout, col, row, time);

        double rCol = robot.x();
        double rRow = h - 1 - robot.y();
        double robotDepth = rCol + rRow;
        int tileCol = (int) Math.round(rCol);
        int tileRow = (int) Math.round(rRow);
        double lift = liftAt(layout, robot);
        boolean robotDrawn = false;
        for (int depth = 0; depth <= w + h - 2; depth++) {
            for (int col = Math.max(0, depth - (h - 1)); col <= Math.min(w - 1, depth); col++) {
                int row = depth - col;
                boolean shelfOverRobot = col == tileCol && row == tileRow
                        && layout.tile(col, rows - 1 - row) == TileType.SHELF;
                if (!robotDrawn && (depth > robotDepth + 0.5 || shelfOverRobot)) {
                    paintRobot(g, rCol, rRow, lift, robot.facing(), s, time);
                    robotDrawn = true;
                }
                paintObject(g, layout, col, row, time);
            }
        }
        if (!robotDrawn) paintRobot(g, rCol, rRow, lift, robot.facing(), s, time);

        paintBatteryBar(g, robot, s);
        paintTexts(g, texts);
    }

    /** Robots drive up onto packing stations and chargers (but under shelves); the lift eases between tiles. */
    private static double liftAt(Layout layout, Pose robot) {
        int x0 = (int) Math.floor(robot.x());
        int y0 = (int) Math.floor(robot.y());
        double fx = robot.x() - x0;
        double fy = robot.y() - y0;
        double l00 = deck(layout, x0, y0);
        double l10 = deck(layout, x0 + 1, y0);
        double l01 = deck(layout, x0, y0 + 1);
        double l11 = deck(layout, x0 + 1, y0 + 1);
        return (l00 * (1 - fx) + l10 * fx) * (1 - fy) + (l01 * (1 - fx) + l11 * fx) * fy;
    }

    private static double deck(Layout layout, int x, int y) {
        return switch (layout.tile(x, y)) {
            case PACKING -> 0.2;
            case CHARGER -> 0.04;
            default -> 0;
        };
    }

    // ---- floor ----------------------------------------------------------

    private void paintSlab(Graphics2D g, int w, int h) {
        double d = SLAB * tw;
        Path2D left = poly(p(0, h, 0), p(w, h, 0));
        left.lineTo(p(w, h, 0).x, p(w, h, 0).y + d);
        left.lineTo(p(0, h, 0).x, p(0, h, 0).y + d);
        left.closePath();
        Path2D right = poly(p(w, 0, 0), p(w, h, 0));
        right.lineTo(p(w, h, 0).x, p(w, h, 0).y + d);
        right.lineTo(p(w, 0, 0).x, p(w, 0, 0).y + d);
        right.closePath();
        g.setColor(new Color(0x262b34));
        g.fill(left);
        g.setColor(new Color(0x1e222a));
        g.fill(right);
    }

    private void paintFloor(Graphics2D g, Layout layout, int col, int row, double time) {
        int y = rows - 1 - row;
        TileType t = layout.tile(col, y);
        Color base = (col + row) % 2 == 0 ? new Color(0x3d4552) : new Color(0x39404c);
        if (t == TileType.PACKING) base = new Color(0x2f5446);
        if (t == TileType.CHARGER) base = new Color(0x4a432c);
        Path2D tile = poly(p(col, row, 0), p(col + 1, row, 0), p(col + 1, row + 1, 0), p(col, row + 1, 0));
        g.setColor(base);
        g.fill(tile);
        g.setColor(new Color(0x30363f));
        g.setStroke(new BasicStroke(1f));
        g.draw(tile);
        if (t == TileType.SHELF) {
            g.setColor(new Color(242, 177, 52, 40));
            g.fill(poly(p(col + 0.1, row + 0.1, 0), p(col + 0.9, row + 0.1, 0), p(col + 0.9, row + 0.9, 0), p(col + 0.1, row + 0.9, 0)));
        }
    }

    // ---- objects --------------------------------------------------------

    private void paintObject(Graphics2D g, Layout layout, int col, int row, double time) {
        int y = rows - 1 - row;
        switch (layout.tile(col, y)) {
            case WALL -> box(g, col, row, col + 1, row + 1, 0, 0.55, new Color(0x5b6372));
            case SHELF -> paintShelf(g, col, row, layout.shelfItem(col, y));
            case PACKING -> paintPacking(g, col, row, time);
            case CHARGER -> paintCharger(g, col, row, time);
            case FLOOR -> { }
        }
    }

    private void paintShelf(Graphics2D g, int c, int r, Item item) {
        Color steel = new Color(0x7c8798);
        double legTop = 0.36;
        double[][] legs = {{0.08, 0.08}, {0.84, 0.08}, {0.08, 0.84}, {0.84, 0.84}};
        for (double[] leg : legs) box(g, c + leg[0], r + leg[1], c + leg[0] + 0.08, r + leg[1] + 0.08, 0, legTop, steel);
        box(g, c + 0.05, r + 0.05, c + 0.95, r + 0.95, legTop, legTop + 0.07, new Color(0x8f9bad));
        Color crate = Palette.of(item);
        double[][] slots = {{0.12, 0.12}, {0.52, 0.12}, {0.12, 0.52}, {0.52, 0.52}};
        for (double[] slot : slots) {
            box(g, c + slot[0], r + slot[1], c + slot[0] + 0.34, r + slot[1] + 0.34, legTop + 0.07, legTop + 0.27, crate);
        }
    }

    private void paintPacking(Graphics2D g, int c, int r, double time) {
        box(g, c + 0.08, r + 0.08, c + 0.92, r + 0.92, 0, 0.2, new Color(0x3f9b6e));
        g.setColor(new Color(0x2a6b4c));
        g.setStroke(new BasicStroke((float) Math.max(1, tw / 40)));
        for (int i = 1; i <= 4; i++) {
            double t = i / 5.0;
            Point2D a = p(c + 0.12, r + 0.08 + 0.84 * t, 0.2);
            Point2D b = p(c + 0.88, r + 0.08 + 0.84 * t, 0.2);
            g.draw(new java.awt.geom.Line2D.Double(a, b));
        }
        double bob = 0.02 * Math.sin(time * 3);
        box(g, c + 0.36, r + 0.36, c + 0.64, r + 0.64, 0.2 + bob, 0.36 + bob, new Color(0xc8945a));
    }

    private void paintCharger(Graphics2D g, int c, int r, double time) {
        box(g, c + 0.1, r + 0.1, c + 0.9, r + 0.9, 0, 0.04, new Color(0x2d3340));
        double pulse = 0.5 + 0.5 * Math.sin(time * 3);
        Color glow = new Color(255, 209, 102, (int) (60 + 80 * pulse));
        double[][] bolt = {{0.55, 0.2}, {0.3, 0.55}, {0.48, 0.55}, {0.42, 0.82}, {0.7, 0.42}, {0.52, 0.42}};
        Path2D shape = new Path2D.Double();
        for (int i = 0; i < bolt.length; i++) {
            Point2D pt = p(c + bolt[i][0], r + bolt[i][1], 0.04);
            if (i == 0) shape.moveTo(pt.getX(), pt.getY());
            else shape.lineTo(pt.getX(), pt.getY());
        }
        shape.closePath();
        g.setColor(glow);
        g.setStroke(new BasicStroke((float) Math.max(2, tw / 14), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(shape);
        g.setColor(new Color(0xffd166));
        g.fill(shape);
        box(g, c + 0.08, r + 0.08, c + 0.2, r + 0.2, 0, 0.5, new Color(0x6b7383));
        box(g, c + 0.07, r + 0.07, c + 0.21, r + 0.21, 0.5, 0.56, new Color(255, 209, 102));
    }

    private void paintRobot(Graphics2D g, double c, double r, double lift, Direction facing, Snapshot s, double time) {
        Point2D centre = p(c + 0.5, r + 0.5, lift);
        double sw = tw * 0.46;
        g.setColor(new Color(0, 0, 0, 90));
        g.fill(new Ellipse2D.Double(centre.getX() - sw / 2, centre.getY() - sw / 4, sw, sw / 2));

        box(g, c + 0.18, r + 0.18, c + 0.82, r + 0.82, lift + 0.03, lift + 0.19, new Color(0xf2b134));
        box(g, c + 0.24, r + 0.24, c + 0.76, r + 0.76, lift + 0.19, lift + 0.23, new Color(0xffc857));

        double dc = facing.dx;
        double dr = -facing.dy;
        double sc = c + 0.5 + dc * 0.3;
        double sr = r + 0.5 + dr * 0.3;
        box(g, sc - 0.08, sr - 0.08, sc + 0.08, sr + 0.08, lift + 0.08, lift + 0.17, new Color(0x2b2f36));
        Point2D eye = p(sc + dc * 0.08, sr + dr * 0.08, lift + 0.125);
        double blink = (time % 4) < 0.12 ? 0.3 : 1;
        double er = Math.max(2, tw * 0.03);
        g.setColor(new Color(0x7fe0ff));
        g.fill(new Ellipse2D.Double(eye.getX() - er, eye.getY() - er * blink, er * 2, er * 2 * blink));

        List<Item> load = s.carrying();
        for (int i = 0; i < load.size(); i++) {
            double z0 = lift + 0.23 + i * 0.17;
            box(g, c + 0.33, r + 0.33, c + 0.67, r + 0.67, z0, z0 + 0.15, Palette.of(load.get(i)));
        }
    }

    private void paintBatteryBar(Graphics2D g, Pose robot, Snapshot s) {
        Point2D top = screenOf(robot.x(), robot.y(), liftAt(s.layout(), robot) + 0.42 + s.carrying().size() * 0.17);
        double bw = Math.max(26, tw * 0.42);
        double bh = Math.max(4, tw * 0.06);
        double x = top.getX() - bw / 2;
        double y = top.getY() - bh - 4;
        double frac = s.maxBattery() == 0 ? 0 : (double) s.battery() / s.maxBattery();
        g.setColor(new Color(0, 0, 0, 150));
        g.fill(new RoundRectangle2D.Double(x - 2, y - 2, bw + 4, bh + 4, bh, bh));
        g.setColor(frac > 0.5 ? new Color(0x7bd88f) : frac > 0.2 ? new Color(0xffd166) : new Color(0xe06c5a));
        g.fill(new RoundRectangle2D.Double(x, y, bw * frac, bh, bh, bh));
    }

    private void paintTexts(Graphics2D g, List<FloatText> texts) {
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        Font font = new Font(Font.SANS_SERIF, Font.BOLD, (int) Math.max(12, tw * 0.2));
        g.setFont(font);
        FontMetrics fm = g.getFontMetrics();
        for (FloatText t : texts) {
            double age = t.age() / FloatText.LIFETIME;
            if (age >= 1) continue;
            Point2D at = screenOf(t.x(), t.y(), 0.8 + age * 0.45);
            int alpha = (int) (255 * Math.min(1, (1 - age) * 1.6));
            int tx = (int) (at.getX() - fm.stringWidth(t.text()) / 2.0);
            g.setColor(new Color(0, 0, 0, alpha / 2));
            g.drawString(t.text(), tx + 1, (int) at.getY() + 1);
            Color c = t.color();
            g.setColor(new Color(c.getRed(), c.getGreen(), c.getBlue(), alpha));
            g.drawString(t.text(), tx, (int) at.getY());
        }
    }

    // ---- primitives -----------------------------------------------------

    /** An axis-aligned box in grid space: only the top and the two faces toward the viewer are drawn. */
    private void box(Graphics2D g, double c0, double r0, double c1, double r1, double z0, double z1, Color color) {
        Path2D left = poly(p(c0, r1, z1), p(c1, r1, z1), p(c1, r1, z0), p(c0, r1, z0));
        Path2D right = poly(p(c1, r0, z1), p(c1, r1, z1), p(c1, r1, z0), p(c1, r0, z0));
        Path2D top = poly(p(c0, r0, z1), p(c1, r0, z1), p(c1, r1, z1), p(c0, r1, z1));
        g.setColor(shade(color, 0.78));
        g.fill(left);
        g.setColor(shade(color, 0.6));
        g.fill(right);
        g.setColor(color);
        g.fill(top);
        g.setColor(shade(color, 1.18));
        g.setStroke(new BasicStroke(1f));
        g.draw(top);
    }

    private static Path2D poly(Point2D... pts) {
        Path2D path = new Path2D.Double();
        path.moveTo(pts[0].getX(), pts[0].getY());
        for (int i = 1; i < pts.length; i++) path.lineTo(pts[i].getX(), pts[i].getY());
        path.closePath();
        return path;
    }

    private static Color shade(Color c, double f) {
        return new Color(
                (int) Math.min(255, c.getRed() * f),
                (int) Math.min(255, c.getGreen() * f),
                (int) Math.min(255, c.getBlue() * f),
                c.getAlpha());
    }
}
