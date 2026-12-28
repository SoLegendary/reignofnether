package com.solegendary.reignofnether.guide;

import javax.annotation.Nullable;
import java.util.Map;

/**
 * One thing a map script put on a player's screen (rtsapi ui). The script picks what it says and does, the HUD where
 * it goes, so maps keep working when the HUD changes.
 *
 * @param icon an item (diamond), a mob head (zombie), a texture (....png) or none
 * @param file the ron/ file a click runs, null for a text
 */
public record ScriptUi(Kind kind, String id, String icon, String title, String text, @Nullable String file) {

    public enum Kind {
        CARD, // a choice: every card shown is in one row in the middle of the screen, picking one closes them all
        BUTTON, // stays until the script removes it
        TEXT
    }

    /** The file a click on id runs, null if it isn't there to click. Cards close, so a choice is made only once. */
    @Nullable
    public static String click(Map<String, ScriptUi> shown, String id) {
        ScriptUi clicked = shown.get(id);
        if (clicked == null || clicked.file == null)
            return null;
        if (clicked.kind == Kind.CARD)
            closeCards(shown);
        return clicked.file;
    }

    public static void closeCards(Map<String, ScriptUi> shown) {
        shown.values().removeIf(e -> e.kind == Kind.CARD);
    }
}
