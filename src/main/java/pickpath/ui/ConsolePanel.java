package pickpath.ui;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.text.BadLocationException;
import java.awt.BorderLayout;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.atomic.AtomicInteger;

/** Thread-safe log: any thread may call log(); the UI timer calls drain(). */
final class ConsolePanel extends JPanel {
    private static final int MAX_LINES = 500;

    private final JTextArea area = new JTextArea();
    private final BlockingQueue<String> pending = new ArrayBlockingQueue<>(5000);
    private final AtomicInteger dropped = new AtomicInteger();

    ConsolePanel() {
        super(new BorderLayout());
        setBackground(Theme.PANEL);

        JPanel bar = new JPanel(new BorderLayout());
        bar.setBackground(Theme.PANEL);
        bar.setBorder(BorderFactory.createEmptyBorder(6, 14, 6, 10));
        JLabel title = new JLabel("CONSOLE");
        title.setFont(Theme.UI_SMALL.deriveFont(java.awt.Font.BOLD, 11f));
        title.setForeground(Theme.MUTED);
        bar.add(title, BorderLayout.WEST);
        FlatButton clear = new FlatButton("Clear", Theme.PANEL_2, Theme.MUTED);
        clear.setFont(Theme.UI_SMALL);
        clear.setBorder(BorderFactory.createEmptyBorder(3, 10, 3, 10));
        clear.addActionListener(e -> area.setText(""));
        bar.add(clear, BorderLayout.EAST);
        add(bar, BorderLayout.NORTH);

        area.setEditable(false);
        area.setFont(Theme.MONO_SMALL);
        area.setBackground(Theme.EDITOR_BG);
        area.setForeground(Theme.TEXT);
        area.setCaretColor(Theme.EDITOR_BG);
        area.setMargin(new java.awt.Insets(6, 14, 6, 14));
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        add(Theme.scroll(area, Theme.EDITOR_BG), BorderLayout.CENTER);
    }

    void log(String line) {
        if (!pending.offer(line)) dropped.incrementAndGet();
    }

    void drain() {
        if (pending.isEmpty() && dropped.get() == 0) return;
        StringBuilder sb = new StringBuilder();
        String s;
        while ((s = pending.poll()) != null) sb.append(s).append('\n');
        int lost = dropped.getAndSet(0);
        if (lost > 0) sb.append("[console] ").append(lost).append(" lines skipped (printing too fast)\n");
        area.append(sb.toString());
        int lines = area.getLineCount();
        if (lines > MAX_LINES) {
            try {
                area.replaceRange("", 0, area.getLineEndOffset(lines - MAX_LINES - 1));
            } catch (BadLocationException ignored) {
            }
        }
        area.setCaretPosition(area.getDocument().getLength());
    }
}
