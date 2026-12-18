package sprout.game;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;
import java.util.Properties;
import java.util.stream.Collectors;

/** Saves progress and the player's code under ~/.sprout-protocol (override with -Dsprout.home=...). */
public final class SaveStore {
    private final Path dir;

    public SaveStore() {
        String override = System.getProperty("sprout.home");
        dir = override != null ? Path.of(override) : Path.of(System.getProperty("user.home"), ".sprout-protocol");
    }

    private Path progressFile() { return dir.resolve("save.properties"); }
    private Path codeFile() { return dir.resolve("Bot.java"); }

    public void loadProgress(Progress progress) {
        Path file = progressFile();
        if (!Files.exists(file)) return;
        Properties p = new Properties();
        try (Reader r = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            p.load(r);
            long coins = Long.parseLong(p.getProperty("coins", "0"));
            long earned = Long.parseLong(p.getProperty("earned", "0"));
            var ids = Arrays.stream(p.getProperty("owned", "").split(","))
                    .map(String::trim).filter(s -> !s.isEmpty()).collect(Collectors.toSet());
            progress.restore(coins, earned, ids);
        } catch (IOException | NumberFormatException e) {
            System.err.println("Could not read save: " + e.getMessage());
        }
    }

    public String loadCode() {
        try {
            return Files.exists(codeFile()) ? Files.readString(codeFile(), StandardCharsets.UTF_8) : null;
        } catch (IOException e) {
            return null;
        }
    }

    public void save(Progress progress, String code) {
        try {
            Files.createDirectories(dir);
            Properties p = new Properties();
            p.setProperty("coins", Long.toString(progress.coins()));
            p.setProperty("earned", Long.toString(progress.totalEarned()));
            p.setProperty("owned", String.join(",", progress.ownedIds()));
            Path tmp = dir.resolve("save.properties.tmp");
            try (Writer w = Files.newBufferedWriter(tmp, StandardCharsets.UTF_8)) {
                p.store(w, "Sprout Protocol save");
            }
            Files.move(tmp, progressFile(), StandardCopyOption.REPLACE_EXISTING);
            if (code != null) Files.writeString(codeFile(), code, StandardCharsets.UTF_8);
        } catch (IOException e) {
            System.err.println("Could not save: " + e.getMessage());
        }
    }
}
