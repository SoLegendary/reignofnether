package com.solegendary.reignofnether.time;

import com.solegendary.reignofnether.gamerules.GameruleClient;
import com.solegendary.reignofnether.player.PlayerServerEvents;
import com.solegendary.reignofnether.registrars.GameRuleRegistrar;
import com.solegendary.reignofnether.scenario.ScenarioClientEvents;
import com.solegendary.reignofnether.sounds.SoundAction;
import com.solegendary.reignofnether.sounds.SoundClientboundPacket;
import com.solegendary.reignofnether.survival.SurvivalServerEvents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public class TimeServerEvents {

    private static long serverStartTime = 0;

    private static long lastTime = -1;

    // statics outlive the world: clear them so the next world opened in this game starts clean
    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent evt) {
        serverStartTime = 0;
        lastTime = -1;
    }

    @SubscribeEvent
    public static void onWorldTick(TickEvent.LevelTickEvent evt) {
        if (evt.phase != TickEvent.Phase.END || evt.level.isClientSide() || evt.level.dimension() != Level.OVERWORLD)
            return;

        if (serverStartTime == 0)
            serverStartTime = evt.level.getDayTime();

        if (PlayerServerEvents.rtsPlayers.isEmpty() && evt.level.getGameRules().getRule(GameRuleRegistrar.SCENARIO_MODE).get()) {
            ((ServerLevel) evt.level).setDayTime(serverStartTime);
        }

        long normTime = TimeUtils.normaliseTime(evt.level.getDayTime());
        if (!SurvivalServerEvents.isEnabled() && !PlayerServerEvents.rtsPlayers.isEmpty() && lastTime >= 0) {
            if (lastTime <= TimeUtils.DUSK && normTime > TimeUtils.DUSK) {
                PlayerServerEvents.sendMessageToAllPlayers("survival.reignofnether.dusk", true);
                SoundClientboundPacket.playSoundForAllPlayers(SoundAction.DUSK_WOLF);
            }
            else if (lastTime <= TimeUtils.DAWN && normTime > TimeUtils.DAWN) {
                PlayerServerEvents.sendMessageToAllPlayers("survival.reignofnether.dawn", true);
                SoundClientboundPacket.playSoundForAllPlayers(SoundAction.DAWN_ROOSTER, 0.9f);
            }
        }
        lastTime = normTime;
    }
}














