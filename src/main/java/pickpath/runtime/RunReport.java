package pickpath.runtime;

/** How a run ended. {@code message} explains an error, otherwise it is null. */
public record RunReport(Outcome outcome, long ticks, int completed, long earned, String message) {
}
