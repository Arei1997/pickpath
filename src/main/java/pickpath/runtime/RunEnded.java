package pickpath.runtime;

/** Thrown into the player's thread when the level decides the run is over. */
final class RunEnded extends Error {
    private final Outcome outcome;

    RunEnded(Outcome outcome) {
        super(null, null, false, false);
        this.outcome = outcome;
    }

    Outcome outcome() {
        return outcome;
    }
}
