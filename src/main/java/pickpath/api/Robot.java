package pickpath.api;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/**
 * The player's program is compiled as the body of a subclass of Robot, so every
 * method below can be called by name from the editor.
 */
public abstract class Robot {
    private RobotContext ctx;

    public final void attach(RobotContext context) {
        if (ctx != null) throw new IllegalStateException("Robot is already attached");
        ctx = context;
    }

    public abstract void run();

    protected final boolean move(Direction direction) { return ctx.move(direction); }
    protected final boolean pick(Item item) { return ctx.pick(item); }
    protected final int pack() { return ctx.pack(); }
    protected final int drop() { return ctx.drop(); }
    protected final boolean charge() { return ctx.charge(); }
    protected final void waitTicks(int ticks) { ctx.waitTicks(ticks); }

    protected final int getX() { return ctx.x(); }
    protected final int getY() { return ctx.y(); }
    protected final Position position() { return new Position(ctx.x(), ctx.y()); }
    protected final int battery() { return ctx.battery(); }
    protected final int maxBattery() { return ctx.maxBattery(); }
    protected final List<Item> carrying() { return ctx.carrying(); }
    protected final int capacity() { return ctx.capacity(); }
    protected final List<Order> orders() { return ctx.orders(); }
    protected final Position shelfFor(Item item) { return ctx.shelfFor(item); }
    protected final Position packingStation() { return ctx.packingStation(); }
    protected final Position charger() { return ctx.charger(); }
    protected final TileType tileAt(int x, int y) { return ctx.tileAt(x, y); }
    protected final int width() { return ctx.width(); }
    protected final int height() { return ctx.height(); }
    protected final long ticks() { return ctx.ticks(); }
    protected final int getId() { return ctx.id(); }

    protected final void print(Object... values) {
        String text = values == null ? "null"
                : Arrays.stream(values).map(String::valueOf).collect(Collectors.joining(" "));
        ctx.print(text);
    }
}
