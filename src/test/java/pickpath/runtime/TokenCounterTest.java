package pickpath.runtime;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TokenCounterTest {
    @Test
    void countsWordsNumbersAndSymbols() {
        assertEquals(5, TokenCounter.count("move(EAST);"));
        assertEquals(14, TokenCounter.count("for (int i = 0; i < 11; i++)"));
    }

    @Test
    void ignoresCommentsAndWhitespace() {
        assertEquals(4, TokenCounter.count("// hello\npack(); /* block\ncomment */"));
    }

    @Test
    void aStringIsOneTokenEvenWithCommentMarkersInside() {
        assertEquals(5, TokenCounter.count("print(\"// not a comment\");"));
    }

    @Test
    void multiCharacterOperatorsAreOneToken() {
        assertEquals(3, TokenCounter.count("a += b"));
        assertEquals(3, TokenCounter.count("x -> y"));
    }
}
