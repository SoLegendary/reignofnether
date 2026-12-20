package com.solegendary.reignofnether.unit.goals;

import com.solegendary.reignofnether.ability.Ability;
import com.solegendary.reignofnether.ability.AbilityClientboundPacket;
import com.solegendary.reignofnether.ability.HeroAbility;
import com.solegendary.reignofnether.building.BuildingPlacement;
import com.solegendary.reignofnether.building.BuildingUtils;
import com.solegendary.reignofnether.cursor.CursorClientEvents;
import com.solegendary.reignofnether.unit.UnitAnimationAction;
import com.solegendary.reignofnether.unit.UnitClientEvents;
import com.solegendary.reignofnether.unit.interfaces.HeroUnit;
import com.solegendary.reignofnether.unit.interfaces.Unit;
import com.solegendary.reignofnether.unit.packets.UnitAnimationClientboundPacket;
import com.solegendary.reignofnether.util.MiscUtil;
import com.solegendary.reignofnether.util.MyMath;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;

import javax.annotation.Nullable;
import java.util.Objects;
import java.util.function.Consumer;

public class GenericTargetedSpellGoal extends MoveToTargetBlockGoal {

    protected LivingEntity targetEntity = null;
    protected Ability ability; // used for syncing cooldown with clientside
    protected int windupTicks = 0; // how long have we spent trying to cast this spell
    public boolean isCasting() { return isCasting; }
    protected int windupTicksMax; // max time required to cast a spell
    protected boolean isCasting = false;
    protected BlockPos castTarget = null; // pos that the spell will be cast at
    public float range;
    public Consumer<LivingEntity> onEntityCast;
    public Consumer<BlockPos> onGroundCast;
    public Consumer<BuildingPlacement> onBuildingCast;
    public boolean hasKeyframeAnimations = false;
    protected float bonusWindupRange = 0; // extra range added while winding up
    protected final UnitAnimationAction animationStart;
    protected final UnitAnimationAction animationEnd;
    private Consumer<BlockPos> onStartWindup = null;
    public boolean instantLook = false;
    // if true, never move towards the target: cast immediately towards it, at most range away from the mob
    public boolean castInDirection = false;

    public GenericTargetedSpellGoal(Mob mob, int windupTicksMax, float range,
                                    UnitAnimationAction animationStart,
                                    @Nullable Consumer<LivingEntity> onEntityCast,
                                    @Nullable Consumer<BlockPos> onGroundCast,
                                    @Nullable Consumer<BuildingPlacement> onBuildingCast) {
        super(mob, false, 0);
        this.windupTicksMax = windupTicksMax;
        this.range = range;
        this.animationStart = animationStart;
        if (this.animationStart != null)
            this.hasKeyframeAnimations = true;
        this.animationEnd = null;
        this.onEntityCast = onEntityCast;
        this.onGroundCast = onGroundCast;
        this.onBuildingCast = onBuildingCast;
    }

    public GenericTargetedSpellGoal(Mob mob, int windupTicksMax, float range,
                                    UnitAnimationAction animationStart,
                                    UnitAnimationAction animationEnd,
                                    @Nullable Consumer<LivingEntity> onEntityCast,
                                    @Nullable Consumer<BlockPos> onGroundCast,
                                    @Nullable Consumer<BuildingPlacement> onBuildingCast) {
        super(mob, false, 0);
        this.windupTicksMax = windupTicksMax;
        this.range = range;
        this.animationStart = animationStart;
        if (this.animationStart != null)
            this.hasKeyframeAnimations = true;
        this.animationEnd = animationEnd;
        this.onEntityCast = onEntityCast;
        this.onGroundCast = onGroundCast;
        this.onBuildingCast = onBuildingCast;
    }

    public GenericTargetedSpellGoal(Mob mob, int windupTicksMax, float range,
                                    @Nullable Consumer<LivingEntity> onEntityCast,
                                    @Nullable Consumer<BlockPos> onGroundCast,
                                    @Nullable Consumer<BuildingPlacement> onBuildingCast) {
        super(mob, false, 0);
        this.windupTicksMax = windupTicksMax;
        this.range = range;
        this.animationStart = null;
        this.animationEnd = null;
        this.onEntityCast = onEntityCast;
        this.onGroundCast = onGroundCast;
        this.onBuildingCast = onBuildingCast;
    }

    // if we set an entity target, on every tick we will follow that target
    // if we set a BlockPos as the target, remove any entity target
    // the user will only start casting once we reach the target
    public void setTarget(LivingEntity entity) {
        if (castInDirection && entity != null) {
            if (entity != this.mob)
                this.setTarget(entity.getOnPos());
        } else if (entity != this.mob) {
            this.targetEntity = entity;
        }
    }
    public void setTarget(BlockPos bpTarget) {
        if (castInDirection) {
            // set moveTarget directly as setMoveTarget would start pathing towards it
            // +1 matches the cursor range indicator, see RangeIndicator
            this.moveTarget = MyMath.getXZRangeLimitedBlockPos(this.mob.getOnPos(), bpTarget, range + 1);
            this.targetEntity = null;
            return;
        }
        this.setMoveTarget(bpTarget);
        this.setTarget((LivingEntity) null);
    }
    public void setTarget(BuildingPlacement building) {
        this.setTarget(building.centrePos);
    }
    public int getWindupTicks() {
        return windupTicks;
    }
    public int getWindupTicksMax() {
        return windupTicksMax;
    }

    public LivingEntity getTargetEntity() {
        return targetEntity;
    }

    public void setAbility(Ability ability) {
        this.ability = ability;
    }

    public void setOnStartWindup(Consumer<BlockPos> onStartWindup) {
        this.onStartWindup = onStartWindup;
    }

    protected boolean isInRange() {
        if (castInDirection)
            return moveTarget != null || castTarget != null;

        float finalRange = range;
        if (isCasting())
            finalRange += bonusWindupRange;

        if (moveTarget != null && MyMath.distance(
                this.mob.getX(), this.mob.getZ(),
                moveTarget.getX(), moveTarget.getZ()) <= finalRange)
            return true;
        if (castTarget != null && MyMath.distance(
                this.mob.getX(), this.mob.getZ(),
                castTarget.getX(), castTarget.getZ()) <= finalRange)
            return true;
        return false;
    }

    @Override
    public void setMoveTarget(@Nullable BlockPos bp) {
        if (bp != null) {
            MiscUtil.addUnitCheckpoint((Unit) mob, bp, true);
        }
        // bandaid fix for units sometimes not listening to unit targets from idle
        boolean changed = !Objects.equals(bp, this.moveTarget) || (mob.tickCount % 10 == 0 && mob.getNavigation().isDone());
        if (changed) {
            resetRecalcBackoff();
            recalcCooldown = 0;
        }
        this.moveTarget = bp;

        if (changed && !this.mob.level().isClientSide())
            this.start();
    }

    @Override
    public void tick() {
        // keep following the target
        if (this.targetEntity != null)
            this.setMoveTarget(this.targetEntity.getOnPos());

        if (moveTarget != null || castTarget != null) {

            if (isInRange()) {
                if (moveTarget != null)
                    castTarget = moveTarget;
                if (!isCasting) {
                    startCasting();
                }
                this.stopMoving();
            } else {
                this.stopCasting();
                this.setMoveTarget(moveTarget);
            }

            if (isCasting && castTarget != null) {
                if (windupTicks == 1 && onStartWindup != null) {
                    onStartWindup.accept(castTarget);
                }
                if (!instantLook) {
                    this.mob.getLookControl().setLookAt(castTarget.getX(), castTarget.getY(), castTarget.getZ());
                } else {
                    MiscUtil.instantLookAt(mob, castTarget.getX() + 0.5, castTarget.getY() + 0.5, castTarget.getZ() + 0.5);
                }
                windupTicks += 1;
                if (windupTicks >= getWindupTicksMax()) {
                    if (onEntityCast != null && targetEntity != null)
                        onEntityCast.accept(targetEntity);
                    else if (onGroundCast != null || onBuildingCast != null) {
                        BuildingPlacement targetBuilding = BuildingUtils.findBuilding(mob.level().isClientSide(), castTarget);
                        if (onBuildingCast != null && targetBuilding != null) {
                            onBuildingCast.accept(targetBuilding);
                        }
                        else if (onGroundCast != null)
                            onGroundCast.accept(castTarget);
                    }
                    if (this.ability != null && !this.mob.level().isClientSide()) {
                        if (!this.mob.level().isClientSide() && mob instanceof Unit unit) {
                            if (this.ability.isOffCooldown(unit)) {
                                AbilityClientboundPacket.sendSetCooldownPacket(this.mob.getId(), this.ability.action, this.ability.cooldownMax);
                            }
                            if (mob instanceof HeroUnit heroUnit && this.ability instanceof HeroAbility heroAbility) {
                                heroUnit.setMana(heroUnit.getMana() - heroAbility.getManaCost(heroUnit));
                            }
                        }
                        else if (mob instanceof Unit unit && this.ability.isOffCooldown(unit)) {
                            this.ability.setToMaxCooldown(unit);
                        }
                    }
                    this.stopExceptAnimations();
                }
            }
        }
    }

    public BlockPos getCastTarget() {
        return castTarget;
    }

    public void startCasting() {
        this.isCasting = true;
        this.castTarget = moveTarget;
        if (!this.mob.level().isClientSide()) {
            if (!hasKeyframeAnimations) {
                UnitAnimationClientboundPacket.sendBasicPacket(UnitAnimationAction.NON_KEYFRAME_START, this.mob);
            } else if (animationStart != null) {
                UnitAnimationClientboundPacket.sendBasicPacket(animationStart, this.mob);
            }
        }
    }
    public void stopCasting() {
        // only an interrupted cast (one that had actually started) needs a stop-animation packet; checking
        // windupTicks after resetting it below made this always true, spamming STOP packets - and resetting
        // the walk animation state - on every tick a unit merely walks towards its target without casting yet
        boolean wasCasting = this.isCasting && this.windupTicks < getWindupTicksMax();
        this.isCasting = false;
        this.windupTicks = 0;
        this.castTarget = null;
        if (!this.mob.level().isClientSide() && wasCasting) {
            if (!hasKeyframeAnimations) {
                UnitAnimationClientboundPacket.sendBasicPacket(UnitAnimationAction.NON_KEYFRAME_STOP, this.mob);
            } else if (animationEnd != null) {
                UnitAnimationClientboundPacket.sendBasicPacket(animationEnd, this.mob);
            } else {
                UnitAnimationClientboundPacket.sendBasicPacket(UnitAnimationAction.STOP, this.mob);
            }
        }
    }

    @Override
    public void stop() {
        this.stopMoving();
        this.setTarget((LivingEntity) null);
        this.stopCasting();
    }

    public void stopExceptAnimations() {
        this.stopMoving();
        this.setTarget((LivingEntity) null);
        this.isCasting = false;
        this.windupTicks = 0;
        this.castTarget = null;
    }
}
