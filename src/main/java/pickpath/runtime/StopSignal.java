package pickpath.runtime;

/** Thrown into the player's thread to end a run. An Error, so catch (Exception e) can't swallow it. */
final class StopSignal extends Error {
    StopSignal() {
        super(null, null, false, false);
    }
}
