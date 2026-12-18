package sprout.ui;

import sprout.api.Crop;
import sprout.game.Progress;

import javax.swing.BorderFactory;
import javax.swing.JEditorPane;
import javax.swing.text.html.HTMLEditorKit;
import javax.swing.text.html.StyleSheet;
import java.awt.Color;

final class ReferencePanel extends JEditorPane {
    private final Progress progress;
    private String lastKey = "";

    ReferencePanel(Progress progress) {
        this.progress = progress;
        setEditable(false);
        setBackground(Theme.PANEL);
        setBorder(BorderFactory.createEmptyBorder(6, 16, 16, 16));
        HTMLEditorKit kit = new HTMLEditorKit();
        StyleSheet css = new StyleSheet();
        css.addRule("body { font-family: '" + Theme.UI_FAMILY + "'; font-size: 11pt; color: " + Theme.hex(Theme.TEXT) + "; }");
        css.addRule("h2 { font-size: 12pt; color: " + Theme.hex(Theme.ACCENT) + "; margin-top: 14px; margin-bottom: 4px; }");
        css.addRule("p { margin-top: 3px; margin-bottom: 3px; }");
        css.addRule("code { font-family: '" + Theme.MONO_FAMILY + "'; font-size: 10.5pt; color: " + Theme.hex(Theme.GOLD) + "; }");
        css.addRule("td { padding-top: 3px; padding-bottom: 3px; padding-right: 10px; vertical-align: top; }");
        css.addRule(".muted { color: " + Theme.hex(Theme.MUTED) + "; }");
        css.addRule(".locked { color: " + Theme.hex(Theme.FAINT) + "; }");
        css.addRule(".locked code { color: " + Theme.hex(Theme.FAINT) + "; }");
        css.addRule("th { text-align: left; color: " + Theme.hex(Theme.MUTED) + "; font-weight: normal; padding-right: 10px; }");
        kit.setStyleSheet(css);
        setEditorKit(kit);
        refresh();
    }

    void refresh() {
        String key = progress.ownedIds().toString();
        if (key.equals(lastKey)) return;
        lastKey = key;
        setText(build());
        setCaretPosition(0);
    }

    private String build() {
        boolean turnip = progress.hasCrop(Crop.TURNIP);
        boolean pepper = progress.hasCrop(Crop.PEPPER);
        boolean water = progress.canWater();
        StringBuilder h = new StringBuilder("<html><body>");

        h.append("<h2>How it works</h2>")
                .append("<p>Your code is the body of a Java class that extends <code>Bot</code>. ")
                .append("Pressing Run calls <code>public void run()</code>. You can add your own fields, ")
                .append("methods, records and enums next to it. <code>java.util.*</code> is already imported.</p>")
                .append("<p class='muted'>Actions (marked \u25CF) take one motor tick. Questions are instant. ")
                .append("Crops grow in real time. (0,0) is the bottom-left tile and NORTH goes up.</p>");

        h.append("<h2>Moving</h2><table>");
        row(h, true, true, "move(NORTH)", "Move one tile: NORTH, EAST, SOUTH or WEST. Returns false at the edge of the field.");
        row(h, true, false, "getX(), getY()", "The bot's position.");
        row(h, true, false, "fieldSize()", "Width (and height) of the field.");
        row(h, true, false, "NORTH.opposite()", "Also clockwise() and counterClockwise().");
        h.append("</table>");

        h.append("<h2>Farming</h2><table>");
        row(h, true, true, "plant(CLOVER)", "Plant on this tile. Returns false if it's occupied or the soil is wrong.");
        row(h, true, true, "harvest()", "Collect a ripe crop for coins. <b>Harvesting an unripe crop destroys it.</b>");
        row(h, true, false, "canHarvest()", "Is the crop on this tile ripe?");
        row(h, true, false, "cropHere()", "The crop on this tile, or <code>null</code>.");
        row(h, true, false, "secondsUntilRipe()", "0 when ripe, -1 if nothing is planted.");
        row(h, turnip, true, "till()", "Till this tile. Turnips need tilled soil.");
        row(h, turnip, false, "isTilled()", "Is this tile tilled?");
        row(h, water, true, "water()", "Water this tile: growth \u00d72 until harvest.");
        row(h, water, false, "isWatered()", "Is this tile watered?");
        h.append("</table>");

        h.append("<h2>Other</h2><table>");
        row(h, true, true, "idle()", "Wait one tick.");
        row(h, true, false, "print(a, b, ...)", "Write to the console. System.out.println works too.");
        row(h, true, false, "coins()", "Your current coins.");
        row(h, true, false, "time()", "Seconds since the game started.");
        h.append("</table>");

        h.append("<h2>Crops</h2><table><tr><th>Crop</th><th>Grows</th><th>Value</th><th>Notes</th></tr>");
        crop(h, true, Crop.CLOVER, "Grows anywhere.");
        crop(h, turnip, Crop.TURNIP, "Needs tilled soil; harvest un-tills it.");
        crop(h, pepper, Crop.PEPPER, "+4 for each other crop type beside it (max 12).");
        h.append("</table>");

        h.append("<h2>Keys</h2><p class='muted'>Ctrl+Enter run \u00b7 Esc stop \u00b7 Ctrl+/ comment \u00b7 ")
                .append("Ctrl+Z / Ctrl+Y undo/redo \u00b7 Tab / Shift+Tab indent</p>");
        return h.append("</body></html>").toString();
    }

    private static void row(StringBuilder h, boolean unlocked, boolean action, String sig, String desc) {
        String cls = unlocked ? "" : " class='locked'";
        String dot = action ? "<span style='color:" + Theme.hex(unlocked ? Theme.ACCENT : Theme.FAINT) + "'>\u25CF</span> " : "&nbsp;&nbsp;&nbsp; ";
        h.append("<tr").append(cls).append("><td nowrap>").append(dot).append("<code>").append(sig).append("</code></td><td>")
                .append(desc).append(unlocked ? "" : " <i>(locked)</i>").append("</td></tr>");
    }

    private static void crop(StringBuilder h, boolean unlocked, Crop c, String notes) {
        Color col = unlocked ? Theme.TEXT : Theme.FAINT;
        h.append("<tr style='color:").append(Theme.hex(col)).append("'><td><code>").append(c.name()).append("</code></td><td>")
                .append((int) c.growSeconds).append("s</td><td>").append(c.baseValue).append("</td><td>")
                .append(notes).append(unlocked ? "" : " <i>(locked)</i>").append("</td></tr>");
    }
}
