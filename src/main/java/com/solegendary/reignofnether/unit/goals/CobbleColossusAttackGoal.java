package com.solegendary.reignofnether.unit.goals;

import com.solegendary.reignofnether.building.BuildingPlacement;
import com.solegendary.reignofnether.unit.units.villagers.CobbleColossusUnit;
import com.solegendary.reignofnether.util.MiscUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;

import javax.annotation.Nullable;

// The Cobble Colossus' attack on units or the ground: turns to face the target and then hands over to
// CobbleColossusUnit.startAttack, which runs the whole slam itself so that it can't be cancelled once started
public class CobbleColossusAttackGoal extends MeleeWindupAttackUnitGoal {
    public static final float FACING_TOLERANCE_DEGREES = 10f;
    private static final int GROUND_PATH_RECALC_TICKS = 10;

    private final CobbleColossusUnit colossus;
    private BlockPos groundTarget = null;
    private int ticksUntilGroundPathRecalc = 0;

    public CobbleColossusAttackGoal(CobbleColossusUnit colossus) {
        super(colossus, false);
        this.colossus = colossus;
    }

    public BlockPos getGroundTarget() { return groundTarget; }

    // attack-ground: walk until the spot is within the slam area, then keep slamming it until told otherwise
    public void setGroundTarget(BlockPos bp) {
        this.groundTarget = bp;
        if (bp != null) {
            MiscUtil.addUnitCheckpoint(colossus, bp, false);
            colossus.getTargetGoal().setTarget(null);
            colossus.getAttackBuildingGoal().stopAttacking();
        }
    }

    // the attack cooldown only starts counting once the slam has landed
    public void onSlamHit() {
        this.ticksUntilNextAttack = this.adjustedTickDelay(getAttackInterval());
    }

    @Override
    public void checkAndPerformAttackWithWindup() {
        if (colossus.isAttackLocked())
            return;

        if (groundTarget != null) {
            tickGroundAttack(groundTarget, CobbleColossusUnit.GROUND_ATTACK_REACH, null);
            return;
        }
        LivingEntity target = mob.getTarget();
        if (target == null || mob.distanceToSqr(target.getX(), target.getY(), target.getZ()) > getAttackReachSqr(target))
            return;

        if (colossus.turnTowards(target.getX(), target.getZ()) <= FACING_TOLERANCE_DEGREES && ticksUntilNextAttack <= 0)
            colossus.startAttack(null);
    }

    // walks until the position is within reach, then turns to face it and slams, also damaging the given building
    public void tickGroundAttack(BlockPos target, float reach, @Nullable BuildingPlacement building) {
        if (colossus.isAttackLocked())
            return;
        double x = target.getX() + 0.5;
        double z = target.getZ() + 0.5;

        if (Math.hypot(x - colossus.getX(), z - colossus.getZ()) > reach) {
            if (!colossus.getHoldPosition() && ticksUntilGroundPathRecalc-- <= 0) {
                colossus.getNavigation().moveTo(x, target.getY() + 1, z, colossus.getNavSpeedModifier());
                ticksUntilGroundPathRecalc = GROUND_PATH_RECALC_TICKS;
            }
            return;
        }
        colossus.getNavigation().stop();
        if (colossus.turnTowards(x, z) <= FACING_TOLERANCE_DEGREES && ticksUntilNextAttack <= 0)
            colossus.startAttack(building);
    }
}
