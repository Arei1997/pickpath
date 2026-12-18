package sprout.runtime;

import sprout.api.Bot;
import sprout.game.GameSession;
import sprout.game.ScriptFault;
import sprout.game.StopSignal;

import java.lang.reflect.InvocationTargetException;
import java.util.List;
import java.util.function.Consumer;

public final class ScriptRunner {
    public enum State { IDLE, COMPILING, RUNNING }

    private final GameSession session;
    private final Consumer<String> log;
    private final Consumer<List<CompileError>> errorSink;
    private final ScriptCompiler compiler = new ScriptCompiler();

    private Thread current;
    private volatile State state = State.IDLE;

    public ScriptRunner(GameSession session, Consumer<String> log, Consumer<List<CompileError>> errorSink) {
        this.session = session;
        this.log = log;
        this.errorSink = errorSink;
    }

    public State state() {
        return state;
    }

    public synchronized void start(String code) {
        if (state != State.IDLE) return;
        state = State.COMPILING;
        Thread t = new Thread(() -> execute(code), "player-bot");
        t.setDaemon(true);
        current = t;
        session.bindTo(t);
        t.start();
    }

    public void stop() {
        Thread t;
        synchronized (this) {
            t = current;
            if (t == null) return;
            session.unbind();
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
                    state = State.IDLE;
                }
            }
            log.accept("[warning] Your program didn't stop. It's stuck in a loop that never calls the bot,"
                    + " so it keeps using CPU until you restart the game.");
        }, "stop-watchdog");
        watchdog.setDaemon(true);
        watchdog.start();
    }

    private void execute(String code) {
        try {
            log.accept("> Compiling...");
            ScriptCompiler.Result result = compiler.compile(code);
            errorSink.accept(result.errors());
            if (!result.ok()) {
                for (CompileError e : result.errors()) {
                    log.accept(e.line() > 0 ? "[error] line " + e.line() + ": " + e.message() : "[error] " + e.message());
                }
                return;
            }
            Bot bot = result.botClass().getDeclaredConstructor().newInstance();
            bot.attach(session);
            state = State.RUNNING;
            log.accept("> Running");
            bot.run();
            log.accept("> Program finished.");
        } catch (StopSignal s) {
            log.accept("> Stopped.");
        } catch (InvocationTargetException e) {
            report(e.getCause());
        } catch (Throwable t) {
            if (t.getCause() instanceof StopSignal) log.accept("> Stopped.");
            else report(t);
        } finally {
            synchronized (this) {
                if (current == Thread.currentThread()) {
                    current = null;
                    state = State.IDLE;
                    session.unbind();
                }
            }
        }
    }

    private void report(Throwable t) {
        if (t instanceof StopSignal) {
            log.accept("> Stopped.");
            return;
        }
        String what = t instanceof ScriptFault ? t.getMessage()
                : t.getClass().getSimpleName() + (t.getMessage() != null ? ": " + t.getMessage() : "");
        int line = userLine(t);
        log.accept("[error] " + what + (line > 0 ? "  (line " + line + ")" : ""));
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
