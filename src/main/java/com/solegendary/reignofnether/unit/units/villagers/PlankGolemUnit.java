package com.solegendary.reignofnether.unit.units.villagers;

import com.solegendary.reignofnether.ability.Abilities;
import com.solegendary.reignofnether.ability.Ability;
import com.solegendary.reignofnether.fogofwar.FogOfWarClientboundPacket;
import com.solegendary.reignofnether.ability.heroAbilities.golemsmith.ConstructSidekick;
import com.solegendary.reignofnether.registrars.AttributeRegistrar;
import com.solegendary.reignofnether.registrars.SoundRegistrar;
import com.solegendary.reignofnether.resources.ResourceCost;
import com.solegendary.reignofnether.resources.ResourceCosts;
import com.solegendary.reignofnether.sounds.SoundAction;
import com.solegendary.reignofnether.sounds.SoundClientboundPacket;
import com.solegendary.reignofnether.unit.Checkpoint;
import com.solegendary.reignofnether.unit.EnemySearchBehaviour;
import com.solegendary.reignofnether.unit.UnitAnimationAction;
import com.solegendary.reignofnether.unit.UnitClientEvents;
import com.solegendary.reignofnether.unit.UnitServerEvents;
import com.solegendary.reignofnether.unit.goals.*;
import com.solegendary.reignofnether.unit.interfaces.AttackerUnit;
import com.solegendary.reignofnether.unit.interfaces.KeyframeAnimated;
import com.solegendary.reignofnether.unit.interfaces.RangedAttackerUnit;
import com.solegendary.reignofnether.unit.interfaces.Unit;
import com.solegendary.reignofnether.unit.modelling.animations.PlankGolemAnimations;
import it.unimi.dsi.fastutil.objects.Object2ObjectArrayMap;
import net.minecraft.client.animation.AnimationDefinition;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AnimationState;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

public class PlankGolemUnit extends PathfinderMob implements Unit, AttackerUnit, RangedAttackerUnit, KeyframeAnimated {
    public static final Abilities ABILITIES = new Abilities();

    //region
    @Override
    public void updateAbilityButtons() {
        abilities = ABILITIES.clone();
    }
    Object2ObjectArrayMap<Ability, Float> cooldowns = Unit.createCooldownMap();
    Object2ObjectArrayMap<Ability, Integer> charges = new Object2ObjectArrayMap<>();
    @Override public Object2ObjectArrayMap<Ability, Float> getAbilityCooldowns() { return cooldowns; }
    @Override public boolean hasAutocast(Ability ability) { return autocast == ability; }
    @Override public void setAutocast(Ability autocast) { this.autocast = autocast; }
    @Override public Object2ObjectArrayMap<Ability, Integer> getAbilityCharges() { return charges; }

    Ability autocast;

    private int eatingTicksLeft = 0;
    public void setEatingTicksLeft(int amount) { eatingTicksLeft = amount; }
    public int getEatingTicksLeft() { return eatingTicksLeft; }
    private BlockPos anchorPos = new BlockPos(0,0,0);
    public void setAnchor(BlockPos bp) { anchorPos = bp; }
    public BlockPos getAnchor() { return anchorPos; }

    private final ArrayList<Checkpoint> checkpoints = new ArrayList<>();
    public ArrayList<Checkpoint> getCheckpoints() { return checkpoints; };

    public GarrisonGoal getGarrisonGoal() { return null; }
    public boolean canGarrison() { return getGarrisonGoal() != null; }

    UnitItemGoal itemGoal;
    @Override public UnitItemGoal getItemGoal() { return itemGoal; }

    UsePortalGoal usePortalGoal;
    public UsePortalGoal getUsePortalGoal() { return usePortalGoal; }
    public boolean canUsePortal() { return getUsePortalGoal() != null; }

	public Abilities getAbilities() {return abilities;}
    public List<ItemStack> getItems() {return items;};
    public MoveToTargetBlockGoal getMoveGoal() {return moveGoal;}
    public SelectedTargetGoal<? extends LivingEntity> getTargetGoal() {return targetGoal;}
    public ReturnResourcesGoal getReturnResourcesGoal() {return returnResourcesGoal;}
    public int getMaxResources() {return maxResources;}

    private EnemySearchBehaviour attackSearchBehaviour = EnemySearchBehaviour.NONE;
    public EnemySearchBehaviour getEnemySearchBehaviour() { return attackSearchBehaviour; }
    public void setEnemySearchBehaviour(EnemySearchBehaviour behaviour) { attackSearchBehaviour = behaviour; }

    private MoveToTargetBlockGoal moveGoal;
    private SelectedTargetGoal<? extends LivingEntity> targetGoal;
    private ReturnResourcesGoal returnResourcesGoal;
    private UnitRangedAttackGoal<? extends LivingEntity> attackGoal;

    public BlockPos getAttackMoveTarget() { return attackMoveTarget; }
    public LivingEntity getFollowTarget() { return followTarget; }
    public boolean getHoldPosition() { return holdPosition; }
    public void setHoldPosition(boolean holdPosition) { this.holdPosition = holdPosition; }

    private BlockPos attackMoveTarget = null;
    private LivingEntity followTarget = null;
    private boolean holdPosition = false;

    private volatile String cachedOwnerName = "";

    public String getOwnerName() { return cachedOwnerName; }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> accessor) {
        if (ownerDataAccessor.equals(accessor)) {
            cachedOwnerName = this.entityData.get(ownerDataAccessor);
        }
        if (level().isClientSide() && (rankDataAccessor.equals(accessor) || isSummonedDataAccessor.equals(accessor))) {
            setupEquipmentAndUpgradesClient();
        }
        super.onSyncedDataUpdated(accessor);
    }
    public void setOwnerName(String name) { this.entityData.set(ownerDataAccessor, name); }
    public static final EntityDataAccessor<String> ownerDataAccessor =
            SynchedEntityData.defineId(PlankGolemUnit.class, EntityDataSerializers.STRING);

    public int getScenarioRoleIndex() { return this.entityData.get(scenarioRoleDataAccessor); }
    public void setScenarioRoleIndex(int index) { this.entityData.set(scenarioRoleDataAccessor, index); }
    public static final EntityDataAccessor<Integer> scenarioRoleDataAccessor =
            SynchedEntityData.defineId(PlankGolemUnit.class, EntityDataSerializers.INT);

    public String getOnDeathCommand() { return this.entityData.get(onDeathCommandDataAccessor); }
    public void setOnDeathCommand(String command) { this.entityData.set(onDeathCommandDataAccessor, command); }
    public static final EntityDataAccessor<String> onDeathCommandDataAccessor =
        SynchedEntityData.defineId(PlankGolemUnit.class, EntityDataSerializers.STRING);

    // which texture rank (1-3) this golem renders as, persisted and synced to the client for rendering
    public int getRank() { return this.entityData.get(rankDataAccessor); }
    public void setRank(int rank) { this.entityData.set(rankDataAccessor, rank); }
    public static final EntityDataAccessor<Integer> rankDataAccessor =
        SynchedEntityData.defineId(PlankGolemUnit.class, EntityDataSerializers.INT);

    // summoned by the Golem Smith: costs no population, and counts towards the per-player cap (see ConstructSidekick)
    // synced so the client can enforce the cap and the zero population cost too
    public boolean isSummoned() { return this.entityData.get(isSummonedDataAccessor); }
    public void setSummoned(boolean summoned) { this.entityData.set(isSummonedDataAccessor, summoned); }
    public static final EntityDataAccessor<Boolean> isSummonedDataAccessor =
        SynchedEntityData.defineId(PlankGolemUnit.class, EntityDataSerializers.BOOLEAN);

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(ownerDataAccessor, "");
        this.entityData.define(scenarioRoleDataAccessor, -1);
        this.entityData.define(onDeathCommandDataAccessor, "");
        this.entityData.define(rankDataAccessor, 1);
        this.entityData.define(isSummonedDataAccessor, false);
    }

    public boolean getWillRetaliate() {return willRetaliate;}
    public boolean getAggressiveWhenIdle() {return aggressiveWhenIdle && !isVehicle();}

    @Nullable
    public ResourceCost getCost() {
        return isSummoned() ? ResourceCost.Unit(0,0,0,0,0) : ResourceCosts.PLANK_GOLEM;
    }
    @Override
    public ResourceCost getOriginalCost() { return ResourceCosts.PLANK_GOLEM; }

    public static int getSummonedCount(boolean isClientSide, String ownerName) {
        List<LivingEntity> units = isClientSide ? UnitClientEvents.getAllUnits() : UnitServerEvents.getAllUnits();
        int count = 0;
        for (LivingEntity entity : units) {
            if (entity instanceof PlankGolemUnit golem && golem.isSummoned() && golem.isAlive() &&
                golem.getOwnerName().equals(ownerName))
                count++;
        }
        return count;
    }

    // summoned golems (and sandbox-spawned ones above rank 1) take their attack damage and max health from their rank
    private void applyRankStats() {
        if (!isSummoned() && getRank() <= 1)
            return;
        float rankAttackDamage = ConstructSidekick.getAttackDamageForRank(getRank());
        float rankMaxHealth = ConstructSidekick.getHealthForRank(getRank());
        if (getAttribute(Attributes.ATTACK_DAMAGE) != null)
            getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(rankAttackDamage);
        if (getAttribute(AttributeRegistrar.ATTACK_DAMAGE.get()) != null)
            getAttribute(AttributeRegistrar.ATTACK_DAMAGE.get()).setBaseValue(rankAttackDamage);
        if (getAttribute(Attributes.MAX_HEALTH) != null)
            getAttribute(Attributes.MAX_HEALTH).setBaseValue(rankMaxHealth);
    }

    // rank changes after spawning (eg. Construct Sidekick being ranked up): grow current health along with max health
    public void upgradeToRank(int rank) {
        float oldMaxHealth = getMaxHealth();
        setRank(rank);
        applyRankStats();
        setHealth(getHealth() + Math.max(0, getMaxHealth() - oldMaxHealth));
    }

    @Override
    public void setupEquipmentAndUpgradesServer() {
        float oldMaxHealth = getMaxHealth();
        applyRankStats();
        // a fresh golem spawns at full health, but keep the health of a damaged one that is reloaded
        if (getHealth() >= oldMaxHealth)
            setHealth(getMaxHealth());
    }

    // rank and summoned state are synced after the entity joins, so also refresh when they arrive
    @Override
    public void setupEquipmentAndUpgradesClient() {
        applyRankStats();
    }
    public boolean canAttackBuildings() {return false;}
    public Goal getAttackGoal() { return attackGoal; }
    public Goal getAttackBuildingGoal() { return null; }
    public void setAttackMoveTarget(@Nullable BlockPos bp) { this.attackMoveTarget = bp; }
    public void setFollowTarget(@Nullable LivingEntity target) { this.followTarget = target; }

    private int fogRevealDuration = 0;
    public int getFogRevealDuration() { return fogRevealDuration; }
    public void setFogRevealDuration(int duration) { fogRevealDuration = duration; }

    // endregion

    // damage and health default to rank 1, which is what summoned golems of rank 1 get
    final static public float attackDamage = ConstructSidekick.getAttackDamageForRank(1);
    final static public float attacksPerSecond = 0.5f;
    final static public float attackRange = 12.0f;
    final static public float aggroRange = 10;
    final static public boolean willRetaliate = true;
    final static public boolean aggressiveWhenIdle = true;
    final static public float maxHealth = ConstructSidekick.getHealthForRank(1);
    final static public float armorValue = 0.0f;
    final static public float movementSpeed = 0.25f;
    final static public float rangedDamageResist = 0.0f;

    final static private int ATTACK_WINDUP_TICKS = 6;
    final static private double ARROW_SPAWN_FORWARD_OFFSET = 0.5;
    final static private double ARROW_SPAWN_VERTICAL_OFFSET = 0.1;

    public int maxResources = 100;

    private Abilities abilities = ABILITIES.clone();
    private final List<ItemStack> items = new ArrayList<>();

    public final AnimationState idleAnimState = new AnimationState();
    public final AnimationState walkAnimState = new AnimationState();
    public final AnimationState attackAnimState = new AnimationState();

    private float ageInTicksOffset = 0;
    public float getAgeInTicksOffset() { return ageInTicksOffset; }
    public void setAgeInTicksOffset(float ticks) { ageInTicksOffset = ticks; }

    // non-looping animations
    public AnimationDefinition activeAnimDef = null;
    public AnimationState activeAnimState = null;

    public void stopAllAnimations() {
        idleAnimState.stop();
        walkAnimState.stop();
        attackAnimState.stop();
    }
    public int animateTicks = 0;
    public boolean stopActiveAnimation = false;
    public void setAnimateTicksLeft(int ticks) { animateTicks = ticks; }
    public int getAnimateTicksLeft() { return animateTicks; }

    public void playSingleAnimation(UnitAnimationAction animAction) {
        stopActiveAnimation = false;
        switch (animAction) {
            case ATTACK_UNIT, ATTACK_BUILDING -> {
                activeAnimDef = PlankGolemAnimations.Attack;
                activeAnimState = attackAnimState;
                startAnimation(activeAnimDef);
            }
            default -> stopActiveAnimation = true;
        }
    }

    public PlankGolemUnit(EntityType<? extends PathfinderMob> entityType, Level level) {
        super(entityType, level);
        updateAbilityButtons();
    }

    @Override
    public boolean removeWhenFarAway(double d) { return false; }

    @Override // prevent vanilla logic for picking up items
    protected void pickUpItem(ItemEntity pItemEntity) { }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundRegistrar.PLANK_GOLEM_IDLE.get();
    }
    @Override
    protected SoundEvent getHurtSound(DamageSource pDamageSource) {
        return SoundRegistrar.PLANK_GOLEM_HURT.get();
    }
    @Override
    protected SoundEvent getDeathSound() {
        return SoundRegistrar.PLANK_GOLEM_DEATH.get();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Unit.createDefaultAttributes()
                .add(Attributes.ATTACK_DAMAGE, PlankGolemUnit.attackDamage)
                .add(Attributes.MOVEMENT_SPEED, PlankGolemUnit.movementSpeed)
                .add(Attributes.MAX_HEALTH, PlankGolemUnit.maxHealth)
                .add(Attributes.FOLLOW_RANGE, Unit.getFollowRange())
                .add(Attributes.ARMOR, PlankGolemUnit.armorValue)
                .add(AttributeRegistrar.ATTACK_DAMAGE.get(), attackDamage)
                .add(AttributeRegistrar.ATTACKS_PER_SECOND.get(), attacksPerSecond)
                .add(AttributeRegistrar.ATTACK_RANGE.get(), attackRange)
                .add(AttributeRegistrar.AGGRO_RANGE.get(), aggroRange)
                .add(AttributeRegistrar.SIGHT_RANGE.get(), Unit.DEFAULT_SIGHT_RANGE)
                .add(AttributeRegistrar.RANGED_DAMAGE_RESIST.get(), rangedDamageResist)
                .add(AttributeRegistrar.MAGIC_DAMAGE_RESIST.get(), 0);
    }

    public void tick() {
        this.setCanPickUpLoot(true);
        super.tick();
        Unit.tick(this);
        AttackerUnit.tick(this);

        if (level().isClientSide() && animateTicks > 0) {
            animateTicks -= 1;
        }
        updateRotation();
    }

    // snaps body/head rotation straight to face the current target instead of turning gradually
    private void updateRotation() {
        LivingEntity target = this.getTarget();
        if (target != null) {
            double dx = target.getX() - this.getX();
            double dz = target.getZ() - this.getZ();
            this.setYRot(-((float) Mth.atan2(dx, dz)) * 57.295776F);
            this.yBodyRot = this.getYRot();
        }
    }

    @Override
    public void remove(@NotNull RemovalReason pReason) {
        this.runOnDeathCommand(pReason);
        super.remove(pReason);
    }

    @Override
    public void addAdditionalSaveData(@NotNull CompoundTag pCompound) {
        super.addAdditionalSaveData(pCompound);
        this.addUnitSaveData(pCompound);
        pCompound.putInt("rank", getRank());
        pCompound.putBoolean("isSummoned", isSummoned());
    }

    @Override
    public void readAdditionalSaveData(@NotNull CompoundTag pCompound) {
        super.readAdditionalSaveData(pCompound);
        this.readUnitSaveData(pCompound);
        if (pCompound.contains("rank"))
            setRank(pCompound.getInt("rank"));
        if (pCompound.contains("isSummoned"))
            setSummoned(pCompound.getBoolean("isSummoned"));
    }

    public void initialiseGoals() {
        this.usePortalGoal = new UsePortalGoal(this);
        this.moveGoal = new MoveToTargetBlockGoal(this, false, 0);
        this.targetGoal = new SelectedTargetGoal<>(this, true, false);
        this.itemGoal = new UnitItemGoal(this);
        this.attackGoal = new UnitRangedAttackGoal<>(this, ATTACK_WINDUP_TICKS);
        this.returnResourcesGoal = new ReturnResourcesGoal(this);
    }

    @Override
    protected void registerGoals() {
        initialiseGoals();
        this.goalSelector.addGoal(2, usePortalGoal);
        this.goalSelector.addGoal(1, new FloatGoal(this));
        this.goalSelector.addGoal(2, attackGoal);
        this.goalSelector.addGoal(2, returnResourcesGoal);
        this.targetSelector.addGoal(2, targetGoal);
        this.goalSelector.addGoal(3, moveGoal);
        this.goalSelector.addGoal(4, new RandomLookAroundUnitGoal(this));
    }

    @Override
    public void performUnitRangedAttack(LivingEntity pTarget, float velocity) {
        Arrow arrow = new Arrow(this.level(), this);
        double dx = pTarget.getX() - this.getX();
        double dy = pTarget.getY(0.3333333333333333) - arrow.getY();
        double dz = pTarget.getZ() - this.getZ();
        double dist = Math.sqrt(dx * dx + dz * dz);

        if (pTarget.getEyeHeight() <= 1.0f)
            dy -= (1.0f - pTarget.getEyeHeight());

        double shootY = dy + dist * 0.20000000298023224;
        Vec3 fireDir = new Vec3(dx, shootY, dz).normalize();
        arrow.setPos(arrow.getX() + fireDir.x * ARROW_SPAWN_FORWARD_OFFSET,
                arrow.getY() + fireDir.y * ARROW_SPAWN_FORWARD_OFFSET - ARROW_SPAWN_VERTICAL_OFFSET,
                arrow.getZ() + fireDir.z * ARROW_SPAWN_FORWARD_OFFSET);

        // trajectory (shootY) is computed above from the original unshifted spawn point, so lowering the
        // spawn position here doesn't affect the arc the arrow was aimed along
        arrow.shoot(dx, shootY, dz, 1.6F, 0);
        this.level().addFreshEntity(arrow);

        if (!level().isClientSide())
            SoundClientboundPacket.playSoundAtPos(SoundAction.PLANK_GOLEM_ATTACK, blockPosition());

        if (!level().isClientSide() && pTarget instanceof Unit unit)
            FogOfWarClientboundPacket.revealRangedUnit(unit.getOwnerName(), this.getId());
    }
}
