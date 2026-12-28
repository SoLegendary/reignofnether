package com.solegendary.reignofnether.guide;

import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class ScriptUiTest {

    private static Map<String, ScriptUi> shown() {
        Map<String, ScriptUi> shown = new LinkedHashMap<>();
        shown.put("a", new ScriptUi(ScriptUi.Kind.CARD, "a", "none", "", "", "pick_a"));
        shown.put("b", new ScriptUi(ScriptUi.Kind.CARD, "b", "none", "", "", "pick_b"));
        shown.put("next", new ScriptUi(ScriptUi.Kind.BUTTON, "next", "none", "", "", "next_wave"));
        shown.put("info", new ScriptUi(ScriptUi.Kind.TEXT, "info", "none", "", "", null));
        return shown;
    }

    @Test
    void onlyOneCardCanBePicked() {
        Map<String, ScriptUi> shown = shown();
        assertEquals("pick_b", ScriptUi.click(shown, "b"));
        assertNull(ScriptUi.click(shown, "a"));
        assertNull(ScriptUi.click(shown, "b"));
        assertEquals(Set.of("next", "info"), shown.keySet());
    }

    @Test
    void buttonsStayAndTextsDoNothing() {
        Map<String, ScriptUi> shown = shown();
        assertEquals("next_wave", ScriptUi.click(shown, "next"));
        assertEquals("next_wave", ScriptUi.click(shown, "next"));
        assertNull(ScriptUi.click(shown, "info"));
        assertNull(ScriptUi.click(shown, "not_shown"));
        assertEquals(4, shown.size());
    }
}
