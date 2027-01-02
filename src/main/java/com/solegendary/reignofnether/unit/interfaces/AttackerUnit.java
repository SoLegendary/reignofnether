package com.solegendary.reignofnether.unit.interfaces;

import com.solegendary.reignofnether.building.BuildingUtils;
import com.solegendary.reignofnether.alliance.AlliancesServerEvents;
import com.solegendary.reignofnether.building.*;
import com.solegendary.reignofnether.hud.TooltipColours;
import com.solegendary.reignofnether.registrars.AttributeRegistrar;
import com.solegendary.reignofnether.building.addon.GarrisonableBuildingAddon;
import com.solegendary.reignofnether.registrars.GameRuleRegistrar;
import com.solegendary.reignofnether.registrars.MobEffectRegistrar;
import com.solegendary.reignofnether.sounds.SoundAction;
import com.solegendary.reignofnether.unit.EnemySearchBehaviour;
import com.solegendary.reignofnether.unit.Relationship;
import com.solegendary.reignofnether.unit.UnitClientEvents;
import com.solegendary.reignofnether.unit.UnitServerEvents;
import com.solegendary.reignofnether.unit.goals.*;
import com.solegendary.reignofnether.unit.units.monsters.PhantomSummon;
import com.solegendary.reignofnether.unit.units.villagers.PillagerUnit;
import com.solegendary.reignofnether.unit.units.villagers.RavagerUnit;
import com.solegendary.reignofnether.util.MiscUtil;
import com.solegendary.reignofnether.util.MyMath;
import com.solegendary.reignofnether.util.TowerGuardUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.Vex;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public interface AttackerUnit {

    public static final float ATTACK_DAMAGE_REDUCTION_PER_WEAK = 0.2f;
    public static final float ATTACK_DAMAGE_INCREASE_PER_STRENGTH = 0.2f;

    public static final float MAX_RETALIATE_RANGE = 24f;

    public boolean getWillRetaliate();
    public default float getAttacksPerSecond() {
        return 20f / getAttackCooldown();
    }
    public default float getAttackCooldown() {
        return ((20 / getNonBaseAttacksPerSecond()) * getAttackCooldownMultiplier());
    }
    public boolean getAggressiveWhenIdle();
    public default float getNonBaseAttacksPerSecond() {
        AttributeInstance attr = ((LivingEntity) this).getAttribute(AttributeRegistrar.ATTACKS_PER_SECOND.get());
        return (float) (attr != null ?  attr.getValue() : AttributeRegistrar.ATTACKS_PER_SECOND.get().getDefaultValue());
    }
    public default float getBaseAttacksPerSecond() {
        AttributeInstance attr = ((LivingEntity) this).getAttribute(AttributeRegistrar.ATTACKS_PER_SECOND.get());
        return (float) (attr != null ?  attr.getBaseValue() : AttributeRegistrar.ATTACKS_PER_SECOND.get().getDefaultValue());
    }
    public default float getAggroRange() {
        float attackRange = getAttackRange();
        AttributeInstance attr = ((LivingEntity) this).getAttribute(AttributeRegistrar.AGGRO_RANGE.get());
        float aggroRange = (float) (attr != null ?  attr.getValue() : AttributeRegistrar.AGGRO_RANGE.get().getDefaultValue());
        return Math.max(attackRange, aggroRange);
    }
    public default float getAttackRange() {
        AttributeInstance attr = ((LivingEntity) this).getAttribute(AttributeRegistrar.ATTACK_RANGE.get());
        return (float) (attr != null ?  attr.getValue() : AttributeRegistrar.ATTACK_RANGE.get().getDefaultValue());
    }
    // targets closer than this can't be attacked (eg. sieging pillagers), so they are also ignored by auto-aggro and retaliation
    public default float getMinAttackRange() {
        return 0f;
    }
    public default boolean isBelowMinAttackRange(Entity target) {
        float minRange = getMinAttackRange();
        return minRange > 0 && ((Entity) this).distanceTo(target) < minRange;
    }
    public default float getBaseAttackRange() {
        AttributeInstance attr = ((LivingEntity) this).getAttribute(AttributeRegistrar.ATTACK_RANGE.get());
        return (float) (attr != null ?  attr.getBaseValue() : AttributeRegistrar.ATTACK_RANGE.get().getDefaultValue());
    }
    public default float getBaseUnitAttackDamage() {
        float bonus = 0;
        if (this instanceof HeroUnit heroUnit) {
            bonus = heroUnit.getAttackBonusPerLevel() * heroUnit.getHeroLevel();
        }
        AttributeInstance attr = ((LivingEntity) this).getAttribute(AttributeRegistrar.ATTACK_DAMAGE.get());
        return (float) (attr != null ?  attr.getBaseValue() : AttributeRegistrar.ATTACK_DAMAGE.get().getDefaultValue()) + bonus;
    }
    public default float getUnitAttackDamage() {
        float bonus = 0;
        if (this instanceof HeroUnit heroUnit) {
            bonus = heroUnit.getAttackBonusPerLevel() * heroUnit.getHeroLevel();
        }
        AttributeInstance attr = ((LivingEntity) this).getAttribute(AttributeRegistrar.ATTACK_DAMAGE.get());
        float value = (float) (attr != null ?  attr.getValue() : AttributeRegistrar.ATTACK_DAMAGE.get().getDefaultValue()) + bonus;

        MobEffectInstance weakMei = ((LivingEntity) this).getEffect(MobEffects.WEAKNESS);
        float weak = 0;
        if (weakMei != null && weakMei.getDuration() > 0) {
            weak = (weakMei.getAmplifier() + 1) * ATTACK_DAMAGE_REDUCTION_PER_WEAK;
        }
        MobEffectInstance strMei = ((LivingEntity) this).getEffect(MobEffects.DAMAGE_BOOST);
        float str = 0;
        if (strMei != null && strMei.getDuration() > 0) {
            str = (strMei.getAmplifier() + 1) * ATTACK_DAMAGE_INCREASE_PER_STRENGTH;
        }
        return Math.max(0, value * (1 - weak + str));
    }

    // scales the damage of the hit currently being dealt, as LivingEntityMixin.actuallyHurt ignores the damage passed to hurt()
    public default float getHitDamageMultiplier() {
        return 1f;
    }

    // used to scale explosion damage based on attack bonuses
    public default float getEffectiveDamageMultiplier() {
        return getUnitAttackDamage() / getBaseUnitAttackDamage();
    }

    public default float getCriticalChance() {
        AttributeInstance attr = ((LivingEntity) this).getAttribute(AttributeRegistrar.CRITICAL_HIT_CHANCE.get());
        return (float) (attr != null ? attr.getValue() : AttributeRegistrar.CRITICAL_HIT_CHANCE.get().getDefaultValue());
    }
    public default float getExplosiveChance() {
        AttributeInstance attr = ((LivingEntity) this).getAttribute(AttributeRegistrar.EXPLOSIVE_HIT_CHANCE.get());
        return (float) (attr != null ? attr.getValue() : AttributeRegistrar.EXPLOSIVE_HIT_CHANCE.get().getDefaultValue());
    }
    public default float getBuildingDamageBonus() {
        AttributeInstance attr = ((LivingEntity) this).getAttribute(AttributeRegistrar.BUILDING_DAMAGE_BONUS.get());
        return (float) (attr != null ? (attr.getValue()) : (AttributeRegistrar.BUILDING_DAMAGE_BONUS.get().getDefaultValue()));
    }
    public default float getWorkerDamageBonus() {
        AttributeInstance attr = ((LivingEntity) this).getAttribute(AttributeRegistrar.WORKER_DAMAGE_BONUS.get());
        return (float) (attr != null ? (attr.getValue()) : (AttributeRegistrar.WORKER_DAMAGE_BONUS.get().getDefaultValue()));
    }
    public default float getBuildingDamageMultiplier() {
        return getBuildingDamageBonus() + 1.0f;
    }
    public default float getWorkerDamageMultiplier() {
        return getWorkerDamageBonus() + 1.0f;
    }
    public default float getLifeStealPercent() {
        AttributeInstance attr = ((LivingEntity) this).getAttribute(AttributeRegistrar.LIFESTEAL.get());
        return (float) (attr != null ? attr.getValue() : AttributeRegistrar.LIFESTEAL.get().getDefaultValue());
    }
    public default float getManaOnHitPercent() {
        AttributeInstance attr = ((LivingEntity) this).getAttribute(AttributeRegistrar.MANA_ON_HIT.get());
        return (float) (attr != null ? attr.getValue() : AttributeRegistrar.MANA_ON_HIT.get().getDefaultValue());
    }

    public BlockPos getAttackMoveTarget();
    public boolean canAttackBuildings();

    public Goal getAttackGoal(); // not necessarily the same goal, eg. could be melee or ranged
    public Goal getAttackBuildingGoal();

    public EnemySearchBehaviour getEnemySearchBehaviour(); // not necessarily the same goal, eg. could be melee or ranged
    public void setEnemySearchBehaviour(EnemySearchBehaviour behaviour);

    public default boolean isRangedAttacker() {
        Goal attackGoal = getAttackGoal();
        return attackGoal != null && !(attackGoal instanceof AbstractMeleeAttackUnitGoal);
    }

    // frozen units have 100% ranged armour and can't be targeted by ranged attackers, directly or by searching
    // derelict tower guards can't target anything
    public default boolean canTargetUnit(@Nullable LivingEntity target) {
        if (target == null)
            return true;
        if (this instanceof Unit unit && TowerGuardUtil.isDerelict(unit))
            return false;
        return !target.hasEffect(MobEffectRegistrar.FREEZE.get()) || !isRangedAttacker();
    }

    // chase and attack the target ignoring all else until it is dead or out of sight
    public default void setUnitAttackTarget(@Nullable LivingEntity target) {
        if (!canTargetUnit(target))
            return;
        if (target != null) {
            MiscUtil.addUnitCheckpoint(((Unit) this), target.getId(), false);
            Goal attackBuildingGoal = this.getAttackBuildingGoal();
            if (attackBuildingGoal instanceof RangedAttackBuildingGoal<?> rabg)
                rabg.stop();
            else if (attackBuildingGoal instanceof MeleeAttackBuildingGoal mabg)
                mabg.stopAttacking();
        }
        ((Unit) this).getTargetGoal().setTarget(target);
    }

    // chase and attack the target ignoring all else until it is dead or out of sight
    public default void setUnitAttackTargetForced(@Nullable LivingEntity target) {
        if (!canTargetUnit(target))
            return;
        setUnitAttackTarget(target);
        if (target != null) {
            Goal attackBuildingGoal = this.getAttackBuildingGoal();
            if (attackBuildingGoal instanceof RangedAttackBuildingGoal<?> rabg)
                rabg.stop();
            else if (attackBuildingGoal instanceof MeleeAttackBuildingGoal mabg)
                mabg.stopAttacking();
            ((Unit) this).getTargetGoal().forced = true;
        }
    }

    public default void setAttackBuildingTarget(BlockPos preselectedBlockPos) {
        setAttackBuildingTarget(preselectedBlockPos, true);
    }

    // move to a building and start attacking it
    public default void setAttackBuildingTarget(BlockPos preselectedBlockPos, boolean forced) {
        if (this.canAttackBuildings()) {
            Goal attackBuildingGoal = this.getAttackBuildingGoal();
            if (attackBuildingGoal instanceof RangedAttackBuildingGoal<?> rabg) {
                rabg.setBuildingTarget(preselectedBlockPos);
                rabg.forced = forced;
            } else if (attackBuildingGoal instanceof MeleeAttackBuildingGoal mabg) {
                mabg.setBuildingTarget(preselectedBlockPos);
                mabg.forced = forced;
            }
        } else {
            Level level = ((LivingEntity) this).level();
            BuildingPlacement building = BuildingUtils.findBuilding(level.isClientSide(), preselectedBlockPos);

            if (building != null) {
                BlockPos groundCentrePos = new BlockPos(building.centrePos.getX(), building.originPos.getY() + 1, building.centrePos.getZ());
                BlockPos targetPos = MyMath.getXZRangeLimitedBlockPos(
                        new BlockPos(groundCentrePos),
                        ((LivingEntity) this).getOnPos(),
                        getAttackRange() - 5
                );
                while (!level.getBlockState(targetPos.above()).isAir())
                    targetPos = targetPos.above();

                ((Unit) this).setMoveTarget(targetPos);
                if (((LivingEntity) this).level().isClientSide)
                    MiscUtil.addUnitCheckpoint((Unit) this, groundCentrePos, false);
            }
        }
    }

    static void resetBehaviours(AttackerUnit unit) {
        unit.setUnitAttackTarget(null);
        unit.setAttackMoveTarget(null);

        Goal attackGoal = unit.getAttackGoal();
        if (attackGoal instanceof MeleeWindupAttackUnitGoal mwaug)
            mwaug.resetWindup();

        Goal attackBuildingGoal = unit.getAttackBuildingGoal();
        if (attackBuildingGoal instanceof RangedAttackBuildingGoal<?> rabg)
            rabg.stop();
        else if (attackBuildingGoal instanceof MeleeAttackBuildingGoal mabg)
            mabg.stopAttacking();

        unit.setEnemySearchBehaviour(EnemySearchBehaviour.NONE);
    }

    // this setter sets a Unit field and so can't be defaulted
    // move to a block but chase/attack a target if there is one close by (for a limited distance)
    void setAttackMoveTarget(@Nullable BlockPos bp);

    static boolean isAttackingBuilding(AttackerUnit attackerUnit) {
        boolean isAttackingBuilding = false;
        Goal attackBuildingGoal = attackerUnit.getAttackBuildingGoal();
        if (attackBuildingGoal instanceof RangedAttackBuildingGoal<?> rabg)
            isAttackingBuilding = rabg.getBuildingTarget() != null;
        else if (attackBuildingGoal instanceof MeleeAttackBuildingGoal mabg)
            isAttackingBuilding = mabg.getBuildingTarget() != null;
        return isAttackingBuilding;
    }

    static void tick(AttackerUnit attackerUnit) {
        Mob unitMob = (Mob) attackerUnit;
        Unit unit = (Unit) attackerUnit;
        if (!unitMob.level().isClientSide && !unit.isEatingFood()) {
            if (attackerUnit.getAttackGoal() instanceof AbstractMeleeAttackUnitGoal meleeAttackUnitGoal) {
                meleeAttackUnitGoal.tickAttackCooldown();
                // doesn't tick on its own for some reason?
                if (((Mob) attackerUnit).isVehicle())
                    meleeAttackUnitGoal.tick();
                if (meleeAttackUnitGoal instanceof MeleeWindupAttackUnitGoal goal)
                    goal.checkAndPerformAttackWithWindup();
            }
            else if (attackerUnit.getAttackGoal() instanceof UnitRangedAttackGoal<?> rangedAttackGoal)
                rangedAttackGoal.tickAttackCooldown();
            else if (attackerUnit.getAttackGoal() instanceof UnitBowAttackGoal<?> rangedAttackGoal)
                rangedAttackGoal.tickAttackCooldown();

            if (attackerUnit.getAttackBuildingGoal() != null && attackerUnit.canAttackBuildings())
                attackerUnit.getAttackBuildingGoal().tick();
        }
        else if (unit instanceof RangedAttackerUnit rangedAttackerUnit) {
            int revealDuration = rangedAttackerUnit.getFogRevealDuration();
            if (revealDuration > 0)
                rangedAttackerUnit.setFogRevealDuration(revealDuration - 1);
        }

        if (!unitMob.level().isClientSide && unitMob.tickCount % 4 == 0) {
            float targetLockRange = attackerUnit.getTargetLockRange();
            LivingEntity closestTarget = null;
            boolean searchedForTarget = false;
            var level = (ServerLevel) unitMob.level();
            if (((LivingEntity) unit).getEffect(MobEffectRegistrar.STUN.get()) != null ||
                ((LivingEntity) unit).getEffect(MobEffectRegistrar.FREEZE.get()) != null) {
                Unit.fullResetBehaviours(unit);
                return;
            }
            // channeling units are locked in: no retaliating or searching for new targets
            if (unit.isChanneling())
                return;

            // drop a target that got frozen since we picked it
            if (!attackerUnit.canTargetUnit(unitMob.getTarget()))
                unit.getTargetGoal().setTarget(null);

            boolean isAttackingBuilding = isAttackingBuilding(attackerUnit);

            // enact attack moving
            // prioritises units and will chase them, resuming attack move once dead or out of range/sight
            if (attackerUnit.getAttackMoveTarget() != null && !unit.hasLivingTarget() && !isAttackingBuilding) {
                closestTarget = attackerUnit.findClosestTarget(targetLockRange, level);
                searchedForTarget = true;
                attackerUnit.attackClosestEnemy(level, closestTarget, targetLockRange);

                if (unit.getTargetGoal().getTarget() == null &&
                    unit.getMoveGoal().getMoveTarget() == null &&
                    !isAttackingBuilding(attackerUnit))
                    unit.setMoveTarget(attackerUnit.getAttackMoveTarget());
            }

            boolean isCasting = unit.isCasting();
            boolean forced1 = ((Unit) attackerUnit).getTargetGoal().forced;
            Goal attackBuildingGoal = attackerUnit.getAttackBuildingGoal();
            boolean forced2 = attackBuildingGoal instanceof RangedAttackBuildingGoal<?> rabg && rabg.forced;
            boolean forced3 = attackBuildingGoal instanceof MeleeAttackBuildingGoal mabg && mabg.forced;
            boolean forced = forced1 || forced2 || forced3;

            // retaliate against a mob that damaged us UNLESS already on another command
            if (unitMob.getLastDamageSource() != null &&
                    attackerUnit.getWillRetaliate() &&
                    unit.getTargetGoal().getTarget() == null &&
                    !isCasting && (unit.isIdle() || (isAttackingBuilding && !forced))) {

                Entity lastDSEntity = unitMob.getLastDamageSource().getEntity();

                boolean isMeleeAttackedByFlyingOrGarrisoned = false;
                if (lastDSEntity instanceof Unit unitDS &&
                    (unitDS.isFlyingUnit() ||
                        GarrisonableBuildingAddon.getGarrison(unitDS) != null ||
                        unitDS instanceof Vex) &&
                    attackerUnit.getAttackGoal() instanceof AbstractMeleeAttackUnitGoal) {
                    isMeleeAttackedByFlyingOrGarrisoned = true;
                }
                Relationship rs = UnitServerEvents.getUnitToEntityRelationship(unit, lastDSEntity);

                boolean beyondMaxRetaliateRange = lastDSEntity instanceof LivingEntity le &&
                        le.distanceToSqr(unitMob.position()) > (MAX_RETALIATE_RANGE * MAX_RETALIATE_RANGE);

                if (!beyondMaxRetaliateRange &&
                    !isMeleeAttackedByFlyingOrGarrisoned &&
                    lastDSEntity instanceof LivingEntity &&
                    !(lastDSEntity instanceof PhantomSummon) && // can only be targeted directly
                    !(lastDSEntity instanceof Vex) && // can only be targeted directly
                    !attackerUnit.isBelowMinAttackRange(lastDSEntity) &&
                    !(lastDSEntity instanceof Player player && player.isCreative()) &&
                    (rs == Relationship.NEUTRAL || rs == Relationship.HOSTILE)) {

                    attackerUnit.setUnitAttackTarget((LivingEntity) lastDSEntity);
                }
            }
            // idle auto-aggression
            if (unit.isIdle() && !isCasting && attackerUnit.getAggressiveWhenIdle()) {
                if (!searchedForTarget) {
                    closestTarget = attackerUnit.findClosestTarget(targetLockRange, level);
                    searchedForTarget = true;
                }
                attackerUnit.attackClosestEnemy(level, closestTarget, targetLockRange);
            }

            boolean isSiegedPillager = attackerUnit instanceof PillagerUnit pUnit && pUnit.isSieging();

            // if attacking another unit, retarget the closest unit periodically unless forced on a target
            if (!forced && !isSiegedPillager &&
                    (unitMob.getTarget() != null || isAttackingBuilding(attackerUnit))) {
                if (!searchedForTarget) {
                    closestTarget = attackerUnit.findClosestTarget(targetLockRange, level);
                    searchedForTarget = true;
                }
                attackerUnit.retargetToClosestUnit(closestTarget, targetLockRange);
            }
        }

        if (!unitMob.level().isClientSide && unitMob.tickCount % 40 == 0 && !unit.isChanneling()) {
            if (attackerUnit.getAttackMoveTarget() != null && attackerUnit.getEnemySearchBehaviour() == EnemySearchBehaviour.NONE) {
                boolean hasNoTargets = ((Unit) attackerUnit).getTargetGoal().getTarget() == null;
                if (attackerUnit.getAttackBuildingGoal() instanceof MeleeAttackBuildingGoal mabg && mabg.getBuildingTarget() != null)
                    hasNoTargets = false;
                else if (attackerUnit.getAttackBuildingGoal() instanceof RangedAttackBuildingGoal<?> rabg && rabg.getBuildingTarget() != null)
                    hasNoTargets = false;
                if (hasNoTargets && unitMob.distanceToSqr(attackerUnit.getAttackMoveTarget().getCenter()) < 4)
                    attackerUnit.setAttackMoveTarget(null);
            }
            if (attackerUnit.getAttackMoveTarget() == null || unit.isIdle()) {
                switch (attackerUnit.getEnemySearchBehaviour()) {
                    case NEAREST_ENEMY_BUILDING -> attackerUnit.attackMoveNearestEnemyBuilding();
                    case NEAREST_ENEMY_UNIT -> attackerUnit.attackMoveNearestEnemyUnit(false);
                    case NEAREST_ENEMY_WORKER -> attackerUnit.attackMoveNearestEnemyUnit(true);
                }
            }
        }
    }

    default float getTargetLockRange() {
        float targetLockRange = this.getAggroRange();
        BuildingPlacement garrPlacement = GarrisonableBuildingAddon.getGarrison((Unit) this);
        GarrisonableBuildingAddon garr = garrPlacement != null ? garrPlacement.getBuilding().getActiveAddon(GarrisonableBuildingAddon.class) : null;
        if (garr != null) {
            targetLockRange = garr.getAttackRange();
        }
        return targetLockRange;
    }

    default LivingEntity findClosestTarget(float targetLockRange, ServerLevel level) {
        return MiscUtil.findClosestAttackableEntity((Mob) this, targetLockRange, level);
    }

    // if the nearest target is closer than the current target, retarget to the nearest
    default void retargetToClosestUnit(
            LivingEntity closestTarget,
            float targetLockRange
    ) {
        boolean isAttackingBuilding = isAttackingBuilding(this);
        LivingEntity currentTarget = ((Mob) this).getTarget();
        if (currentTarget == null && !isAttackingBuilding) return;
        if (closestTarget == null) return;
        double distClosestTarget =  ((Mob) this).distanceToSqr(closestTarget.position());
        double distCurrentTarget = isAttackingBuilding ? (targetLockRange / 2) : ((Mob) this).distanceToSqr(currentTarget.position());

        if (distClosestTarget < distCurrentTarget) {
            if (!((LivingEntity) this).isPassenger())
                ((Unit) this).getMoveGoal().stopMoving();
            setUnitAttackTarget(closestTarget);
        }
    }

    default void attackClosestEnemy(
            ServerLevel level,
            LivingEntity closestTarget,
            float targetLockRange
    ) {
        if (closestTarget != null) {
            if (!((LivingEntity) this).isPassenger())
                ((Unit) this).getMoveGoal().stopMoving();
            setUnitAttackTarget(closestTarget);
            return;
        }
        if (canAttackBuildings() && !(this instanceof RavagerUnit && ((LivingEntity) this).isVehicle()) &&
                (!(((Unit) this).getOwnerName()).isEmpty() || level.getGameRules().getRule(GameRuleRegistrar.NEUTRAL_AGGRO).get()))
        {
            BuildingPlacement closestBuilding = MiscUtil.findClosestAttackableBuilding((Mob) this, targetLockRange);
            if (closestBuilding != null) {
                if (!((LivingEntity) this).isPassenger())
                    ((Unit) this).getMoveGoal().stopMoving();
                setAttackBuildingTarget(closestBuilding.originPos, false);
            }
        }
    }

    static double getWeaponDamageModifier(AttackerUnit attackerUnit) {
        ItemStack itemStack = ((LivingEntity) attackerUnit).getItemBySlot(EquipmentSlot.MAINHAND);

        if (!itemStack.isEmpty())
            for(AttributeModifier attr : itemStack.getAttributeModifiers(EquipmentSlot.MAINHAND).get(Attributes.ATTACK_DAMAGE))
                if (attr.getOperation() == AttributeModifier.Operation.ADDITION)
                    return attr.getAmount();
        return 0;
    }

    public default @Nullable SoundAction getAttackSound() { return null; }

    default float getBonusMeleeRange() {
        return 0f;
    }

    public default int getDamageTooltipColour() {
        return TooltipColours.WHITE;
    }

    public default boolean hasBonusRange() {
        return getAttackRange() > getBaseAttackRange();
    }

    public default float getAttackCooldownMultiplier() {
        MobEffectInstance disarm = ((LivingEntity) (this)).getEffect(MobEffectRegistrar.DISARM.get());
        if (disarm != null || ((LivingEntity) (this)).hasEffect(MobEffectRegistrar.DERELICTION_OF_DUTY.get())) {
            return 999999;
        }
        MobEffectInstance attackSlowdown = ((LivingEntity) (this)).getEffect(MobEffectRegistrar.ATTACK_SLOWDOWN.get());
        int attackSlowdownAmp = attackSlowdown != null ? attackSlowdown.getAmplifier() + 1 : 0;

        MobEffectInstance bloodlust = ((LivingEntity) (this)).getEffect(MobEffectRegistrar.BLOODLUST.get());

        return (1 + (attackSlowdownAmp * 0.05f)) / (bloodlust != null ? 1.6f : 1.0f);
    }

    public default void attackMoveNearestEnemyBuilding() {
        Mob mob = (Mob) this;
        Unit unit = (Unit) this;
        List<BuildingPlacement> buildings = BuildingUtils.getBuildingsList(mob.level().isClientSide());

        ArrayList<BuildingPlacement> eligibleTargets = new ArrayList<>();
        List<BuildingPlacement> buildingsCopy = new ArrayList<>(buildings); // defensive copy
        for (BuildingPlacement buildingPlacement : buildingsCopy) {
            if (!unit.getOwnerName().equals(buildingPlacement.ownerName) &&
                    !AlliancesServerEvents.isAllied(unit.getOwnerName(), buildingPlacement.ownerName) &&
                    !buildingPlacement.ownerName.isBlank() &&
                    buildingPlacement.isAttackable()) {
                eligibleTargets.add(buildingPlacement);
            }
        }
        eligibleTargets.sort(Comparator.comparing(b -> b.centrePos.distToCenterSqr(((Entity) unit).position())));

        if (!eligibleTargets.isEmpty())
            setAttackMoveTarget(eligibleTargets.get(0).getClosestGroundPos(((Entity) unit).getOnPos(), 1));
    }

    public default void attackMoveNearestEnemyUnit(boolean workersOnly) {
        Mob mob = (Mob) this;
        Unit unit = (Unit) this;
        List<LivingEntity> units;
        if (mob.level().isClientSide())
            units = UnitClientEvents.getAllUnits();
        else
            units = UnitServerEvents.getAllUnits();

        ArrayList<LivingEntity> eligibleTargets = new ArrayList<>();
        List<LivingEntity> unitsCopy = new ArrayList<>(units); // defensive copy
        for (LivingEntity entity : unitsCopy) {
            if (entity instanceof Unit otherUnit &&
                    (!workersOnly || entity instanceof WorkerUnit) &&
                    !unit.getOwnerName().equals(otherUnit.getOwnerName()) &&
                    !AlliancesServerEvents.isAllied(unit.getOwnerName(), otherUnit.getOwnerName()) &&
                    !otherUnit.getOwnerName().isBlank()) {
                eligibleTargets.add(entity);
            }
        }
        eligibleTargets.sort(Comparator.comparing(e -> e.position().distanceToSqr(((Entity) unit).position())));

        if (!eligibleTargets.isEmpty())
            setAttackMoveTarget(eligibleTargets.get(0).getOnPos());
    }
}
