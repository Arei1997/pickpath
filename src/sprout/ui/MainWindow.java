package sprout.ui;

import sprout.game.GameSession;
import sprout.game.Progress;
import sprout.game.SaveStore;
import sprout.game.Shop;
import sprout.game.Upgrade;
import sprout.game.World;
import sprout.runtime.ScriptRunner;

import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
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

    static final String STARTER_CODE = """
            // Welcome to Sprout Protocol!
            // This is the body of a Java class. Press Run (Ctrl+Enter) and the bot
            // calls run(). Add your own fields and methods next to it.
            // Open the Reference tab to see everything the bot can do.
            //
            // Right now the bot only tends the tile it's standing on.
            // Your first job: get it to farm the whole field.

            public void run() {
                while (true) {
                    if (canHarvest()) {
                        harvest();
                    }
                    if (cropHere() == null) {
                        plant(CLOVER);
                    }
                    idle();
                }
            }
            """;

    private final JFrame frame = new JFrame("Sprout Protocol");
    private final SaveStore store = new SaveStore();
    private final Progress progress = new Progress();
    private final World world;
    private final ConsolePanel console = new ConsolePanel();
    private final CodeEditor editor = new CodeEditor();
    private final FarmPanel farm;
    private final ShopPanel shop;
    private final ReferencePanel reference;
    private final ScriptRunner runner;

    private final JLabel coinsLabel = new JLabel();
    private final JLabel statusLabel = new JLabel();
    private final FlatButton runButton = new FlatButton("Run", Theme.ACCENT, Theme.ACCENT_INK).withIcon(FlatButton.Icon.PLAY);
    private final FlatButton stopButton = new FlatButton("Stop", Theme.DANGER, Theme.ACCENT_INK).withIcon(FlatButton.Icon.STOP);
    private JSplitPane mainSplit;
    private final List<JLabel> tabs = new ArrayList<>();
    private final CardLayout cards = new CardLayout();
    private final JPanel cardPanel = new JPanel(cards);
    private int selectedTab;

    private long seenVersion = -1;
    private ScriptRunner.State seenState;
    private long lastFrame = System.nanoTime();
    private long lastSave = System.nanoTime();

    public MainWindow() {
        store.loadProgress(progress);
        world = new World(progress.fieldSize());
        GameSession session = new GameSession(world, progress, console::log);
        runner = new ScriptRunner(session, console::log,
                errors -> SwingUtilities.invokeLater(() -> editor.markErrors(errors)));
        farm = new FarmPanel(world, progress);
        shop = new ShopPanel(progress, this::buy);
        reference = new ReferencePanel(progress);

        String code = store.loadCode();
        editor.setText(code != null ? code : STARTER_CODE);
        teeSystemOut();

        frame.setContentPane(buildLayout());
        frame.setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        frame.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                runner.stop();
                store.save(progress, editor.getText());
                frame.dispose();
                System.exit(0);
            }
        });
        frame.setMinimumSize(new Dimension(1000, 640));
        frame.setSize(1320, 820);
        frame.setLocationRelativeTo(null);

        installKeys();
        console.log("Welcome to Sprout Protocol. Press Run to start your bot.");
        new Timer(16, e -> frameTick()).start();
    }

    public static void installTheme() {
        Theme.install();
    }

    public void show() {
        frame.setVisible(true);
        frame.validate();
        if (mainSplit.getHeight() > 400) mainSplit.setDividerLocation(mainSplit.getHeight() - 180);
        editor.requestFocus();
    }

    public JFrame frame() {
        return frame;
    }

    public void run() {
        if (runner.state() != ScriptRunner.State.IDLE) return;
        store.save(progress, editor.getText());
        runner.start(editor.getText());
    }

    public void stop() {
        runner.stop();
    }

    private JComponent buildLayout() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(Theme.BG);
        root.add(header(), BorderLayout.NORTH);

        JPanel right = new JPanel(new BorderLayout());
        right.setBackground(Theme.PANEL);
        right.add(tabBar(), BorderLayout.NORTH);
        cardPanel.setBackground(Theme.PANEL);
        cardPanel.add(codeTab(), "Code");
        cardPanel.add(Theme.scroll(shop, Theme.PANEL), "Shop");
        cardPanel.add(Theme.scroll(reference, Theme.PANEL), "Reference");
        right.add(cardPanel, BorderLayout.CENTER);
        right.setMinimumSize(new Dimension(420, 200));
        farm.setMinimumSize(new Dimension(300, 200));

        JSplitPane top = Theme.split(JSplitPane.HORIZONTAL_SPLIT, farm, right, 0.45);
        top.setDividerLocation(560);
        console.setPreferredSize(new Dimension(100, 170));
        console.setMinimumSize(new Dimension(100, 60));
        mainSplit = Theme.split(JSplitPane.VERTICAL_SPLIT, top, console, 1.0);
        root.add(mainSplit, BorderLayout.CENTER);
        return root;
    }

    private JComponent header() {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setBackground(Theme.BG);
        bar.setBorder(BorderFactory.createEmptyBorder(12, 18, 10, 18));

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        left.setOpaque(false);
        JLabel title = new JLabel("SPROUT PROTOCOL");
        title.setFont(Theme.TITLE);
        title.setForeground(Theme.ACCENT);
        JLabel sub = new JLabel("   program the greenhouse bot in Java");
        sub.setFont(Theme.UI);
        sub.setForeground(Theme.MUTED);
        left.add(title);
        left.add(sub);
        bar.add(left, BorderLayout.WEST);

        JPanel rightSide = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        rightSide.setOpaque(false);
        statusLabel.setFont(Theme.UI);
        statusLabel.setForeground(Theme.MUTED);
        coinsLabel.setFont(Theme.TITLE);
        coinsLabel.setForeground(Theme.GOLD);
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
        String[] names = {"Code", "Shop", "Reference"};
        for (int i = 0; i < names.length; i++) {
            int index = i;
            JLabel tab = new JLabel(names[i]);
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
        selectTab(0);
        return bar;
    }

    public void selectTab(int index) {
        selectedTab = index;
        String[] names = {"Code", "Shop", "Reference"};
        cards.show(cardPanel, names[index]);
        updateTabStyles();
        if (index == 0) editor.requestFocus();
    }

    private void updateTabStyles() {
        for (int i = 0; i < tabs.size(); i++) {
            JLabel tab = tabs.get(i);
            boolean sel = i == selectedTab;
            tab.setForeground(sel ? Theme.TEXT : Theme.MUTED);
            tab.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 2, 0, sel ? Theme.ACCENT : Theme.PANEL),
                    BorderFactory.createEmptyBorder(11, 12, 9, 12)));
        }
        boolean affordable = shop.anythingAffordable();
        tabs.get(1).setText(affordable ? "Shop \u2022" : "Shop");
        if (selectedTab != 1 && affordable) tabs.get(1).setForeground(Theme.GOLD);
    }

    private JComponent codeTab() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(Theme.PANEL);
        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 8));
        toolbar.setBackground(Theme.PANEL);
        runButton.addActionListener(e -> run());
        stopButton.addActionListener(e -> stop());
        JLabel hint = new JLabel("  Ctrl+Enter to run \u00b7 Esc to stop");
        hint.setFont(Theme.UI_SMALL);
        hint.setForeground(Theme.FAINT);
        toolbar.add(runButton);
        toolbar.add(stopButton);
        toolbar.add(hint);
        panel.add(toolbar, BorderLayout.NORTH);
        panel.add(editor, BorderLayout.CENTER);
        return panel;
    }

    private void installKeys() {
        editor.bind(KeyStroke.getKeyStroke("control ENTER"), this::run);
        editor.bind(KeyStroke.getKeyStroke("control S"), () -> {
            store.save(progress, editor.getText());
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

    private void buy(Upgrade u) {
        if (!progress.buy(u)) return;
        world.resize(progress.fieldSize());
        console.log("> Bought " + u.name() + ".");
        store.save(progress, editor.getText());
        if (u.id().equals(Shop.GOAL)) {
            SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(frame,
                    "The greenhouse is yours, run entirely by code you wrote.\n\n"
                            + "Lifetime earnings: " + NUM.format(progress.totalEarned()) + " coins.\n"
                            + "Keep playing and see how fast you can make it.",
                    "You automated the greenhouse!", JOptionPane.PLAIN_MESSAGE));
        }
    }

    private void frameTick() {
        long now = System.nanoTime();
        double dt = Math.min(0.25, (now - lastFrame) / 1e9);
        lastFrame = now;
        world.grow(dt);
        farm.tick(dt);
        console.drain();

        long v = progress.version();
        if (v != seenVersion) {
            seenVersion = v;
            coinsLabel.setText("\u25CF " + NUM.format(progress.coins()));
            shop.refresh();
            reference.refresh();
            updateTabStyles();
        }

        ScriptRunner.State s = runner.state();
        if (s != seenState) {
            seenState = s;
            runButton.setEnabled(s == ScriptRunner.State.IDLE);
            stopButton.setEnabled(s != ScriptRunner.State.IDLE);
            switch (s) {
                case IDLE -> {
                    statusLabel.setText("idle");
                    statusLabel.setForeground(Theme.MUTED);
                }
                case COMPILING -> {
                    statusLabel.setText("compiling\u2026");
                    statusLabel.setForeground(Theme.GOLD);
                }
                case RUNNING -> {
                    statusLabel.setText("\u25CF running");
                    statusLabel.setForeground(Theme.ACCENT);
                }
            }
        }

        if (now - lastSave > 30_000_000_000L) {
            lastSave = now;
            store.save(progress, editor.getText());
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
