package com.solegendary.reignofnether.ui;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CodeEditorTest {

    private static String word(String line, int pos) {
        int[] r = CodeEditor.errorRange(line, pos);
        return line.substring(r[0], r[1]);
    }

    @Test
    void errorPointsAtTheWordPastWhatTheServerStrips() {
        assertEquals("foo", word("foo bar", 0));
        assertEquals("bar", word("foo bar", 4));
        assertEquals("foo", word("    foo bar", 0));
        assertEquals("foo", word("  ? /foo bar", 0));
        assertEquals("bar", word("\t/foo bar", 4));
    }

    @Test
    void errorRangeNeverLeavesTheLine() {
        for (String line : new String[] { "", " ", "    ", "?", " ? /", "a", "  a  b ", "/say  hi" })
            for (int pos = -1; pos < 12; pos++) {
                int[] r = CodeEditor.errorRange(line, pos);
                assertTrue(0 <= r[0] && r[0] <= r[1] && r[1] <= line.length(), "'" + line + "' at " + pos);
            }
    }
}
