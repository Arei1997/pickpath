package pickpath.sim;

import org.junit.jupiter.api.Test;
import pickpath.api.Item;
import pickpath.api.Position;
import pickpath.api.TileType;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LayoutTest {
    private final Layout layout = Layout.parse(
            "b.#",
            "R.P",
            "g.E");

    @Test
    void firstRowIsTheTopOfTheMap() {
        assertEquals(new Position(0, 1), layout.start());
        assertEquals(Item.BOLT, layout.shelfItem(0, 2));
        assertEquals(Item.GEAR, layout.shelfItem(0, 0));
        assertEquals(TileType.WALL, layout.tile(2, 2));
    }

    @Test
    void outsideTheMapIsWall() {
        assertEquals(TileType.WALL, layout.tile(-1, 0));
        assertFalse(layout.walkable(3, 0));
        assertNull(layout.shelfItem(5, 5));
    }

    @Test
    void robotsCanDriveUnderShelvesButNotThroughWalls() {
        assertTrue(layout.walkable(0, 2));
        assertFalse(layout.walkable(2, 2));
    }

    @Test
    void nearestBreaksTiesByLowerYThenLowerX() {
        Layout twoChargers = Layout.parse("E.E", ".R.", "...");
        assertEquals(new Position(0, 2), twoChargers.nearest(twoChargers.start(), TileType.CHARGER));
    }

    @Test
    void rejectsBadLayouts() {
        assertThrows(IllegalArgumentException.class, () -> Layout.parse("..", "."));
        assertThrows(IllegalArgumentException.class, () -> Layout.parse("..."));
        assertThrows(IllegalArgumentException.class, () -> Layout.parse("R?."));
        assertThrows(IllegalArgumentException.class, () -> Layout.parse("RR."));
    }
}
