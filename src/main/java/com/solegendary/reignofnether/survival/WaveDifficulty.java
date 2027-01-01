package com.solegendary.reignofnether.survival;

import net.minecraft.client.resources.language.I18n;

public enum WaveDifficulty {
    BEGINNER,
    EASY,
    MEDIUM,
    HARD,
    EXTREME;

    public String getI18nName() {
        String key = "hud.reignofnether.wave_difficulty." + this.toString().toLowerCase();
        if (I18n.exists(key)) return I18n.get(key);
        return super.toString();
    }
}
