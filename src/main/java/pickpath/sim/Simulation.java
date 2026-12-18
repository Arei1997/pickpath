package pickpath.sim;

import pickpath.api.Direction;
import pickpath.api.Item;
import pickpath.api.Order;
import pickpath.api.Position;
import pickpath.api.TileType;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;

/**
 * The warehouse rules. Deterministic: the same config and the same sequence of
 * calls always produce the same state. Not thread-safe; callers synchronise.
 *
 * <p>Every action costs one tick, even when it fails. Moving, picking and packing
 * also cost one battery unit; a robot that runs dry is towed to the nearest
 * charger, which costs {@link #TOW_TICKS}.
 */
public final class Simulation {
    public static final int TOW_TICKS = 50;
    public static final int CHARGE_PER_TICK = 10;
    private static final int MAX_WAIT = 10_000;
    private static final int MAX_EVENTS = 256;

    public record Config(Layout layout, OrderSource orders, int maxOpenOrders, int maxBattery, int capacity,
                         List<Item> startCarrying, int ordersGoal, long tickLimit) {
        public Config {
            Objects.requireNonNull(layout);
            Objects.requireNonNull(orders);
            startCarrying = List.copyOf(startCarrying);
        }

        public static Config of(Layout layout, OrderSource orders) {
            return new Config(layout, orders, 3, 100, 2, List.of(), 0, 0);
        }

        public Config withMaxOpenOrders(int n) { return new Config(layout, orders, n, maxBattery, capacity, startCarrying, ordersGoal, tickLimit); }
        public Config withBattery(int max) { return new Config(layout, orders, maxOpenOrders, max, capacity, startCarrying, ordersGoal, tickLimit); }
        public Config withCapacity(int n) { return new Config(layout, orders, maxOpenOrders, maxBattery, n, startCarrying, ordersGoal, tickLimit); }
        public Config withCarrying(List<Item> items) { return new Config(layout, orders, maxOpenOrders, maxBattery, capacity, items, ordersGoal, tickLimit); }
        public Config withGoal(int orders) { return new Config(layout, this.orders, maxOpenOrders, maxBattery, capacity, startCarrying, orders, tickLimit); }
        public Config withTickLimit(long limit) { return new Config(layout, orders, maxOpenOrders, maxBattery, capacity, startCarrying, ordersGoal, limit); }
    }

    private static final class OpenOrder {
        final int id;
        final List<Item> remaining;
        final int reward;

        OpenOrder(int id, List<Item> items) {
            this.id = id;
            this.remaining = new ArrayList<>(items);
            this.reward = 10 * items.size() + 5 * (items.size() - 1);
        }

        Order view() {
            return new Order(id, remaining, reward);
        }
    }

    private final Config config;
    private final Layout layout;
    private int x;
    private int y;
    private Direction facing = Direction.EAST;
    private int battery;
    private final List<Item> carrying = new ArrayList<>();
    private final List<OpenOrder> open = new ArrayList<>();
    private int nextOrderId = 1;
    private boolean ordersExhausted;
    private long ticks;
    private int completed;
    private long earned;
    private final Deque<SimEvent> events = new ArrayDeque<>();

    public Simulation(Config config) {
        this.config = config;
        this.layout = config.layout();
        this.x = layout.start().x();
        this.y = layout.start().y();
        this.battery = config.maxBattery();
        this.carrying.addAll(config.startCarrying());
        refillOrders();
    }

    // ---- actions -------------------------------------------------------

    public boolean move(Direction d) {
        Objects.requireNonNull(d, "move() needs a direction, e.g. move(EAST)");
        facing = d;
        int nx = x + d.dx;
        int ny = y + d.dy;
        if (!layout.walkable(nx, ny)) {
            ticks++;
            emit(SimEvent.Kind.BUMP, "bump");
            return false;
        }
        if (!drain()) return false;
        ticks++;
        x = nx;
        y = ny;
        return true;
    }

    public boolean pick(Item item) {
        Objects.requireNonNull(item, "pick() needs an item, e.g. pick(BOLT)");
        if (layout.tile(x, y) != TileType.SHELF || layout.shelfItem(x, y) != item) {
            ticks++;
            emit(SimEvent.Kind.FAIL, "no " + item.displayName + " here");
            return false;
        }
        if (carrying.size() >= config.capacity()) {
            ticks++;
            emit(SimEvent.Kind.FAIL, "hands full");
            return false;
        }
        if (!drain()) return false;
        ticks++;
        carrying.add(item);
        emit(SimEvent.Kind.PICK, item.displayName);
        return true;
    }

    /** Packs carried items into open orders, oldest order first. Returns how many items were packed. */
    public int pack() {
        if (layout.tile(x, y) != TileType.PACKING) {
            ticks++;
            emit(SimEvent.Kind.FAIL, "not at packing");
            return 0;
        }
        if (carrying.isEmpty()) {
            ticks++;
            return 0;
        }
        if (!drain()) return 0;
        ticks++;
        int packed = 0;
        for (Iterator<Item> it = carrying.iterator(); it.hasNext(); ) {
            Item item = it.next();
            for (OpenOrder order : open) {
                if (order.remaining.remove(item)) {
                    it.remove();
                    packed++;
                    break;
                }
            }
        }
        int reward = 0;
        for (Iterator<OpenOrder> it = open.iterator(); it.hasNext(); ) {
            OpenOrder order = it.next();
            if (order.remaining.isEmpty()) {
                it.remove();
                completed++;
                earned += order.reward;
                reward += order.reward;
            }
        }
        if (reward > 0) emit(SimEvent.Kind.ORDER_DONE, "+" + reward);
        else if (packed > 0) emit(SimEvent.Kind.PACK, "packed " + packed);
        else emit(SimEvent.Kind.FAIL, "no order needs that");
        refillOrders();
        return packed;
    }

    public int drop() {
        ticks++;
        int n = carrying.size();
        if (n > 0) {
            carrying.clear();
            emit(SimEvent.Kind.DROP, "dropped " + n);
        }
        return n;
    }

    /** Adds {@link #CHARGE_PER_TICK} battery. Returns false (still costing a tick) if not on a charger or already full. */
    public boolean charge() {
        ticks++;
        if (layout.tile(x, y) != TileType.CHARGER) {
            emit(SimEvent.Kind.FAIL, "no charger here");
            return false;
        }
        if (battery >= config.maxBattery()) return false;
        battery = Math.min(config.maxBattery(), battery + CHARGE_PER_TICK);
        if (battery == config.maxBattery()) emit(SimEvent.Kind.CHARGED, "charged");
        return true;
    }

    public void waitTicks(int n) {
        if (n > 0) ticks += Math.min(n, MAX_WAIT);
    }

    private boolean drain() {
        if (battery > 0) {
            battery--;
            return true;
        }
        emit(SimEvent.Kind.BATTERY_DEAD, "battery dead!");
        ticks += 1 + TOW_TICKS;
        Position dock = layout.nearest(new Position(x, y), TileType.CHARGER);
        if (dock != null) {
            x = dock.x();
            y = dock.y();
        }
        battery = Math.max(1, config.maxBattery() / 4);
        return false;
    }

    private void refillOrders() {
        while (!ordersExhausted && open.size() < config.maxOpenOrders()) {
            List<Item> items = config.orders().next();
            if (items == null || items.isEmpty()) {
                ordersExhausted = true;
            } else {
                open.add(new OpenOrder(nextOrderId++, items));
            }
        }
    }

    private void emit(SimEvent.Kind kind, String text) {
        if (events.size() >= MAX_EVENTS) events.removeFirst();
        events.addLast(new SimEvent(kind, x, y, text));
    }

    // ---- queries -------------------------------------------------------

    public int x() { return x; }
    public int y() { return y; }
    public int battery() { return battery; }
    public int maxBattery() { return config.maxBattery(); }
    public int capacity() { return config.capacity(); }
    public List<Item> carrying() { return List.copyOf(carrying); }
    public long ticks() { return ticks; }
    public int completed() { return completed; }
    public long earned() { return earned; }
    public Layout layout() { return layout; }

    public List<Order> orders() {
        return open.stream().map(OpenOrder::view).toList();
    }

    public Position shelfFor(Item item) {
        return layout.nearest(new Position(x, y), p -> layout.shelfItem(p.x(), p.y()) == item);
    }

    public Position nearest(TileType type) {
        return layout.nearest(new Position(x, y), type);
    }

    public boolean goalMet() {
        return config.ordersGoal() > 0 && completed >= config.ordersGoal();
    }

    public boolean outOfTime() {
        return config.tickLimit() > 0 && ticks >= config.tickLimit();
    }

    public List<SimEvent> drainEvents() {
        List<SimEvent> out = List.copyOf(events);
        events.clear();
        return out;
    }

    public Snapshot snapshot() {
        return new Snapshot(layout, x, y, facing, battery, config.maxBattery(), List.copyOf(carrying),
                config.capacity(), orders(), ticks, completed, config.ordersGoal(), earned);
    }
}
