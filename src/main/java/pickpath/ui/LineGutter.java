package pickpath.ui;

import javax.swing.JComponent;
import javax.swing.JTextPane;
import javax.swing.SwingUtilities;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.text.BadLocationException;
import javax.swing.text.Element;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.geom.Rectangle2D;
import java.util.Set;
import java.util.function.Supplier;

final class LineGutter extends JComponent {
    private final JTextPane pane;
    private final Supplier<Set<Integer>> errorLines;

    LineGutter(JTextPane pane, Supplier<Set<Integer>> errorLines) {
        this.pane = pane;
        this.errorLines = errorLines;
        setFont(Theme.MONO_SMALL);
        setOpaque(true);
        setBackground(Theme.EDITOR_BG);
        pane.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { refresh(); }
            @Override public void removeUpdate(DocumentEvent e) { refresh(); }
            @Override public void changedUpdate(DocumentEvent e) { }
        });
        pane.addCaretListener(e -> repaint());
    }

    private void refresh() {
        SwingUtilities.invokeLater(() -> {
            revalidate();
            repaint();
        });
    }

    @Override
    public Dimension getPreferredSize() {
        int lines = pane.getDocument().getDefaultRootElement().getElementCount();
        int digits = Math.max(3, String.valueOf(lines).length());
        FontMetrics fm = getFontMetrics(getFont());
        return new Dimension(fm.charWidth('0') * digits + 22, pane.getPreferredSize().height);
    }

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0;
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        Rectangle clip = g.getClipBounds();
        g.setColor(getBackground());
        g.fillRect(clip.x, clip.y, clip.width, clip.height);
        g.setFont(getFont());
        FontMetrics fm = g.getFontMetrics();

        Element root = pane.getDocument().getDefaultRootElement();
        int caretLine = root.getElementIndex(pane.getCaretPosition());
        Set<Integer> errors = errorLines.get();
        for (int i = 0; i < root.getElementCount(); i++) {
            try {
                Rectangle2D r = pane.modelToView2D(root.getElement(i).getStartOffset());
                if (r == null || r.getMaxY() < clip.y) continue;
                if (r.getY() > clip.y + clip.height) break;
                String num = Integer.toString(i + 1);
                int baseline = (int) (r.getY() + (r.getHeight() + fm.getAscent() - fm.getDescent()) / 2);
                if (errors.contains(i + 1)) g.setColor(Theme.DANGER);
                else if (i == caretLine) g.setColor(Theme.TEXT);
                else g.setColor(Theme.FAINT);
                g.drawString(num, getWidth() - 12 - fm.stringWidth(num), baseline);
            } catch (BadLocationException ignored) {
            }
        }
    }
}
