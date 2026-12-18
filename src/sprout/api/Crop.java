package sprout.api;

public enum Crop {
    CLOVER("Clover", 3.0, 1, false),
    TURNIP("Turnip", 8.0, 5, true),
    PEPPER("Pepper", 12.0, 4, false);

    public final String displayName;
    public final double growSeconds;
    public final int baseValue;
    public final boolean needsTilledSoil;

    Crop(String displayName, double growSeconds, int baseValue, boolean needsTilledSoil) {
        this.displayName = displayName;
        this.growSeconds = growSeconds;
        this.baseValue = baseValue;
        this.needsTilledSoil = needsTilledSoil;
    }
}
