package com.solegendary.reignofnether.minimap;

public enum UnderlineMode {
    OFF,
    GROUND_ONLY, // underlines only
    ALL; // underlines plus lines from selected flying units down to the ground

    public UnderlineMode next() {
        return values()[(ordinal() + 1) % values().length];
    }
}
