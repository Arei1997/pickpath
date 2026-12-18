package pickpath.ui;

import pickpath.content.Level;
import pickpath.content.Levels;
import pickpath.content.Medal;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.Scrollable;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagLayout;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** The level picker: the sandbox first, then the tutorial challenges with their best medals. */
final class LevelsPanel extends JPanel implements Scrollable {
    private final Profile profile;
    private final Supplier<Level> current;
    private final List<Card> cards = new ArrayList<>();

    LevelsPanel(Profile profile, Supplier<Level> current, Consumer<Level> onPlay) {
        this.profile = profile;
        this.current = current;
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setBackground(Theme.PANEL);
        setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 14));
        add(heading("SANDBOX"));
        addCard(Levels.GARAGE, onPlay);
        add(Box.createVerticalStrut(10));
        add(heading("CHALLENGES"));
        for (Level level : Levels.CHALLENGES) addCard(level, onPlay);
        refresh();
    }

    private JLabel heading(String text) {
        JLabel l = new JLabel(text);
        l.setFont(Theme.UI_SMALL.deriveFont(java.awt.Font.BOLD, 11f));
        l.setForeground(Theme.MUTED);
        l.setBorder(BorderFactory.createEmptyBorder(4, 4, 8, 0));
        l.setAlignmentX(Component.LEFT_ALIGNMENT);
        return l;
    }

    private void addCard(Level level, Consumer<Level> onPlay) {
        Card c = new Card(level, onPlay);
        cards.add(c);
        add(c);
        add(Box.createVerticalStrut(8));
    }

    void refresh() {
        cards.forEach(Card::refresh);
    }

    @Override public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
    @Override public int getScrollableUnitIncrement(Rectangle r, int o, int d) { return 18; }
    @Override public int getScrollableBlockIncrement(Rectangle r, int o, int d) { return r.height; }
    @Override public boolean getScrollableTracksViewportWidth() { return true; }
    @Override public boolean getScrollableTracksViewportHeight() { return false; }

    private final class Card extends JPanel {
        private final Level level;
        private final JLabel text = new JLabel();
        private final FlatButton play;

        Card(Level level, Consumer<Level> onPlay) {
            super(new BorderLayout(14, 0));
            this.level = level;
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 12));
            setAlignmentX(Component.LEFT_ALIGNMENT);
            text.setFont(Theme.UI);
            add(text, BorderLayout.CENTER);
            play = new FlatButton("Play", Theme.ACCENT, Theme.ACCENT_INK);
            play.addActionListener(e -> onPlay.accept(level));
            JPanel east = new JPanel(new GridBagLayout());
            east.setOpaque(false);
            east.add(play);
            add(east, BorderLayout.EAST);
        }

        void refresh() {
            boolean playing = current.get() == level;
            StringBuilder html = new StringBuilder("<html><div style='width:270px'><b>")
                    .append(level.title()).append("</b><br><span style='color:").append(Theme.hex(Theme.MUTED)).append("'>")
                    .append(level.summary()).append("</span>");
            if (!level.isSandbox()) {
                Profile.Best best = profile.best(level.id());
                html.append("<br><span style='color:").append(Theme.hex(Theme.MUTED)).append("'>");
                if (best == null) {
                    html.append("Not solved yet · gold: ").append(level.tickPars().gold()).append(" ticks, ")
                            .append(level.tokenPars().gold()).append(" tokens");
                } else {
                    html.append(medal("Speed", profile.tickMedal(level), best.ticks() + " ticks")).append(" &nbsp; ")
                            .append(medal("Size", profile.tokenMedal(level), best.tokens() + " tokens"));
                }
                html.append("</span>");
            }
            html.append("</div></html>");
            text.setText(html.toString());
            play.setText(playing ? "Playing" : "Play");
            play.setEnabled(!playing);
            setMaximumSize(new Dimension(Integer.MAX_VALUE, getPreferredSize().height));
            revalidate();
            repaint();
        }

        private String medal(String what, Medal m, String value) {
            Color c = switch (m) {
                case GOLD -> Theme.GOLD;
                case SILVER -> new Color(0xc9d1dc);
                case BRONZE -> new Color(0xd39a6a);
                case NONE -> Theme.FAINT;
            };
            return what + " <b style='color:" + Theme.hex(c) + "'>" + m.label() + "</b> (" + value + ")";
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(Theme.PANEL_2);
            g.fillRoundRect(0, 0, getWidth(), getHeight(), 14, 14);
            if (current.get() == level) {
                g.setColor(Theme.ACCENT);
                g.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 14, 14);
            }
            g.dispose();
        }
    }
}
