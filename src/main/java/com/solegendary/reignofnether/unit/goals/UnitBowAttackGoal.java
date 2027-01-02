package com.solegendary.reignofnether.unit.goals;

import com.solegendary.reignofnether.building.BuildingPlacement;
import com.solegendary.reignofnether.building.addon.GarrisonableBuildingAddon;
import com.solegendary.reignofnether.unit.interfaces.AttackerUnit;
import com.solegendary.reignofnether.unit.interfaces.RangedAttackerUnit;
import com.solegendary.reignofnether.unit.interfaces.Unit;
import com.solegendary.reignofnether.unit.units.piglins.GhastUnit;
import com.solegendary.reignofnether.unit.units.villagers.WindcallerUnit;
import com.solegendary.reignofnether.util.MiscUtil;
import com.solegendary.reignofnether.util.TowerGuardUtil;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.TridentItem;

import java.util.EnumSet;
import java.util.Random;

// modified version of RangedBowAttackGoal which:
// - doesn't strafe
// - stops when the target is dead
// - does not move towards a target if already in attack range and can see the target
// - faces the target
// - does not require the user to wind up bow attacks, instead using RTS-like attack cooldowns

// can set a flag to use for tridents instead of bows

// can also be used for generic projectile attacks as long as the mob 'technically' is holding a bow, eg. Blazes and ghasts

public class UnitBowAttackGoal<T extends net.minecraft.world.entity.Mob> extends Goal {
    private final Random random = new Random();

    private final T mob;
    private int attackWindupTime = random.nextInt(0,10); // time to wind up a bow attack
    private int attackCooldown = 0; // time to wait between bow windups
    private int attackTime = -1;
    private int seeTime; // how long we have seen the target for

    private static final int GARRISON_BONUS_RANGE_TO_FLYING = 10;

    public UnitBowAttackGoal(T mob) {
        this.mob = mob;
        setToMaxAttackCooldown();
        this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
    }

    public void tickAttackCooldown() {
        if (this.attackCooldown > ((AttackerUnit) this.mob).getAttackCooldown())
            setToMaxAttackCooldown();
        if (this.attackCooldown > 0)
            this.attackCooldown -= 1;
    }

    public float getAttackCooldown() {
        return attackCooldown;
    }

    public void setToMaxAttackCooldown() {
        this.attackCooldown = (int) ((AttackerUnit) this.mob).getAttackCooldown();
    }

    public void resetCooldown() {
        this.attackCooldown = 0;
    }

    public boolean canUse() { return this.mob.getTarget() != null && this.isHoldingRangedWeapon() && !isDerelict(); }

    // tower guards outside of their tower can't attack at all
    private boolean isDerelict() {
        return this.mob instanceof Unit unit && TowerGuardUtil.isDerelict(unit);
    }

    private boolean isHoldingBow() {
        return this.mob.isHolding(is -> is.getItem() instanceof BowItem);
    }

    private boolean isHoldingTrident() {
        return this.mob.isHolding(is -> is.getItem() instanceof TridentItem);
    }

    public boolean isHoldingRangedWeapon() {
        return isHoldingBow() || isHoldingTrident();
    }

    public boolean canContinueToUse() {
        Entity target = this.mob.getTarget();

        if (target == null || !target.isAlive() || !this.isHoldingRangedWeapon() || isDerelict())
            return false;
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
        this.mob.setAggressive(false);
        this.seeTime = 0;
        this.attackTime = -1;
        this.mob.stopUsingItem();
    }

    public void tick() {
        LivingEntity target = this.mob.getTarget();

        if (target != null && target.isAlive()) {
            this.mob.getLookControl().setLookAt(target.getX(), target.getEyeY(), target.getZ());

            BuildingPlacement garrPlacement = GarrisonableBuildingAddon.getGarrison((Unit) this.mob);
            BuildingPlacement targetGarrPlacement = null;
            if (target instanceof Unit unit)
                targetGarrPlacement = GarrisonableBuildingAddon.getGarrison(unit);

            GarrisonableBuildingAddon garr = garrPlacement != null ? garrPlacement.getBuilding().getActiveAddon(GarrisonableBuildingAddon.class) : null;
            GarrisonableBuildingAddon targetGarr = targetGarrPlacement != null ? targetGarrPlacement.getBuilding().getActiveAddon(GarrisonableBuildingAddon.class) : null;
            boolean isGarrisoned = garr != null;
            boolean isTargetGarrisoned = targetGarr != null;

            boolean canSeeTarget = MiscUtil.hasLineOfSight(this.mob, target) || isGarrisoned || isTargetGarrisoned;
            boolean flag = this.seeTime > 0;
            if (canSeeTarget != flag) {
                this.seeTime = 0;
            }
            if (canSeeTarget) {
                ++this.seeTime;
            } else {
                --this.seeTime;
            }

            float attackRange = ((AttackerUnit) this.mob).getAttackRange();

            Unit unit = (Unit) this.mob;
            if (!unit.isFlyingUnit()) {
                if (isGarrisoned) {
                    attackRange = garr.getAttackRange();
                    if (target instanceof Unit targetUnit && targetUnit.isFlyingUnit())
                        attackRange += GARRISON_BONUS_RANGE_TO_FLYING;
                }
                else if (isTargetGarrisoned)
                    attackRange += targetGarr.getExternalAttackRangeBonus();
                else if (target instanceof Unit targetUnit)
                    attackRange += targetUnit.getAttackerRangeBonus(this.mob);
            }

            double distToTarget = this.mob.distanceTo(target);

            // move towards the target until in range and target is visible
            // don't if the attacker is riding (eg. skeleton jockey) or it influences the vehicle movement
            // move to slightly closer than range so we can still chase and attack a moving target of the same speed
            if (!this.mob.isPassenger()) {
                if ((distToTarget > attackRange - 1 || !canSeeTarget) &&
                    !((Unit) this.mob).getHoldPosition()) {
                    this.moveTo(target);
                } else {
                    this.stopMoving();
                }
            }

            if (this.mob.isUsingItem()) {
                if (distToTarget > attackRange || (!canSeeTarget && this.seeTime < -60)) {
                    this.mob.stopUsingItem();
                }
                else if (distToTarget <= attackRange && canSeeTarget) { // start drawing bowstring
                    int i = this.mob.getTicksUsingItem();
                    if (i >= attackWindupTime && attackCooldown <= 0) {
                        this.mob.stopUsingItem();

                        float velocity = 0;
                        if (isHoldingBow())
                            velocity = BowItem.getPowerForTime(i);
                        else if (isHoldingTrident())
                            velocity = 20;

                        if (mob instanceof RangedAttackerUnit rangedAttackerUnit)
                            rangedAttackerUnit.performUnitRangedAttack(target, velocity);

                        this.attackTime = this.attackWindupTime;
                        this.attackWindupTime = random.nextInt(0,10);
                        this.setToMaxAttackCooldown();
                    }
                }
            } else if (distToTarget <= attackRange && --this.attackTime <= 0 && this.seeTime >= -60) {
                this.mob.startUsingItem(ProjectileUtil.getWeaponHoldingHand(this.mob, item -> item instanceof BowItem || item instanceof TridentItem));
            }
        }
    }

    // moveGoal controllers
    private boolean isDoneMoving() {
        Unit unit = (Unit) this.mob;
        if (unit.getMoveGoal() instanceof FlyingMoveToTargetGoal flyingMoveGoal)
            return flyingMoveGoal.isAtDestination();
        else
            return this.mob.getNavigation().isDone();
    }

    private void stopMoving() {
        Unit unit = (Unit) this.mob;
        if (unit.getMoveGoal() instanceof FlyingMoveToTargetGoal flyingMoveGoal)
            flyingMoveGoal.stopMoving();
        else
            this.mob.getNavigation().stop();
    }

    private void moveTo(LivingEntity target) {
        Unit unit = (Unit) this.mob;
        if (unit.getMoveGoal() instanceof FlyingMoveToTargetGoal flyingMoveGoal)
            flyingMoveGoal.setMoveTarget(target.getOnPos());
        else
            this.mob.getNavigation().moveTo(target, 1.0f);
    }
}
