package com.solegendary.reignofnether.unit.goals;

import com.solegendary.reignofnether.registrars.BlockRegistrar;
import com.solegendary.reignofnether.sounds.SoundAction;
import com.solegendary.reignofnether.sounds.SoundClientboundPacket;
import com.solegendary.reignofnether.unit.UnitAnimationAction;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;

import javax.annotation.Nullable;
import java.util.function.Consumer;
import java.util.function.IntSupplier;

// walks to the target, places a PLANK_GOLEM_BLOCK once in range and works on it for the windup duration
// the block only exists while winding up: it breaks if the cast is cancelled, or is consumed by onGroundCast when it completes
public class SummonGolemFromBlockGoal extends GenericTargetedSpellGoal {

    // ticks into the BuildGolem animation at which the hammer lands (0.333s, 0.792s, 1.167s)
    private static final int[] HAMMER_HIT_TICKS = { 7, 16, 23 };

    private BlockPos placedBlockPos = null; // server only
    private BlockPos crackBlockPos = null; // client only
    private int lastCrackProgress = -2;
    // ticks elapsed that the hammer hits are timed against; defaults to the goal's own windup ticks
    private IntSupplier crackClock = null;

    public SummonGolemFromBlockGoal(Mob mob, int windupTicksMax, float range, UnitAnimationAction animationStart,
                                    Consumer<BlockPos> onGroundCast) {
        super(mob, windupTicksMax, range, animationStart, null, onGroundCast, null);
    }

    public void setCrackClock(IntSupplier crackClock) {
        this.crackClock = crackClock;
    }

    @Override
    public void startCasting() {
        if (!mob.level().isClientSide()) {
            BlockPos placePos = moveTarget != null ? findPlacementPos(moveTarget) : null;
            if (placePos == null) {
                this.stopExceptAnimations();
                return;
            }
            BlockState bs = BlockRegistrar.PLANK_GOLEM_BLOCK.get().defaultBlockState();
            mob.level().levelEvent(LevelEvent.PARTICLES_DESTROY_BLOCK, placePos, Block.getId(bs));
            mob.level().levelEvent(bs.getSoundType().getPlaceSound().hashCode(), placePos, Block.getId(bs));
            mob.level().setBlockAndUpdate(placePos, bs);
            placedBlockPos = placePos;
            // 3 hammer hits timed to the BuildGolem animation, which starts on the same tick
            SoundClientboundPacket.playSoundAtPos(SoundAction.CONSTRUCT_SIDEKICK_HAMMER, mob.blockPosition());
        }
        super.startCasting();
    }

    @Override
    public void tick() {
        if (!mob.level().isClientSide() && isCasting && placedBlockPos != null && !isPlacedBlockPresent()) {
            this.stop();
            return;
        }
        super.tick();

        if (mob.level().isClientSide())
            tickCrackClient();
    }

    // block cracks are purely visual and must be set clientside: server-sent crack packets are culled by the
    // vanilla 32 block range, which the orthoview camera is usually outside of (see LevelRendererMixin)
    // starts fully cracked and heals by one stage of 3 with each hammer hit
    private void tickCrackClient() {
        BlockPos pos = isCasting && castTarget != null ? findPlacedBlockClient(castTarget) : null;
        if (pos == null) {
            clearCrackClient();
            return;
        }
        int clock = crackClock != null ? crackClock.getAsInt() : windupTicks;
        int hitsPassed = 0;
        for (int hitTick : HAMMER_HIT_TICKS)
            if (clock >= hitTick)
                hitsPassed++;
        int stage = hitsPassed >= HAMMER_HIT_TICKS.length ? -1 : 9 - hitsPassed * (9 / HAMMER_HIT_TICKS.length);

        if (stage != lastCrackProgress || !pos.equals(crackBlockPos)) {
            if (crackBlockPos != null && !pos.equals(crackBlockPos))
                mob.level().destroyBlockProgress(mob.getId(), crackBlockPos, -1);
            mob.level().destroyBlockProgress(mob.getId(), pos, stage);
            crackBlockPos = pos;
            lastCrackProgress = stage;
        }
    }

    private void clearCrackClient() {
        if (crackBlockPos != null)
            mob.level().destroyBlockProgress(mob.getId(), crackBlockPos, -1);
        crackBlockPos = null;
        lastCrackProgress = -2;
    }

    // the block hasn't necessarily arrived from the server yet, so look for it rather than assuming where it is
    @Nullable
    private BlockPos findPlacedBlockClient(BlockPos target) {
        for (BlockPos pos : new BlockPos[] { target, target.above() })
            if (mob.level().getBlockState(pos).is(BlockRegistrar.PLANK_GOLEM_BLOCK.get()))
                return pos;
        return null;
    }

    @Override
    public void stopCasting() {
        breakPlacedBlock();
        super.stopCasting();
    }

    @Override
    public void stopExceptAnimations() {
        breakPlacedBlock();
        super.stopExceptAnimations();
    }

    // called by the completion callback: breaks the block and returns where it was so the unit can be spawned there
    // returns null if the block is no longer there
    @Nullable
    public BlockPos consumePlacedBlock() {
        BlockPos pos = placedBlockPos;
        if (pos == null || !isPlacedBlockPresent())
            return null;
        breakPlacedBlock();
        return pos;
    }

    private boolean isPlacedBlockPresent() {
        return placedBlockPos != null &&
                mob.level().getBlockState(placedBlockPos).is(BlockRegistrar.PLANK_GOLEM_BLOCK.get());
    }

    public void breakPlacedBlock() {
        Level level = mob.level();
        if (level.isClientSide()) {
            clearCrackClient();
            return;
        }
        if (placedBlockPos == null)
            return;
        if (isPlacedBlockPresent())
            level.destroyBlock(placedBlockPos, false);
        placedBlockPos = null;
    }

    // the targeted block itself if it can be replaced, otherwise the space above it
    @Nullable
    private BlockPos findPlacementPos(BlockPos target) {
        Level level = mob.level();
        BlockState newState = BlockRegistrar.PLANK_GOLEM_BLOCK.get().defaultBlockState();
        for (BlockPos pos : new BlockPos[] { target, target.above() }) {
            if (level.getBlockState(pos).canBeReplaced() &&
                level.isUnobstructed(newState, pos, CollisionContext.empty()) &&
                level.getEntitiesOfClass(LivingEntity.class, new AABB(pos)).isEmpty())
                return pos;
        }
        return null;
    }
}
