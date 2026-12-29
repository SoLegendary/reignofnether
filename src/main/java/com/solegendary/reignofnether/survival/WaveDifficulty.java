package com.solegendary.reignofnether.survival;

import net.minecraft.client.resources.language.I18n;

public enum WaveDifficulty {
    BEGINNER,
    EASY,
    MEDIUM,
    HARD,
    EXTREME;

    public String getI18nName() {
        return I18n.get(
                "hud.reignofnether.wave_difficulty." + this.toString().toLowerCase()
        );
    }
}
