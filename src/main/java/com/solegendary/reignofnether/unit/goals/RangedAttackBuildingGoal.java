package com.solegendary.reignofnether.unit.goals;

import com.solegendary.reignofnether.building.BuildingBlock;
import com.solegendary.reignofnether.building.BuildingPlacement;
import com.solegendary.reignofnether.building.BuildingUtils;
import com.solegendary.reignofnether.fogofwar.FogOfWarClientboundPacket;
import com.solegendary.reignofnether.hud.HudClientboundPacket;
import com.solegendary.reignofnether.registrars.MobEffectRegistrar;
import com.solegendary.reignofnether.unit.UnitAnimationAction;
import com.solegendary.reignofnether.unit.interfaces.AttackerUnit;
import com.solegendary.reignofnether.unit.interfaces.KeyframeAnimated;
import com.solegendary.reignofnether.unit.interfaces.RangedAttackerUnit;
import com.solegendary.reignofnether.unit.interfaces.Unit;
import com.solegendary.reignofnether.unit.packets.UnitAnimationClientboundPacket;
import com.solegendary.reignofnether.util.MiscUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Random;


public class RangedAttackBuildingGoal<T extends Mob> extends Goal {
    private final T mob;
    private BlockPos blockTarget = null;
    private UnitBowAttackGoal<?> bowAttackGoal = null;
    private UnitCrossbowAttackGoal<?> cbowAttackGoal = null;
    private UnitRangedAttackGoal<?> rangedAttackGoal = null;
    private int rangedWindupTicksMax = 0;
    private int rangedWindupTicksLeft = 0;
    private BuildingPlacement buildingTarget = null;
    public boolean forced = false;

    // Cached on first use — Unit's moveGoal is stable across the goal's lifetime
    private boolean moveGoalResolved = false;
    private FlyingMoveToTargetGoal cachedFlyingMoveGoal = null;

    private FlyingMoveToTargetGoal getFlyingMoveGoal() {
        if (!moveGoalResolved) {
            moveGoalResolved = true;
            if (((Unit) this.mob).getMoveGoal() instanceof FlyingMoveToTargetGoal fmg)
                cachedFlyingMoveGoal = fmg;
        }
        return cachedFlyingMoveGoal;
    }

    public RangedAttackBuildingGoal(T mob, UnitBowAttackGoal<?> bowAttackGoal) {
        this.mob = mob;
        this.bowAttackGoal = bowAttackGoal;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    public RangedAttackBuildingGoal(T mob, UnitCrossbowAttackGoal<?> cbowAttackGoal) {
        this.mob = mob;
        this.cbowAttackGoal = cbowAttackGoal;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    // for units (eg. the Golem Smith) that use the windup-based UnitRangedAttackGoal rather than a bow/crossbow;
    // windupTicksMax should match the same value passed into that UnitRangedAttackGoal
    public RangedAttackBuildingGoal(T mob, UnitRangedAttackGoal<?> rangedAttackGoal, int windupTicksMax) {
        this.mob = mob;
        this.rangedAttackGoal = rangedAttackGoal;
        this.rangedWindupTicksMax = windupTicksMax;
        this.rangedWindupTicksLeft = windupTicksMax;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    // picks randomly from only this closest fraction of placed blocks to the building's centre
    private static final float CENTRE_PRIORITY_FRACTION = 0.25f;

    public void setNextBlockTarget() {
        if (this.buildingTarget != null && !buildingTarget.getBlocks().isEmpty()) {
            Random rand = new Random();
            List<BlockPos> placedBps = new ArrayList<>();
            for (BuildingBlock b : buildingTarget.getBlocks()) {
                if (b.isPlaced(this.mob.level())) {
                    placedBps.add(b.getBlockPos());
                }
            }

            int bound = placedBps.size();
            if (bound > 0) {
                placedBps.sort(Comparator.comparingDouble(bp -> bp.distSqr(buildingTarget.centrePos)));
                int pool = Math.max(1, (int) (bound * CENTRE_PRIORITY_FRACTION));
                this.blockTarget = placedBps.get(rand.nextInt(pool));
            } else {
                this.blockTarget = null;
            }
        }
    }

    public void setBuildingTarget(BlockPos blockPos) {
        if (blockPos != null) {
            if (this.mob.level().isClientSide()) {
                BuildingPlacement b = BuildingUtils.findBuilding(this.mob.level().isClientSide(), blockPos);
                if (b != null && b.isAttackable()) {
                    this.buildingTarget = b;
                        MiscUtil.addUnitCheckpoint(((Unit) mob), new BlockPos(
                                        buildingTarget.centrePos.getX(),
                                        buildingTarget.originPos.getY() + 1,
                                        buildingTarget.centrePos.getZ()),
                                false
                    );
                }
            }
            else {
                BuildingPlacement b = BuildingUtils.findBuilding(this.mob.level().isClientSide(), blockPos);
                if (b != null && b.isAttackable()) {
                    this.buildingTarget = b;
                    setNextBlockTarget();
                } else if (b != null && !b.isAttackable() && mob instanceof Unit unit) {
                    HudClientboundPacket.showTempMessageI18n(unit.getOwnerName(), "hud.actionbuttons.reignofnether.cannot_attack");
                }
            }
            this.start();
        }
    }

    public void setBuildingTarget(BuildingPlacement building) {
        this.buildingTarget = building;
    }

    public BuildingPlacement getBuildingTarget() {
        return buildingTarget;
    }

    public BlockPos getBlockTarget() {
        return blockTarget;
    }

    public boolean canUse() {
        return this.blockTarget != null;
    }

    public boolean canContinueToUse() {
        if (!this.canUse() && this.isDoneMoving())
            return false;
        return true;
    }

    public void start() {
        super.start();
        this.mob.setAggressive(true);
    }

    public void stop() {
        super.stop();
        blockTarget = null;
        buildingTarget = null;
        this.mob.setAggressive(false);
        forced = false;
    }

    public void tick() {
        if (buildingTarget != null && buildingTarget.getBlocksPlaced() <= 0) {
            stop();
        }
        if (blockTarget != null && buildingTarget != null) {
            float tx = blockTarget.getX() + 0.5f;
            float ty = blockTarget.getY() + 1.0f;
            float tz = blockTarget.getZ() + 0.5f;

            BlockPos closestEdgeBp = buildingTarget.getClosestGroundPos(this.mob.getOnPos(), 0);
            float bx = closestEdgeBp.getX() + 0.5f;
            float by = closestEdgeBp.getY() + 1.0f;
            float bz = closestEdgeBp.getZ() + 0.5f;

            this.mob.getLookControl().setLookAt(tx, ty, tz);

            if (this.mob.level().isClientSide())
                return;

            // measure from 1 block into the building edge
            float attackRange = ((AttackerUnit) this.mob).getAttackRange() - 1;

            double distToTarget = Math.sqrt(this.mob.distanceToSqr(bx, by, bz));

            if ((distToTarget > attackRange - 1) &&
                !((Unit) this.mob).getHoldPosition()) {
                if (!mob.isPassenger())
                    this.moveTo(closestEdgeBp);
            } else {
                if (!mob.isPassenger())
                    this.stopMoving();
            }
            if (distToTarget <= attackRange) { // start drawing bowstring
                if (bowAttackGoal != null) {
                    if (bowAttackGoal.getAttackCooldown() <= 0) {
                        if (mob instanceof RangedAttackerUnit rangedAttackerUnit) {
                            rangedAttackerUnit.performUnitRangedAttack(tx, ty, tz, 20);
                            if (!mob.level().isClientSide() && buildingTarget != null)
                                FogOfWarClientboundPacket.revealRangedUnit(buildingTarget.ownerName, mob.getId());
                        }
                        bowAttackGoal.setToMaxAttackCooldown();
                        setNextBlockTarget();
                    }
                } else if (rangedAttackGoal != null) {
                    if (rangedAttackGoal.getAttackCooldown() <= 0) {
                        if (rangedWindupTicksLeft == rangedWindupTicksMax && mob instanceof KeyframeAnimated)
                            UnitAnimationClientboundPacket.sendBasicPacket(UnitAnimationAction.ATTACK_BUILDING, mob);

                        rangedWindupTicksLeft -= 1;
                        if (rangedWindupTicksLeft <= 0) {
                            rangedWindupTicksLeft = rangedWindupTicksMax;
                            rangedAttackGoal.setToMaxAttackCooldown();
                            if (mob instanceof RangedAttackerUnit rangedAttackerUnit) {
                                rangedAttackerUnit.performUnitRangedAttack(tx, ty, tz, 20);
                                if (buildingTarget != null)
                                    FogOfWarClientboundPacket.revealRangedUnit(buildingTarget.ownerName, mob.getId());
                            }
                            setNextBlockTarget();
                        }
                    } else {
                        rangedWindupTicksLeft = rangedWindupTicksMax;
                    }
                }
            } else if (rangedAttackGoal != null) {
                rangedWindupTicksLeft = rangedWindupTicksMax;
            }
            // handle crossbow attacks (ie. pillagers attacking buildings) in UnitCrossbowAttackGoal
            // because we can't directly use mob.performUnitRangedAttack()
        }
    }

    // moveGoal controllers
    private boolean isDoneMoving() {
        FlyingMoveToTargetGoal fmg = getFlyingMoveGoal();
        if (fmg != null)
            return fmg.isAtDestination();
        else
            return this.mob.getNavigation().isDone();
    }

    private void stopMoving() {
        FlyingMoveToTargetGoal fmg = getFlyingMoveGoal();
        if (fmg != null)
            fmg.stopMoving();
        else
            this.mob.getNavigation().stop();
    }

    private void moveTo(BlockPos bp) {
        FlyingMoveToTargetGoal fmg = getFlyingMoveGoal();
        if (fmg != null) {
            // FlyingMoveToTargetGoal ignores air targets, and the closest ground pos next to a building often is
            BlockPos solidBp = bp;
            for (int i = 0; i < 30 && this.mob.level().getBlockState(solidBp).isAir(); i++)
                solidBp = solidBp.below();
            fmg.setMoveTarget(solidBp);
        }
        else
            this.mob.getNavigation().moveTo(bp.getX(), bp.getY(), bp.getZ(), 1.0f);
    }
}
