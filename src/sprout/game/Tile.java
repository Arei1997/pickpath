package sprout.game;

import sprout.api.Crop;

public final class Tile {
    private Crop crop;
    private double growth;
    private boolean tilled;
    private boolean watered;

    public Crop crop() { return crop; }
    public boolean isTilled() { return tilled; }
    public boolean isWatered() { return watered; }

    public boolean isRipe() {
        return crop != null && growth >= crop.growSeconds;
    }

    public double ripeness() {
        return crop == null ? 0 : Math.min(1.0, growth / crop.growSeconds);
    }

    public double secondsUntilRipe() {
        if (crop == null) return -1;
        double left = Math.max(0, crop.growSeconds - growth);
        return watered ? left / 2 : left;
    }

    void grow(double dt) {
        if (crop != null) growth += watered ? dt * 2 : dt;
    }

    void plant(Crop c) {
        crop = c;
        growth = 0;
    }

    void clear() {
        crop = null;
        growth = 0;
        watered = false;
    }

    void setTilled(boolean v) { tilled = v; }
    void setWatered(boolean v) { watered = v; }
}
