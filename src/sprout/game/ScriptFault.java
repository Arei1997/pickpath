package sprout.game;

/** A game rule the player's program broke, such as using a locked feature. */
public final class ScriptFault extends RuntimeException {
    public ScriptFault(String message) {
        super(message);
    }
}
