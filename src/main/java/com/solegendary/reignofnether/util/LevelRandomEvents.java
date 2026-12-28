package com.solegendary.reignofnether.util;

import com.solegendary.reignofnether.ReignOfNether;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;

// A level's random generator crashes the game with "Accessing LegacyRandomSource from multiple threads" if two threads
// use it at the same moment. This swaps it for Minecraft's own thread-safe one, which gives the same numbers.
public class LevelRandomEvents {

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    @SuppressWarnings("deprecation")
    public static void onLevelLoad(LevelEvent.Load evt) {
        if (!(evt.getLevel() instanceof Level level))
            return;
        try {
            // Level.random
            ObfuscationReflectionHelper.findField(Level.class, "f_46441_").set(level, RandomSource.createThreadSafe());
        } catch (ReflectiveOperationException | RuntimeException e) {
            ReignOfNether.LOGGER.error("Could not make the level's random generator thread-safe", e);
        }
    }
}
