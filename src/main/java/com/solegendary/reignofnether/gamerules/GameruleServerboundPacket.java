package com.solegendary.reignofnether.gamerules;

import com.solegendary.reignofnether.rtsmap.RTSMapInfoServerEvents;
import com.solegendary.reignofnether.player.PlayerServerEvents;
import com.solegendary.reignofnether.startpos.StartPosServerEvents;
import com.solegendary.reignofnether.ReignOfNether;
import com.solegendary.reignofnether.registrars.GameRuleRegistrar;
import com.solegendary.reignofnether.registrars.PacketHandler;
import com.solegendary.reignofnether.unit.UnitServerEvents;
import net.minecraft.network.FriendlyByteBuf;
import com.solegendary.reignofnether.fogofwar.FogOfWarServerEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.Mth;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameRules;
import net.minecraftforge.network.NetworkEvent;

import java.util.EnumSet;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Supplier;

public class GameruleServerboundPacket {

    GameruleAction action;
    String playerName;
    Long value;

    public static void setLogFalling(boolean logFalling) {
        PacketHandler.INSTANCE.sendToServer(
            new GameruleServerboundPacket(GameruleAction.SET_LOG_FALLING, "", logFalling ? 1L : 0L));
    }
    public static void setNeutralAggro(boolean neutralAggro) {
        PacketHandler.INSTANCE.sendToServer(
                new GameruleServerboundPacket(GameruleAction.SET_NEUTRAL_AGGRO, "", neutralAggro ? 1L : 0L));
    }
    public static void setMaxPopulation(long maxPopulation) {
        PacketHandler.INSTANCE.sendToServer(
            new GameruleServerboundPacket(GameruleAction.SET_MAX_POPULATION, "", maxPopulation));
    }
    public static void setUnitGriefing(boolean unitGriefing) {
        PacketHandler.INSTANCE.sendToServer(
            new GameruleServerboundPacket(GameruleAction.SET_UNIT_GRIEFING, "", unitGriefing ? 1L : 0L));
    }
    public static void setPlayerGriefing(boolean playerGriefing) {
        PacketHandler.INSTANCE.sendToServer(
            new GameruleServerboundPacket(GameruleAction.SET_PLAYER_GRIEFING, "", playerGriefing ? 1L : 0L));
    }
    public static void setGroundYLevel(long groundYLevel) {
        PacketHandler.INSTANCE.sendToServer(
            new GameruleServerboundPacket(GameruleAction.SET_GROUND_Y_LEVEL, "", groundYLevel));
    }
    public static void setFlyingMaxYLevel(long flyingMaxYLevel) {
        PacketHandler.INSTANCE.sendToServer(
            new GameruleServerboundPacket(GameruleAction.SET_FLYING_MAX_Y_LEVEL, "", flyingMaxYLevel));
    }
    public static void setAllowBeacons(boolean allowBeacons) {
        PacketHandler.INSTANCE.sendToServer(
            new GameruleServerboundPacket(GameruleAction.SET_ALLOW_BEACONS, "", allowBeacons ? 1L : 0L));
    }
    public static void setPvpModesOnly(boolean pvpModesOnly) {
        PacketHandler.INSTANCE.sendToServer(
            new GameruleServerboundPacket(GameruleAction.SET_PVP_MODES_ONLY, "", pvpModesOnly ? 1L : 0L));
    }
    public static void setBeaconWinMinutes(long beaconWinMinutes) {
        PacketHandler.INSTANCE.sendToServer(
                new GameruleServerboundPacket(GameruleAction.SET_BEACON_WIN_MINUTES, "", beaconWinMinutes));
    }
    public static void setSlantedBuilding(boolean slantedBuilding) {
        PacketHandler.INSTANCE.sendToServer(
                new GameruleServerboundPacket(GameruleAction.SET_SLANTED_BUILDING, "", slantedBuilding ? 1L : 0L));
    }
    public static void setAllowedHeroes(long allowedHeroes) {
        PacketHandler.INSTANCE.sendToServer(
                new GameruleServerboundPacket(GameruleAction.SET_ALLOWED_HEROES, "", allowedHeroes));
    }
    public static void setLockAlliances(boolean lockAlliances) {
        PacketHandler.INSTANCE.sendToServer(
                new GameruleServerboundPacket(GameruleAction.SET_LOCK_ALLIANCES, "", lockAlliances ? 1L : 0L));
    }
    public static void setFogOfWar(boolean fog) {
        PacketHandler.INSTANCE.sendToServer(
                new GameruleServerboundPacket(GameruleAction.SET_FOG_OF_WAR, "", fog ? 1L : 0L));
    }
    public static void setHideEnemyPicks(boolean hideEnemyPicks) {
        PacketHandler.INSTANCE.sendToServer(
                new GameruleServerboundPacket(GameruleAction.SET_HIDE_ENEMY_PICKS, "", hideEnemyPicks ? 1L : 0L));
    }
    public static void setCoopMode(boolean coopMode) {
        PacketHandler.INSTANCE.sendToServer(
                new GameruleServerboundPacket(GameruleAction.SET_COOP_MODE, "", coopMode ? 1L : 0L));
    }
    public static void setRtsPathfinding(boolean rtsPathfinding) {
        PacketHandler.INSTANCE.sendToServer(
                new GameruleServerboundPacket(GameruleAction.SET_RTS_PATHFINDING, "", rtsPathfinding ? 1L : 0L));
    }
    public static void setAnimalSpawnYDiff(long animalSpawnYDiff) {
        PacketHandler.INSTANCE.sendToServer(
                new GameruleServerboundPacket(GameruleAction.SET_ANIMAL_SPAWN_Y_DIFF, "", animalSpawnYDiff));
    }
    public static void setRandomItemDrops(long randomItemDrops) {
        PacketHandler.INSTANCE.sendToServer(
                new GameruleServerboundPacket(GameruleAction.SET_RANDOM_ITEM_DROPS, "", randomItemDrops));
    }
    public static void setBetaFeatures(boolean betaFeatures) {
        PacketHandler.INSTANCE.sendToServer(
                new GameruleServerboundPacket(GameruleAction.SET_BETA_FEATURES, "", betaFeatures ? 1L : 0L));
    }

    public static void setSoldiersPerTeam(long soldiersPerTeam) {
        PacketHandler.INSTANCE.sendToServer(
                new GameruleServerboundPacket(GameruleAction.SET_SOLDIERS_PER_TEAM, "", soldiersPerTeam));
    }
    public static void setCoCommanders(boolean coCommanders) {
        PacketHandler.INSTANCE.sendToServer(
                new GameruleServerboundPacket(GameruleAction.SET_CO_COMMANDERS, "", coCommanders ? 1L : 0L));
    }
    public static void setSoldierRespawnSeconds(long seconds) {
        PacketHandler.INSTANCE.sendToServer(
                new GameruleServerboundPacket(GameruleAction.SET_SOLDIER_RESPAWN_SECONDS, "", seconds));
    }
    public static void setAllChat(boolean allChat) {
        PacketHandler.INSTANCE.sendToServer(
                new GameruleServerboundPacket(GameruleAction.SET_ALL_CHAT, "", allChat ? 1L : 0L));
    }
    public static void setMaxPauses(long maxPauses) {
        PacketHandler.INSTANCE.sendToServer(
                new GameruleServerboundPacket(GameruleAction.SET_MAX_PAUSES, "", maxPauses));
    }

    public GameruleServerboundPacket(GameruleAction action, String playerName, Long value) {
        this.action = action;
        this.playerName = playerName;
        this.value = value;
    }

    public GameruleServerboundPacket(FriendlyByteBuf buffer) {
        this.action = buffer.readEnum(GameruleAction.class);
        this.playerName = buffer.readUtf();
        this.value = Math.max(Integer.MIN_VALUE, Math.min(Integer.MAX_VALUE, buffer.readLong()));
    }

    public void encode(FriendlyByteBuf buffer) {
        buffer.writeEnum(this.action);
        buffer.writeUtf(this.playerName);
        buffer.writeLong(this.value);
    }


    // rules the match host can change from the match setup screen without being a full operator
    private static final Set<GameruleAction> LOBBY_RULES = EnumSet.of(
            GameruleAction.SET_HIDE_ENEMY_PICKS,
            GameruleAction.SET_FOG_OF_WAR,
            GameruleAction.SET_MAX_POPULATION,
            GameruleAction.SET_ALLOWED_HEROES,
            GameruleAction.SET_RANDOM_ITEM_DROPS,
            GameruleAction.SET_NEUTRAL_AGGRO,
            GameruleAction.SET_LOCK_ALLIANCES,
            GameruleAction.SET_ALLOW_BEACONS,
            GameruleAction.SET_BEACON_WIN_MINUTES,
            GameruleAction.SET_SOLDIERS_PER_TEAM,
            GameruleAction.SET_CO_COMMANDERS,
            GameruleAction.SET_SOLDIER_RESPAWN_SECONDS,
            GameruleAction.SET_ALL_CHAT,
            GameruleAction.SET_MAX_PAUSES
    );

    // server-side packet-consuming functions
    public boolean handle(Supplier<NetworkEvent.Context> ctx) {
        final var success = new AtomicBoolean(false);
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player == null) {
                ReignOfNether.LOGGER.warn("GameruleServerboundPacket: Sender was null");
                success.set(false);
                return;
            }
            // the match setup's rules are also open to the match host (op 2 or the singleplayer/P2P host)
            else if (!player.hasPermissions(4) && !(LOBBY_RULES.contains(action) && StartPosServerEvents.isHost(player)
                    && PlayerServerEvents.rtsPlayers.isEmpty() && !StartPosServerEvents.isStartingGame())) {
                ReignOfNether.LOGGER.warn("GameruleServerboundPacket: Tried to process packet from " + player.getName() + " with insufficient permissions");
                success.set(false);
                return;
            }
            MinecraftServer server = player.level().getServer();
            GameRules gameRules = player.level().getGameRules();
            boolean booleanValue = value == 1L;

            ReignOfNether.LOGGER.info("[Gamerule] {} set {} to {} (value: {})", player.getName(), action, booleanValue ? "ON" : "OFF", value);

            switch (action) {
                case SET_LOG_FALLING -> {
                    gameRules.getRule(GameRuleRegistrar.LOG_FALLING).set(booleanValue, server);
                    GameruleClientboundPacket.setLogFalling(booleanValue);
                }
                case SET_NEUTRAL_AGGRO -> {
                    gameRules.getRule(GameRuleRegistrar.NEUTRAL_AGGRO).set(booleanValue, server);
                    GameruleClientboundPacket.setNeutralAggro(booleanValue);
                }
                case SET_MAX_POPULATION -> {
                    UnitServerEvents.maxPopulation = Math.toIntExact(value);
                    gameRules.getRule(GameRuleRegistrar.MAX_POPULATION).set(UnitServerEvents.maxPopulation, server);
                    GameruleClientboundPacket.setMaxPopulation(UnitServerEvents.maxPopulation);
                }
                case SET_UNIT_GRIEFING -> {
                    gameRules.getRule(GameRuleRegistrar.DO_UNIT_GRIEFING).set(booleanValue, server);
                    GameruleClientboundPacket.setUnitGriefing(booleanValue);
                }
                case SET_PLAYER_GRIEFING -> {
                    gameRules.getRule(GameRuleRegistrar.DO_PLAYER_GRIEFING).set(booleanValue, server);
                    GameruleClientboundPacket.setPlayerGriefing(booleanValue);
                }
                case SET_GROUND_Y_LEVEL -> {
                    gameRules.getRule(GameRuleRegistrar.GROUND_Y_LEVEL).set(Math.toIntExact(value), server);
                    GameruleClientboundPacket.setGroundYLevel(value);
                }
                case SET_FLYING_MAX_Y_LEVEL -> {
                    gameRules.getRule(GameRuleRegistrar.FLYING_MAX_Y_LEVEL).set(Math.toIntExact(value), server);
                    GameruleClientboundPacket.setFlyingMaxYLevel(value);
                }
                case SET_ALLOW_BEACONS -> {
                    gameRules.getRule(GameRuleRegistrar.ALLOW_BEACONS).set(booleanValue, server);
                    GameruleClientboundPacket.setAllowBeacons(booleanValue);
                }
                case SET_PVP_MODES_ONLY -> {
                    gameRules.getRule(GameRuleRegistrar.PVP_MODES_ONLY).set(booleanValue, server);
                    GameruleClientboundPacket.setPvpModesOnly(booleanValue);
                }
                case SET_BEACON_WIN_MINUTES -> {
                    gameRules.getRule(GameRuleRegistrar.BEACON_WIN_MINUTES).set(Math.toIntExact(value), server);
                    GameruleClientboundPacket.setBeaconWinMinutes(value);
                }
                case SET_SLANTED_BUILDING -> {
                    gameRules.getRule(GameRuleRegistrar.SLANTED_BUILDING).set(booleanValue, server);
                    GameruleClientboundPacket.setSlantedBuilding(booleanValue);
                }
                case SET_ALLOWED_HEROES -> {
                    gameRules.getRule(GameRuleRegistrar.ALLOWED_HEROES).set(Math.toIntExact(value), server);
                    GameruleClientboundPacket.setAllowedHeroes(value);
                }
                case SET_LOCK_ALLIANCES -> {
                    boolean locked = booleanValue || RTSMapInfoServerEvents.isTeamMode();
                    gameRules.getRule(GameRuleRegistrar.LOCK_ALLIANCES).set(locked, server);
                    GameruleClientboundPacket.setLockAlliances(locked);
                }
                case SET_FOG_OF_WAR -> FogOfWarServerEvents.setEnabled(booleanValue);
                case SET_HIDE_ENEMY_PICKS -> {
                    gameRules.getRule(GameRuleRegistrar.HIDE_ENEMY_PICKS).set(booleanValue, server);
                    GameruleClientboundPacket.setHideEnemyPicks(booleanValue);
                    StartPosServerEvents.syncAll(booleanValue);
                }
                case SET_COOP_MODE -> {
                    gameRules.getRule(GameRuleRegistrar.COOP_MODE).set(booleanValue, server);
                    GameruleClientboundPacket.setCoopMode(booleanValue);
                }
                case SET_RTS_PATHFINDING -> {
                    gameRules.getRule(GameRuleRegistrar.RTS_PATHFINDING).set(booleanValue, server);
                    UnitServerEvents.rtsPathfinding = booleanValue;
                    GameruleClientboundPacket.setRtsPathfinding(booleanValue);
                }
                case SET_ANIMAL_SPAWN_Y_DIFF -> {
                    gameRules.getRule(GameRuleRegistrar.ANIMAL_SPAWN_Y_DIFF).set(Math.toIntExact(value), server);
                    GameruleClientboundPacket.setAnimalSpawnYDiff(value);
                }
                case SET_RANDOM_ITEM_DROPS -> {
                    gameRules.getRule(GameRuleRegistrar.RANDOM_ITEM_DROPS).set(Math.toIntExact(value), server);
                    GameruleClientboundPacket.setRandomItemDrops(value);
                }
                case SET_BETA_FEATURES -> {
                    gameRules.getRule(GameRuleRegistrar.BETA_FEATURES).set(booleanValue, server);
                    GameruleClientboundPacket.setBetaFeatures(booleanValue);
                }
                case SET_SOLDIERS_PER_TEAM -> {
                    gameRules.getRule(GameRuleRegistrar.SOLDIERS_PER_TEAM).set((int) Mth.clamp(value, 0, GameRuleRegistrar.MAX_SOLDIERS_PER_TEAM), server);
                    GameruleClientboundPacket.setSoldiersPerTeam(gameRules.getInt(GameRuleRegistrar.SOLDIERS_PER_TEAM));
                    StartPosServerEvents.trimJoins();
                }
                case SET_CO_COMMANDERS -> {
                    gameRules.getRule(GameRuleRegistrar.CO_COMMANDERS).set(booleanValue, server);
                    GameruleClientboundPacket.setCoCommanders(booleanValue);
                    StartPosServerEvents.trimJoins();
                }
                case SET_SOLDIER_RESPAWN_SECONDS -> {
                    gameRules.getRule(GameRuleRegistrar.SOLDIER_RESPAWN_SECONDS).set((int) Mth.clamp(value, 0, GameRuleRegistrar.MAX_SOLDIER_RESPAWN_SECONDS), server);
                    GameruleClientboundPacket.setSoldierRespawnSeconds(gameRules.getInt(GameRuleRegistrar.SOLDIER_RESPAWN_SECONDS));
                }
                case SET_ALL_CHAT -> {
                    gameRules.getRule(GameRuleRegistrar.ALL_CHAT).set(booleanValue, server);
                    GameruleClientboundPacket.setAllChat(booleanValue);
                }
                case SET_MAX_PAUSES -> {
                    gameRules.getRule(GameRuleRegistrar.MAX_PAUSES).set((int) Mth.clamp(value, 0, GameRuleRegistrar.MAX_PAUSES_LIMIT), server);
                    GameruleClientboundPacket.setMaxPauses(gameRules.getInt(GameRuleRegistrar.MAX_PAUSES));
                }
            }
            success.set(true);
        });
        ctx.get().setPacketHandled(true);
        return success.get();
    }
}