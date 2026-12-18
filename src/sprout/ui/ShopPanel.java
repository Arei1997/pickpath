package sprout.ui;

import sprout.game.Progress;
import sprout.game.Shop;
import sprout.game.Upgrade;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.Scrollable;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

final class ShopPanel extends JPanel implements Scrollable {
    private static final NumberFormat NUM = NumberFormat.getIntegerInstance(Locale.UK);

    private final Progress progress;
    private final List<Card> cards = new ArrayList<>();

    ShopPanel(Progress progress, Consumer<Upgrade> onBuy) {
        this.progress = progress;
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setBackground(Theme.PANEL);
        setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 14));
        for (Upgrade u : Shop.CATALOG) {
            Card c = new Card(u, onBuy);
            cards.add(c);
            add(c);
            add(Box.createVerticalStrut(8));
        }
        refresh();
    }

    void refresh() {
        cards.forEach(Card::refresh);
    }

    boolean anythingAffordable() {
        return Shop.CATALOG.stream().anyMatch(progress::canBuy);
    }

    @Override public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
    @Override public int getScrollableUnitIncrement(Rectangle r, int o, int d) { return 18; }
    @Override public int getScrollableBlockIncrement(Rectangle r, int o, int d) { return r.height; }
    @Override public boolean getScrollableTracksViewportWidth() { return true; }
    @Override public boolean getScrollableTracksViewportHeight() { return false; }

    private final class Card extends JPanel {
        private final Upgrade upgrade;
        private final JLabel text = new JLabel();
        private final FlatButton button;

        Card(Upgrade upgrade, Consumer<Upgrade> onBuy) {
            super(new BorderLayout(14, 0));
            this.upgrade = upgrade;
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 12));
            setAlignmentX(Component.LEFT_ALIGNMENT);
            text.setFont(Theme.UI);
            add(text, BorderLayout.CENTER);
            button = new FlatButton("", Theme.ACCENT, Theme.ACCENT_INK);
            button.addActionListener(e -> onBuy.accept(upgrade));
            JPanel east = new JPanel(new java.awt.GridBagLayout());
            east.setOpaque(false);
            east.add(button);
            add(east, BorderLayout.EAST);
        }

        void refresh() {
            boolean owned = progress.owns(upgrade.id());
            boolean unlocked = progress.requirementsMet(upgrade);
            String desc = upgrade.description();
            if (!owned && !unlocked) {
                Upgrade req = Shop.byId(upgrade.requires());
                desc = "Requires " + (req != null ? req.name() : upgrade.requires()) + ".";
            }
            Color3 c = owned ? new Color3(Theme.MUTED, Theme.FAINT) : new Color3(Theme.TEXT, Theme.MUTED);
            String html = "<html><div style='width:250px'><b style='color:" + Theme.hex(c.title) + "'>"
                    + upgrade.name() + "</b><br><span style='color:" + Theme.hex(c.body) + "'>" + desc
                    + "</span></div></html>";
            String label = owned ? "Owned" : !unlocked ? "Locked" : "Buy \u00b7 " + NUM.format(upgrade.cost());
            boolean enabled = !owned && unlocked && progress.coins() >= upgrade.cost();

            if (html.equals(text.getText()) && label.equals(button.getText())) {
                if (button.isEnabled() != enabled) button.setEnabled(enabled);
                return;
            }
            text.setText(html);
            button.setText(label);
            button.setEnabled(enabled);
            setMaximumSize(new Dimension(Integer.MAX_VALUE, getPreferredSize().height));
            revalidate();
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(progress.owns(upgrade.id()) ? Theme.BG : Theme.PANEL_2);
            g.fillRoundRect(0, 0, getWidth(), getHeight(), 14, 14);
            if (upgrade.id().equals(Shop.GOAL) && !progress.owns(upgrade.id())) {
                g.setColor(Theme.alpha(Theme.GOLD, 120));
                g.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 14, 14);
            }
            g.dispose();
        }
    }

    private record Color3(java.awt.Color title, java.awt.Color body) {
    }
}
