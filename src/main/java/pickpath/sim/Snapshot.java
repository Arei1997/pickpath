package pickpath.sim;

import pickpath.api.Direction;
import pickpath.api.Item;
import pickpath.api.Order;

import java.util.List;

/** An immutable copy of the simulation state, safe to read from the UI thread. */
public record Snapshot(
        Layout layout,
        int robotX,
        int robotY,
        Direction facing,
        int battery,
        int maxBattery,
        List<Item> carrying,
        int capacity,
        List<Order> orders,
        long ticks,
        int completed,
        int ordersGoal,
        long earned) {
}
