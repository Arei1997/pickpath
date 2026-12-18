package pickpath.ui;

import pickpath.runtime.CompileError;

import javax.swing.AbstractAction;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextPane;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.text.AbstractDocument;
import javax.swing.text.BadLocationException;
import javax.swing.text.DefaultHighlighter;
import javax.swing.text.Element;
import javax.swing.text.SimpleAttributeSet;
import javax.swing.text.StyleConstants;
import javax.swing.text.StyledDocument;
import javax.swing.undo.CannotRedoException;
import javax.swing.undo.CannotUndoException;
import javax.swing.undo.UndoManager;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Insets;
import java.awt.event.ActionEvent;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** A small Java editor: syntax colours, auto-indent, undo, line numbers and error marks. */
final class CodeEditor extends JPanel {
    private static final String INDENT = "    ";

    private static final Pattern TOKENS = Pattern.compile(
            "(?<comment>//[^\\n]*|/\\*.*?(?:\\*/|\\z))"
                    + "|(?<string>\"(?:\\\\.|[^\"\\\\\\n])*\"?|'(?:\\\\.|[^'\\\\\\n])*'?)"
                    + "|(?<number>\\b\\d+(?:\\.\\d+)?[dDfFlL]?\\b)"
                    + "|(?<word>\\b[A-Za-z_][A-Za-z0-9_]*\\b)",
            Pattern.DOTALL);

    private static final Set<String> KEYWORDS = Set.of(
            "abstract", "boolean", "break", "byte", "case", "catch", "char", "class", "continue", "default",
            "do", "double", "else", "enum", "extends", "false", "final", "finally", "float", "for", "if",
            "implements", "import", "instanceof", "int", "interface", "long", "new", "null", "private",
            "protected", "public", "record", "return", "short", "static", "super", "switch", "this", "throw",
            "throws", "true", "try", "var", "void", "while", "yield");

    private static final Set<String> API = Set.of(
            "move", "pick", "pack", "drop", "charge", "waitTicks", "getX", "getY", "position", "battery",
            "maxBattery", "carrying", "capacity", "orders", "shelfFor", "packingStation", "charger", "tileAt",
            "width", "height", "ticks", "getId", "print", "run");

    private static final Set<String> CONSTANTS = Set.of(
            "NORTH", "EAST", "SOUTH", "WEST", "BOLT", "GEAR", "SPRING", "CHIP");

    private final JTextPane pane;
    private final UndoManager undo = new UndoManager();
    private final Set<Integer> errorLines = new HashSet<>();
    private final LineGutter gutter;
    private boolean highlightQueued;

    private final SimpleAttributeSet plain = style(Theme.TEXT, false);
    private final SimpleAttributeSet keyword = style(new Color(0xc7, 0x92, 0xea), true);
    private final SimpleAttributeSet api = style(Theme.ACCENT, false);
    private final SimpleAttributeSet constant = style(Theme.TEAL, false);
    private final SimpleAttributeSet type = style(new Color(0x9d, 0xb8, 0xff), false);
    private final SimpleAttributeSet string = style(new Color(0xe8, 0xa8, 0x7c), false);
    private final SimpleAttributeSet number = style(new Color(0xf0, 0x8d, 0x6e), false);
    private final SimpleAttributeSet comment = style(new Color(0x6b, 0x76, 0x64), false);

    CodeEditor() {
        super(new BorderLayout());
        pane = new JTextPane() {
            @Override
            public boolean getScrollableTracksViewportWidth() {
                return getUI().getPreferredSize(this).width <= getParent().getSize().width;
            }
        };
        pane.setFont(Theme.MONO);
        pane.setBackground(Theme.EDITOR_BG);
        pane.setForeground(Theme.TEXT);
        pane.setCaretColor(Theme.ACCENT);
        pane.setSelectionColor(new Color(0x33, 0x40, 0x4f));
        pane.setSelectedTextColor(Theme.TEXT);
        pane.setMargin(new Insets(10, 8, 10, 10));
        pane.setFocusTraversalKeysEnabled(false);

        gutter = new LineGutter(pane, () -> errorLines);
        JScrollPane scroll = Theme.scroll(pane, Theme.EDITOR_BG);
        scroll.setRowHeaderView(gutter);
        scroll.getRowHeader().setBackground(Theme.EDITOR_BG);
        add(scroll, BorderLayout.CENTER);

        pane.getDocument().addUndoableEditListener(e -> {
            if (e.getEdit() instanceof AbstractDocument.DefaultDocumentEvent dde
                    && dde.getType() == DocumentEvent.EventType.CHANGE) return;
            undo.addEdit(e.getEdit());
        });
        pane.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { edited(); }
            @Override public void removeUpdate(DocumentEvent e) { edited(); }
            @Override public void changedUpdate(DocumentEvent e) { }
        });
        installKeys();
    }

    private static SimpleAttributeSet style(Color color, boolean bold) {
        SimpleAttributeSet a = new SimpleAttributeSet();
        StyleConstants.setFontFamily(a, Theme.MONO.getFamily());
        StyleConstants.setFontSize(a, Theme.MONO.getSize());
        StyleConstants.setForeground(a, color);
        StyleConstants.setBold(a, bold);
        return a;
    }

    String getText() {
        return pane.getText().replace("\r\n", "\n");
    }

    void setText(String text) {
        pane.setText(text.replace("\r\n", "\n"));
        pane.setCaretPosition(0);
        undo.discardAllEdits();
        rehighlight();
    }

    void bind(KeyStroke key, Runnable action) {
        String name = "bound-" + key;
        pane.getInputMap().put(key, name);
        pane.getActionMap().put(name, new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                action.run();
            }
        });
    }

    @Override
    public void requestFocus() {
        pane.requestFocusInWindow();
    }

    void markErrors(List<CompileError> errors) {
        clearErrors();
        Element root = pane.getDocument().getDefaultRootElement();
        DefaultHighlighter.DefaultHighlightPainter painter =
                new DefaultHighlighter.DefaultHighlightPainter(new Color(0xe0, 0x6c, 0x5a, 60));
        int first = -1;
        for (CompileError e : errors) {
            int idx = e.line() - 1;
            if (idx < 0 || idx >= root.getElementCount()) continue;
            Element line = root.getElement(idx);
            try {
                pane.getHighlighter().addHighlight(line.getStartOffset(), Math.max(line.getStartOffset(), line.getEndOffset() - 1), painter);
            } catch (BadLocationException ignored) {
            }
            errorLines.add(e.line());
            if (first < 0) first = line.getStartOffset();
        }
        if (first >= 0) pane.setCaretPosition(first);
        gutter.repaint();
    }

    private void clearErrors() {
        if (errorLines.isEmpty()) return;
        errorLines.clear();
        pane.getHighlighter().removeAllHighlights();
        gutter.repaint();
    }

    private void edited() {
        SwingUtilities.invokeLater(this::clearErrors);
        if (highlightQueued) return;
        highlightQueued = true;
        SwingUtilities.invokeLater(() -> {
            highlightQueued = false;
            rehighlight();
        });
    }

    private void rehighlight() {
        StyledDocument doc = pane.getStyledDocument();
        String text;
        try {
            text = doc.getText(0, doc.getLength());
        } catch (BadLocationException e) {
            return;
        }
        doc.setCharacterAttributes(0, text.length(), plain, true);
        Matcher m = TOKENS.matcher(text);
        while (m.find()) {
            SimpleAttributeSet s = null;
            if (m.group("comment") != null) s = comment;
            else if (m.group("string") != null) s = string;
            else if (m.group("number") != null) s = number;
            else {
                String w = m.group("word");
                if (KEYWORDS.contains(w)) s = keyword;
                else if (CONSTANTS.contains(w)) s = constant;
                else if (API.contains(w)) s = api;
                else if (Character.isUpperCase(w.charAt(0))) s = type;
            }
            if (s != null) doc.setCharacterAttributes(m.start(), m.end() - m.start(), s, true);
        }
    }

    private void installKeys() {
        action("ENTER", this::smartNewline);
        action("TAB", () -> pane.replaceSelection(INDENT));
        action("shift TAB", this::dedentLine);
        action("control SLASH", this::toggleComment);
        action("control Z", () -> {
            try {
                if (undo.canUndo()) undo.undo();
            } catch (CannotUndoException ignored) {
            }
        });
        Runnable redo = () -> {
            try {
                if (undo.canRedo()) undo.redo();
            } catch (CannotRedoException ignored) {
            }
        };
        action("control Y", redo);
        action("control shift Z", redo);
        pane.getInputMap().put(KeyStroke.getKeyStroke('}'), "close-brace");
        pane.getActionMap().put("close-brace", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                closeBrace();
            }
        });
    }

    private void action(String key, Runnable r) {
        bind(KeyStroke.getKeyStroke(key), r);
    }

    private String lineBeforeCaret() {
        try {
            int caret = pane.getCaretPosition();
            int start = lineStart(caret);
            return pane.getDocument().getText(start, caret - start);
        } catch (BadLocationException e) {
            return "";
        }
    }

    private int lineStart(int offset) {
        Element root = pane.getDocument().getDefaultRootElement();
        return root.getElement(root.getElementIndex(offset)).getStartOffset();
    }

    private void smartNewline() {
        String before = lineBeforeCaret();
        int i = 0;
        while (i < before.length() && before.charAt(i) == ' ') i++;
        String indent = before.substring(0, i);
        if (before.stripTrailing().endsWith("{")) indent += INDENT;
        pane.replaceSelection("\n" + indent);
    }

    private void closeBrace() {
        String before = lineBeforeCaret();
        if (pane.getSelectionStart() == pane.getSelectionEnd() && before.length() >= INDENT.length() && before.isBlank()) {
            int caret = pane.getCaretPosition();
            try {
                pane.getDocument().remove(caret - INDENT.length(), INDENT.length());
            } catch (BadLocationException ignored) {
            }
        }
        pane.replaceSelection("}");
    }

    private void dedentLine() {
        try {
            int start = lineStart(pane.getCaretPosition());
            String head = pane.getDocument().getText(start, Math.min(INDENT.length(), pane.getDocument().getLength() - start));
            int n = 0;
            while (n < head.length() && head.charAt(n) == ' ') n++;
            if (n > 0) pane.getDocument().remove(start, n);
        } catch (BadLocationException ignored) {
        }
    }

    private void toggleComment() {
        Element root = pane.getDocument().getDefaultRootElement();
        int first = root.getElementIndex(pane.getSelectionStart());
        int last = root.getElementIndex(Math.max(pane.getSelectionStart(), pane.getSelectionEnd() - 1));
        try {
            boolean allCommented = true;
            for (int i = first; i <= last; i++) {
                if (!lineText(root.getElement(i)).strip().startsWith("//")) allCommented = false;
            }
            for (int i = last; i >= first; i--) {
                Element line = root.getElement(i);
                String text = lineText(line);
                if (allCommented) {
                    int at = text.indexOf("//");
                    int len = text.startsWith("// ", at) ? 3 : 2;
                    pane.getDocument().remove(line.getStartOffset() + at, len);
                } else {
                    pane.getDocument().insertString(line.getStartOffset(), "// ", null);
                }
            }
        } catch (BadLocationException ignored) {
        }
    }

    private String lineText(Element line) throws BadLocationException {
        int end = Math.min(line.getEndOffset(), pane.getDocument().getLength());
        return pane.getDocument().getText(line.getStartOffset(), end - line.getStartOffset());
    }
}
