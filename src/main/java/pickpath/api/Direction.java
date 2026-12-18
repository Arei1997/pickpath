package pickpath.api;

public enum Direction {
    NORTH(0, 1), EAST(1, 0), SOUTH(0, -1), WEST(-1, 0);

    public final int dx;
    public final int dy;

    Direction(int dx, int dy) {
        this.dx = dx;
        this.dy = dy;
    }

    public Direction opposite() {
        return values()[(ordinal() + 2) % 4];
    }

    public Direction clockwise() {
        return values()[(ordinal() + 1) % 4];
    }

    public Direction counterClockwise() {
        return values()[(ordinal() + 3) % 4];
    }
}
