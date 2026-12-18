package pickpath.ui;

import pickpath.content.Level;
import pickpath.content.Levels;
import pickpath.content.Medal;
import pickpath.runtime.RobotSession;
import pickpath.runtime.RunReport;
import pickpath.runtime.ScriptRunner;
import pickpath.runtime.TokenCounter;
import pickpath.sim.Simulation;

import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSplitPane;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.event.ActionEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.ByteArrayOutputStream;
import java.io.OutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class MainWindow {
    private static final NumberFormat NUM = NumberFormat.getIntegerInstance(Locale.UK);
    private static final String[] TAB_NAMES = {"Code", "Levels", "Reference"};
    private static final String[] SPEED_NAMES = {"Slow", "Normal", "Fast", "Max"};
    private static final long[] SPEED_DELAYS = {250, 100, 25, 0};

    private final JFrame frame = new JFrame("Pickpath");
    private final Profile profile = new Profile();
    private final ConsolePanel console = new ConsolePanel();
    private final CodeEditor editor = new CodeEditor();
    private final WarehousePanel view = new WarehousePanel();
    private final ScriptRunner runner;
    private final LevelsPanel levels;

    private final JLabel coinsLabel = new JLabel();
    private final JLabel statusLabel = new JLabel();
    private final FlatButton runButton = new FlatButton("Run", Theme.ACCENT, Theme.ACCENT_INK).withIcon(FlatButton.Icon.PLAY);
    private final FlatButton stopButton = new FlatButton("Stop", Theme.DANGER, Theme.ACCENT_INK).withIcon(FlatButton.Icon.STOP);
    private final FlatButton resetButton = new FlatButton("Reset", Theme.PANEL_2, Theme.TEXT);
    private final FlatButton speedButton = new FlatButton("", Theme.PANEL_2, Theme.TEXT);
    private final List<JLabel> tabs = new ArrayList<>();
    private final CardLayout cards = new CardLayout();
    private final JPanel cardPanel = new JPanel(cards);
    private JSplitPane mainSplit;

    private Level level;
    private Simulation liveSim;
    private boolean liveSandboxRun;
    private volatile int speed = 1;
    private ScriptRunner.State seenState;
    private long seenCoins = -1;
    private long lastFrame = System.nanoTime();
    private long lastSave = System.nanoTime();

    public MainWindow() {
        level = Levels.byId(profile.lastLevel());
        runner = new ScriptRunner(console::log,
                errors -> SwingUtilities.invokeLater(() -> editor.markErrors(errors)));
        levels = new LevelsPanel(profile, () -> level, this::switchLevel);
        teeSystemOut();

        frame.setContentPane(buildLayout());
        frame.setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        frame.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                runner.stop();
                commitSandboxEarnings();
                saveAll();
                frame.dispose();
                System.exit(0);
            }
        });
        frame.setMinimumSize(new Dimension(1100, 680));
        frame.setSize(1400, 860);
        frame.setLocationRelativeTo(null);
        installKeys();

        loadLevel(level);
        console.log("Welcome to Pickpath. New here? Open the Levels tab and start with \"1. First steps\".");
        new Timer(16, e -> frameTick()).start();
    }

    public static void installTheme() {
        Theme.install();
    }

    public void show() {
        frame.setVisible(true);
        frame.validate();
        if (mainSplit.getHeight() > 400) mainSplit.setDividerLocation(mainSplit.getHeight() - 170);
        editor.requestFocus();
    }

    public JFrame frame() {
        return frame;
    }

    public void selectTab(int index) {
        cards.show(cardPanel, TAB_NAMES[index]);
        for (int i = 0; i < tabs.size(); i++) {
            boolean sel = i == index;
            JLabel tab = tabs.get(i);
            tab.setForeground(sel ? Theme.TEXT : Theme.MUTED);
            tab.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 2, 0, sel ? Theme.ACCENT : Theme.PANEL),
                    BorderFactory.createEmptyBorder(11, 12, 9, 12)));
        }
        if (index == 0) editor.requestFocus();
    }

    // ---- running ---------------------------------------------------------

    public void run() {
        if (runner.state() != ScriptRunner.State.IDLE) return;
        commitSandboxEarnings();
        String code = editor.getText();
        profile.saveCode(level, code);
        Level runLevel = level;
        int tokens = TokenCounter.count(code);
        Simulation sim = runLevel.newSimulation();
        RobotSession session = new RobotSession(sim, () -> SPEED_DELAYS[speed], console::log);
        view.show(runLevel, sim);
        liveSim = sim;
        liveSandboxRun = runLevel.isSandbox();
        runner.start(code, session, report -> SwingUtilities.invokeLater(() -> finished(runLevel, sim, report, tokens)));
    }

    public void stop() {
        runner.stop();
    }

    private void reset() {
        if (runner.state() != ScriptRunner.State.IDLE) return;
        commitSandboxEarnings();
        view.show(level, level.newSimulation());
    }

    private void finished(Level runLevel, Simulation sim, RunReport report, int tokens) {
        if (sim == liveSim) commitSandboxEarnings();
        if (runLevel.isSandbox()) {
            switch (report.outcome()) {
                case ERROR -> console.log("[error] " + report.message());
                case COMPILE_ERROR -> { }
                default -> console.log("> " + describeEnd(report) + " Earned " + report.earned()
                        + " coins in " + report.ticks() + " ticks.");
            }
            return;
        }
        if (runLevel != level) return;
        switch (report.outcome()) {
            case GOAL_MET -> challengeComplete(runLevel, report, tokens);
            case OUT_OF_TIME -> fail("Out of time", "The run hit the " + report.ticks() + "-tick limit. Is the robot stuck in a loop?");
            case PROGRAM_ENDED -> fail("Not finished yet", "Your program ended after " + report.completed()
                    + " of the orders. Keep going!");
            case ERROR -> {
                console.log("[error] " + report.message());
                fail("Your program crashed", report.message());
            }
            case STOPPED -> console.log("> Stopped.");
            case COMPILE_ERROR -> fail("It didn't compile", "Check the red lines in the editor and the console.");
        }
    }

    private static String describeEnd(RunReport r) {
        return switch (r.outcome()) {
            case STOPPED -> "Stopped.";
            case PROGRAM_ENDED -> "Program finished.";
            default -> "Run ended.";
        };
    }

    private void challengeComplete(Level l, RunReport report, int tokens) {
        Medal speedMedal = l.tickPars().medalFor(report.ticks());
        Medal sizeMedal = l.tokenPars().medalFor(tokens);
        boolean improved = profile.recordBest(l.id(), report.ticks(), tokens);
        profile.save();
        levels.refresh();
        String detail = "Speed: " + report.ticks() + " ticks (" + speedMedal.label() + ")   \u00b7   Size: "
                + tokens + " tokens (" + sizeMedal.label() + ")";
        console.log("> Challenge complete! " + detail + (improved ? "  New best!" : ""));
        console.log("  Gold targets: " + l.tickPars().gold() + " ticks, " + l.tokenPars().gold() + " tokens.");
        view.setBanner(new WarehousePanel.Banner("Challenge complete!", detail, Theme.GOLD));
    }

    private void fail(String title, String detail) {
        console.log("> " + title + ". " + detail);
        view.setBanner(new WarehousePanel.Banner(title, detail, Theme.DANGER));
    }

    /** Sandbox runs pay out whatever the live simulation has earned so far, exactly once. */
    private void commitSandboxEarnings() {
        if (!liveSandboxRun || liveSim == null) return;
        long earned;
        synchronized (liveSim) {
            earned = liveSim.earned();
        }
        profile.addCoins(earned);
        liveSandboxRun = false;
        profile.save();
    }

    private long displayedCoins() {
        long coins = profile.coins();
        if (liveSandboxRun && liveSim != null) {
            synchronized (liveSim) {
                coins += liveSim.earned();
            }
        }
        return coins;
    }

    // ---- levels ----------------------------------------------------------

    private void switchLevel(Level next) {
        if (next == level) return;
        runner.stop();
        commitSandboxEarnings();
        profile.saveCode(level, editor.getText());
        loadLevel(next);
        selectTab(0);
    }

    private void loadLevel(Level next) {
        level = next;
        profile.setLastLevel(next.id());
        profile.save();
        editor.setText(profile.code(next));
        liveSim = null;
        view.show(next, next.newSimulation());
        levels.refresh();
        console.log("");
        console.log("== " + next.title() + " ==");
        console.log(next.lesson());
        if (!next.isSandbox()) {
            console.log("Gold: " + next.tickPars().gold() + " ticks, " + next.tokenPars().gold() + " tokens.");
        }
    }

    private void saveAll() {
        profile.saveCode(level, editor.getText());
        profile.save();
    }

    // ---- layout ----------------------------------------------------------

    private JComponent buildLayout() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(Theme.BG);
        root.add(header(), BorderLayout.NORTH);

        JPanel right = new JPanel(new BorderLayout());
        right.setBackground(Theme.PANEL);
        right.add(tabBar(), BorderLayout.NORTH);
        cardPanel.setBackground(Theme.PANEL);
        cardPanel.add(codeTab(), TAB_NAMES[0]);
        cardPanel.add(Theme.scroll(levels, Theme.PANEL), TAB_NAMES[1]);
        cardPanel.add(Theme.scroll(new ReferencePanel(), Theme.PANEL), TAB_NAMES[2]);
        right.add(cardPanel, BorderLayout.CENTER);
        right.setMinimumSize(new Dimension(460, 200));
        view.setMinimumSize(new Dimension(360, 200));

        JSplitPane top = Theme.split(JSplitPane.HORIZONTAL_SPLIT, view, right, 0.55);
        top.setDividerLocation(760);
        console.setPreferredSize(new Dimension(100, 160));
        console.setMinimumSize(new Dimension(100, 60));
        mainSplit = Theme.split(JSplitPane.VERTICAL_SPLIT, top, console, 1.0);
        root.add(mainSplit, BorderLayout.CENTER);
        selectTab(0);
        return root;
    }

    private JComponent header() {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setBackground(Theme.BG);
        bar.setBorder(BorderFactory.createEmptyBorder(12, 18, 10, 18));

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        left.setOpaque(false);
        JLabel title = new JLabel("PICKPATH");
        title.setFont(Theme.TITLE);
        title.setForeground(Theme.ACCENT);
        JLabel sub = new JLabel("   program the warehouse robot in Java");
        sub.setFont(Theme.UI);
        sub.setForeground(Theme.MUTED);
        left.add(title);
        left.add(sub);
        bar.add(left, BorderLayout.WEST);

        JPanel rightSide = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        rightSide.setOpaque(false);
        statusLabel.setFont(Theme.UI);
        coinsLabel.setFont(Theme.TITLE);
        coinsLabel.setForeground(Theme.GOLD);
        coinsLabel.setToolTipText("Coins earned in the sandbox");
        rightSide.add(statusLabel);
        rightSide.add(Box.createHorizontalStrut(28));
        rightSide.add(coinsLabel);
        bar.add(rightSide, BorderLayout.EAST);
        return bar;
    }

    private JComponent tabBar() {
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        bar.setBackground(Theme.PANEL);
        bar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDER),
                BorderFactory.createEmptyBorder(0, 8, 0, 8)));
        for (int i = 0; i < TAB_NAMES.length; i++) {
            int index = i;
            JLabel tab = new JLabel(TAB_NAMES[i]);
            tab.setFont(Theme.UI_BOLD);
            tab.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            tab.addMouseListener(new MouseAdapter() {
                @Override
                public void mousePressed(MouseEvent e) {
                    selectTab(index);
                }
            });
            tabs.add(tab);
            bar.add(tab);
        }
        return bar;
    }

    private JComponent codeTab() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(Theme.PANEL);
        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 8));
        toolbar.setBackground(Theme.PANEL);
        runButton.addActionListener(e -> run());
        stopButton.addActionListener(e -> stop());
        resetButton.addActionListener(e -> reset());
        resetButton.setToolTipText("Put the warehouse back to its starting state");
        speedButton.addActionListener(e -> {
            speed = (speed + 1) % SPEED_NAMES.length;
            updateSpeedLabel();
        });
        speedButton.setToolTipText("Playback speed. Doesn't change the tick count or your score.");
        updateSpeedLabel();
        toolbar.add(runButton);
        toolbar.add(stopButton);
        toolbar.add(resetButton);
        toolbar.add(speedButton);
        JLabel hint = new JLabel("  Ctrl+Enter run \u00b7 Esc stop");
        hint.setFont(Theme.UI_SMALL);
        hint.setForeground(Theme.FAINT);
        toolbar.add(hint);
        panel.add(toolbar, BorderLayout.NORTH);
        panel.add(editor, BorderLayout.CENTER);
        return panel;
    }

    private void updateSpeedLabel() {
        speedButton.setText("Speed: " + SPEED_NAMES[speed]);
        speedButton.revalidate();
    }

    private void installKeys() {
        editor.bind(KeyStroke.getKeyStroke("control ENTER"), this::run);
        editor.bind(KeyStroke.getKeyStroke("control S"), () -> {
            saveAll();
            console.log("> Saved.");
        });
        JComponent root = frame.getRootPane();
        bindGlobal(root, "control ENTER", this::run);
        bindGlobal(root, "F5", this::run);
        bindGlobal(root, "ESCAPE", this::stop);
    }

    private static void bindGlobal(JComponent root, String key, Runnable r) {
        root.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(key), key);
        root.getActionMap().put(key, new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                r.run();
            }
        });
    }

    // ---- frame loop --------------------------------------------------------

    private void frameTick() {
        long now = System.nanoTime();
        double dt = Math.min(0.25, (now - lastFrame) / 1e9);
        lastFrame = now;
        view.tick(dt);
        console.drain();

        long coins = displayedCoins();
        if (coins != seenCoins) {
            seenCoins = coins;
            coinsLabel.setText("\u25CF " + NUM.format(coins));
        }

        ScriptRunner.State s = runner.state();
        if (s != seenState) {
            seenState = s;
            runButton.setEnabled(s == ScriptRunner.State.IDLE);
            resetButton.setEnabled(s == ScriptRunner.State.IDLE);
            stopButton.setEnabled(s != ScriptRunner.State.IDLE);
            statusLabel.setText(switch (s) {
                case IDLE -> "idle";
                case COMPILING -> "compiling\u2026";
                case RUNNING -> "\u25CF running";
            });
            statusLabel.setForeground(switch (s) {
                case IDLE -> Theme.MUTED;
                case COMPILING -> Theme.GOLD;
                case RUNNING -> Theme.GREEN;
            });
        }

        if (now - lastSave > 30_000_000_000L) {
            lastSave = now;
            saveAll();
        }
    }

    /** Sends System.out from the player's code to the in-game console as well. */
    private void teeSystemOut() {
        PrintStream original = System.out;
        OutputStream sink = new OutputStream() {
            private final ByteArrayOutputStream line = new ByteArrayOutputStream();

            @Override
            public synchronized void write(int b) {
                original.write(b);
                if (b == '\n') {
                    console.log(line.toString(StandardCharsets.UTF_8).replace("\r", ""));
                    line.reset();
                } else {
                    line.write(b);
                }
            }
        };
        System.setOut(new PrintStream(sink, true, StandardCharsets.UTF_8));
    }
}
