package pickpath.sim;

/** Something visible happened in the simulation; the UI turns these into effects. */
public record SimEvent(Kind kind, int x, int y, String text) {
    public enum Kind { PICK, PACK, ORDER_DONE, DROP, BUMP, FAIL, CHARGED, BATTERY_DEAD }
}
