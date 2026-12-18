package sprout.game;

import java.util.List;

public final class Shop {
    public static final String GOAL = "deed";

    public static final List<Upgrade> CATALOG = List.of(
            new Upgrade("field4", "Bigger field I", "Expands the greenhouse to 4×4.", 25, null),
            new Upgrade("turnip", "Turnip seeds",
                    "Turnips sell for 5 but only grow in tilled soil: call till() first. Harvesting a turnip exhausts the soil.",
                    40, null),
            new Upgrade("motor1", "Motor I", "Bot actions take 90 ms instead of 150 ms.", 60, null),
            new Upgrade("field5", "Bigger field II", "Expands the greenhouse to 5×5.", 150, "field4"),
            new Upgrade("water", "Watering can",
                    "Unlocks water(). A watered tile grows twice as fast until its crop is harvested.", 200, null),
            new Upgrade("motor2", "Motor II", "Bot actions take 45 ms.", 300, "motor1"),
            new Upgrade("pepper", "Pepper seeds",
                    "Peppers are worth 4, plus 4 for each other crop type (clover, turnip) growing right next to them.",
                    500, "turnip"),
            new Upgrade("field6", "Bigger field III", "Expands the greenhouse to 6×6.", 600, "field5"),
            new Upgrade("motor3", "Motor III", "Bot actions take 15 ms.", 1200, "motor2"),
            new Upgrade("field8", "Bigger field IV", "Expands the greenhouse to 8×8.", 2500, "field6"),
            new Upgrade(GOAL, "Greenhouse deed", "Buy the greenhouse outright. This is the goal.", 10000, "field8"));

    private Shop() {
    }

    public static Upgrade byId(String id) {
        for (Upgrade u : CATALOG) if (u.id().equals(id)) return u;
        return null;
    }
}
