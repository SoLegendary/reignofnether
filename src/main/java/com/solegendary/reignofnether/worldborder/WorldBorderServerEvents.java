package com.solegendary.reignofnether.worldborder;

import com.solegendary.reignofnether.ReignOfNether;
import com.solegendary.reignofnether.fogofwar.FogChunkSnapshot;
import com.solegendary.reignofnether.loading.LoadProgress;
import com.solegendary.reignofnether.minimap.MapColourServerEvents;
import com.solegendary.reignofnether.gamerules.GameruleClientboundPacket;
import com.solegendary.reignofnether.player.PlayerServerEvents;
import com.solegendary.reignofnether.registrars.GameRuleRegistrar;
import com.solegendary.reignofnether.unit.UnitServerEvents;
import com.solegendary.reignofnether.unit.pathfinding.PathfinderConfig;
import com.solegendary.reignofnether.unit.pathfinding.WalkabilityGrid;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraftforge.event.entity.player.PlayerEvent;
import com.solegendary.reignofnether.player.PlayerRole;
import com.solegendary.reignofnether.player.PlayerRoles;
import com.solegendary.reignofnether.util.WorldState;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public class WorldBorderServerEvents {

    // A world border this small (blocks) means the map was purpose-built for RoN RTS: it's "RTS-optimised".
    // 1280 = 80x80 chunks. We never change the border - we only read it as the signal to switch the map into
    // RTS-optimised mode (improved pathfinding + navmesh precompute). A vanilla map's border is ~60M wide, so
    // it stays on vanilla pathfinding untouched. The whole bounded play area fits in the walkability cache
    // (see PathfinderConfig.MAX_CACHED_CHUNKS), which is what makes the full-map precompute worthwhile.
    public static final int RTS_OPTIMIZED_BORDER = 1280;

    public static boolean prewarmedNavmesh = false;
    static {
        WorldState.onServerReset(() -> prewarmedNavmesh = false);
    }

    // A small world border is the signal that a map was purpose-built for RoN RTS. Fog of war and the
    // improved pathfinding/navmesh precompute both key off this: the whole play area is bounded, so it
    // fits in caches and can be snapshotted in full (see FogChunkSnapshot).
    public static boolean isRtsOptimisedMap(ServerLevel level) {
        return level != null && level.getWorldBorder().getSize() <= RTS_OPTIMIZED_BORDER;
    }

    // an RTS map is played from the RTS view, which needs spectator; the loading screen then turns that view on.
    // Soldiers fight on foot, so they keep their mode
    @SubscribeEvent
    public static void onPlayerJoin(PlayerEvent.PlayerLoggedInEvent evt) {
        if (!(evt.getEntity() instanceof ServerPlayer sp) || !isRtsOptimisedMap(sp.serverLevel())
                || PlayerRoles.roleOf(sp.getName().getString()) == PlayerRole.SOLDIER)
            return;
        GameType mode = sp.gameMode.getGameModeForPlayer();
        if (mode == GameType.SURVIVAL || mode == GameType.ADVENTURE)
            sp.setGameMode(GameType.SPECTATOR);
    }

    // statics outlive the world: clear them so the next world opened in this game starts clean

    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent evt) {
        MinecraftServer server = evt.getServer();
        ServerLevel level = server.getLevel(Level.OVERWORLD);
        if (level == null)
            return;

        WorldBorder border = level.getWorldBorder();
        // A small world border marks an RTS-optimised map; a vanilla-sized border is left fully untouched.
        if (!isRtsOptimisedMap(level))
            return;

        ReignOfNether.LOGGER.info(
                "RTS-optimised map detected (world border = {} blocks) - enabling improved pathfinding + navmesh precompute",
                (int) border.getSize());

        // Turn the rtsPathfinding gamerule on for this map (the gamerule's own default stays off, so
        // vanilla maps are unaffected) and mirror it to the server flag + any clients, reusing the existing
        // gamerule plumbing. At server-start there are no clients yet; player-join sync handles late joiners.
        server.getGameRules().getRule(GameRuleRegistrar.RTS_PATHFINDING).set(true, server);
        UnitServerEvents.rtsPathfinding = true;
        GameruleClientboundPacket.setRtsPathfinding(true);

        // Elevate the per-tick warm budget across the prewarm load window, restoring the configured value
        // after. (The synchronous prewarm loop below bypasses this budget; this only affects any runtime
        // warming that occurs during loading.)
        // the map first: it loads every chunk in the border, which the navmesh and fog snapshot then reuse
        MapColourServerEvents.build(level);
        int configuredBudget = PathfinderConfig.maxChunkBuildsPerTick;
        PathfinderConfig.maxChunkBuildsPerTick = PathfinderConfig.CHUNK_BUILDS_PER_TICK_PREWARM;
        try {
            prewarmNavmesh(level, border);
        } finally {
            PathfinderConfig.maxChunkBuildsPerTick = configuredBudget;
        }
        // only a saved match being resumed needs its snapshot now: the one it left on disk, or a new one if that is
        // gone. Otherwise the terrain can still be edited, so it's taken when the match starts (PlayerServerEvents)
        if (PlayerServerEvents.isGameActive()) {
            FogChunkSnapshot.rebuildIndex(level);
            if (!FogChunkSnapshot.hasAny())
                FogChunkSnapshot.captureFogChunks(level);
        }
        LoadProgress.finished = true;
    }

    // Force-load and classify every chunk inside the world border so the navmesh is fully warm before play.
    // Synchronous by design: this is the load-time "prepare the world" phase, paid up front and bounded by the
    // (small) RTS-optimised border. The cache is sized to hold all of it, so the prewarm never evicts itself.
    private static void prewarmNavmesh(ServerLevel level, WorldBorder border) {
        WalkabilityGrid grid = WalkabilityGrid.get(level);

        int cxMin = (int) Math.floor((border.getCenterX() - border.getSize() / 2.0) / 16.0);
        int cxMax = (int) Math.floor((border.getCenterX() + border.getSize() / 2.0) / 16.0);
        int czMin = (int) Math.floor((border.getCenterZ() - border.getSize() / 2.0) / 16.0);
        int czMax = (int) Math.floor((border.getCenterZ() + border.getSize() / 2.0) / 16.0);

        int total = (cxMax - cxMin + 1) * (czMax - czMin + 1);
        ReignOfNether.LOGGER.info("Prewarming RTS navmesh: {} chunks within world border ({}..{}, {}..{})...",
                total, cxMin, cxMax, czMin, czMax);

        LoadProgress.begin(LoadProgress.Step.NAVMESH, total);
        long startMs = System.currentTimeMillis();
        int done = 0;
        int nextProgress = 10; // log at ~every 10%

        for (int cx = cxMin; cx <= cxMax; cx++) {
            for (int cz = czMin; cz <= czMax; cz++) {
                try {
                    // Force-load/generate the chunk so its block states are readable, then classify a
                    // surface-aligned Y band around its terrain height.
                    ChunkAccess chunk = level.getChunk(cx, cz, ChunkStatus.FULL, true);
                    int[] band = surfaceBand(chunk);
                    grid.getOrBuild(level, cx, cz, band[0], band[1]);
                } catch (Throwable t) {
                    ReignOfNether.LOGGER.error("Navmesh prewarm failed for chunk ({}, {})", cx, cz, t);
                }
                done++;
                LoadProgress.done = done;
                int pct = (int) (100L * done / total);
                if (pct >= nextProgress) {
                    ReignOfNether.LOGGER.info("Prewarming RTS navmesh: {}% ({}/{} chunks)", pct, done, total);
                    nextProgress = pct - (pct % 10) + 10;
                }
            }
        }

        ReignOfNether.LOGGER.info("Prewarmed RTS navmesh: {} chunks in {} ms",
                total, System.currentTimeMillis() - startMs);

        prewarmedNavmesh = true;
    }

    // Y band to classify for a chunk: span the chunk's surface heights (sampled at its corners + centre) and
    // pad to the pathfinder's vertical window so a unit pathing across this chunk has headroom above/below.
    // The pad below must match what runtime requests want (ChunkSnapshot.regionFor pads refY by
    // VERTICAL_RADIUS + SLACK both ways, and refY ~= the surface feet Y this heightmap returns) - a shallower
    // prewarm band fails covers() on first touch and every prewarmed chunk gets union-rebuilt, wasting the prewarm.
    private static int[] surfaceBand(ChunkAccess chunk) {
        int[] xs = {0, 15, 0, 15, 8};
        int[] zs = {0, 0, 15, 15, 8};
        int minSurf = Integer.MAX_VALUE;
        int maxSurf = Integer.MIN_VALUE;
        for (int i = 0; i < xs.length; i++) {
            int h = chunk.getHeight(Heightmap.Types.WORLD_SURFACE, xs[i], zs[i]);
            if (h < minSurf) minSurf = h;
            if (h > maxSurf) maxSurf = h;
        }
        int band = PathfinderConfig.VERTICAL_RADIUS + PathfinderConfig.VERTICAL_WINDOW_SLACK;
        int minY = Math.max(chunk.getMinBuildHeight(), minSurf - band);
        int maxY = Math.min(chunk.getMaxBuildHeight(), maxSurf + band);
        return new int[]{minY, maxY};
    }
}
