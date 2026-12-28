package com.solegendary.reignofnether.time;

import com.solegendary.reignofnether.debug.RtsDebugClientEvents;
import com.solegendary.reignofnether.player.PlayerClientEvents;
import com.solegendary.reignofnether.survival.SurvivalClientEvents;
import com.solegendary.reignofnether.ui.Theme;
import com.solegendary.reignofnether.ui.Tooltip;
import com.solegendary.reignofnether.worldeffect.WorldEffectClientEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.language.I18n;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import static com.solegendary.reignofnether.time.TimeUtils.*;

/** Client copy of the day/night time. The HUD clock panel draws it. */
public class TimeClientEvents {

    private static final Minecraft MC = Minecraft.getInstance();

    // setting this value causes the time of day to smoothly move towards it regardless of the server time
    public static long targetClientTime = 0;
    // actual time on the server
    public static long serverNormDayTime = 0;
    public static long serverGameTime = 0;
    public static double ticksSinceLastUpdate = 0; // for counting partial ticks since serverGameTime is only updated once per second

    public static Tooltip clockTooltip() {
        if (WorldEffectClientEvents.isClockReplaced())
            return WorldEffectClientEvents.clockTooltip();
        boolean isDay = isDay(serverNormDayTime);
        String timeStr = get12HourTimeStr(serverNormDayTime);

        Tooltip t;
        if (targetClientTime != serverNormDayTime)
            t = Tooltip.of(I18n.get("time.reignofnether.time_is_distorted"))
                    .body(I18n.get("time.reignofnether.real_time", timeStr));
        else
            t = Tooltip.of(I18n.get(isDay ? "hud.reignofnether.clock.day_n" : "hud.reignofnether.clock.night_n", dayNumber()))
                    .status(I18n.get("time.reignofnether.time", timeStr), Theme.BODY);

        t.body(I18n.get(isDay ? "hud.reignofnether.clock.desc_day" : "hud.reignofnether.clock.desc_night"));
        t.status(isDay ? I18n.get("time.reignofnether.time_until_night", getTimeUntilStr(serverNormDayTime, DUSK))
                : I18n.get("time.reignofnether.time_until_day", getTimeUntilStr(serverNormDayTime, DAWN)), Theme.BODY);

        if (SurvivalClientEvents.isEnabled) {
            long timeOffset = -getWaveSurvivalTimeModifier(SurvivalClientEvents.difficulty);
            t.status(I18n.get("time.reignofnether.time_until_next_wave",
                    getTimeUntilStrWithOffset(serverNormDayTime, DUSK, isDay ? 0 : timeOffset)), Theme.ORANGE);
        } else if (PlayerClientEvents.isRTSPlayer()) {
            t.status(I18n.get("time.reignofnether.game_time", getTimeStrFromTicks(PlayerClientEvents.rtsGameTicks)), Theme.BODY);
        }
        return t;
    }

    /**
     * Which day of the match it is: 1 + the dawns since the match started, so a night is numbered after
     * the day before it. ponytail: assumes the clock ran at normal speed since the start, distortion skews it.
     */
    public static int dayNumber() {
        long now = normaliseTime(serverNormDayTime);
        long start = now - PlayerClientEvents.rtsGameTicks;
        return 1 + (int) (Math.floorDiv(now - DAWN, 24000L) - Math.floorDiv(start - DAWN, 24000L));
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent evt) {
        if (evt.phase != TickEvent.Phase.END && !MC.isPaused())
            ticksSinceLastUpdate += RtsDebugClientEvents.getCappedTPS() / 20D;
    }

    public static Long getClientTime() {
        return TimeClientEvents.serverGameTime + (long) TimeClientEvents.ticksSinceLastUpdate;
    }
}
