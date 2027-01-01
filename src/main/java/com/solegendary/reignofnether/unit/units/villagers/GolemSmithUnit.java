package com.solegendary.reignofnether.unit.units.villagers;

import com.solegendary.reignofnether.ability.Abilities;
import com.solegendary.reignofnether.ability.Ability;
import com.solegendary.reignofnether.ability.HeroAbility;
import com.solegendary.reignofnether.ability.AbilityClientboundPacket;
import com.solegendary.reignofnether.ability.heroAbilities.golemsmith.BuildCobbleColossus;
import com.solegendary.reignofnether.ability.heroAbilities.golemsmith.ConstructSidekick;
import com.solegendary.reignofnether.ability.heroAbilities.golemsmith.HandyHero;
import com.solegendary.reignofnether.ability.heroAbilities.golemsmith.PocketGolems;
import com.solegendary.reignofnether.building.Building;
import com.solegendary.reignofnether.building.buildings.villagers.CobbleColossusBuilding;
import com.solegendary.reignofnether.building.buildings.villagers.IronGolemBuilding;
import com.solegendary.reignofnether.entities.HammerProjectile;
import com.solegendary.reignofnether.entities.RockProjectile;
import com.solegendary.reignofnether.fogofwar.FogOfWarClientboundPacket;
import com.solegendary.reignofnether.hero.HeroClientboundPacket;
import com.solegendary.reignofnether.items.ItemUtil;
import com.solegendary.reignofnether.keybinds.Keybindings;
import com.solegendary.reignofnether.registrars.AttributeRegistrar;
import com.solegendary.reignofnether.registrars.EntityRegistrar;
import com.solegendary.reignofnether.registrars.ParticleRegistrar;
import com.solegendary.reignofnether.registrars.SoundRegistrar;
import com.solegendary.reignofnether.resources.ResourceCost;
import com.solegendary.reignofnether.resources.ResourceCosts;
import com.solegendary.reignofnether.resources.ResourceName;
import com.solegendary.reignofnether.resources.Resources;
import com.solegendary.reignofnether.resources.ResourcesServerEvents;
import com.solegendary.reignofnether.sounds.SoundAction;
import com.solegendary.reignofnether.sounds.SoundClientboundPacket;
import com.solegendary.reignofnether.unit.Checkpoint;
import com.solegendary.reignofnether.unit.EnemySearchBehaviour;
import com.solegendary.reignofnether.unit.UnitAnimationAction;
import com.solegendary.reignofnether.unit.goals.*;
import com.solegendary.reignofnether.unit.interfaces.*;
import com.solegendary.reignofnether.unit.modelling.animations.GolemSmithAnimations;
import com.solegendary.reignofnether.util.ParticleUtil;
import it.unimi.dsi.fastutil.objects.Object2ObjectArrayMap;
import net.minecraft.client.animation.AnimationDefinition;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AnimationState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import oshi.util.tuples.Pair;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

// ranged hero unit
public class GolemSmithUnit extends PathfinderMob implements Unit, AttackerUnit, RangedAttackerUnit, HeroUnit, KeyframeAnimated {
    public final Abilities ABILITIES = new Abilities(
            List.of(
                    new Pair<>(new ConstructSidekick(), Keybindings.abilitySlot1),
                    new Pair<>(new HandyHero(), Keybindings.abilitySlot2),
                    new Pair<>(new PocketGolems(), Keybindings.abilitySlot3),
                    new Pair<>(new BuildCobbleColossus(), Keybindings.abilitySlot4)
            )
    );

    boolean needsStatSync = false;
    @Override public boolean needsStatSync() { return needsStatSync; }
    @Override public void setNeedsStatSync(boolean value) { needsStatSync = value; }

    @Override
    public Object2ObjectArrayMap<HeroAbility, Integer> getHeroAbilityRanks() {
        return heroAbilityRanks;
    }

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
    Object2ObjectArrayMap<HeroAbility, Integer> heroAbilityRanks = new Object2ObjectArrayMap<>();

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

	public Abilities getAbilities() {return abilities;};
    public List<ItemStack> getItems() {return items;};
    public MoveToTargetBlockGoal getMoveGoal() {return moveGoal;}
    public SelectedTargetGoal<? extends LivingEntity> getTargetGoal() {return targetGoal;}
    public Goal getAttackBuildingGoal() {return attackBuildingGoal;}
    public Goal getAttackGoal() {return attackGoal;}
    public ReturnResourcesGoal getReturnResourcesGoal() {return returnResourcesGoal;}
    public int getMaxResources() {return maxResources;}

    private EnemySearchBehaviour attackSearchBehaviour = EnemySearchBehaviour.NONE;
    public EnemySearchBehaviour getEnemySearchBehaviour() { return attackSearchBehaviour; }
    public void setEnemySearchBehaviour(EnemySearchBehaviour behaviour) { attackSearchBehaviour = behaviour; }

    private MoveToTargetBlockGoal moveGoal;
    private SelectedTargetGoal<? extends LivingEntity> targetGoal;
    private ReturnResourcesGoal returnResourcesGoal;
    private UnitRangedAttackGoal<? extends LivingEntity> attackGoal;
    private RangedAttackBuildingGoal<?> attackBuildingGoal;
    private RangedAttackGroundGoal<GolemSmithUnit> attackGroundGoal;
    @Override public RangedAttackGroundGoal<?> getRangedAttackGroundGoal() { return attackGroundGoal; }
    private SummonGolemFromBlockGoal summonPlankGolemGoal;
    public SummonGolemFromBlockGoal getSummonPlankGolemGoal() { return summonPlankGolemGoal; }
    private GenericTargetedSpellGoal handyHeroGoal;
    public GenericTargetedSpellGoal getHandyHeroGoal() { return handyHeroGoal; }
    private BuildRepairGoal golemBuildGoal;
    // the golem smith isn't a WorkerUnit (no gathering), but it can build/repair its own golem structures
    @Override public BuildRepairGoal getBuildRepairGoal() { return golemBuildGoal; }

    // the only buildings a golem smith is allowed to build/repair (see UnitActionItem.BUILD_REPAIR)
    public static boolean isGolemBuilding(Building building) {
        return building instanceof IronGolemBuilding || building instanceof CobbleColossusBuilding;
    }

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
        super.onSyncedDataUpdated(accessor);
    }
    public void setOwnerName(String name) { this.entityData.set(ownerDataAccessor, name); }
    public static final EntityDataAccessor<String> ownerDataAccessor =
            SynchedEntityData.defineId(GolemSmithUnit.class, EntityDataSerializers.STRING);

    public int getScenarioRoleIndex() { return this.entityData.get(scenarioRoleDataAccessor); }
    public void setScenarioRoleIndex(int index) { this.entityData.set(scenarioRoleDataAccessor, index); }
    public static final EntityDataAccessor<Integer> scenarioRoleDataAccessor =
            SynchedEntityData.defineId(GolemSmithUnit.class, EntityDataSerializers.INT);

    public String getOnDeathCommand() { return this.entityData.get(onDeathCommandDataAccessor); }
    public void setOnDeathCommand(String command) { this.entityData.set(onDeathCommandDataAccessor, command); }
    public static final EntityDataAccessor<String> onDeathCommandDataAccessor =
        SynchedEntityData.defineId(GolemSmithUnit.class, EntityDataSerializers.STRING);

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(ownerDataAccessor, "");
        this.entityData.define(scenarioRoleDataAccessor, -1);
        this.entityData.define(onDeathCommandDataAccessor, "");
    }

    public boolean getWillRetaliate() {return willRetaliate;}
    public boolean getAggressiveWhenIdle() {return aggressiveWhenIdle && !isVehicle();}

    @Nullable
    public ResourceCost getCost() {return ResourceCosts.GOLEM_SMITH;}
    public boolean canAttackBuildings() {return getAttackBuildingGoal() != null;}
    public void setAttackMoveTarget(@Nullable BlockPos bp) { this.attackMoveTarget = bp; }
    public void setFollowTarget(@Nullable LivingEntity target) { this.followTarget = target; }

    // endregion

    private int skillPoints = 1;
    private int experience = 0;
    private boolean rankUpMenuOpen = false;
    @Override public int getSkillPoints() { return skillPoints; }
    @Override public void setSkillPoints(int points) { skillPoints = points; }
    @Override public boolean isRankUpMenuOpen() { return rankUpMenuOpen || (Keybindings.ctrlMod.isDown() && getSkillPoints() > 0); }
    @Override public void showRankUpMenu(boolean show) { rankUpMenuOpen = show; }
    @Override public int getExperience() { return experience; }
    @Override public void setExperience(int amount) {
        experience = amount;
        setStatsForLevel();
    }
    final static private float baseMaxMana = 135;
    private float maxMana = baseMaxMana;
    private float mana = maxMana;
    final static private float manaRegenPerSecond = 0.9f;
    final static private float manaBonusPerLevel = 9;
    @Override public float getMaxMana() { return maxMana; }
    @Override public void setMaxMana(float amount) {
        this.maxMana = amount;
        if (!level().isClientSide())
            HeroClientboundPacket.setMaxMana(getId(), amount);
    }
    @Override public float getMana() { return mana; }
    @Override public void setMana(float amount) {
        this.mana = Math.min(maxMana, amount);
        if (!level().isClientSide())
            HeroClientboundPacket.setMana(getId(), this.mana);
    }

    // placeholder stats, to be tuned
    final static public float attackDamage = 5.0f;
    final static public float attackBonusPerLevel = 0.5f;
    final static public float attacksPerSecond = 0.40f;
    final static public float maxHealth = 110.0f;
    final static public float maxHealthBonusPerLevel = 12.0f;
    final static public float armorValue = 0.0f;
    final static public float movementSpeed = 0.25f;
    final static public float attackRange = 10.0F; // only used by ranged units or melee building attackers
    final static public float aggroRange = 10;
    final static public boolean willRetaliate = true;
    final static public boolean aggressiveWhenIdle = true;
    final static public double magicDamageResist = 0.3d;
    public int maxResources = 100;

    final static private int ATTACK_WINDUP_TICKS = 5;

    private int fogRevealDuration = 0;
    public int getFogRevealDuration() { return fogRevealDuration; }
    public void setFogRevealDuration(int duration) { fogRevealDuration = duration; }

    private Abilities abilities = ABILITIES.clone();
    private final List<ItemStack> items = new ArrayList<>();

    public final AnimationState idleAnimState = new AnimationState();
    public final AnimationState walkAnimState = new AnimationState();
    public final AnimationState attackAnimState = new AnimationState();
    public final AnimationState buildGolemAnimState = new AnimationState();
    public final AnimationState golemUpgradeAnimState = new AnimationState();
    public final AnimationState buildColossusAnimState = new AnimationState();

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
        buildGolemAnimState.stop();
        golemUpgradeAnimState.stop();
        buildColossusAnimState.stop();
    }
    public int animateTicks = 0;
    public boolean stopActiveAnimation = false;
    public void setAnimateTicksLeft(int ticks) { animateTicks = ticks; }
    public int getAnimateTicksLeft() { return animateTicks; }

    public void playSingleAnimation(UnitAnimationAction animAction) {
        stopActiveAnimation = false;
        switch (animAction) {
            case ATTACK_UNIT, ATTACK_BUILDING -> {
                activeAnimDef = GolemSmithAnimations.Attack;
                activeAnimState = attackAnimState;
                startAnimation(activeAnimDef);
            }
            case CAST_SPELL -> {
                activeAnimDef = GolemSmithAnimations.BuildGolem;
                activeAnimState = buildGolemAnimState;
                startAnimation(activeAnimDef);
            }
            case CAST_SPELL_ALT -> {
                activeAnimDef = GolemSmithAnimations.GolemUpgrade;
                activeAnimState = golemUpgradeAnimState;
                startAnimation(activeAnimDef);
            }
            default -> stopActiveAnimation = true;
        }
    }

    public GolemSmithUnit(EntityType<? extends PathfinderMob> entityType, Level level) {
        super(entityType, level);
        updateAbilityButtons();
        for (Ability ability : abilities.get())
            if (ability.isDefaultAutocast())
                autocast = ability;
        setStatsForLevel();
    }

    @Override
    public boolean removeWhenFarAway(double d) { return false; }

    @Override // prevent vanilla logic for picking up items
    protected void pickUpItem(ItemEntity pItemEntity) { }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundRegistrar.GOLEMSMITH_IDLE.get();
    }
    @Override
    protected SoundEvent getHurtSound(DamageSource pDamageSource) {
        return SoundRegistrar.GOLEMSMITH_HURT.get();
    }
    @Override
    protected SoundEvent getDeathSound() {
        return SoundRegistrar.GOLEMSMITH_DEATH.get();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return HeroUnit.createDefaultAttributes()
                .add(Attributes.ATTACK_DAMAGE, GolemSmithUnit.attackDamage)
                .add(Attributes.MOVEMENT_SPEED, GolemSmithUnit.movementSpeed)
                .add(Attributes.MAX_HEALTH, GolemSmithUnit.maxHealth)
                .add(Attributes.FOLLOW_RANGE, Unit.getFollowRange())
                .add(Attributes.ARMOR, GolemSmithUnit.armorValue)
                .add(AttributeRegistrar.BASE_MAX_HEALTH.get(), GolemSmithUnit.maxHealth)
                .add(AttributeRegistrar.ATTACK_DAMAGE.get(), attackDamage)
                .add(AttributeRegistrar.ATTACKS_PER_SECOND.get(), attacksPerSecond)
                .add(AttributeRegistrar.ATTACK_RANGE.get(), attackRange)
                .add(AttributeRegistrar.AGGRO_RANGE.get(), aggroRange)
                .add(AttributeRegistrar.SIGHT_RANGE.get(), HeroUnit.DEFAULT_SIGHT_RANGE)
                .add(AttributeRegistrar.BASE_MAX_MANA.get(), baseMaxMana)
                .add(AttributeRegistrar.MANA_REGEN_PER_SECOND.get(), manaRegenPerSecond)
                .add(AttributeRegistrar.MAX_MANA_BONUS_PER_LEVEL.get(), manaBonusPerLevel)
                .add(AttributeRegistrar.MAX_HEALTH_BONUS_PER_LEVEL.get(), maxHealthBonusPerLevel)
                .add(AttributeRegistrar.ATTACK_DAMAGE_BONUS_PER_LEVEL.get(), attackBonusPerLevel)
                .add(AttributeRegistrar.MAGIC_DAMAGE_RESIST.get(), magicDamageResist);
    }

    public void tick() {
        this.setCanPickUpLoot(true);
        super.tick();
        Unit.tick(this);
        AttackerUnit.tick(this);
        HeroUnit.tick(this);

        if (level().isClientSide() && animateTicks > 0) {
            animateTicks -= 1;
        }
        this.summonPlankGolemGoal.tick();
        this.handyHeroGoal.tick();
        this.golemBuildGoal.tick();

        // never build and attack at the same time, regardless of which order was given last
        if (!level().isClientSide() && isBuildingGolem() &&
            (getTarget() != null || attackBuildingGoal.getBuildingTarget() != null ||
             attackGroundGoal.getGroundTarget() != null || getAttackMoveTarget() != null)) {
            AttackerUnit.resetBehaviours(this);
            attackGroundGoal.setGroundTarget(null);
        }
    }

    // true from being ordered to build/repair a golem structure until it's done (including while walking to it)
    public boolean isBuildingGolem() {
        return golemBuildGoal != null && golemBuildGoal.getBuildingTarget() != null;
    }

    // building is never idle, which also stops all idle auto-aggro and retaliation (see AttackerUnit.tick)
    @Override
    public boolean isIdle() {
        return !isBuildingGolem() && !isChanneling() && HeroUnit.super.isIdle();
    }

    @Override
    public void resetBehaviours() {
        this.summonPlankGolemGoal.stop();
        this.handyHeroGoal.stop();
        this.golemBuildGoal.stopBuilding();
        this.attackGroundGoal.stop();
    }

    @Override
    public void remove(@NotNull RemovalReason pReason) {
        this.summonPlankGolemGoal.breakPlacedBlock();
        this.runOnDeathCommand(pReason);
        super.remove(pReason);
    }

    @Override
    public void addAdditionalSaveData(@NotNull CompoundTag pCompound) {
        super.addAdditionalSaveData(pCompound);
        this.addUnitSaveData(pCompound);
    }

    @Override
    public void readAdditionalSaveData(@NotNull CompoundTag pCompound) {
        super.readAdditionalSaveData(pCompound);
        this.readUnitSaveData(pCompound);
        this.setNeedsStatSync(true);
    }

    public void initialiseGoals() {
        this.usePortalGoal = new UsePortalGoal(this);
        this.moveGoal = new MoveToTargetBlockGoal(this, false, 0);
        this.targetGoal = new SelectedTargetGoal<>(this, true, false);
        this.itemGoal = new UnitItemGoal(this);
        this.attackGoal = new UnitRangedAttackGoal<>(this, ATTACK_WINDUP_TICKS);
        this.attackBuildingGoal = new RangedAttackBuildingGoal<>(this, this.attackGoal, ATTACK_WINDUP_TICKS);
        this.attackGroundGoal = new RangedAttackGroundGoal<>(this, false, this.attackGoal, ATTACK_WINDUP_TICKS);
        this.returnResourcesGoal = new ReturnResourcesGoal(this);
        this.summonPlankGolemGoal = new SummonGolemFromBlockGoal(
                this,
                ConstructSidekick.WINDUP_TICKS,
                ConstructSidekick.RANGE,
                UnitAnimationAction.CAST_SPELL,
                this::summonPlankGolem
        );
        // clientside: time the crack stages against the BuildGolem animation so they line up with the hammer hits
        this.summonPlankGolemGoal.setCrackClock(() ->
                activeAnimDef == GolemSmithAnimations.BuildGolem && animateTicks > 0 ?
                        (int) (GolemSmithAnimations.BuildGolem.lengthInSeconds() * 20) - animateTicks :
                        summonPlankGolemGoal.getWindupTicks()
        );
        this.handyHeroGoal = new GenericTargetedSpellGoal(
                this,
                12,
                HandyHero.RANGE ,
                UnitAnimationAction.CAST_SPELL_ALT,
                this::healGolem,
                null,
                null
        );
        this.golemBuildGoal = new BuildRepairGoal(this);
    }

    // runs on both sides when the heal completes: serverside actually heals/grants absorption and charges
    // ore instead of mana if the ability's cost toggle (reusing the "autocast" flag, see HandyHero) is set to ore
    private void healGolem(LivingEntity target) {
        if (level().isClientSide())
            return;
        HandyHero ability = getHeroAbility(HandyHero.class);
        if (ability == null || !ability.canHealTarget(level(), this, target))
            return;

        if (ability.isAutocasting(this)) {
            if (!ResourcesServerEvents.canAfford(getOwnerName(), ResourceName.ORE, HandyHero.AUTOCAST_ORE_COST))
                return;
            ResourcesServerEvents.addSubtractResources(new Resources(getOwnerName(), 0, 0, -HandyHero.AUTOCAST_ORE_COST, 0));
        }

        float healAmount = HandyHero.getHealForRank(ability.getRank(this));
        float missingHealth = target.getMaxHealth() - target.getHealth();
        float overheal = Math.max(0, healAmount - missingHealth) * 0.5f;
        target.heal(healAmount);
        if (overheal > 0)
            target.setAbsorptionAmount(target.getAbsorptionAmount() + overheal);
        if (target instanceof CobbleGolemUnit cobbleGolem && cobbleGolem.isSummoned())
            cobbleGolem.extendLifetime(HandyHero.LIFETIME_EXTENSION_TICKS);

        SoundClientboundPacket.playSoundAtPos(SoundAction.HANDY_HERO, target.blockPosition());
        ParticleUtil.addParticleExplosion(ParticleRegistrar.LEVEL_UP.get(), 10, target.level(), target.getEyePosition());
    }

    // runs server-side when the channel completes: the worked-on block breaks and a Plank Golem takes its place
    private void summonPlankGolem(BlockPos castTarget) {
        if (level().isClientSide())
            return;
        BlockPos pos = summonPlankGolemGoal.consumePlacedBlock();
        ConstructSidekick ability = getHeroAbility(ConstructSidekick.class);
        if (pos == null || ability == null)
            return;
        int rank = Math.max(1, ability.getRank(this));
        // authoritative cap check in case another smith finished summoning in the meantime
        if (PlankGolemUnit.getSummonedCount(false, getOwnerName()) >= ConstructSidekick.getMaxSummonedForRank(rank))
            return;

        Entity entity = EntityRegistrar.PLANK_GOLEM_UNIT.get().spawn((ServerLevel) level(),
                (CompoundTag) null, null, pos, MobSpawnType.SPAWNER, true, false);
        if (entity instanceof PlankGolemUnit golem) {
            golem.setOwnerName(getOwnerName());
            golem.setSummoned(true);
            golem.setRank(rank);
            golem.setupEquipmentAndUpgradesServer();
            ItemUtil.grantInheritedItemBonuses(this, golem, ConstructSidekick.ITEM_BONUS_MULTIPLIER, "reignofnether:construct_sidekick");
        }
    }

    @Override
    protected void registerGoals() {
        initialiseGoals();
        this.goalSelector.addGoal(2, usePortalGoal);
        this.goalSelector.addGoal(1, new FloatGoal(this));
        this.goalSelector.addGoal(2, attackGoal);
        this.goalSelector.addGoal(2, attackBuildingGoal);
        this.goalSelector.addGoal(2, attackGroundGoal);
        this.goalSelector.addGoal(2, returnResourcesGoal);
        this.goalSelector.addGoal(2, itemGoal);
        this.targetSelector.addGoal(2, targetGoal);
        this.goalSelector.addGoal(3, moveGoal);
    }

    // force the next attack to be a pocket golem
    private boolean forcedPocketGolemAttack = false;

    // forces the smith's next basic attack on this target to be a Pocket Golems throw, bypassing only the autocast
    // toggle (charges/mana/cooldown rules are unchanged), while still obeying the normal attack goal's own speed/range
    public void forcePocketGolemAttack(LivingEntity target) {
        if (level().isClientSide())
            return;
        setUnitAttackTargetForced(target);
        forcedPocketGolemAttack = true;
    }

    @Override
    public void performUnitRangedAttack(LivingEntity pTarget, float velocity) {
        boolean forced = forcedPocketGolemAttack;
        forcedPocketGolemAttack = false;
        if (!throwPocketGolem(pTarget, forced)) {
            throwHammer(pTarget.getX() - this.getX(),
                    pTarget.getY(0.3333333333333333) - this.getEyeY(),
                    pTarget.getZ() - this.getZ());
        }

        if (!level().isClientSide() && pTarget instanceof Unit unit)
            FogOfWarClientboundPacket.revealRangedUnit(unit.getOwnerName(), this.getId());
    }

    private void throwHammer(double dx, double dy, double dz) {
        HammerProjectile hammer = new HammerProjectile(this.level(), this, dx, dy, dz);
        hammer.setPos(this.getEyePosition());
        this.level().addFreshEntity(hammer);
    }

    // shared by the ground goal (manual Pocket Golems cast) and the building goal (regular attack on a building);
    // only the latter has no ground target set, in which case throw the regular hammer instead
    @Override
    public void performUnitRangedAttack(double x, double y, double z, float velocity) {
        if (attackGroundGoal.getGroundTarget() == null && attackBuildingGoal.getBuildingTarget() != null) {
            if (!level().isClientSide())
                throwHammer(x - this.getX(), y - this.getEyeY(), z - this.getZ());
            return;
        }
        // manual ground-cast of Pocket Golems (see RangedAttackGroundGoal/PocketGolems.use(..., BlockPos)); always a
        // one-shot forced throw, since there's no existing "regular ground attack" for it to stand in for
        PocketGolems ability = getHeroAbility(PocketGolems.class);
        if (!level().isClientSide() && ability != null && ability.getRank(this) >= 1)
            throwPocketGolemRock(x, y, z, ability);
        if (attackGroundGoal != null)
            attackGroundGoal.setGroundTarget(null); // not a standing bombardment order
    }

    // replaces the regular attack with a lobbed rock (which becomes a cobble golem) while autocasting (or when
    // forced by a manual Pocket Golems order) with a charge and mana available; returns whether the rock was thrown
    private boolean throwPocketGolem(LivingEntity target, boolean forced) {
        PocketGolems ability = getHeroAbility(PocketGolems.class);
        if (level().isClientSide() || ability == null || ability.getRank(this) < 1)
            return false;
        if (!forced && !ability.isAutocasting(this))
            return false;
        Vec3 center = target.getBoundingBox().getCenter();
        return throwPocketGolemRock(center.x, center.y, center.z, ability);
    }

    // shared: attempts to throw a Pocket Golems rock at a position if there's a charge and mana available;
    // deducts the cost and sets the ability's cooldown. returns whether it was thrown
    private boolean throwPocketGolemRock(double x, double y, double z, PocketGolems ability) {
        if (ability.getCharges(this) <= 0 || getMana() < ability.getManaCost(this))
            return false;

        RockProjectile rock = new RockProjectile(this.level(), this);
        rock.setGolemRank(ability.getRank(this));
        rock.setGolemOwnerName(getOwnerName());
        rock.lobTowards(new Vec3(x, y, z));
        this.level().addFreshEntity(rock);

        setMana(getMana() - ability.getManaCost(this));
        // keep any recharge already in progress rather than restarting it; this also uses up a charge
        float cooldown = ability.getCooldown(this) > 0 ? ability.getCooldown(this) : ability.cooldownMax;
        AbilityClientboundPacket.sendSetCooldownPacket(getId(), ability.action, cooldown);
        return true;
    }

    @Override
    public AABB getInflatedSelectionBox() {
        AABB aabb = this.getBoundingBox().inflate(0f, 0, 0f);
        return aabb.setMaxY(aabb.maxY + 0.5f);
    }

    @Override
    public float getHealthBarYOffset() {
        return 0.5f;
    }
}
