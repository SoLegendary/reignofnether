package com.solegendary.reignofnether.unit.controls;

import com.solegendary.reignofnether.unit.units.villagers.CobbleColossusUnit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.VoxelShape;

// turns much slower than vanilla's default MoveControl and only starts moving forward once it has turned to
// within MOVE_START_ANGLE_THRESHOLD degrees of its target direction, so the colossus feels heavy/deliberate
// instead of being able to strafe/moonwalk towards a target at any facing angle
public class CobbleColossusMoveControl extends MoveControl {
    private static final float MAX_TURN_DEGREES_PER_TICK = 15.0F;
    private static final float MOVE_START_ANGLE_THRESHOLD = 30.0F;

    private final CobbleColossusUnit colossus;

    public CobbleColossusMoveControl(CobbleColossusUnit pColossus) {
        super(pColossus);
        this.colossus = pColossus;
    }

    // turns in place towards a position at the same capped rate as when moving, and returns how many degrees
    // (always >= 0) it still has left to turn afterwards
    public float turnTowards(double x, double z) {
        float desiredYaw = (float) (Mth.atan2(z - this.mob.getZ(), x - this.mob.getX()) * (180F / (float) Math.PI)) - 90.0F;
        this.mob.setYRot(this.rotlerp(this.mob.getYRot(), desiredYaw, MAX_TURN_DEGREES_PER_TICK));

        // vanilla only turns yBodyRot (the actually-rendered facing) to follow real XZ displacement each tick,
        // so while we're deliberately holding speed at 0 to turn in place it would otherwise stay frozen and
        // then snap hard once movement starts; force it to track our own capped yRot instead, every tick
        this.mob.yBodyRot = this.mob.getYRot();
        this.mob.yHeadRot = this.mob.getYRot();

        return Math.abs(Mth.wrapDegrees(desiredYaw - this.mob.getYRot()));
    }

    @Override
    public void tick() {
        // mid-attack: stand still, any wanted movement is discarded
        if (colossus.isAttackLocked()) {
            this.operation = Operation.WAIT;
            this.mob.setSpeed(0.0F);
            this.mob.setZza(0.0F);
            return;
        }
        if (this.operation == Operation.MOVE_TO) {
            this.operation = Operation.WAIT;
            double dx = this.wantedX - this.mob.getX();
            double dy = this.wantedY - this.mob.getY();
            double dz = this.wantedZ - this.mob.getZ();
            double distSqr = dx * dx + dy * dy + dz * dz;
            if (distSqr < 2.500000277905201E-7D) {
                this.mob.setZza(0.0F);
                return;
            }

            float angleDiff = turnTowards(this.wantedX, this.wantedZ);
            if (angleDiff > MOVE_START_ANGLE_THRESHOLD) {
                this.mob.setSpeed(0.0F);
                return;
            }

            this.mob.setSpeed((float) (this.speedModifier * this.mob.getAttributeValue(Attributes.MOVEMENT_SPEED)));

            BlockPos blockpos = this.mob.blockPosition();
            BlockState blockstate = this.mob.level().getBlockState(blockpos);
            VoxelShape voxelshape = blockstate.getCollisionShape(this.mob.level(), blockpos);
            if (dy > this.mob.maxUpStep() && dx * dx + dz * dz < Math.max(1.0F, this.mob.getBbWidth())
                    || !voxelshape.isEmpty() && this.mob.getY() < voxelshape.max(Direction.Axis.Y) + blockpos.getY()
                            && !blockstate.is(BlockTags.DOORS) && !blockstate.is(BlockTags.FENCES)) {
                this.mob.getJumpControl().jump();
                this.operation = Operation.JUMPING;
            }
        } else if (this.operation == Operation.JUMPING) {
            this.mob.setSpeed((float) (this.speedModifier * this.mob.getAttributeValue(Attributes.MOVEMENT_SPEED)));
            if (this.mob.onGround()) {
                this.operation = Operation.WAIT;
            }
        } else {
            this.mob.setZza(0.0F);
        }
    }
}
