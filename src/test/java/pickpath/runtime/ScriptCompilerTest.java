package pickpath.runtime;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ScriptCompilerTest {
    private final ScriptCompiler compiler = new ScriptCompiler();

    @Test
    void compilesAValidProgram() {
        assertTrue(compiler.compile("public void run() { move(EAST); pick(BOLT); }").ok());
    }

    @Test
    void reportsErrorsOnTheEditorLine() {
        ScriptCompiler.Result r = compiler.compile("public void run() {\n  int x = \"no\";\n}\n");
        assertFalse(r.ok());
        assertEquals(2, r.errors().get(0).line());
    }

    @Test
    void explainsAMissingRunMethod() {
        ScriptCompiler.Result r = compiler.compile("void helper() {}\n");
        assertTrue(r.errors().get(0).message().contains("public void run()"));
    }
}
