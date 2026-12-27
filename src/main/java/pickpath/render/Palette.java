package pickpath.render;

import pickpath.api.Item;

import java.awt.Color;

public final class Palette {
    private Palette() {
    }

    public static Color of(Item item) {
        if (item == null) return new Color(0x8f9bad);
        return switch (item) {
            case BOLT -> new Color(0x6fb1d6);
            case GEAR -> new Color(0xe39a4f);
            case SPRING -> new Color(0x7bd88f);
            case CHIP -> new Color(0xb48ef0);
        };
    }
}
