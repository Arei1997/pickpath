package pickpath.content;

public enum Medal {
    NONE, BRONZE, SILVER, GOLD;

    public String label() {
        return this == NONE ? "-" : name().charAt(0) + name().substring(1).toLowerCase();
    }
}
