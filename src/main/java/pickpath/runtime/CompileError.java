package pickpath.runtime;

/** A compiler error, with the line number counted in the player's editor. */
public record CompileError(int line, String message) {
}
