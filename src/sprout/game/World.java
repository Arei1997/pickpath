package sprout.game;

import sprout.api.Crop;
import sprout.api.Direction;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/** The greenhouse grid. (0,0) is the bottom-left tile; NORTH increases y. */
public final class World {
    private int size;
    private Tile[][] tiles;
    private int botX;
    private int botY;
    private Direction facing = Direction.NORTH;
    private double time;
    private final List<FloatText> floats = new ArrayList<>();

    public World(int size) {
        this.size = size;
        this.tiles = blank(size);
    }

    private static Tile[][] blank(int n) {
        Tile[][] grid = new Tile[n][n];
        for (int x = 0; x < n; x++)
            for (int y = 0; y < n; y++)
                grid[x][y] = new Tile();
        return grid;
    }

    public synchronized void resize(int n) {
        if (n == size) return;
        Tile[][] next = blank(n);
        int keep = Math.min(n, size);
        for (int x = 0; x < keep; x++)
            for (int y = 0; y < keep; y++)
                next[x][y] = tiles[x][y];
        tiles = next;
        size = n;
        botX = Math.min(botX, n - 1);
        botY = Math.min(botY, n - 1);
    }

    public synchronized void grow(double dt) {
        time += dt;
        for (Tile[] column : tiles)
            for (Tile t : column)
                t.grow(dt);
        floats.removeIf(f -> f.age() > FloatText.LIFETIME);
    }

    public synchronized int size() { return size; }
    public synchronized Tile tileAt(int x, int y) { return tiles[x][y]; }
    public synchronized int botX() { return botX; }
    public synchronized int botY() { return botY; }
    public synchronized Direction facing() { return facing; }
    public synchronized double time() { return time; }
    public synchronized List<FloatText> floats() { return List.copyOf(floats); }

    synchronized Tile here() { return tiles[botX][botY]; }

    private boolean inBounds(int x, int y) {
        return x >= 0 && y >= 0 && x < size && y < size;
    }

    synchronized boolean moveBot(Direction d) {
        facing = d;
        int nx = botX + d.dx;
        int ny = botY + d.dy;
        if (!inBounds(nx, ny)) return false;
        botX = nx;
        botY = ny;
        return true;
    }

    synchronized boolean plantHere(Crop crop) {
        Tile t = here();
        if (t.crop() != null) return false;
        if (crop.needsTilledSoil && !t.isTilled()) return false;
        t.plant(crop);
        return true;
    }

    /** Returns the coins earned; an unripe crop is destroyed and earns nothing. */
    synchronized int harvestHere() {
        Tile t = here();
        if (t.crop() == null) return 0;
        if (!t.isRipe()) {
            t.clear();
            floats.add(new FloatText(botX, botY, "wasted", false));
            return 0;
        }
        int value = valueAt(botX, botY);
        if (t.crop() == Crop.TURNIP) t.setTilled(false);
        t.clear();
        floats.add(new FloatText(botX, botY, "+" + value, true));
        return value;
    }

    synchronized boolean tillHere() {
        Tile t = here();
        if (t.isTilled() || t.crop() != null) return false;
        t.setTilled(true);
        return true;
    }

    synchronized boolean waterHere() {
        Tile t = here();
        if (t.isWatered()) return false;
        t.setWatered(true);
        return true;
    }

    /** Peppers earn a bonus for each other crop type growing beside them. */
    public synchronized int valueAt(int x, int y) {
        Crop crop = tiles[x][y].crop();
        if (crop == null) return 0;
        if (crop != Crop.PEPPER) return crop.baseValue;
        Set<Crop> neighbours = EnumSet.noneOf(Crop.class);
        for (Direction d : Direction.values()) {
            int nx = x + d.dx, ny = y + d.dy;
            if (!inBounds(nx, ny)) continue;
            Crop c = tiles[nx][ny].crop();
            if (c != null && c != Crop.PEPPER) neighbours.add(c);
        }
        return crop.baseValue + 4 * neighbours.size();
    }
}
