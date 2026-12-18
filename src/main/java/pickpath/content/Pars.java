package pickpath.content;

/** Score targets: a result at or below a par earns that medal. Lower is better. */
public record Pars(long gold, long silver, long bronze) {
    public Pars {
        if (!(gold <= silver && silver <= bronze)) throw new IllegalArgumentException("Pars must be gold <= silver <= bronze");
    }

    public Medal medalFor(long value) {
        if (value <= gold) return Medal.GOLD;
        if (value <= silver) return Medal.SILVER;
        if (value <= bronze) return Medal.BRONZE;
        return Medal.NONE;
    }
}
