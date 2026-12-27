package pickpath.sim;

import org.junit.jupiter.api.Test;
import pickpath.api.Direction;
import pickpath.api.Item;
import pickpath.sim.Simulation.Config;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static pickpath.api.Item.BOLT;
import static pickpath.api.Item.GEAR;

class SimulationTest {
    // y=1: shelf(BOLT) robot . packing
    // y=0: shelf(GEAR) . . charger
    private static final Layout LAYOUT = Layout.parse(
            "bR.P",
            "g..E");

    private static Simulation sim(Config config) {
        return new Simulation(config);
    }

    private static Config config(List<List<Item>> orders) {
        return Config.of(LAYOUT, OrderSource.scripted(orders));
    }

    @Test
    void movingCostsATickAndABatteryUnit() {
        Simulation s = sim(config(List.of()));
        assertTrue(s.move(Direction.EAST));
        assertEquals(2, s.x());
        assertEquals(1, s.ticks());
        assertEquals(99, s.battery());
    }

    @Test
    void bumpingIntoTheEdgeCostsATickButNoBattery() {
        Simulation s = sim(config(List.of()));
        assertFalse(s.move(Direction.NORTH));
        assertEquals(1, s.ticks());
        assertEquals(100, s.battery());
        assertEquals(1, s.y());
    }

    @Test
    void pickOnlyWorksOnTheMatchingShelfAndWithinCapacity() {
        Simulation s = sim(config(List.of()).withCapacity(1));
        assertFalse(s.pick(BOLT), "not on a shelf");
        s.move(Direction.WEST);
        assertFalse(s.pick(GEAR), "wrong item");
        assertTrue(s.pick(BOLT));
        assertFalse(s.pick(BOLT), "hands full");
        assertEquals(List.of(BOLT), s.carrying());
    }

    @Test
    void packingCompletesOrdersAndPaysTheReward() {
        Simulation s = sim(config(List.of(List.of(BOLT), List.of(GEAR))).withMaxOpenOrders(1));
        s.move(Direction.WEST);
        s.pick(BOLT);
        s.move(Direction.EAST);
        s.move(Direction.EAST);
        s.move(Direction.EAST);
        assertEquals(1, s.pack());
        assertEquals(1, s.completed());
        assertEquals(10, s.earned());
        assertEquals(GEAR, s.orders().get(0).items().get(0), "next order arrives");
    }

    @Test
    void itemsNoOrderNeedsStayInTheRobot() {
        Simulation s = sim(config(List.of(List.of(GEAR))).withCarrying(List.of(BOLT)));
        s.move(Direction.EAST);
        s.move(Direction.EAST);
        assertEquals(0, s.pack());
        assertEquals(List.of(BOLT), s.carrying());
    }

    @Test
    void multiItemOrdersPayABonus() {
        Simulation s = sim(config(List.of(List.of(BOLT, GEAR))).withCarrying(List.of(GEAR, BOLT)));
        s.move(Direction.EAST);
        s.move(Direction.EAST);
        assertEquals(2, s.pack());
        assertEquals(25, s.earned());
    }

    @Test
    void anEmptyBatteryTowsTheRobotToTheCharger() {
        Simulation s = sim(config(List.of()).withBattery(1));
        assertTrue(s.move(Direction.WEST));
        assertEquals(0, s.battery());
        assertFalse(s.move(Direction.EAST));
        assertEquals(3, s.x());
        assertEquals(0, s.y());
        assertEquals(2 + Simulation.TOW_TICKS, s.ticks());
        assertTrue(s.battery() > 0);
    }

    @Test
    void chargingFillsTheBatteryOnlyOnACharger() {
        Simulation s = sim(config(List.of()).withBattery(30));
        assertFalse(s.charge());
        s.move(Direction.SOUTH);
        s.move(Direction.EAST);
        s.move(Direction.EAST);
        assertEquals(27, s.battery());
        assertTrue(s.charge());
        assertEquals(30, s.battery());
        assertFalse(s.charge(), "already full");
    }

    @Test
    void goalAndTickLimit() {
        Simulation s = sim(config(List.of(List.of(BOLT))).withCarrying(List.of(BOLT)).withGoal(1).withTickLimit(5));
        assertFalse(s.goalMet());
        s.move(Direction.EAST);
        s.move(Direction.EAST);
        s.pack();
        assertTrue(s.goalMet());
        s.waitTicks(10);
        assertTrue(s.outOfTime());
    }

    @Test
    void randomOrdersAreReproducibleFromTheSeed() {
        assertEquals(draw(7), draw(7));
        assertFalse(draw(7).equals(draw(8)));
    }

    private static List<List<Item>> draw(long seed) {
        OrderSource source = OrderSource.random(seed, List.of(Item.values()), 1, 3);
        List<List<Item>> out = new ArrayList<>();
        for (int i = 0; i < 20; i++) out.add(source.next());
        return out;
    }

    @Test
    void sameInputsGiveTheSameRun() {
        assertEquals(scriptedRun(), scriptedRun());
    }

    private static Snapshot scriptedRun() {
        Simulation s = sim(Config.of(LAYOUT, OrderSource.random(3, List.of(BOLT, GEAR), 1, 2)).withBattery(10));
        for (int i = 0; i < 40; i++) {
            s.move(i % 3 == 0 ? Direction.WEST : Direction.EAST);
            s.pick(BOLT);
            s.pack();
        }
        return s.snapshot();
    }
}
