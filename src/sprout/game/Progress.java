package sprout.game;

import sprout.api.Crop;

import java.util.Collection;
import java.util.HashSet;
import java.util.Set;

/** Coins and purchased upgrades. Read from the bot thread and the UI thread. */
public final class Progress {
    private long coins;
    private long totalEarned;
    private final Set<String> owned = new HashSet<>();
    private volatile long version;

    public synchronized long coins() { return coins; }
    public synchronized long totalEarned() { return totalEarned; }
    public synchronized boolean owns(String id) { return owned.contains(id); }
    public synchronized Set<String> ownedIds() { return Set.copyOf(owned); }
    public long version() { return version; }

    public synchronized void addCoins(long n) {
        coins += n;
        totalEarned += n;
        version++;
    }

    public synchronized boolean requirementsMet(Upgrade u) {
        return u.requires() == null || owned.contains(u.requires());
    }

    public synchronized boolean canBuy(Upgrade u) {
        return !owned.contains(u.id()) && requirementsMet(u) && coins >= u.cost();
    }

    public synchronized boolean buy(Upgrade u) {
        if (!canBuy(u)) return false;
        coins -= u.cost();
        owned.add(u.id());
        version++;
        return true;
    }

    public synchronized int fieldSize() {
        if (owned.contains("field8")) return 8;
        if (owned.contains("field6")) return 6;
        if (owned.contains("field5")) return 5;
        if (owned.contains("field4")) return 4;
        return 3;
    }

    public synchronized long actionDelayMs() {
        if (owned.contains("motor3")) return 15;
        if (owned.contains("motor2")) return 45;
        if (owned.contains("motor1")) return 90;
        return 150;
    }

    public synchronized boolean hasCrop(Crop c) {
        return switch (c) {
            case CLOVER -> true;
            case TURNIP -> owned.contains("turnip");
            case PEPPER -> owned.contains("pepper");
        };
    }

    public synchronized boolean canWater() {
        return owned.contains("water");
    }

    synchronized void restore(long coins, long totalEarned, Collection<String> ids) {
        this.coins = coins;
        this.totalEarned = totalEarned;
        owned.clear();
        owned.addAll(ids);
        version++;
    }
}
