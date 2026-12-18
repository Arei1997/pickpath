package pickpath.content;

import pickpath.api.Item;
import pickpath.sim.Layout;
import pickpath.sim.OrderSource;
import pickpath.sim.Simulation.Config;

import java.util.List;

import static pickpath.api.Item.BOLT;
import static pickpath.api.Item.CHIP;
import static pickpath.api.Item.GEAR;
import static pickpath.api.Item.SPRING;

public final class Levels {
    private static final long CHALLENGE_TICK_LIMIT = 3_000;

    public static final Level GARAGE = new Level(
            "garage",
            "Garage",
            "Tier 1 sandbox. Orders never stop; every completed order earns coins.",
            "Orders keep arriving. Pick the items from the shelves, pack them at the green station, "
                    + "and recharge on the yellow pad before the battery dies.",
            () -> Config.of(
                            Layout.parse(
                                    "b.g...",
                                    "......",
                                    "s.c.#.",
                                    "......",
                                    "......",
                                    "R..P.E"),
                            OrderSource.random(42, List.of(Item.values()), 1, 3))
                    .withMaxOpenOrders(3)
                    .withBattery(100)
                    .withCapacity(2),
            """
            // Garage: sandbox. Orders keep coming and every completed order earns coins.
            // New here? Try the Levels tab first: each challenge teaches one idea.
            // The Reference tab lists everything the robot can do.

            public void run() {
                print("Open orders:", orders());
                // Your warehouse program goes here.
            }
            """,
            null,
            null);

    public static final List<Level> CHALLENGES = List.of(
            new Level(
                    "first-steps",
                    "1. First steps",
                    "Sequencing: move and pack.",
                    "Your robot is already carrying a GEAR. Drive it onto the green packing station "
                            + "with move(EAST) and call pack() to complete the order.",
                    () -> Config.of(
                                    Layout.parse(
                                            ".....",
                                            "R..P.",
                                            "....."),
                                    OrderSource.scripted(List.of(List.of(GEAR))))
                            .withCarrying(List.of(GEAR))
                            .withGoal(1)
                            .withTickLimit(CHALLENGE_TICK_LIMIT),
                    """
                    // Drive to the packing station, then call pack().

                    public void run() {
                        move(EAST);
                    }
                    """,
                    new Pars(4, 6, 10),
                    new Pars(26, 35, 60)),

            new Level(
                    "long-aisle",
                    "2. The long aisle",
                    "for loops.",
                    "The packing station is 11 tiles away. Eleven move(EAST) calls would work, "
                            + "but a for loop does the same job in one line. Gold for code size needs a loop.",
                    () -> Config.of(
                                    Layout.parse(
                                            ".............",
                                            "R..........P.",
                                            "............."),
                                    OrderSource.scripted(List.of(List.of(SPRING))))
                            .withCarrying(List.of(SPRING))
                            .withGoal(1)
                            .withTickLimit(CHALLENGE_TICK_LIMIT),
                    """
                    // A for loop repeats code:
                    //   for (int i = 0; i < 3; i++) {
                    //       move(EAST);
                    //   }

                    public void run() {

                    }
                    """,
                    new Pars(12, 14, 20),
                    new Pars(30, 40, 70)),

            new Level(
                    "fetch",
                    "3. Fetch",
                    "Picking from shelves, nested loops.",
                    "Three orders each need one BOLT, and the robot can only carry one item. "
                            + "Stand on the BOLT shelf and pick(BOLT), deliver it, and come back. Repeat.",
                    () -> Config.of(
                                    Layout.parse(
                                            ".......",
                                            "bR....P",
                                            "......."),
                                    OrderSource.scripted(List.of(List.of(BOLT), List.of(BOLT), List.of(BOLT))))
                            .withMaxOpenOrders(3)
                            .withCapacity(1)
                            .withGoal(3)
                            .withTickLimit(CHALLENGE_TICK_LIMIT),
                    """
                    // The BOLT shelf is one tile WEST of you.
                    // The robot can drive under shelves: stand on one and pick(BOLT).

                    public void run() {
                        move(WEST);
                        pick(BOLT);
                    }
                    """,
                    new Pars(37, 45, 70),
                    new Pars(65, 85, 140)),

            new Level(
                    "low-battery",
                    "4. Low battery",
                    "if statements and battery().",
                    "Four GEAR orders, but a full battery only covers about two trips. "
                            + "Check battery() and drive onto the charger (E) when it gets low, "
                            + "then call charge() until it returns false. A dead battery means a slow tow.",
                    () -> Config.of(
                                    Layout.parse(
                                            "g.......P",
                                            "R.......E"),
                                    OrderSource.scripted(List.of(List.of(GEAR), List.of(GEAR), List.of(GEAR), List.of(GEAR))))
                            .withMaxOpenOrders(1)
                            .withBattery(20)
                            .withCapacity(1)
                            .withGoal(4)
                            .withTickLimit(CHALLENGE_TICK_LIMIT),
                    """
                    // battery() tells you how much charge is left (max 20 here).
                    // charge() adds 10 while you stand on the charger, and returns false when full.

                    public void run() {
                        move(NORTH);
                        while (true) {
                            pick(GEAR);
                            for (int i = 0; i < 8; i++) move(EAST);
                            pack();
                            for (int i = 0; i < 8; i++) move(WEST);
                        }
                    }
                    """,
                    new Pars(80, 100, 200),
                    new Pars(92, 120, 180)),

            new Level(
                    "go-to",
                    "5. Go anywhere",
                    "Writing your own methods.",
                    "Five orders for different items. Write a goTo(x, y) method that drives the robot to any tile, "
                            + "then use shelfFor(item) and packingStation() to find where to go.",
                    () -> Config.of(
                                    Layout.parse(
                                            "b.g.s.c",
                                            ".......",
                                            ".......",
                                            ".......",
                                            "R..P..E"),
                                    OrderSource.scripted(List.of(
                                            List.of(BOLT),
                                            List.of(CHIP, GEAR),
                                            List.of(SPRING),
                                            List.of(GEAR, BOLT),
                                            List.of(CHIP))))
                            .withMaxOpenOrders(1)
                            .withBattery(200)
                            .withCapacity(2)
                            .withGoal(5)
                            .withTickLimit(CHALLENGE_TICK_LIMIT),
                    """
                    // Finish goTo so the robot drives to (x, y).
                    // Hint: while (getX() < x) move(EAST);

                    void goTo(int x, int y) {

                    }

                    public void run() {
                        while (true) {
                            Order order = orders().get(0);
                            for (Item item : order.items()) {
                                Position shelf = shelfFor(item);
                                goTo(shelf.x(), shelf.y());
                                pick(item);
                            }
                            Position station = packingStation();
                            goTo(station.x(), station.y());
                            pack();
                        }
                    }
                    """,
                    new Pars(80, 110, 200),
                    new Pars(133, 170, 260)));

    private Levels() {
    }

    public static List<Level> all() {
        return java.util.stream.Stream.concat(java.util.stream.Stream.of(GARAGE), CHALLENGES.stream()).toList();
    }

    public static Level byId(String id) {
        return all().stream().filter(l -> l.id().equals(id)).findFirst().orElse(GARAGE);
    }
}
