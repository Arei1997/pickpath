package pickpath.ui;

import pickpath.api.Item;
import pickpath.api.Order;
import pickpath.content.Level;
import pickpath.render.IsoRenderer;
import pickpath.render.Palette;
import pickpath.sim.SimEvent;
import pickpath.sim.Simulation;
import pickpath.sim.Snapshot;

import javax.swing.JPanel;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.List;

/** Shows a running (or idle) simulation: the isometric warehouse plus HUD, orders and result banner. */
final class WarehousePanel extends JPanel {
    record Banner(String title, String detail, Color color) {
    }

    private static final int MAX_TEXTS = 40;

    private final IsoRenderer renderer = new IsoRenderer();
    private final List<IsoRenderer.FloatText> texts = new ArrayList<>();
    private Level level;
    private Simulation sim;
    private Snapshot snap;
    private double poseX;
    private double poseY;
    private Banner banner;
    private final long startNanos = System.nanoTime();

    WarehousePanel() {
        setBackground(Theme.BG);
        setPreferredSize(new Dimension(640, 600));
    }

    void show(Level level, Simulation sim) {
        this.level = level;
        this.sim = sim;
        this.banner = null;
        texts.clear();
        synchronized (sim) {
            snap = sim.snapshot();
            sim.drainEvents();
        }
        poseX = snap.robotX();
        poseY = snap.robotY();
        repaint();
    }

    void setBanner(Banner banner) {
        this.banner = banner;
        repaint();
    }

    Snapshot snapshot() {
        return snap;
    }

    void tick(double dt) {
        if (sim == null) return;
        List<SimEvent> events;
        synchronized (sim) {
            snap = sim.snapshot();
            events = sim.drainEvents();
        }
        long now = System.nanoTime();
        for (SimEvent e : events) texts.add(new IsoRenderer.FloatText(e.x(), e.y(), e.text(), colorOf(e.kind()), now));
        texts.removeIf(t -> t.age() > IsoRenderer.FloatText.LIFETIME);
        while (texts.size() > MAX_TEXTS) texts.remove(0);

        double dx = snap.robotX() - poseX;
        double dy = snap.robotY() - poseY;
        if (Math.abs(dx) + Math.abs(dy) > 1.6) {
            poseX = snap.robotX();
            poseY = snap.robotY();
        } else {
            double k = 1 - Math.exp(-dt * 24);
            poseX += dx * k;
            poseY += dy * k;
        }
        repaint();
    }

    private static Color colorOf(SimEvent.Kind kind) {
        return switch (kind) {
            case ORDER_DONE -> Theme.GOLD;
            case PICK, PACK -> Theme.TEXT;
            case CHARGED -> Theme.TEAL;
            case BATTERY_DEAD -> Theme.DANGER;
            case BUMP, FAIL, DROP -> Theme.MUTED;
        };
    }

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setPaint(new GradientPaint(0, 0, new Color(0x1a1f27), 0, getHeight(), Theme.BG));
        g.fillRect(0, 0, getWidth(), getHeight());
        if (snap == null) {
            g.dispose();
            return;
        }
        double time = (System.nanoTime() - startNanos) / 1e9;
        renderer.layout(snap.layout(), getWidth(), getHeight(), 86, banner == null ? 24 : 90);
        renderer.paint(g, snap, new IsoRenderer.Pose(poseX, poseY, snap.facing()), texts, time);
        paintHud(g);
        paintOrders(g);
        if (banner != null) paintBanner(g);
        g.dispose();
    }

    private void paintHud(Graphics2D g) {
        int x = 18;
        g.setFont(Theme.TITLE);
        g.setColor(Theme.TEXT);
        g.drawString(level.title(), x, 32);
        g.setFont(Theme.UI_SMALL);
        g.setColor(Theme.MUTED);
        String goal = snap.ordersGoal() > 0 ? snap.completed() + " / " + snap.ordersGoal() : Integer.toString(snap.completed());
        String line = "Tick " + snap.ticks() + "    Orders " + goal + "    Battery " + snap.battery() + "/" + snap.maxBattery();
        if (level.isSandbox()) line += "    Earned " + snap.earned();
        g.drawString(line, x, 54);

        g.drawString("Carrying", x, 76);
        int cx = x + g.getFontMetrics().stringWidth("Carrying") + 10;
        for (int i = 0; i < snap.capacity(); i++) {
            Item item = i < snap.carrying().size() ? snap.carrying().get(i) : null;
            cx = chip(g, cx, 64, item) + 6;
        }
    }

    private void paintOrders(Graphics2D g) {
        List<Order> orders = snap.orders();
        int w = 250;
        int x = getWidth() - w - 16;
        int y = 16;
        g.setFont(Theme.UI_SMALL.deriveFont(java.awt.Font.BOLD, 11f));
        g.setColor(Theme.MUTED);
        g.drawString("ORDERS", x, y + 10);
        y += 18;
        if (orders.isEmpty()) {
            g.setFont(Theme.UI_SMALL);
            g.drawString("none waiting", x, y + 14);
            return;
        }
        for (Order o : orders.subList(0, Math.min(4, orders.size()))) {
            g.setColor(new Color(0x232931));
            g.fill(new RoundRectangle2D.Double(x, y, w, 30, 10, 10));
            g.setFont(Theme.UI_BOLD);
            g.setColor(Theme.TEXT);
            g.drawString("#" + o.id(), x + 10, y + 20);
            int cx = x + 46;
            for (Item item : o.items()) cx = chip(g, cx, y + 7, item) + 4;
            g.setFont(Theme.UI_SMALL);
            g.setColor(Theme.GOLD);
            String reward = "+" + o.reward();
            g.drawString(reward, x + w - 10 - g.getFontMetrics().stringWidth(reward), y + 20);
            y += 36;
        }
    }

    /** Draws a small item tag (or an empty slot for null) and returns its right edge. */
    private static int chip(Graphics2D g, int x, int y, Item item) {
        g.setFont(Theme.UI_SMALL.deriveFont(11f));
        FontMetrics fm = g.getFontMetrics();
        String label = item == null ? "empty" : item.name();
        int w = fm.stringWidth(label) + 18;
        RoundRectangle2D shape = new RoundRectangle2D.Double(x, y, w, 16, 8, 8);
        if (item == null) {
            g.setColor(Theme.FAINT);
            g.setStroke(new BasicStroke(1f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1f, new float[]{3f, 3f}, 0f));
            g.draw(shape);
            g.drawString(label, x + 9, y + 12);
        } else {
            Color c = Palette.of(item);
            g.setColor(new Color(c.getRed(), c.getGreen(), c.getBlue(), 60));
            g.fill(shape);
            g.setColor(c);
            g.fillOval(x + 5, y + 5, 6, 6);
            g.setColor(Theme.TEXT);
            g.drawString(label, x + 14, y + 12);
        }
        return x + w;
    }

    private void paintBanner(Graphics2D g) {
        int w = Math.min(getWidth() - 40, 560);
        int h = 64;
        int x = (getWidth() - w) / 2;
        int y = getHeight() - h - 16;
        g.setColor(new Color(0x1d232b));
        g.fill(new RoundRectangle2D.Double(x, y, w, h, 16, 16));
        g.setColor(banner.color());
        g.setStroke(new BasicStroke(2f));
        g.draw(new RoundRectangle2D.Double(x, y, w, h, 16, 16));
        g.setFont(Theme.TITLE);
        FontMetrics fm = g.getFontMetrics();
        g.drawString(banner.title(), x + (w - fm.stringWidth(banner.title())) / 2, y + 27);
        g.setFont(Theme.UI);
        g.setColor(Theme.TEXT);
        fm = g.getFontMetrics();
        g.drawString(banner.detail(), x + (w - fm.stringWidth(banner.detail())) / 2, y + 49);
    }
}
