package pickpath.content;

import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;
import pickpath.runtime.Outcome;
import pickpath.runtime.RobotSession;
import pickpath.runtime.RunReport;
import pickpath.runtime.ScriptCompiler;
import pickpath.runtime.ScriptRunner;
import pickpath.runtime.TokenCounter;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Every challenge must be solvable, and its reference solution must earn gold on both scores. */
class LevelsTest {
    private static final ScriptCompiler COMPILER = new ScriptCompiler();

    private static final Map<String, String> SOLUTIONS = Map.of(
            "first-steps", """
                    public void run() {
                        move(EAST);
                        move(EAST);
                        move(EAST);
                        pack();
                    }
                    """,
            "long-aisle", """
                    public void run() {
                        for (int i = 0; i < 11; i++) move(EAST);
                        pack();
                    }
                    """,
            "fetch", """
                    public void run() {
                        move(WEST);
                        while (true) {
                            pick(BOLT);
                            for (int i = 0; i < 6; i++) move(EAST);
                            pack();
                            for (int i = 0; i < 6; i++) move(WEST);
                        }
                    }
                    """,
            "low-battery", """
                    public void run() {
                        move(NORTH);
                        while (true) {
                            pick(GEAR);
                            for (int i = 0; i < 8; i++) move(EAST);
                            pack();
                            if (battery() < 18) {
                                move(SOUTH);
                                while (charge());
                                move(NORTH);
                            }
                            for (int i = 0; i < 8; i++) move(WEST);
                        }
                    }
                    """,
            "go-to", """
                    void goTo(Position p) {
                        while (getX() < p.x()) move(EAST);
                        while (getX() > p.x()) move(WEST);
                        while (getY() < p.y()) move(NORTH);
                        while (getY() > p.y()) move(SOUTH);
                    }

                    public void run() {
                        while (true) {
                            for (Item item : orders().get(0).items()) {
                                goTo(shelfFor(item));
                                pick(item);
                            }
                            goTo(packingStation());
                            pack();
                        }
                    }
                    """);

    private static RunReport run(Level level, String code) {
        ScriptCompiler.Result compiled = COMPILER.compile(code);
        assertTrue(compiled.ok(), () -> level.id() + " did not compile: " + compiled.errors());
        RobotSession session = new RobotSession(level.newSimulation(), () -> 0, line -> { });
        return ScriptRunner.runBlocking(compiled.robotClass(), session);
    }

    @TestFactory
    Stream<DynamicTest> referenceSolutionsEarnGold() {
        return Levels.CHALLENGES.stream().map(level -> DynamicTest.dynamicTest(level.id(), () -> {
            String code = SOLUTIONS.get(level.id());
            RunReport report = run(level, code);
            int tokens = TokenCounter.count(code);
            String scores = level.id() + ": ticks=" + report.ticks() + " tokens=" + tokens;
            assertEquals(Outcome.GOAL_MET, report.outcome(), scores);
            assertEquals(Medal.GOLD, level.tickPars().medalFor(report.ticks()), scores);
            assertEquals(Medal.GOLD, level.tokenPars().medalFor(tokens), scores);
        }));
    }

    @Test
    void everyChallengeHasASolution() {
        assertEquals(new HashSet<>(Levels.CHALLENGES.stream().map(Level::id).toList()), SOLUTIONS.keySet());
    }

    @TestFactory
    Stream<DynamicTest> starterCodeCompilesAndNeverMeetsTheGoal() {
        return Levels.all().stream().map(level -> DynamicTest.dynamicTest(level.id(), () -> {
            RunReport report = run(level, level.starterCode());
            assertTrue(List.of(Outcome.PROGRAM_ENDED, Outcome.OUT_OF_TIME).contains(report.outcome()),
                    level.id() + " starter ended with " + report.outcome());
        }));
    }

    @Test
    void levelIdsAreUnique() {
        List<String> ids = Levels.all().stream().map(Level::id).toList();
        assertEquals(ids.size(), new HashSet<>(ids).size());
    }
}
