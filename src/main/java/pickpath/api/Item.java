package pickpath.api;

public enum Item {
    BOLT("Bolt"), GEAR("Gear"), SPRING("Spring"), CHIP("Chip");

    public final String displayName;

    Item(String displayName) {
        this.displayName = displayName;
    }
}
