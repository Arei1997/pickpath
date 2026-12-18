package sprout.game;

import sprout.api.BotContext;
import sprout.api.Crop;
import sprout.api.Direction;

import java.util.Objects;
import java.util.function.Consumer;

/**
 * Carries out the player's bot calls. Only the thread bound with {@link #bindTo}
 * may act; any other thread (an old run that was stopped) gets a StopSignal.
 */
public final class GameSession implements BotContext {
    private final World world;
    private final Progress progress;
    private final Consumer<String> log;
    private volatile Thread activeThread;

    public GameSession(World world, Progress progress, Consumer<String> log) {
        this.world = world;
        this.progress = progress;
        this.log = log;
    }

    public void bindTo(Thread t) { activeThread = t; }
    public void unbind() { activeThread = null; }

    private void check() {
        Thread me = Thread.currentThread();
        if (me != activeThread || me.isInterrupted()) throw new StopSignal();
    }

    private void spendAction() {
        try {
            Thread.sleep(progress.actionDelayMs());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new StopSignal();
        }
        check();
    }

    @Override
    public boolean move(Direction direction) {
        check();
        Objects.requireNonNull(direction, "move() needs a direction, e.g. move(NORTH)");
        boolean ok = world.moveBot(direction);
        spendAction();
        return ok;
    }

    @Override
    public boolean plant(Crop crop) {
        check();
        Objects.requireNonNull(crop, "plant() needs a crop, e.g. plant(CLOVER)");
        if (!progress.hasCrop(crop))
            throw new ScriptFault(crop.displayName + " seeds are locked. Buy them in the Shop first.");
        boolean ok = world.plantHere(crop);
        spendAction();
        return ok;
    }

    @Override
    public boolean harvest() {
        check();
        int value = world.harvestHere();
        if (value > 0) progress.addCoins(value);
        spendAction();
        return value > 0;
    }

    @Override
    public boolean till() {
        check();
        boolean ok = world.tillHere();
        spendAction();
        return ok;
    }

    @Override
    public boolean water() {
        check();
        if (!progress.canWater())
            throw new ScriptFault("The watering can is locked. Buy it in the Shop first.");
        boolean ok = world.waterHere();
        spendAction();
        return ok;
    }

    @Override
    public void idle() {
        check();
        spendAction();
    }

    @Override public boolean canHarvest() { check(); return world.here().isRipe(); }
    @Override public Crop cropHere() { check(); return world.here().crop(); }
    @Override public boolean isTilled() { check(); return world.here().isTilled(); }
    @Override public boolean isWatered() { check(); return world.here().isWatered(); }
    @Override public int x() { check(); return world.botX(); }
    @Override public int y() { check(); return world.botY(); }
    @Override public int fieldSize() { check(); return world.size(); }
    @Override public long coins() { check(); return progress.coins(); }
    @Override public double time() { check(); return world.time(); }

    @Override
    public double secondsUntilRipe() {
        check();
        synchronized (world) {
            return world.here().secondsUntilRipe();
        }
    }

    @Override
    public void print(String text) {
        check();
        log.accept(text);
    }
}
