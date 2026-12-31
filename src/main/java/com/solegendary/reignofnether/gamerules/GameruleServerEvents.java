package com.solegendary.reignofnether.gamerules;

import com.solegendary.reignofnether.ReignOfNether;
import com.solegendary.reignofnether.resources.ResourceCosts;
import com.solegendary.reignofnether.startpos.StartPosServerEvents;
import com.mojang.brigadier.context.ParsedArgument;
import com.mojang.brigadier.context.ParsedCommandNode;
import com.solegendary.reignofnether.items.RandomItemDropRule;
import com.solegendary.reignofnether.registrars.GameRuleRegistrar;
import com.solegendary.reignofnether.unit.UnitServerEvents;
import com.solegendary.reignofnether.unit.pathfinding.PathfinderWorkerPool;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.CommandEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.List;
import java.util.Map;

public class GameruleServerEvents {

    private static final int MIGRATION_VERSION = 1; // bump when adding a new one-time migration below
    private static final int LEGACY_MAX_POPULATION = 150;

    // one-time per world: maps made before the default changed have the old default saved in level.dat
    @SubscribeEvent
    public static void migrateGamerules(ServerStartedEvent evt) {
        ServerLevel level = evt.getServer().getLevel(Level.OVERWORLD);
        if (level == null)
            return;

        GameruleSaveData data = GameruleSaveData.getInstance(level);
        if (data.migrationVersion >= MIGRATION_VERSION)
            return;

        GameRules gameRules = evt.getServer().getGameRules();
        if (data.migrationVersion < 1 && gameRules.getInt(GameRuleRegistrar.MAX_POPULATION) == LEGACY_MAX_POPULATION) {
            gameRules.getRule(GameRuleRegistrar.MAX_POPULATION).set(ResourceCosts.DEFAULT_MAX_POPULATION, evt.getServer());
            UnitServerEvents.maxPopulation = ResourceCosts.DEFAULT_MAX_POPULATION;
            ReignOfNether.LOGGER.info("Migrated maxPopulation gamerule from " + LEGACY_MAX_POPULATION + " to " +
                ResourceCosts.DEFAULT_MAX_POPULATION);
        }
        data.migrationVersion = MIGRATION_VERSION;
        data.save();
    }

    @SubscribeEvent
    public static void onCommandUsed(CommandEvent evt) {
        List<ParsedCommandNode<CommandSourceStack>> nodes = evt.getParseResults().getContext().getNodes();
        if (nodes.size() <= 2)
            return;
        if (!nodes.get(0).getNode().getName().equals("gamerule"))
            return;

        if (nodes.get(1).getNode().getName().equals("maxPopulation")) {
            Map<String, ParsedArgument<CommandSourceStack, ?>> args = evt.getParseResults().getContext().getArguments();
            if (args.containsKey("value")) {
                UnitServerEvents.maxPopulation = (int) args.get("value").getResult();
                GameruleClientboundPacket.setMaxPopulation(UnitServerEvents.maxPopulation);
            }
        } else if (nodes.get(1).getNode().getName().equals("groundYLevel")) {
            Map<String, ParsedArgument<CommandSourceStack, ?>> args = evt.getParseResults().getContext().getArguments();
            if (args.containsKey("value")) {
                double groundYLevel = ((Integer) args.get("value").getResult()).doubleValue();
                GameruleClientboundPacket.setGroundYLevel((long) groundYLevel);
            }
        }  else if (nodes.get(1).getNode().getName().equals("flyingMaxYLevel")) {
            Map<String, ParsedArgument<CommandSourceStack, ?>> args = evt.getParseResults().getContext().getArguments();
            if (args.containsKey("value")) {
                double flyingMaxYLevel = ((Integer) args.get("value").getResult()).doubleValue();
                GameruleClientboundPacket.setFlyingMaxYLevel((long) flyingMaxYLevel);
            }
        } else if (nodes.get(1).getNode().getName().equals("neutralAggro")) {
            Map<String, ParsedArgument<CommandSourceStack, ?>> args = evt.getParseResults().getContext().getArguments();
            if (args.containsKey("value")) {
                boolean value = (boolean) args.get("value").getResult();
                GameruleClientboundPacket.setNeutralAggro(value);
            }
        } else if (nodes.get(1).getNode().getName().equals("allowBeacons")) {
            Map<String, ParsedArgument<CommandSourceStack, ?>> args = evt.getParseResults().getContext().getArguments();
            if (args.containsKey("value")) {
                boolean value = (boolean) args.get("value").getResult();
                GameruleClientboundPacket.setAllowBeacons(value);
            }
        } else if (nodes.get(1).getNode().getName().equals("pvpModesOnly")) {
            Map<String, ParsedArgument<CommandSourceStack, ?>> args = evt.getParseResults().getContext().getArguments();
            if (args.containsKey("value")) {
                boolean value = (boolean) args.get("value").getResult();
                GameruleClientboundPacket.setPvpModesOnly(value);
            }
        } else if (nodes.get(1).getNode().getName().equals("beaconWinMinutes")) {
            Map<String, ParsedArgument<CommandSourceStack, ?>> args = evt.getParseResults().getContext().getArguments();
            if (args.containsKey("value")) {
                double beaconWinMinutes = ((Integer) args.get("value").getResult()).doubleValue();
                GameruleClientboundPacket.setBeaconWinMinutes((long) beaconWinMinutes);
            }
        } else if (nodes.get(1).getNode().getName().equals("slantedBuilding")) {
            Map<String, ParsedArgument<CommandSourceStack, ?>> args = evt.getParseResults().getContext().getArguments();
            if (args.containsKey("value")) {
                boolean value = (boolean) args.get("value").getResult();
                GameruleClientboundPacket.setSlantedBuilding(value);
            }
        } else if (nodes.get(1).getNode().getName().equals("allowedHeroes")) {
            Map<String, ParsedArgument<CommandSourceStack, ?>> args = evt.getParseResults().getContext().getArguments();
            if (args.containsKey("value")) {
                double value = ((Integer) args.get("value").getResult()).doubleValue();
                GameruleClientboundPacket.setAllowedHeroes((long) value);
            }
        } else if (nodes.get(1).getNode().getName().equals("lockAlliances")) {
            Map<String, ParsedArgument<CommandSourceStack, ?>> args = evt.getParseResults().getContext().getArguments();
            if (args.containsKey("value")) {
                boolean value = (boolean) args.get("value").getResult();
                GameruleClientboundPacket.setLockAlliances(value);
            }
        } else if (nodes.get(1).getNode().getName().equals("hideEnemyPicks")) {
            Map<String, ParsedArgument<CommandSourceStack, ?>> args = evt.getParseResults().getContext().getArguments();
            if (args.containsKey("value")) {
                boolean value = (boolean) args.get("value").getResult();
                GameruleClientboundPacket.setHideEnemyPicks(value);
                StartPosServerEvents.syncAll(value); // the rule itself only changes after this event
            }
        } else if (nodes.get(1).getNode().getName().equals("scenarioMode")) {
            Map<String, ParsedArgument<CommandSourceStack, ?>> args = evt.getParseResults().getContext().getArguments();
            if (args.containsKey("value")) {
                boolean value = (boolean) args.get("value").getResult();
                GameruleClientboundPacket.setScenarioMode(value);
            }
        } else if (nodes.get(1).getNode().getName().equals("coopMode")) {
            Map<String, ParsedArgument<CommandSourceStack, ?>> args = evt.getParseResults().getContext().getArguments();
            if (args.containsKey("value")) {
                boolean value = (boolean) args.get("value").getResult();
                GameruleClientboundPacket.setCoopMode(value);
            }
        } else if (nodes.get(1).getNode().getName().equals("buildingsOutsideBorder")) {
            Map<String, ParsedArgument<CommandSourceStack, ?>> args = evt.getParseResults().getContext().getArguments();
            if (args.containsKey("value")) {
                boolean value = (boolean) args.get("value").getResult();
                GameruleClientboundPacket.setBuildingsOutsideBorder(value);
            }
        } else if (nodes.get(1).getNode().getName().equals("rtsPathfinding")) {
            Map<String, ParsedArgument<CommandSourceStack, ?>> args = evt.getParseResults().getContext().getArguments();
            if (args.containsKey("value")) {
                boolean value = (boolean) args.get("value").getResult();
                UnitServerEvents.rtsPathfinding = value;
                GameruleClientboundPacket.setRtsPathfinding(value);
            }
        } else if (nodes.get(1).getNode().getName().equals("pathfindingThreads")) {
            Map<String, ParsedArgument<CommandSourceStack, ?>> args = evt.getParseResults().getContext().getArguments();
            if (args.containsKey("value")) {
                int value = (int) args.get("value").getResult();
                PathfinderWorkerPool.requestResize(value);
            }
        } else if (nodes.get(1).getNode().getName().equals("pathfindingChunkBuildsPerTick")) {
            Map<String, ParsedArgument<CommandSourceStack, ?>> args = evt.getParseResults().getContext().getArguments();
            if (args.containsKey("value")) {
                int value = (int) args.get("value").getResult();
                PathfinderWorkerPool.setChunkBuildsPerTick(value);
            }
        } else if (nodes.get(1).getNode().getName().equals("animalSpawnYDiff")) {
            Map<String, ParsedArgument<CommandSourceStack, ?>> args = evt.getParseResults().getContext().getArguments();
            if (args.containsKey("value")) {
                double animalSpawnYDiff = ((Integer) args.get("value").getResult()).doubleValue();
                GameruleClientboundPacket.setAnimalSpawnYDiff((long) animalSpawnYDiff);
            }
        } else if (nodes.get(1).getNode().getName().equals("randomItemDrops")) {
            Map<String, ParsedArgument<CommandSourceStack, ?>> args = evt.getParseResults().getContext().getArguments();
            if (args.containsKey("value")) {
                double randomItemDrops = ((Integer) args.get("value").getResult()).doubleValue();
                randomItemDrops = Mth.clamp(randomItemDrops, 0, 2);
                GameruleClientboundPacket.setRandomItemDrops((long) randomItemDrops);
            }
        } else if (nodes.get(1).getNode().getName().equals("betaFeatures")) {
            Map<String, ParsedArgument<CommandSourceStack, ?>> args = evt.getParseResults().getContext().getArguments();
            if (args.containsKey("value")) {
                boolean value = (boolean) args.get("value").getResult();
                GameruleClientboundPacket.setBetaFeatures(value);
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerJoin(PlayerEvent.PlayerLoggedInEvent evt) {
        MinecraftServer server = evt.getEntity().level().getServer();
        if (server != null) {
            boolean logFalling = server.getGameRules().getRule(GameRuleRegistrar.LOG_FALLING).get();
            GameruleClientboundPacket.setLogFalling(logFalling);
            boolean neutralAggro = server.getGameRules().getRule(GameRuleRegistrar.NEUTRAL_AGGRO).get();
            GameruleClientboundPacket.setNeutralAggro(neutralAggro);
            int maxPopulation = server.getGameRules().getInt(GameRuleRegistrar.MAX_POPULATION);
            GameruleClientboundPacket.setMaxPopulation(maxPopulation);
            boolean unitGriefing = server.getGameRules().getRule(GameRuleRegistrar.DO_UNIT_GRIEFING).get();
            GameruleClientboundPacket.setUnitGriefing(unitGriefing);
            boolean playerGriefing = server.getGameRules().getRule(GameRuleRegistrar.DO_PLAYER_GRIEFING).get();
            GameruleClientboundPacket.setPlayerGriefing(playerGriefing);
            int groundYLevel = server.getGameRules().getRule(GameRuleRegistrar.GROUND_Y_LEVEL).get();
            GameruleClientboundPacket.setGroundYLevel(groundYLevel);
            int flyingMaxYLevel = server.getGameRules().getRule(GameRuleRegistrar.FLYING_MAX_Y_LEVEL).get();
            GameruleClientboundPacket.setFlyingMaxYLevel(flyingMaxYLevel);
            boolean allowBeacons = server.getGameRules().getRule(GameRuleRegistrar.ALLOW_BEACONS).get();
            GameruleClientboundPacket.setAllowBeacons(allowBeacons);
            boolean pvpModesOnly = server.getGameRules().getRule(GameRuleRegistrar.PVP_MODES_ONLY).get();
            GameruleClientboundPacket.setPvpModesOnly(pvpModesOnly);
            int beaconWinMinutes = server.getGameRules().getRule(GameRuleRegistrar.BEACON_WIN_MINUTES).get();
            GameruleClientboundPacket.setBeaconWinMinutes(beaconWinMinutes);
            boolean slantedBuilding = server.getGameRules().getRule(GameRuleRegistrar.SLANTED_BUILDING).get();
            GameruleClientboundPacket.setSlantedBuilding(slantedBuilding);
            int allowHeroes = server.getGameRules().getRule(GameRuleRegistrar.ALLOWED_HEROES).get();
            GameruleClientboundPacket.setAllowedHeroes(allowHeroes);
            boolean lockAlliances = server.getGameRules().getRule(GameRuleRegistrar.LOCK_ALLIANCES).get();
            GameruleClientboundPacket.setLockAlliances(lockAlliances);
            GameruleClientboundPacket.setHideEnemyPicks(server.getGameRules().getRule(GameRuleRegistrar.HIDE_ENEMY_PICKS).get());
            boolean scenarioMode = server.getGameRules().getRule(GameRuleRegistrar.SCENARIO_MODE).get();
            GameruleClientboundPacket.setScenarioMode(scenarioMode);
            boolean coopMode = server.getGameRules().getRule(GameRuleRegistrar.COOP_MODE).get();
            GameruleClientboundPacket.setCoopMode(coopMode);
            boolean buildingsOutsideBorder = server.getGameRules().getRule(GameRuleRegistrar.BUILDINGS_OUTSIDE_BORDER).get();
            GameruleClientboundPacket.setBuildingsOutsideBorder(buildingsOutsideBorder);
            boolean rtsPathfinding = server.getGameRules().getRule(GameRuleRegistrar.RTS_PATHFINDING).get();
            UnitServerEvents.rtsPathfinding = rtsPathfinding;
            GameruleClientboundPacket.setRtsPathfinding(rtsPathfinding);
            int animalSpawnYDiff = server.getGameRules().getRule(GameRuleRegistrar.ANIMAL_SPAWN_Y_DIFF).get();
            GameruleClientboundPacket.setAnimalSpawnYDiff(animalSpawnYDiff);
            int randomItemDrops = server.getGameRules().getRule(GameRuleRegistrar.RANDOM_ITEM_DROPS).get();
            GameruleClientboundPacket.setRandomItemDrops(randomItemDrops);
            boolean betaFeatures = server.getGameRules().getRule(GameRuleRegistrar.BETA_FEATURES).get();
            GameruleClientboundPacket.setBetaFeatures(betaFeatures);
        }
    }
}