package com.solegendary.reignofnether.survival.special;

import com.solegendary.reignofnether.survival.SurvivalClientEvents;
import com.solegendary.reignofnether.util.MiscUtil;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.util.FormattedCharSequence;

import java.util.ArrayList;
import java.util.List;

// client only: shows upcoming special and hero waves on the "next wave" button
public class WaveTooltip {
    public static List<FormattedCharSequence> decorate(List<FormattedCharSequence> original) {
        WaveType type = WaveType.of(SurvivalClientEvents.waveNumber);
        if (type == WaveType.NORMAL)
            return original;
        List<FormattedCharSequence> lines = new ArrayList<>();
        lines.add(MiscUtil.fcs(I18n.get("survival.reignofnether.special.next",
                SurvivalClientEvents.waveNumber, I18n.get(type.nameKey())), true));
        if (original.size() > 1)
            lines.add(original.get(1)); // difficulty and time per day
        lines.add(MiscUtil.fcs(I18n.get(type.descriptionKey())));
        return lines;
    }
}
