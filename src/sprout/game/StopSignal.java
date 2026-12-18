package sprout.game;

/** Thrown into the player's thread to end a run. An Error, so catch (Exception e) can't swallow it. */
public final class StopSignal extends Error {
    public StopSignal() {
        super(null, null, false, false);
    }
}
