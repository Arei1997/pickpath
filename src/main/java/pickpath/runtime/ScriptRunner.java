package pickpath.runtime;

import pickpath.api.Robot;

import java.lang.reflect.InvocationTargetException;
import java.util.List;
import java.util.function.Consumer;

/** Compiles and runs the player's program on its own daemon thread, one run at a time. */
public final class ScriptRunner {
    public enum State { IDLE, COMPILING, RUNNING }

    private final Consumer<String> log;
    private final Consumer<List<CompileError>> errorSink;
    private final ScriptCompiler compiler = new ScriptCompiler();

    private Thread current;
    private RobotSession currentSession;
    private volatile State state = State.IDLE;

    public ScriptRunner(Consumer<String> log, Consumer<List<CompileError>> errorSink) {
        this.log = log;
        this.errorSink = errorSink;
    }

    public State state() {
        return state;
    }

    public synchronized boolean start(String code, RobotSession session, Consumer<RunReport> onFinish) {
        if (state != State.IDLE) return false;
        state = State.COMPILING;
        Thread t = new Thread(() -> execute(code, session, onFinish), "player-robot");
        t.setDaemon(true);
        current = t;
        currentSession = session;
        session.bindTo(t);
        t.start();
        return true;
    }

    public void stop() {
        Thread t;
        synchronized (this) {
            t = current;
            if (t == null) return;
            currentSession.unbind();
            t.interrupt();
        }
        Thread watchdog = new Thread(() -> {
            try {
                t.join(800);
            } catch (InterruptedException ignored) {
                return;
            }
            if (!t.isAlive()) return;
            synchronized (this) {
                if (current == t) {
                    current = null;
                    currentSession = null;
                    state = State.IDLE;
                }
            }
            log.accept("[warning] Your program didn't stop. It's stuck in a loop that never calls the robot,"
                    + " so it keeps using CPU until you restart the game.");
        }, "stop-watchdog");
        watchdog.setDaemon(true);
        watchdog.start();
    }

    private void execute(String code, RobotSession session, Consumer<RunReport> onFinish) {
        RunReport report = null;
        try {
            log.accept("> Compiling...");
            ScriptCompiler.Result result = compiler.compile(code);
            errorSink.accept(result.errors());
            if (!result.ok()) {
                for (CompileError e : result.errors()) {
                    log.accept(e.line() > 0 ? "[error] line " + e.line() + ": " + e.message() : "[error] " + e.message());
                }
                report = session.report(Outcome.COMPILE_ERROR, null);
                return;
            }
            state = State.RUNNING;
            log.accept("> Running");
            report = runCompiled(result.robotClass(), session);
        } finally {
            boolean mine;
            synchronized (this) {
                mine = current == Thread.currentThread();
                if (mine) {
                    current = null;
                    currentSession = null;
                    state = State.IDLE;
                    session.unbind();
                }
            }
            if (mine && report != null) onFinish.accept(report);
        }
    }

    /** Runs an already compiled program on the calling thread until it ends. */
    public static RunReport runBlocking(Class<? extends Robot> robotClass, RobotSession session) {
        session.bindTo(Thread.currentThread());
        try {
            return runCompiled(robotClass, session);
        } finally {
            session.unbind();
        }
    }

    private static RunReport runCompiled(Class<? extends Robot> robotClass, RobotSession session) {
        try {
            Robot robot = robotClass.getDeclaredConstructor().newInstance();
            robot.attach(session);
            robot.run();
            return session.report(Outcome.PROGRAM_ENDED, null);
        } catch (InvocationTargetException e) {
            return classify(e.getCause(), session);
        } catch (Throwable t) {
            return classify(t, session);
        }
    }

    private static RunReport classify(Throwable t, RobotSession session) {
        if (t instanceof RunEnded ended) return session.report(ended.outcome(), null);
        if (t instanceof StopSignal) return session.report(Outcome.STOPPED, null);
        String what = t.getClass().getSimpleName() + (t.getMessage() != null ? ": " + t.getMessage() : "");
        int line = userLine(t);
        return session.report(Outcome.ERROR, what + (line > 0 ? "  (line " + line + ")" : ""));
    }

    private static int userLine(Throwable t) {
        for (StackTraceElement e : t.getStackTrace()) {
            if (e.getClassName().startsWith(ScriptCompiler.CLASS_NAME) && e.getLineNumber() > 0) {
                return e.getLineNumber() - ScriptCompiler.HEADER_LINES;
            }
        }
        return 0;
    }
}
