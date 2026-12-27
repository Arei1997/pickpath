package pickpath.runtime;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Counts Java tokens, ignoring comments and whitespace. Used for the code-size score. */
public final class TokenCounter {
    private static final Pattern COMMENTS = Pattern.compile("//[^\\n]*|/\\*.*?(\\*/|\\z)", Pattern.DOTALL);
    private static final Pattern TOKEN = Pattern.compile(
            "\"(?:\\\\.|[^\"\\\\])*\"|'(?:\\\\.|[^'\\\\])*'"
                    + "|[A-Za-z_$][A-Za-z0-9_$]*"
                    + "|\\d[\\d_]*(?:\\.\\d+)?[dDfFlL]?"
                    + "|>>>=|<<=|>>=|>>>|->|::|\\+\\+|--|&&|\\|\\||[=!<>+\\-*/%&|^]=|<<|>>"
                    + "|\\S");

    private TokenCounter() {
    }

    public static int count(String code) {
        String stripped = stripComments(code);
        Matcher m = TOKEN.matcher(stripped);
        int n = 0;
        while (m.find()) n++;
        return n;
    }

    /** Comments are removed outside string literals only. */
    private static String stripComments(String code) {
        StringBuilder out = new StringBuilder();
        Matcher strings = Pattern.compile("\"(?:\\\\.|[^\"\\\\])*\"|'(?:\\\\.|[^'\\\\])*'").matcher(code);
        int last = 0;
        while (strings.find()) {
            out.append(COMMENTS.matcher(code.substring(last, strings.start())).replaceAll(" "));
            out.append(strings.group());
            last = strings.end();
        }
        out.append(COMMENTS.matcher(code.substring(last)).replaceAll(" "));
        return out.toString();
    }
}
