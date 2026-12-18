package pickpath.runtime;

import pickpath.api.Direction;
import pickpath.api.Item;
import pickpath.api.Order;
import pickpath.api.Position;
import pickpath.api.RobotContext;
import pickpath.api.TileType;
import pickpath.sim.Simulation;

import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.LongSupplier;
import java.util.function.Supplier;

/**
 * Connects one run of the player's program to a simulation. Only the thread bound
 * with {@link #bindTo} may act; any other thread gets a StopSignal. After every action
 * the session sleeps for the playback delay, then checks whether the run is over.
 */
public final class RobotSession implements RobotContext {
    private final Simulation sim;
    private final LongSupplier delayMs;
    private final Consumer<String> log;
    private volatile Thread activeThread;

    public RobotSession(Simulation sim, LongSupplier delayMs, Consumer<String> log) {
        this.sim = sim;
        this.delayMs = delayMs;
        this.log = log;
    }

    public Simulation simulation() {
        return sim;
    }

    void bindTo(Thread t) {
        activeThread = t;
    }

    void unbind() {
        activeThread = null;
    }

    RunReport report(Outcome outcome, String message) {
        synchronized (sim) {
            return new RunReport(outcome, sim.ticks(), sim.completed(), sim.earned(), message);
        }
    }

    private void check() {
        Thread me = Thread.currentThread();
        if (me != activeThread || me.isInterrupted()) throw new StopSignal();
    }

    private <T> T act(Supplier<T> action) {
        check();
        T result;
        synchronized (sim) {
            result = action.get();
        }
        long delay = delayMs.getAsLong();
        if (delay > 0) {
            try {
                Thread.sleep(delay);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new StopSignal();
            }
        }
        check();
        synchronized (sim) {
            if (sim.goalMet()) throw new RunEnded(Outcome.GOAL_MET);
            if (sim.outOfTime()) throw new RunEnded(Outcome.OUT_OF_TIME);
        }
        return result;
    }

    private <T> T ask(Supplier<T> query) {
        check();
        synchronized (sim) {
            return query.get();
        }
    }

    @Override public boolean move(Direction d) { return act(() -> sim.move(d)); }
    @Override public boolean pick(Item item) { return act(() -> sim.pick(item)); }
    @Override public int pack() { return act(sim::pack); }
    @Override public int drop() { return act(sim::drop); }
    @Override public boolean charge() { return act(sim::charge); }

    @Override
    public void waitTicks(int ticks) {
        act(() -> {
            sim.waitTicks(ticks);
            return null;
        });
    }

    @Override public int x() { return ask(sim::x); }
    @Override public int y() { return ask(sim::y); }
    @Override public int battery() { return ask(sim::battery); }
    @Override public int maxBattery() { return ask(sim::maxBattery); }
    @Override public List<Item> carrying() { return ask(sim::carrying); }
    @Override public int capacity() { return ask(sim::capacity); }
    @Override public List<Order> orders() { return ask(sim::orders); }
    @Override public Position packingStation() { return ask(() -> sim.nearest(TileType.PACKING)); }
    @Override public Position charger() { return ask(() -> sim.nearest(TileType.CHARGER)); }
    @Override public TileType tileAt(int x, int y) { return ask(() -> sim.layout().tile(x, y)); }
    @Override public int width() { return ask(() -> sim.layout().width()); }
    @Override public int height() { return ask(() -> sim.layout().height()); }
    @Override public long ticks() { return ask(sim::ticks); }
    @Override public int id() { check(); return 0; }

    @Override
    public Position shelfFor(Item item) {
        Objects.requireNonNull(item, "shelfFor() needs an item, e.g. shelfFor(GEAR)");
        return ask(() -> sim.shelfFor(item));
    }

    @Override
    public void print(String text) {
        check();
        log.accept(text);
    }
}
