package com.solegendary.reignofnether.survival.special;

import com.solegendary.reignofnether.ReignOfNether;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.GenericDirtMessageScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.level.storage.LevelResource;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.OptionalLong;
import java.util.Random;
import java.util.stream.Stream;

// client only: leaves this world, makes a new one with the same settings, joins it and deletes the old one
class NextWorld {
    static void go(String name) {
        Minecraft mc = Minecraft.getInstance();
        MinecraftServer server = mc.getSingleplayerServer();
        if (server == null || mc.level == null)
            return;
        Path oldFolder = folderOf(server);
        try {
            LevelSettings old = server.getWorldData().getLevelSettings();
            LevelSettings settings = new LevelSettings(name, old.gameType(), old.hardcore(), old.difficulty(), old.allowCommands(),
                    old.gameRules().copy(), old.getDataConfiguration());
            WorldOptions options = server.getWorldData().worldGenOptions().withSeed(OptionalLong.of(new Random().nextLong()));
            String folder = name.replaceAll("[^A-Za-z0-9]", "_") + "_" + System.currentTimeMillis();

            // the same as "Save and quit to title"
            mc.level.disconnect();
            mc.clearLevel(new GenericDirtMessageScreen(Component.translatable(Run.KEY + "travelling")));
            // the same as "Create new world" with the default world type
            mc.createWorldOpenFlows().createFreshLevel(folder, settings, options, WorldPresets::createNormalWorldDimensions);
        } catch (Exception | LinkageError e) {
            ReignOfNether.LOGGER.error("couldn't make the next world", e);
        }
        MinecraftServer next = mc.getSingleplayerServer();
        if (next == null) {
            // the run is saved, so a world made by hand can still carry it on; the old world stays too
            mc.setScreen(new TitleScreen());
        } else if (next != server && !oldFolder.equals(folderOf(next))) {
            // only now that the new world is really there
            new Thread(() -> delete(oldFolder), "RTS old world cleanup").start();
        }
    }

    private static Path folderOf(MinecraftServer server) {
        return server.getWorldPath(LevelResource.ROOT).toAbsolutePath().normalize();
    }

    private static void delete(Path world) {
        // nothing but a world inside of the saves folder
        if (world.getParent() == null || !world.getParent().getFileName().toString().equals("saves") ||
                !Files.isRegularFile(world.resolve("level.dat")))
            return;
        for (int attempt = 0; attempt < 5 && Files.exists(world); attempt++) {
            try {
                Thread.sleep(3000); // something may still be finishing up in there
                try (Stream<Path> files = Files.walk(world)) { // doesn't follow links
                    for (Path file : files.sorted(Comparator.reverseOrder()).toList())
                        Files.deleteIfExists(file);
                }
                ReignOfNether.LOGGER.info("Deleted the previous world of this run: " + world);
            } catch (InterruptedException e) {
                return;
            } catch (Exception e) {
                ReignOfNether.LOGGER.warn("Could not delete all of " + world + " yet: " + e);
            }
        }
    }
}
