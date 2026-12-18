package sprout.api;

import java.util.Arrays;
import java.util.stream.Collectors;

/**
 * The player's code is compiled as the body of a subclass of Bot, so every
 * method below can be called by name from the editor.
 */
public abstract class Bot {
    private BotContext ctx;

    public final void attach(BotContext context) {
        if (ctx != null) throw new IllegalStateException("Bot is already attached");
        ctx = context;
    }

    public abstract void run();

    protected final boolean move(Direction direction) { return ctx.move(direction); }
    protected final boolean plant(Crop crop) { return ctx.plant(crop); }
    protected final boolean harvest() { return ctx.harvest(); }
    protected final boolean till() { return ctx.till(); }
    protected final boolean water() { return ctx.water(); }
    protected final void idle() { ctx.idle(); }

    protected final boolean canHarvest() { return ctx.canHarvest(); }
    protected final Crop cropHere() { return ctx.cropHere(); }
    protected final boolean isTilled() { return ctx.isTilled(); }
    protected final boolean isWatered() { return ctx.isWatered(); }
    protected final double secondsUntilRipe() { return ctx.secondsUntilRipe(); }
    protected final int getX() { return ctx.x(); }
    protected final int getY() { return ctx.y(); }
    protected final int fieldSize() { return ctx.fieldSize(); }
    protected final long coins() { return ctx.coins(); }
    protected final double time() { return ctx.time(); }

    protected final void print(Object... values) {
        String text = values == null ? "null"
                : Arrays.stream(values).map(String::valueOf).collect(Collectors.joining(" "));
        ctx.print(text);
    }
}
