package com.solegendary.reignofnether.survival.special;

import com.solegendary.reignofnether.gamemode.ClientGameModeHelper;
import com.solegendary.reignofnether.gamemode.GameMode;
import com.solegendary.reignofnether.gamerules.GameruleClient;
import com.solegendary.reignofnether.guiscreen.TopdownGui;
import net.minecraft.client.Minecraft;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.Properties;

// client only: opens the modifier and hero choices once the player is in the world and not in another menu
public class RunClient {
    private static RunScreen waiting = null;
    private static String nextWorld = ""; // its name, if this player can go there

    static boolean canTravel() { return !nextWorld.isEmpty(); }
    static void travel() { NextWorld.go(nextWorld); }
    static void askToTravel() { Minecraft.getInstance().setScreen(RunScreen.nextWorld()); }

    static void receive(String text) {
        Properties p = RunSaveData.parse(text);
        Run.readActive(p);
        nextWorld = p.getProperty("next", "");
        waiting = RunScreen.create(p);
        if (!p.getProperty("mode", "").isEmpty() && !ClientGameModeHelper.gameModeLocked && !GameruleClient.pvpModesOnly)
            ClientGameModeHelper.gameMode = GameMode.SURVIVAL;
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof RunScreen)
            mc.setScreen(null); // somebody picked, or there's a newer choice
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent evt) {
        Minecraft mc = Minecraft.getInstance();
        if (evt.phase != TickEvent.Phase.END || waiting == null)
            return;
        if (mc.player == null || mc.level == null) {
            return;
        }
        if (mc.screen == null || mc.screen instanceof TopdownGui) {
            RunScreen screen = waiting;
            waiting = null;
            mc.setScreen(screen);
        }
    }
}
