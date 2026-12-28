package com.solegendary.reignofnether.unit.pathfinding;

import com.solegendary.reignofnether.ReignOfNether;
import com.solegendary.reignofnether.unit.units.monsters.SpiderUnit;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.pathfinder.BlockPathTypes;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.function.BooleanSupplier;

// Facade: turn a (mob, target) into a vanilla Path delivered to a callback.
// Snaps the goal, captures a snapshot, hands it to the worker pool.
public final class RtsPathfinder {
    private RtsPathfinder() {}

    public static final byte TYPE_VANILLA = 0;
    public static final byte TYPE_ASTAR = 1;
    public static final byte TYPE_FAILED = 2;

    public static final int SNAP_RADIUS = 4;

    // `valid` is checked on the main thread before a parked request warms its chunks: it bundles the
    // mob's liveness with the requesting goal's current request-seq, so a superseded order is dropped
    // before it burns chunk-build budget (see PathfinderWorkerPool.processBuildQueue).
    public static void requestPath(Mob mob, BlockPos target, int reach, MobilityClass mobility, BooleanSupplier valid, PathCallback onReady) {
        requestPath(mob, mob.blockPosition(), target, reach, mobility, valid, onReady);
    }

    // as if the mob stood at start (the bots measure walks between two spots with a worker's size and mobility)
    public static void requestPath(Mob mob, BlockPos start, BlockPos target, int reach, MobilityClass mobility, BooleanSupplier valid, PathCallback onReady) {
        Level level = mob.level();
        if (isUnloaded(level, start) || isUnloaded(level, target)) {
            onReady.onPath(null, false);
            return;
        }
        int clearanceCells = Math.max(2, Mth.ceil(mob.getBbHeight()));
        float fireCost = fireCostFor(mob);
        // Only spiders with wall-climbing toggled on may scale vertical walls; PoisonSpiderUnit inherits this.
        boolean canClimb = mob instanceof SpiderUnit su && su.isWallClimbing();
        int footprintRadius = footprintRadiusFor(mob);
        // Snap the start too: a unit standing on a slab/dais edge or still falling (eg. a hero just spawned on
        // its altar) is a block off its node 0, and narrow units can't advance to a node 1 block above/below,
        // so they spun in place until moved by hand.
        // Rank candidates from the unit's real position, not its cell centre: a unit pressed against one side of a
        // thin wall that shares its cell (eg. a glass pane) must snap to the cell on ITS side, or the path's first
        // node is across the pane and it walks into it.
        BlockPos surfaceStart = surfaceOf(level, start);
        start = snapToWalkable(level, surfaceStart, mobility, footprintRadius, clearanceCells, fireCost, 1,
                new Vec3(mob.getX(), surfaceStart.getY(), mob.getZ()));
        // Snap the goal onto a standable cell. If none exists nearby (eg. an airborne canopy leaf) the goal is
        // unreachable as an exact cell: path best-effort with a capped budget so A* can't flood MAX_RADIUS
        // proving the obvious (the 250ms freeze on leaf orders).
        target = surfaceOf(level, target);
        BlockPos snapped = findStandable(level, target, mobility, footprintRadius, clearanceCells, fireCost, SNAP_RADIUS);
        boolean reachableGoal = snapped != null;
        if (reachableGoal) target = snapped;
        int maxNodes = reachableGoal ? PathfinderConfig.MAX_NODES : PathfinderConfig.MAX_NODES_UNREACHABLE_GOAL;
        if (PathfinderWorkerPool.isInitialised()) {
            PathfinderWorkerPool.submit(level, start, target, reach, mobility, clearanceCells, footprintRadius, fireCost, canClimb, maxNodes, valid, onReady);
        } else {
            try {
                int dilation = PathfinderConfig.dilationFor(start, target);
                ChunkSnapshot snap = ChunkSnapshot.capture(level, start, target, dilation, mobility, clearanceCells, footprintRadius, fireCost, canClimb);
                GridAStar.Result r = GridAStar.search(snap, start, target, reach, PathfinderConfig.MAX_RADIUS, maxNodes);
                onReady.onPath(PathConverter.toMcPath(r.waypoints, target, r.reached, snap), false);
            } catch (Throwable t) {
                ReignOfNether.LOGGER.error("Sync pathfinder failed", t);
                onReady.onPath(null, false);
            }
        }
    }

    // Cell on top of the water column bp is in, or bp if it isn't in water. A sinking unit or a click on a lake
    // bed can be further below the surface than either snap radius reaches, and only the surface is walkable.
    private static BlockPos surfaceOf(Level level, BlockPos bp) {
        while (WalkabilityBuilder.coversFluid(level.getFluidState(bp.above()))) bp = bp.above();
        return level.getFluidState(bp).is(FluidTags.WATER) ? bp.above() : bp;
    }

    // Tile footprint radius, vanilla style: floor(width + 1) - 1. 0 for a <=1-wide unit, 1 for a bear. Shared
    // by requestPath and the debug overlay so the overlay scores cells exactly like A*. A climbing spider is
    // pathed 1-wide (radius 0): a 3x3 footprint overhangs a cliff edge, so the climb could never connect to the
    // plateau; 1-wide fixes that and is cheaper (skips the per-node wideFits check).
    public static int footprintRadiusFor(Mob mob) {
        if (mob instanceof SpiderUnit su && su.isWallClimbing()) return 0;
        return Math.max(0, Mth.floor(mob.getBbWidth() + 1.0f) - 1);
    }

    // Fire/magma cost: DAMAGE_FIRE malus + per-unit fire immunity, so fire-immune units cross freely and others
    // route around. Called once per request (not per A* cell) since fireImmune() can do an expensive lookup.
    private static float fireCostFor(Mob mob) {
        if (mob.fireImmune()) return 1.0f;
        float malus = mob.getPathfindingMalus(BlockPathTypes.DAMAGE_FIRE);
        return malus <= 0f ? 1.0f : PathfinderConfig.FIRE_AVOID_COST;
    }

    // Nearest standable cell within `radius` of bp (bp itself if already standable), or null if none - the goal
    // is then unreachable as an exact cell (eg. an airborne leaf with no ground within reach). Callers treat
    // null as "approach best-effort, don't flood".
    @Nullable
    public static BlockPos findStandable(Level level, BlockPos bp, MobilityClass mobility, int footprintRadius,
                                         int clearanceCells, float fireCost, int radius) {
        return findStandable(level, bp, mobility, footprintRadius, clearanceCells, fireCost, radius, null);
    }

    // `from` (if given) is where the unit actually is: candidates are ranked by distance to it rather than to bp's
    // cell centre, so which of several equally-near cells wins depends on the side the unit is really on.
    @Nullable
    public static BlockPos findStandable(Level level, BlockPos bp, MobilityClass mobility, int footprintRadius,
                                         int clearanceCells, float fireCost, int radius, @Nullable Vec3 from) {
        double fromX = from != null ? from.x : bp.getX() + 0.5;
        double fromZ = from != null ? from.z : bp.getZ() + 0.5;
        // snap over a small snapshot so the goal reuses the exact walkability + footprint logic A* uses (so the
        // snapped goal is never a cell A* would reject). +footprintRadius+1 dilation keeps wideFits off an
        // uncaptured (BLOCKED) edge cell. canClimb=false: a goal must snap to ground, never a wall-cling cell.
        ChunkSnapshot view = ChunkSnapshot.capture(level, bp, bp, radius + footprintRadius + 1,
                mobility, clearanceCells, footprintRadius, fireCost, false);
        if (standable(mobility, view, bp.getX(), bp.getY(), bp.getZ())) return bp;
        double bestDistSq = Double.MAX_VALUE;
        BlockPos best = null;
        for (int dz = -radius; dz <= radius; dz++) {
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dy = -radius; dy <= radius; dy++) {
                    int nx = bp.getX() + dx;
                    int ny = bp.getY() + dy;
                    int nz = bp.getZ() + dz;
                    if (!standable(mobility, view, nx, ny, nz)) continue;
                    double ex = nx + 0.5 - fromX, ez = nz + 0.5 - fromZ;
                    double distSq = ex * ex + dy * dy + ez * ez;
                    if (distSq < bestDistSq) { bestDistSq = distSq; best = new BlockPos(nx, ny, nz); }
                }
            }
        }
        return best;
    }

    // Nearest standable cell to bp, or bp itself if none found. Kept for callers that always want a position.
    public static BlockPos snapToWalkable(Level level, BlockPos bp, MobilityClass mobility, int footprintRadius,
                                          int clearanceCells, float fireCost, int radius, @Nullable Vec3 from) {
        BlockPos s = findStandable(level, bp, mobility, footprintRadius, clearanceCells, fireCost, radius, from);
        return s != null ? s : bp;
    }

    // The unit can stand (and its whole footprint fits) at this cell - the same gate A* applies to a node.
    private static boolean standable(MobilityClass mob, WalkabilityView view, int x, int y, int z) {
        if (Float.isInfinite(view.mobility().costFor(mob, view.kindAt(x, y, z), view.fireCost()))) return false;
        return GridNeighbors.wideFits(view, x, y, z);
    }

    private static boolean isUnloaded(Level level, BlockPos bp) {
        if (level instanceof ServerLevel sl) {
            ChunkPos cp = new ChunkPos(bp);
            LevelChunk c = sl.getChunkSource().getChunkNow(cp.x, cp.z);
            return c == null;
        }
        return false;
    }
}
