package pickpath;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** The simulation must stay headless and independent of the UI so it can be tested and scored. */
class ArchitectureTest {
    private static final Path MAIN = Path.of("src/main/java/pickpath");

    @Test
    void coreLayersDoNotDependOnTheUi() throws IOException {
        List<String> violations;
        try (Stream<Path> files = Stream.of("api", "sim", "content", "runtime")
                .map(MAIN::resolve)
                .flatMap(ArchitectureTest::walk)) {
            violations = files.filter(f -> f.toString().endsWith(".java"))
                    .flatMap(f -> lines(f).stream()
                            .filter(l -> l.startsWith("import "))
                            .filter(l -> l.contains("javax.swing") || l.contains("java.awt")
                                    || l.contains("pickpath.ui") || l.contains("pickpath.render"))
                            .map(l -> f.getFileName() + ": " + l))
                    .toList();
        }
        assertEquals(List.of(), violations);
    }

    private static Stream<Path> walk(Path dir) {
        try {
            return Files.walk(dir);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    private static List<String> lines(Path file) {
        try {
            return Files.readAllLines(file);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }
}
