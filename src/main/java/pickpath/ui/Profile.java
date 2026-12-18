package pickpath.ui;

import pickpath.content.Level;
import pickpath.content.Medal;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;

/**
 * The player's saved state: coins, best challenge scores, last level and code per level.
 * Stored under ~/.pickpath (override with -Dpickpath.home=... for tests). UI thread only.
 */
final class Profile {
    record Best(long ticks, long tokens) {
    }

    private final Path dir;
    private long coins;
    private String lastLevel = "";
    private final Map<String, Best> best = new HashMap<>();

    Profile() {
        String override = System.getProperty("pickpath.home");
        dir = override != null ? Path.of(override) : Path.of(System.getProperty("user.home"), ".pickpath");
        load();
    }

    long coins() { return coins; }
    void addCoins(long n) { coins += n; }
    String lastLevel() { return lastLevel; }
    void setLastLevel(String id) { lastLevel = id; }
    Best best(String levelId) { return best.get(levelId); }

    /** Keeps the lowest ticks and lowest tokens separately. Returns true if either improved. */
    boolean recordBest(String levelId, long ticks, long tokens) {
        Best old = best.get(levelId);
        Best next = old == null ? new Best(ticks, tokens) : new Best(Math.min(old.ticks, ticks), Math.min(old.tokens, tokens));
        best.put(levelId, next);
        return !next.equals(old);
    }

    Medal tickMedal(Level level) {
        Best b = best.get(level.id());
        return b == null ? Medal.NONE : level.tickPars().medalFor(b.ticks());
    }

    Medal tokenMedal(Level level) {
        Best b = best.get(level.id());
        return b == null ? Medal.NONE : level.tokenPars().medalFor(b.tokens());
    }

    String code(Level level) {
        Path file = codeFile(level.id());
        try {
            return Files.exists(file) ? Files.readString(file, StandardCharsets.UTF_8) : level.starterCode();
        } catch (IOException e) {
            return level.starterCode();
        }
    }

    void saveCode(Level level, String code) {
        try {
            Files.createDirectories(codeFile(level.id()).getParent());
            Files.writeString(codeFile(level.id()), code, StandardCharsets.UTF_8);
        } catch (IOException e) {
            System.err.println("Could not save code: " + e.getMessage());
        }
    }

    private Path codeFile(String levelId) {
        return dir.resolve("code").resolve(levelId + ".java");
    }

    private void load() {
        Path file = dir.resolve("profile.properties");
        if (!Files.exists(file)) return;
        Properties p = new Properties();
        try (Reader r = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            p.load(r);
            coins = Long.parseLong(p.getProperty("coins", "0"));
            lastLevel = p.getProperty("lastLevel", "");
            for (String key : p.stringPropertyNames()) {
                if (!key.startsWith("best.") || !key.endsWith(".ticks")) continue;
                String id = key.substring(5, key.length() - 6);
                long ticks = Long.parseLong(p.getProperty(key));
                long tokens = Long.parseLong(p.getProperty("best." + id + ".tokens", String.valueOf(Long.MAX_VALUE)));
                best.put(id, new Best(ticks, tokens));
            }
        } catch (IOException | NumberFormatException e) {
            System.err.println("Could not read profile: " + e.getMessage());
        }
    }

    void save() {
        try {
            Files.createDirectories(dir);
            Properties p = new Properties();
            p.setProperty("coins", Long.toString(coins));
            p.setProperty("lastLevel", lastLevel);
            best.forEach((id, b) -> {
                p.setProperty("best." + id + ".ticks", Long.toString(b.ticks()));
                p.setProperty("best." + id + ".tokens", Long.toString(b.tokens()));
            });
            Path tmp = dir.resolve("profile.properties.tmp");
            try (Writer w = Files.newBufferedWriter(tmp, StandardCharsets.UTF_8)) {
                p.store(w, "Pickpath profile");
            }
            Files.move(tmp, dir.resolve("profile.properties"), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            System.err.println("Could not save profile: " + e.getMessage());
        }
    }
}
