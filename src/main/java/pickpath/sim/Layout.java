package pickpath.sim;

import pickpath.api.Item;
import pickpath.api.Position;
import pickpath.api.TileType;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;

/**
 * A warehouse floor plan, parsed from text rows (first row = top = highest y).
 * <pre>
 *  .  floor        #  wall        R  robot start (floor)
 *  P  packing      E  charger     b g s c  shelf of BOLT, GEAR, SPRING, CHIP
 * </pre>
 */
public final class Layout {
    private final int width;
    private final int height;
    private final TileType[][] tiles;
    private final Item[][] stock;
    private final Position start;

    private Layout(int width, int height, TileType[][] tiles, Item[][] stock, Position start) {
        this.width = width;
        this.height = height;
        this.tiles = tiles;
        this.stock = stock;
        this.start = start;
    }

    public static Layout parse(String... rows) {
        if (rows.length == 0) throw new IllegalArgumentException("Layout needs at least one row");
        int height = rows.length;
        int width = rows[0].length();
        TileType[][] tiles = new TileType[width][height];
        Item[][] stock = new Item[width][height];
        Position start = null;
        for (int r = 0; r < height; r++) {
            if (rows[r].length() != width) throw new IllegalArgumentException("Row " + r + " has the wrong width");
            int y = height - 1 - r;
            for (int x = 0; x < width; x++) {
                char c = rows[r].charAt(x);
                tiles[x][y] = switch (c) {
                    case '.', 'R' -> TileType.FLOOR;
                    case '#' -> TileType.WALL;
                    case 'P' -> TileType.PACKING;
                    case 'E' -> TileType.CHARGER;
                    case 'b', 'g', 's', 'c' -> TileType.SHELF;
                    default -> throw new IllegalArgumentException("Unknown layout character '" + c + "'");
                };
                stock[x][y] = switch (c) {
                    case 'b' -> Item.BOLT;
                    case 'g' -> Item.GEAR;
                    case 's' -> Item.SPRING;
                    case 'c' -> Item.CHIP;
                    default -> null;
                };
                if (c == 'R') {
                    if (start != null) throw new IllegalArgumentException("Layout has more than one robot start");
                    start = new Position(x, y);
                }
            }
        }
        if (start == null) throw new IllegalArgumentException("Layout has no robot start 'R'");
        return new Layout(width, height, tiles, stock, start);
    }

    public int width() { return width; }
    public int height() { return height; }
    public Position start() { return start; }

    public boolean inBounds(int x, int y) {
        return x >= 0 && y >= 0 && x < width && y < height;
    }

    public TileType tile(int x, int y) {
        return inBounds(x, y) ? tiles[x][y] : TileType.WALL;
    }

    public Item shelfItem(int x, int y) {
        return inBounds(x, y) ? stock[x][y] : null;
    }

    public boolean walkable(int x, int y) {
        return tile(x, y) != TileType.WALL;
    }

    /** Closest matching tile by walking distance on an open grid; ties go to lower y, then lower x. */
    public Position nearest(Position from, Predicate<Position> match) {
        List<Position> found = new ArrayList<>();
        for (int x = 0; x < width; x++)
            for (int y = 0; y < height; y++) {
                Position p = new Position(x, y);
                if (match.test(p)) found.add(p);
            }
        return found.stream()
                .min(Comparator.comparingInt((Position p) -> p.distanceTo(from))
                        .thenComparingInt(Position::y)
                        .thenComparingInt(Position::x))
                .orElse(null);
    }

    public Position nearest(Position from, TileType type) {
        return nearest(from, p -> tile(p.x(), p.y()) == type);
    }
}
