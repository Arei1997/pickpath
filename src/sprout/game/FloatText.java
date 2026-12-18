package sprout.game;

public record FloatText(int x, int y, String text, boolean good, long bornNanos) {
    public static final double LIFETIME = 0.9;

    FloatText(int x, int y, String text, boolean good) {
        this(x, y, text, good, System.nanoTime());
    }

    public double age() {
        return (System.nanoTime() - bornNanos) / 1e9;
    }
}
