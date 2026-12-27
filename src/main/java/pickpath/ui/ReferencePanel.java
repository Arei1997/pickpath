package pickpath.ui;

import pickpath.sim.Simulation;

import javax.swing.BorderFactory;
import javax.swing.JEditorPane;
import javax.swing.text.html.HTMLEditorKit;
import javax.swing.text.html.StyleSheet;

/** The robot API, written for players. */
final class ReferencePanel extends JEditorPane {
    ReferencePanel() {
        setEditable(false);
        setBackground(Theme.PANEL);
        setBorder(BorderFactory.createEmptyBorder(6, 16, 16, 16));
        HTMLEditorKit kit = new HTMLEditorKit();
        StyleSheet css = new StyleSheet();
        css.addRule("body { font-family: '" + Theme.UI_FAMILY + "'; font-size: 11pt; color: " + Theme.hex(Theme.TEXT) + "; }");
        css.addRule("h2 { font-size: 12pt; color: " + Theme.hex(Theme.ACCENT) + "; margin-top: 14px; margin-bottom: 4px; }");
        css.addRule("p { margin-top: 3px; margin-bottom: 3px; }");
        css.addRule("code { font-family: '" + Theme.MONO_FAMILY + "'; font-size: 10.5pt; color: " + Theme.hex(Theme.TEAL) + "; }");
        css.addRule("td { padding-top: 3px; padding-bottom: 3px; padding-right: 10px; vertical-align: top; }");
        css.addRule(".muted { color: " + Theme.hex(Theme.MUTED) + "; }");
        kit.setStyleSheet(css);
        setEditorKit(kit);
        setText(build());
        setCaretPosition(0);
    }

    private static String build() {
        StringBuilder h = new StringBuilder("<html><body>");
        h.append("<h2>How it works</h2>")
                .append("<p>Your code is the body of a Java class that extends <code>Robot</code>. Run calls ")
                .append("<code>public void run()</code>. Add any fields, methods, records or enums you like; ")
                .append("<code>java.util.*</code> is already imported.</p>")
                .append("<p class='muted'>Actions (\u25CF) cost one tick, even when they fail. Questions are free. ")
                .append("(0,0) is the bottom-left corner of the map, and NORTH increases y.</p>");

        h.append("<h2>Moving</h2><table>");
        row(h, true, "move(NORTH)", "One tile NORTH, EAST, SOUTH or WEST. False if a wall or the edge is in the way. Robots can drive under shelves.");
        row(h, false, "getX(), getY(), position()", "Where the robot is.");
        row(h, false, "width(), height()", "Size of the warehouse.");
        row(h, false, "tileAt(x, y)", "FLOOR, WALL, SHELF, PACKING or CHARGER.");
        row(h, false, "NORTH.opposite()", "Also clockwise() and counterClockwise().");
        h.append("</table>");

        h.append("<h2>Orders</h2><table>");
        row(h, false, "orders()", "Open orders, oldest first. Each has id(), items() still needed and reward().");
        row(h, false, "shelfFor(GEAR)", "Position of the nearest shelf stocking that item.");
        row(h, false, "packingStation()", "Position of the nearest packing station.");
        row(h, true, "pick(GEAR)", "Take an item from the shelf you're standing on. False if it's the wrong shelf or your hands are full.");
        row(h, true, "pack()", "On a packing station: pack carried items into orders. Returns how many were packed.");
        row(h, true, "drop()", "Throw away everything you're carrying.");
        row(h, false, "carrying(), capacity()", "What you hold, and how much you can hold.");
        h.append("</table>");

        h.append("<h2>Battery</h2><table>");
        row(h, false, "battery(), maxBattery()", "Charge left. Moving, picking and packing use 1 each.");
        row(h, false, "charger()", "Position of the nearest charger.");
        row(h, true, "charge()", "On a charger: +" + Simulation.CHARGE_PER_TICK + " battery. False when not on a charger or already full.");
        h.append("</table><p class='muted'>Run out and the robot is towed to a charger: +")
                .append(Simulation.TOW_TICKS).append(" ticks.</p>");

        h.append("<h2>Other</h2><table>");
        row(h, true, "waitTicks(n)", "Do nothing for n ticks.");
        row(h, false, "ticks()", "Ticks used so far.");
        row(h, false, "print(a, b, ...)", "Write to the console. System.out.println works too.");
        row(h, false, "getId()", "This robot's number (0 until more robots unlock).");
        h.append("</table>");

        h.append("<h2>Challenge scores</h2><p>Speed is the ticks your run took. Size is the number of tokens ")
                .append("in your code (words, numbers and symbols; comments don't count). Beat the par for bronze, silver and gold.</p>");
        h.append("<h2>Keys</h2><p class='muted'>Ctrl+Enter run \u00b7 Esc stop \u00b7 Ctrl+/ comment \u00b7 ")
                .append("Ctrl+Z / Ctrl+Y undo/redo \u00b7 Tab / Shift+Tab indent \u00b7 Ctrl+S save</p>");
        return h.append("</body></html>").toString();
    }

    private static void row(StringBuilder h, boolean action, String sig, String desc) {
        String dot = action ? "<span style='color:" + Theme.hex(Theme.ACCENT) + "'>\u25CF</span> " : "&nbsp;&nbsp;&nbsp; ";
        h.append("<tr><td nowrap>").append(dot).append("<code>").append(sig).append("</code></td><td>")
                .append(desc).append("</td></tr>");
    }
}
