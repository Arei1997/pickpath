package pickpath.api;

import java.util.List;

/** An open order. {@code items} lists what still has to be packed. */
public record Order(int id, List<Item> items, int reward) {
    public Order {
        items = List.copyOf(items);
    }
}
