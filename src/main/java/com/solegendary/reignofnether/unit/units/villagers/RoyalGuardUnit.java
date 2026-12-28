package com.solegendary.reignofnether.unit.units.villagers;

import com.solegendary.reignofnether.unit.UnitRole;

import com.solegendary.reignofnether.ability.Abilities;
import com.solegendary.reignofnether.ability.Ability;
import com.solegendary.reignofnether.ability.HeroAbility;
import com.solegendary.reignofnether.ability.abilities.PromoteIllager;
import com.solegendary.reignofnether.ability.heroAbilities.royalguard.Avatar;
import com.solegendary.reignofnether.ability.heroAbilities.royalguard.BattleRagePassive;
import com.solegendary.reignofnether.ability.heroAbilities.royalguard.MaceSlam;
import com.solegendary.reignofnether.ability.heroAbilities.royalguard.TauntingCry;
import com.solegendary.reignofnether.blocks.RangeIndicator;
import com.solegendary.reignofnether.building.BuildingPlacement;
import com.solegendary.reignofnether.building.BuildingUtils;
import com.solegendary.reignofnether.hero.HeroClientboundPacket;
import com.solegendary.reignofnether.hud.HudClientEvents;
import com.solegendary.reignofnether.keybinds.Keybindings;
import com.solegendary.reignofnether.registrars.AttributeRegistrar;
import com.solegendary.reignofnether.registrars.MobEffectRegistrar;
import com.solegendary.reignofnether.resources.ResourceCost;
import com.solegendary.reignofnether.resources.ResourceCosts;
import com.solegendary.reignofnether.sounds.SoundAction;
import com.solegendary.reignofnether.sounds.SoundClientboundPacket;
import com.solegendary.reignofnether.cursor.CursorClientEvents;
import com.solegendary.reignofnether.unit.*;
import com.solegendary.reignofnether.unit.goals.*;
import com.solegendary.reignofnether.unit.interfaces.AttackerUnit;
import com.solegendary.reignofnether.unit.interfaces.HeroUnit;
import com.solegendary.reignofnether.unit.interfaces.KeyframeAnimated;
import com.solegendary.reignofnether.unit.interfaces.Unit;
import com.solegendary.reignofnether.unit.modelling.animations.RoyalGuardAnimations;
import com.solegendary.reignofnether.util.MiscUtil;
import it.unimi.dsi.fastutil.objects.Object2ObjectArrayMap;
import net.minecraft.client.animation.AnimationDefinition;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.Mth;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Vindicator;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import oshi.util.tuples.Pair;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class RoyalGuardUnit extends Vindicator implements AttackerUnit, HeroUnit, KeyframeAnimated, RangeIndicator {

    // what the AI uses this unit for and how it counters it (UnitRole)
    public static final Set<UnitRole> ROLES = Set.of(UnitRole.HERO, UnitRole.FRONTLINE, UnitRole.AOE);

    @Override
    public Set<UnitRole> getUnitRoles() {
        return ROLES;
    }
    public final Abilities ABILITIES = new Abilities(
            List.of(
                    new Pair<>(new MaceSlam(), Keybindings.abilitySlot1),
                    new Pair<>(new TauntingCry(), Keybindings.abilitySlot2),
                    new Pair<>(new BattleRagePassive(), Keybindings.abilitySlot3),
                    new Pair<>(new Avatar(), Keybindings.abilitySlot4)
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

    GarrisonGoal garrisonGoal;
    public GarrisonGoal getGarrisonGoal() { return garrisonGoal; }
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
    public Goal getAttackBuildingGoal() {return attackBuildingGoal;}
    public Goal getAttackGoal() {return attackGoal;}
    public ReturnResourcesGoal getReturnResourcesGoal() {return returnResourcesGoal;}
    public int getMaxResources() {return maxResources;}

    private EnemySearchBehaviour attackSearchBehaviour = EnemySearchBehaviour.NONE;
    public EnemySearchBehaviour getEnemySearchBehaviour() { return attackSearchBehaviour; }
    public void setEnemySearchBehaviour(EnemySearchBehaviour behaviour) { attackSearchBehaviour = behaviour; }

    private GenericUntargetedSpellGoal castTauntingCryGoal;
    public GenericUntargetedSpellGoal getCastTauntingCryGoal() { return castTauntingCryGoal; }
    private GenericTargetedSpellGoal castMaceSlamGoal;
    public GenericTargetedSpellGoal getCastMaceSlamGoal() { return castMaceSlamGoal; }
    private GenericUntargetedSpellGoal castAvatarGoal;
    public GenericUntargetedSpellGoal getCastAvatarGoal() { return castAvatarGoal; }

    private MoveToTargetBlockGoal moveGoal;
    private SelectedTargetGoal<? extends LivingEntity> targetGoal;
    private ReturnResourcesGoal returnResourcesGoal;
    private AbstractMeleeAttackUnitGoal attackGoal;
    private MeleeAttackBuildingGoal attackBuildingGoal;

    public BlockPos getAttackMoveTarget() { return attackMoveTarget; }
    public LivingEntity getFollowTarget() { return followTarget; }
    public boolean getHoldPosition() { return holdPosition; }
    public void setHoldPosition(boolean holdPosition) { this.holdPosition = holdPosition; }

    // if true causes moveGoal and attackGoal to work together to allow attack moving
    // moves to a block but will chase/attack nearby monsters in range up to a certain distance away
    private BlockPos attackMoveTarget = null;
    private LivingEntity followTarget = null; // if nonnull, continuously moves to the target
    private boolean holdPosition = false;

    // which player owns this unit? this format ensures its synched to client without having to use packets
    // Refreshed by local writes and incoming entity data; hot reads avoid the data lock.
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
            SynchedEntityData.defineId(RoyalGuardUnit.class, EntityDataSerializers.STRING);

    // which scenario role does this unit use?
    public int getScenarioRoleIndex() { return this.entityData.get(scenarioRoleDataAccessor); }
    public void setScenarioRoleIndex(int index) { this.entityData.set(scenarioRoleDataAccessor, index); }
    public static final EntityDataAccessor<Integer> scenarioRoleDataAccessor =
            SynchedEntityData.defineId(RoyalGuardUnit.class, EntityDataSerializers.INT);
    
    public String getOnDeathCommand() { return this.entityData.get(onDeathCommandDataAccessor); }
    public void setOnDeathCommand(String command) { this.entityData.set(onDeathCommandDataAccessor, command); }
    public static final EntityDataAccessor<String> onDeathCommandDataAccessor =
        SynchedEntityData.defineId(RoyalGuardUnit.class, EntityDataSerializers.STRING);

    public int getAvatarTicksLeft() { return this.entityData.get(avatarTicksLeftAccessor); }
    public void setAvatarTicksLeft(int value) { this.entityData.set(avatarTicksLeftAccessor, value); }
    public static final EntityDataAccessor<Integer> avatarTicksLeftAccessor =
            SynchedEntityData.defineId(RoyalGuardUnit.class, EntityDataSerializers.INT);

    public boolean getAvatarScalingStarted() { return this.entityData.get(avatarScalingStartedAccessor); }
    public void setAvatarScalingStarted(boolean value) { this.entityData.set(avatarScalingStartedAccessor, value); }
    public static final EntityDataAccessor<Boolean> avatarScalingStartedAccessor =
            SynchedEntityData.defineId(RoyalGuardUnit.class, EntityDataSerializers.BOOLEAN);

    public int getAvatarScaleTicks() { return this.entityData.get(avatarScaleTicksAccessor); }
    public void setAvatarScaleTicks(int value) { this.entityData.set(avatarScaleTicksAccessor, value); }
    public static final EntityDataAccessor<Integer> avatarScaleTicksAccessor =
            SynchedEntityData.defineId(RoyalGuardUnit.class, EntityDataSerializers.INT);

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(ownerDataAccessor, "");
        this.entityData.define(scenarioRoleDataAccessor, -1);
        this.entityData.define(onDeathCommandDataAccessor, "");
        this.entityData.define(avatarTicksLeftAccessor, 0);
        this.entityData.define(avatarScalingStartedAccessor, false);
        this.entityData.define(avatarScaleTicksAccessor, 0);
    }

    // combat stats
    public boolean getWillRetaliate() {return willRetaliate;}
    public boolean getAggressiveWhenIdle() {return aggressiveWhenIdle && !isVehicle();}

    @Nullable
    public ResourceCost getCost() {return ResourceCosts.ROYAL_GUARD;}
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
    final static private float baseMaxMana = 100;
    private float maxMana = baseMaxMana;
    private float mana = maxMana;
    final static private float manaRegenPerSecond = 0.5f;
    final static private float manaBonusPerLevel = 6;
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

    final static public float attackDamage = 6.0f;
    final static public float attackBonusPerLevel = 0.6f;
    final static public float attacksPerSecond = 0.5f;
    final static public float maxHealth = 125.0f;
    final static public float maxHealthBonusPerLevel = 15.0f;
    final static public float armorValue = 0.0f;
    final static public float movementSpeed = 0.28f;
    final static public float attackRange = 2; // only used by ranged units or melee building attackers
    final static public float aggroRange = 10;
    final static public double magicDamageResist = 0.3d;
    final static public boolean willRetaliate = true; // will attack when hurt by an enemy
    final static public boolean aggressiveWhenIdle = true;
    public int maxResources = 100;

    private Abilities abilities = ABILITIES.clone();
    private final List<ItemStack> items = new ArrayList<>();

    public final AnimationState idleAnimState = new AnimationState();
    public final AnimationState walkAnimState = new AnimationState();
    public final AnimationState spellChargeAnimState = new AnimationState();
    public final AnimationState spellActivateAnimState = new AnimationState();
    public final AnimationState attackAnimState = new AnimationState();

    private float ageInTicksOffset = 0;
    public float getAgeInTicksOffset() { return ageInTicksOffset; }
    public void setAgeInTicksOffset(float ticks) { ageInTicksOffset = ticks; }

    @Override
    public int getAttackWindupTicks() {
        return 12;
    }

    public int tauntingCryTicksLeft = 0;

    public final int AVATAR_SCALE_TICKS_MAX = 40;
    private final float AVATAR_MAX_BONUS_SCALE = 0.6f;

    private static final double KNOCKBACK_RESISTANCE = 0.5d;

    // non-looping animations
    public AnimationDefinition activeAnimDef = null;
    public AnimationState activeAnimState = null;

    public void stopAllAnimations() {
        idleAnimState.stop();
        walkAnimState.stop();
        spellChargeAnimState.stop();
        spellActivateAnimState.stop();
        attackAnimState.stop();
    }
    public int animateTicks = 0;
    public float animateSpeed = 1.0f;
    public boolean stopActiveAnimation = false;
    public void setAnimateTicksLeft(int ticks) { animateTicks = ticks; }
    public int getAnimateTicksLeft() { return animateTicks; }

    public void playSingleAnimation(UnitAnimationAction animAction) {
        stopActiveAnimation = false;
        switch (animAction) {
            case ATTACK_UNIT, ATTACK_BUILDING -> {
                activeAnimDef = RoyalGuardAnimations.ATTACK;
                activeAnimState = attackAnimState;
                startAnimation(activeAnimDef);
            }
            case CHARGE_SPELL -> {
                activeAnimDef = RoyalGuardAnimations.SPELL_CHARGE;
                activeAnimState = spellChargeAnimState;
                startAnimation(activeAnimDef);
            }
            case CAST_SPELL -> {
                activeAnimDef = RoyalGuardAnimations.SPELL_ACTIVATE;
                activeAnimState = spellActivateAnimState;
                startAnimation(activeAnimDef);
            }
            default -> stopActiveAnimation = true;
        }
    }

    private Set<BlockPos> highlightBps = new HashSet<>();
    private BlockPos lastOnPos = new BlockPos(0,0,0);
    private BlockPos lastCursorPos = new BlockPos(0,0,0);

    @Override public Set<BlockPos> getHighlightBps() { return highlightBps; }
    @Override public void setHighlightBps(Set<BlockPos> bps) { highlightBps = bps; }

    public RoyalGuardUnit(EntityType<? extends Vindicator> entityType, Level level) {
        super(entityType, level);

        updateAbilityButtons();
        setStatsForLevel();
    }

    // prevent vanilla logic for picking up items
    @Override
    protected void pickUpItem(ItemEntity pItemEntity) { }

    @Override
    public float getDamageAfterMagicAbsorb(DamageSource pSource, float pDamage) {
        pDamage = super.getDamageAfterMagicAbsorb(pSource, pDamage);
        if (MiscUtil.isMagicDamage(pSource))
            pDamage *= (1 - getUnitMagicArmorPercentage());
        return pDamage;
    }

    @Override
    public void setStatsForLevel() {
        AttributeInstance aiMaxHealth = this.getAttribute(Attributes.MAX_HEALTH);
        float newHealth = getBaseHealth() + ((getHeroLevel() - 1) * getHealthBonusPerLevel());
        if (getAvatarTicksLeft() > 0)
            newHealth += Avatar.BONUS_HEALTH;
        if (aiMaxHealth != null)
            aiMaxHealth.setBaseValue(newHealth);
        AttributeInstance aiAttackDamage = this.getAttribute(Attributes.ATTACK_DAMAGE);
        if (aiAttackDamage != null)
            aiAttackDamage.setBaseValue(getBaseAttack() + ((getHeroLevel() - 1) * getAttackBonusPerLevel()));
        this.setMaxMana(getBaseMaxMana() + ((getHeroLevel() - 1) * getManaBonusPerLevel()));
        if (getHealth() > getMaxHealth())
            setHealth(getMaxHealth());
    }

    private void updateKnockbackResistance() {
        AttributeInstance ai = getAttribute(Attributes.KNOCKBACK_RESISTANCE);
        if (ai != null) {
            if (getAvatarTicksLeft() > 0 || tauntingCryTicksLeft > 0)
                ai.setBaseValue(KNOCKBACK_RESISTANCE);
            else
                ai.setBaseValue(0.5f);
        }
    }

    @Override
    public boolean hurt(DamageSource pSource, float pAmount) {
        if (tauntingCryTicksLeft > 0)
            pAmount *= TauntingCry.DAMAGE_MULT;

        boolean result = super.hurt(pSource, pAmount);
        BattleRagePassive battleRage = getBattleRage();
        if (result && battleRage.getRank(this) > 0 &&
                pSource.getEntity() instanceof Unit unit &&
                !List.of(Relationship.OWNED, Relationship.FRIENDLY)
                        .contains(UnitServerEvents.getUnitToEntityRelationship(unit, this))) {
            setMana(mana + pAmount * battleRage.manaPerDmgTaken);
        }
        return result;
    }

    @Override
    public boolean doHurtTarget(Entity pEntity) {
        boolean result = super.doHurtTarget(pEntity);
        if (result && getAvatarTicksLeft() > 0) {
            level().explode(this, null, null, pEntity.getX(), pEntity.getEyeY(), pEntity.getZ(),
                    1.0f, false, Level.ExplosionInteraction.NONE);
            AttributeInstance ai = getAttribute(Attributes.ATTACK_DAMAGE);

            if (ai != null) {
                for (LivingEntity hitEntity : MiscUtil.getEntitiesWithinRange(pEntity.getEyePosition(), Avatar.ATTACK_SPLASH_RADIUS, LivingEntity.class, level())) {
                    if (hitEntity instanceof Unit unit) {
                        var relationShip = UnitServerEvents.getUnitToEntityRelationship(unit, this);
                        if (relationShip.equals(Relationship.OWNED)) continue;
                        if (relationShip.equals(Relationship.FRIENDLY)) continue;
                    }
                    if (hitEntity == pEntity)
                        continue;
                    boolean hurt = hitEntity.hurt(this.damageSources().explosion(this, this), (float) ai.getValue() * Avatar.ATTACK_SPLASH_MULT);
                    if (hurt) {
                        hitEntity.knockback(Avatar.KNOCKBACK, Mth.sin(this.getYRot() * 0.017453292F), -Mth.cos(this.getYRot() * 0.017453292F));
                        this.setDeltaMovement(this.getDeltaMovement().multiply(0.6, 1.0, 0.6));
                        this.setLastHurtMob(hitEntity);
                    }
                }
            }
        }
        return result;
    }

    @Override
    public boolean removeWhenFarAway(double d) { return false; }

    public static AttributeSupplier.Builder createAttributes() {
        return HeroUnit.createDefaultAttributes()
                .add(Attributes.MOVEMENT_SPEED, RoyalGuardUnit.movementSpeed)
                .add(Attributes.ATTACK_DAMAGE, RoyalGuardUnit.attackDamage)
                .add(Attributes.ARMOR, RoyalGuardUnit.armorValue)
                .add(Attributes.MAX_HEALTH, RoyalGuardUnit.maxHealth)
                .add(Attributes.KNOCKBACK_RESISTANCE, KNOCKBACK_RESISTANCE)
                .add(Attributes.FOLLOW_RANGE, Unit.getFollowRange())
                .add(AttributeRegistrar.BASE_MAX_HEALTH.get(), RoyalGuardUnit.maxHealth)
                .add(AttributeRegistrar.ATTACK_DAMAGE.get(), attackDamage)
                .add(AttributeRegistrar.ATTACKS_PER_SECOND.get(), attacksPerSecond)
                .add(AttributeRegistrar.ATTACK_RANGE.get(), attackRange)
                .add(AttributeRegistrar.AGGRO_RANGE.get(), aggroRange)
                .add(AttributeRegistrar.SIGHT_RANGE.get(), Unit.DEFAULT_SIGHT_RANGE)
                .add(AttributeRegistrar.MAGIC_DAMAGE_RESIST.get(), magicDamageResist)
                .add(AttributeRegistrar.BASE_MAX_MANA.get(), baseMaxMana)
                .add(AttributeRegistrar.MANA_REGEN_PER_SECOND.get(), manaRegenPerSecond)
                .add(AttributeRegistrar.MAX_MANA_BONUS_PER_LEVEL.get(), manaBonusPerLevel)
                .add(AttributeRegistrar.MAX_HEALTH_BONUS_PER_LEVEL.get(), maxHealthBonusPerLevel)
                .add(AttributeRegistrar.ATTACK_DAMAGE_BONUS_PER_LEVEL.get(), attackBonusPerLevel);
    }

    public void tick() {
        this.setCanPickUpLoot(true);
        super.tick();
        Unit.tick(this);
        AttackerUnit.tick(this);
        HeroUnit.tick(this);
        PromoteIllager.checkAndApplyBuff(this);

        if (level().isClientSide() && animateTicks > 0) {
            animateTicks -= 1;
        }
        this.castMaceSlamGoal.tick();
        this.castTauntingCryGoal.tick();
        this.castAvatarGoal.tick();
        this.tickTauntingCry();
        this.tickBattleRage();
        this.tickAvatar();

        if (tickCount % 100 == 0)
            updateKnockbackResistance();

        BlockPos maceSlamBp = castMaceSlamGoal.getCastTarget();
        if (maceSlamBp != null && distanceToSqr(Vec3.atCenterOf(maceSlamBp)) < 3) {
            double x0 = maceSlamBp.getX() - this.getX();
            double z0 = maceSlamBp.getZ() - this.getZ();
            float f = (float) (Mth.atan2(z0, x0) * 57.2957763671875) - 90.0F;
            this.setYRot(this.rotlerp(this.getYRot(), f, 10f));
        } else if (getTarget() != null && distanceToSqr(getTarget().position()) < 3) {
            double x0 = getTarget().getX() - this.getX();
            double z0 = getTarget().getZ() - this.getZ();
            float f = (float) (Mth.atan2(z0, x0) * 57.2957763671875) - 90.0F;
            this.setYRot(this.rotlerp(this.getYRot(), f, 10f));
        }

        if (level().isClientSide() && HudClientEvents.hudSelectedEntity == this) {
            // the mace slam radius indicator follows the cursor
            if (!lastOnPos.equals(getOnPos()) ||
                    (CursorClientEvents.getLeftClickAction() == UnitAction.MACE_SLAM &&
                            !lastCursorPos.equals(CursorClientEvents.getPreselectedBlockPos()))) {
                updateHighlightBps(level());
            }
            lastOnPos = getOnPos();
            lastCursorPos = CursorClientEvents.getPreselectedBlockPos();
        }
    }

    @Override
    public void remove(@NotNull RemovalReason pReason) {
        this.runOnDeathCommand(pReason);
        super.remove(pReason);
    }

    private float rotlerp(float pAngle, float pTargetAngle, float pMaxIncrease) {
        float f = Mth.wrapDegrees(pTargetAngle - pAngle);
        if (f > pMaxIncrease) {
            f = pMaxIncrease;
        }
        if (f < -pMaxIncrease) {
            f = -pMaxIncrease;
        }
        return pAngle + f;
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

    public MaceSlam getMaceSlam() {
        for (Ability ability : abilities.get())
            if (ability instanceof MaceSlam)
                return (MaceSlam) ability;
        return null;
    }

    public TauntingCry getTauntingCry() {
        for (Ability ability : abilities.get())
            if (ability instanceof TauntingCry)
                return (TauntingCry) ability;
        return null;
    }

    public BattleRagePassive getBattleRage() {
        for (Ability ability : abilities.get())
            if (ability instanceof BattleRagePassive)
                return (BattleRagePassive) ability;
        return null;
    }

    public Avatar getAvatar() {
        for (Ability ability : abilities.get())
            if (ability instanceof Avatar)
                return (Avatar) ability;
        return null;
    }

    public void initialiseGoals() {
        this.usePortalGoal = new UsePortalGoal(this);
        this.moveGoal = new MoveToTargetBlockGoal(this, false, 0);
        this.targetGoal = new SelectedTargetGoal<>(this, true, true);
        this.garrisonGoal = new GarrisonGoal(this);
        this.itemGoal = new UnitItemGoal(this);
        this.attackGoal = new MeleeWindupAttackUnitGoal(this, false);
        this.attackBuildingGoal = new MeleeWindupAttackBuildingGoal(this);
        this.returnResourcesGoal = new ReturnResourcesGoal(this);
        this.castMaceSlamGoal = new GenericTargetedSpellGoal(
                this,
                14,
                MaceSlam.RANGE,
                UnitAnimationAction.ATTACK_UNIT,
                null,
                this::maceSlam,
                null
        );
        this.castMaceSlamGoal.castInDirection = true;
        this.castMaceSlamGoal.instantLook = true;
        this.castTauntingCryGoal = new GenericUntargetedSpellGoal(
                this,
                0,
                this::tauntingCry,
                null,
                UnitAnimationAction.STOP,
                UnitAnimationAction.CAST_SPELL
        );
        this.castAvatarGoal = new GenericUntargetedSpellGoal(
                this,
                40,
                this::enableAvatar,
                UnitAnimationAction.CHARGE_SPELL,
                UnitAnimationAction.STOP,
                null
        );
    }

    @Override
    protected void registerGoals() {
        initialiseGoals();
        this.goalSelector.addGoal(2, usePortalGoal);
        this.goalSelector.addGoal(1, new FloatGoal(this));
        this.goalSelector.addGoal(2, attackGoal);
        this.goalSelector.addGoal(2, attackBuildingGoal);
        this.goalSelector.addGoal(2, returnResourcesGoal);
        this.goalSelector.addGoal(2, garrisonGoal);
        this.goalSelector.addGoal(2, itemGoal);
        this.targetSelector.addGoal(2, targetGoal);
        this.targetSelector.addGoal(3, moveGoal);
    }

    @Override
    @Nullable
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor pLevel, DifficultyInstance pDifficulty, MobSpawnType pReason, @Nullable SpawnGroupData pSpawnData, @Nullable CompoundTag pDataTag) {
        return pSpawnData;
    }

    @Override
    public void resetBehaviours() {
        this.castMaceSlamGoal.stop();
        this.castTauntingCryGoal.stop();
        /*
        this.castAvatarGoal.stop(); // don't allow cancelling avatar
        if (getAvatarTicksLeft() <= 0 && getAvatarScalingStarted()) {
            disableAvatar();
            updateKnockbackResistance();
        } */
    }

    public void maceSlam(BlockPos blockPos) {
        if (level().isClientSide())
            return;
        MaceSlam maceSlam = getMaceSlam();
        if (maceSlam != null && maceSlam.getRank(this) > 0) {
            level().explode(this, null, null, blockPos.getCenter().x, blockPos.getCenter().y, blockPos.getCenter().z,
                    2.0f, false, Level.ExplosionInteraction.NONE);

            for (int x = (int) (blockPos.getX() - MaceSlam.RADIUS); x <= blockPos.getX() + MaceSlam.RADIUS; x++) {
                for (int y = (int) (blockPos.getY() - MaceSlam.RADIUS); y <= blockPos.getY() + MaceSlam.RADIUS; y++) {
                    for (int z = (int) (blockPos.getZ() - MaceSlam.RADIUS); z <= blockPos.getZ() + MaceSlam.RADIUS; z++) {
                        BlockPos bp = new BlockPos(x,y,z);
                        if (MiscUtil.isSolidBlocking(level(), bp) && !MiscUtil.isSolidBlocking(level(), bp.above()) &&
                                bp.distToCenterSqr(blockPos.getCenter()) <= MaceSlam.RADIUS * MaceSlam.RADIUS) {
                            level().levelEvent(LevelEvent.PARTICLES_DESTROY_BLOCK, bp, Block.getId(level().getBlockState(bp)));
                        }
                    }
                }
            }

            Set<BuildingPlacement> buildings = new HashSet<>();
            for (int x = -1; x <= 1; x++) {
                for (int y = -1; y <= 1; y++) {
                    for (int z = -1; z <= 1; z++) {
                        BuildingPlacement building = BuildingUtils.findBuilding(level().isClientSide(), blockPos.above().offset(x,y,z));
                        if (building != null)
                            buildings.add(building);
                    }
                }
            }
            for (BuildingPlacement building : buildings) {
                building.damage(maceSlam.damage);
            }

            for (LivingEntity hitEntity : MiscUtil.getEntitiesWithinRange(Vec3.atCenterOf(blockPos.above()), MaceSlam.RADIUS, LivingEntity.class, level())) {
                if (hitEntity instanceof Unit unit && !unit.uninterruptable()) {
                    var relationShip = UnitServerEvents.getUnitToEntityRelationship(unit, this);
                    if (relationShip.equals(Relationship.OWNED)) continue;
                    if (relationShip.equals(Relationship.FRIENDLY)) continue;
                    Unit.fullResetBehaviours(unit);
                    hitEntity.addEffect(new MobEffectInstance(MobEffectRegistrar.STUN.get(), maceSlam.stunDuration));
                } else {
                    hitEntity.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, maceSlam.stunDuration, 63));
                }
                boolean hurt = hitEntity.hurt(this.damageSources().explosion(this, this), maceSlam.damage);
                if (hurt) {
                    hitEntity.knockback(MaceSlam.KNOCKBACK, Mth.sin(this.getYRot() * 0.017453292F), -Mth.cos(this.getYRot() * 0.017453292F));
                    this.setDeltaMovement(this.getDeltaMovement().multiply(0.6, 1.0, 0.6));
                    this.setLastHurtMob(hitEntity);
                }
            }
        }
    }

    public void tauntingCry() {
        if (level().isClientSide())
            return;
        TauntingCry tauntingCry = getTauntingCry();
        if (tauntingCry != null && tauntingCry.getRank(this) > 0) {
            for (Mob e : MiscUtil.getEntitiesWithinRange(position(), TauntingCry.RANGE, Mob.class, level())) {
                if (!(e instanceof AttackerUnit attackerUnit) ||
                        List.of(Relationship.OWNED, Relationship.FRIENDLY).contains(UnitServerEvents.getUnitToEntityRelationship((Unit) attackerUnit, this))) {
                    continue;
                }
                if (((Unit) e).uninterruptable()) {
                    continue;
                }
                Unit.fullResetBehaviours((Unit) attackerUnit);
                attackerUnit.setUnitAttackTargetForced(this);
                ((LivingEntity) attackerUnit).addEffect(new MobEffectInstance(MobEffectRegistrar.UNCONTROLLABLE.get(), tauntingCry.duration));
                ((LivingEntity) attackerUnit).addEffect(new MobEffectInstance(MobEffectRegistrar.ANGRY.get(), tauntingCry.duration));
            }
            this.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, tauntingCry.duration, 1));
            this.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, tauntingCry.duration, 3));
            tauntingCryTicksLeft = tauntingCry.duration;
            updateKnockbackResistance();
            SoundClientboundPacket.playSoundAtPos(SoundAction.HEROISM, this.getOnPos().above());
        }
    }

    public void tickTauntingCry() {
        if (tauntingCryTicksLeft > 0) {
            tauntingCryTicksLeft -= 1;
        }
        if (tauntingCryTicksLeft == 1) {
            updateKnockbackResistance();
        }
    }

    public void tickBattleRage() {
        if (tickCount % 20 != 0)
            return;
        BattleRagePassive battleRage = getBattleRage();
        if (battleRage != null && battleRage.getRank(this) > 0) {
            float percentRage = 1 - (getHealth() / getMaxHealth());
            heal(percentRage * battleRage.maxHpRegen);
            updateAbilityButtons();
        }
    }

    public float getScale() {
        return 1 + (AVATAR_MAX_BONUS_SCALE * ((float) getAvatarScaleTicks() / AVATAR_SCALE_TICKS_MAX));
    }

    private void tickAvatar() {
        if (getAvatarTicksLeft() > 0) {
            setAvatarTicksLeft(getAvatarTicksLeft() - 1);
            removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
            if (getAvatarTicksLeft() <= 0) {
                disableAvatar();
                setStatsForLevel();
            }
        }
        if (getAvatarScalingStarted() && getAvatarScaleTicks() < AVATAR_SCALE_TICKS_MAX) {
            setAvatarScaleTicks(getAvatarScaleTicks() + 1);
            if (getAvatarScaleTicks() == AVATAR_SCALE_TICKS_MAX * 0.75f) {
                stopActiveAnimation = true;
            }
            this.reapplyPosition();
            this.refreshDimensions();
        } else if (!getAvatarScalingStarted() && getAvatarScaleTicks() > 0) {
            setAvatarScaleTicks(getAvatarScaleTicks() - 1);
            this.reapplyPosition();
            this.refreshDimensions();
        }
    }

    public void disableAvatar() {
        setAvatarScalingStarted(false);
        if (!level().isClientSide()) {
            HeroClientboundPacket.deactivateAbilityClientside(getId(), 3);
        }
    }

    public void enableAvatar() {
        setAvatarTicksLeft(Avatar.DURATION);
        addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, getAvatarTicksLeft(), 0));
        addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, getAvatarTicksLeft(), 1));
        updateKnockbackResistance();
        setStatsForLevel();
        heal(Avatar.BONUS_HEALTH);
        if (!level().isClientSide()) {
            HeroClientboundPacket.activateAbilityClientside(getId(), 4);
        }
    }

    @Override
    public void makeStuckInBlock(BlockState pState, Vec3 pMotionMultiplier) {
        if (getAvatarTicksLeft() <= 0)
            super.makeStuckInBlock(pState, pMotionMultiplier);
    }

    @Override
    public void activateAbilityClientside(int abilityIndex) {
        if (level().isClientSide()) {
            if (abilityIndex == 3) {
                setAvatarScalingStarted(true);
            } else if (abilityIndex == 4) {
                enableAvatar();
            }
        }
    }

    @Override
    public void deactivateAbilityClientside(int abilityIndex) {
        if (level().isClientSide()) {
            if (abilityIndex == 3) {
                setAvatarScalingStarted(false);
            }
        }
    }

    @Override
    public boolean isPushable() {
        return getAvatarTicksLeft() <= 0;
    }

    @Override
    public AABB getInflatedSelectionBox() {
        AABB aabb = this.getBoundingBox().inflate(0f, 0, 0f);
        return aabb.setMaxY(aabb.maxY + 0.5f);
    }

    @Override
    public boolean uninterruptable() {
        return castAvatarGoal != null && castAvatarGoal.isCasting();
    }

    @Override
    public float getHealthBarYOffset() {
        return getHealthBarYOffsetAboveHead(38.6f / 16f * 1.25f * getScale()); // helm crest top in model units / 16, renderer scale 1.25, avatar growth
    }
}
