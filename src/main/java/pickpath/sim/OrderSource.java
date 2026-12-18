package pickpath.sim;

import pickpath.api.Item;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/** Supplies the items for each new order; returns null when no more orders will come. */
public interface OrderSource {
    List<Item> next();

    static OrderSource scripted(List<List<Item>> orders) {
        Iterator<List<Item>> it = List.copyOf(orders).iterator();
        return () -> it.hasNext() ? List.copyOf(it.next()) : null;
    }

    /** Endless random orders. Uses its own generator so a seed gives the same orders on every JVM. */
    static OrderSource random(long seed, List<Item> pool, int minItems, int maxItems) {
        List<Item> items = List.copyOf(pool);
        long[] state = {seed == 0 ? 0x9E3779B97F4A7C15L : seed};
        return () -> {
            int count = minItems + nextInt(state, maxItems - minItems + 1);
            List<Item> order = new ArrayList<>(count);
            for (int i = 0; i < count; i++) order.add(items.get(nextInt(state, items.size())));
            return order;
        };
    }

    private static int nextInt(long[] state, int bound) {
        long x = state[0];
        x ^= x << 13;
        x ^= x >>> 7;
        x ^= x << 17;
        state[0] = x;
        return (int) Math.floorMod(x, (long) bound);
    }
}
