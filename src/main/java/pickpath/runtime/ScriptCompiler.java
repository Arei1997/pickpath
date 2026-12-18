package pickpath.runtime;

import pickpath.api.Robot;

import javax.tools.Diagnostic;
import javax.tools.DiagnosticCollector;
import javax.tools.FileObject;
import javax.tools.ForwardingJavaFileManager;
import javax.tools.JavaCompiler;
import javax.tools.JavaFileObject;
import javax.tools.SimpleJavaFileObject;
import javax.tools.StandardJavaFileManager;
import javax.tools.ToolProvider;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Compiles the editor's text in memory. The text becomes the body of
 * {@code public class PlayerRobot extends Robot}, with the API imported, and is
 * loaded in a fresh class loader so every run starts clean.
 */
public final class ScriptCompiler {
    public static final String CLASS_NAME = "PlayerRobot";
    private static final String HEADER = String.join("\n",
            "import pickpath.api.*;",
            "import static pickpath.api.Direction.*;",
            "import static pickpath.api.Item.*;",
            "import java.util.*;",
            "public class " + CLASS_NAME + " extends Robot {") + "\n";
    public static final int HEADER_LINES = 5;
    private static final String FOOTER = "\n}\n";

    public record Result(Class<? extends Robot> robotClass, List<CompileError> errors) {
        public boolean ok() {
            return robotClass != null;
        }
    }

    public Result compile(String userCode) {
        JavaCompiler javac = ToolProvider.getSystemJavaCompiler();
        if (javac == null) {
            return failure(0, "No Java compiler found. Start the game with a JDK, not just a JRE.");
        }
        DiagnosticCollector<JavaFileObject> diagnostics = new DiagnosticCollector<>();
        StandardJavaFileManager std = javac.getStandardFileManager(diagnostics, Locale.ENGLISH, StandardCharsets.UTF_8);
        try (MemoryFileManager files = new MemoryFileManager(std)) {
            List<String> options = List.of("-classpath", apiClasspath(), "-proc:none", "-g", "-nowarn");
            SourceFile source = new SourceFile(CLASS_NAME, HEADER + userCode + FOOTER);
            boolean ok = javac.getTask(null, files, diagnostics, options, null, List.of(source)).call();
            if (!ok) return new Result(null, toErrors(diagnostics, userCode));

            ClassLoader loader = new MemoryClassLoader(files.compiled(), Robot.class.getClassLoader());
            return new Result(loader.loadClass(CLASS_NAME).asSubclass(Robot.class), List.of());
        } catch (IOException | ClassNotFoundException | RuntimeException e) {
            return failure(0, "Compiler failure: " + e);
        }
    }

    private static Result failure(int line, String message) {
        return new Result(null, List.of(new CompileError(line, message)));
    }

    private static List<CompileError> toErrors(DiagnosticCollector<JavaFileObject> diagnostics, String userCode) {
        int userLines = Math.max(1, (int) userCode.lines().count());
        Set<CompileError> errors = new LinkedHashSet<>();
        for (Diagnostic<? extends JavaFileObject> d : diagnostics.getDiagnostics()) {
            if (d.getKind() != Diagnostic.Kind.ERROR) continue;
            int line = d.getLineNumber() == Diagnostic.NOPOS ? 0
                    : (int) Math.max(1, Math.min(userLines, d.getLineNumber() - HEADER_LINES));
            errors.add(new CompileError(line, friendly(d.getMessage(Locale.ENGLISH))));
        }
        if (errors.isEmpty()) errors.add(new CompileError(0, "Compilation failed."));
        return new ArrayList<>(errors);
    }

    private static String friendly(String message) {
        if (message.contains("does not override abstract method run()")) {
            return "Your code needs a  public void run() { ... }  method. That's where the robot starts.";
        }
        if (message.contains("reached end of file while parsing")) {
            return "Missing a closing }  (check your braces).";
        }
        return message.replaceAll("\\s*\\R\\s*", " | ").trim();
    }

    private static String apiClasspath() {
        try {
            return Path.of(Robot.class.getProtectionDomain().getCodeSource().getLocation().toURI()).toString();
        } catch (Exception e) {
            return System.getProperty("java.class.path");
        }
    }

    private static final class SourceFile extends SimpleJavaFileObject {
        private final String code;

        SourceFile(String name, String code) {
            super(URI.create("string:///" + name + Kind.SOURCE.extension), Kind.SOURCE);
            this.code = code;
        }

        @Override
        public CharSequence getCharContent(boolean ignoreEncodingErrors) {
            return code;
        }
    }

    private static final class ClassFile extends SimpleJavaFileObject {
        private final ByteArrayOutputStream data = new ByteArrayOutputStream();

        ClassFile(String name) {
            super(URI.create("mem:///" + name.replace('.', '/') + Kind.CLASS.extension), Kind.CLASS);
        }

        @Override
        public OutputStream openOutputStream() {
            return data;
        }

        byte[] bytes() {
            return data.toByteArray();
        }
    }

    private static final class MemoryFileManager extends ForwardingJavaFileManager<StandardJavaFileManager> {
        private final Map<String, ClassFile> output = new HashMap<>();

        MemoryFileManager(StandardJavaFileManager delegate) {
            super(delegate);
        }

        @Override
        public JavaFileObject getJavaFileForOutput(Location location, String className,
                                                   JavaFileObject.Kind kind, FileObject sibling) {
            ClassFile file = new ClassFile(className);
            output.put(className, file);
            return file;
        }

        Map<String, byte[]> compiled() {
            Map<String, byte[]> result = new HashMap<>();
            output.forEach((name, file) -> result.put(name, file.bytes()));
            return result;
        }
    }

    private static final class MemoryClassLoader extends ClassLoader {
        private final Map<String, byte[]> classes;

        MemoryClassLoader(Map<String, byte[]> classes, ClassLoader parent) {
            super(parent);
            this.classes = classes;
        }

        @Override
        protected Class<?> findClass(String name) throws ClassNotFoundException {
            byte[] bytes = classes.get(name);
            if (bytes == null) throw new ClassNotFoundException(name);
            return defineClass(name, bytes, 0, bytes.length);
        }
    }
}
