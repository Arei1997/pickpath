package pickpath.api;

import java.util.List;

public interface RobotContext {
    boolean move(Direction direction);
    boolean pick(Item item);
    int pack();
    int drop();
    boolean charge();
    void waitTicks(int ticks);

    int x();
    int y();
    int battery();
    int maxBattery();
    List<Item> carrying();
    int capacity();
    List<Order> orders();
    Position shelfFor(Item item);
    Position packingStation();
    Position charger();
    TileType tileAt(int x, int y);
    int width();
    int height();
    long ticks();
    int id();
    void print(String text);
}
