package com.solegendary.reignofnether.unit.units.piglins;

import com.solegendary.reignofnether.ability.Abilities;
import com.solegendary.reignofnether.ability.Ability;
import com.solegendary.reignofnether.ability.AbilityClientboundPacket;
import com.solegendary.reignofnether.ability.HeroAbility;
import com.solegendary.reignofnether.ability.heroAbilities.witherborn.Castigation;
import com.solegendary.reignofnether.ability.heroAbilities.witherborn.EssenceDrain;
import com.solegendary.reignofnether.ability.heroAbilities.witherborn.WitheringMark;
import com.solegendary.reignofnether.ability.heroAbilities.witherborn.WorldOfRot;
import com.solegendary.reignofnether.ability.heroAbilities.wretchedwraith.Blizzard;
import com.solegendary.reignofnether.blocks.RangeIndicator;
import com.solegendary.reignofnether.hero.HeroClientboundPacket;
import com.solegendary.reignofnether.hud.HudClientEvents;
import com.solegendary.reignofnether.keybinds.Keybindings;
import com.solegendary.reignofnether.registrars.AttributeRegistrar;
import com.solegendary.reignofnether.registrars.MobEffectRegistrar;
import com.solegendary.reignofnether.registrars.ParticleRegistrar;
import com.solegendary.reignofnether.registrars.SoundRegistrar;
import com.solegendary.reignofnether.resources.ResourceCost;
import com.solegendary.reignofnether.resources.ResourceCosts;
import com.solegendary.reignofnether.sounds.SoundAction;
import com.solegendary.reignofnether.sounds.SoundClientboundPacket;
import com.solegendary.reignofnether.unit.Checkpoint;
import com.solegendary.reignofnether.unit.EnemySearchBehaviour;
import com.solegendary.reignofnether.unit.Relationship;
import com.solegendary.reignofnether.unit.UnitAction;
import com.solegendary.reignofnether.unit.UnitAnimationAction;
import com.solegendary.reignofnether.unit.UnitServerEvents;
import com.solegendary.reignofnether.unit.goals.*;
import com.solegendary.reignofnether.fogofwar.FogOfWarClientboundPacket;
import com.solegendary.reignofnether.unit.interfaces.AttackerUnit;
import com.solegendary.reignofnether.unit.interfaces.HeroUnit;
import com.solegendary.reignofnether.unit.interfaces.KeyframeAnimated;
import com.solegendary.reignofnether.unit.interfaces.Unit;
import com.solegendary.reignofnether.unit.modelling.animations.WitherbornAnimations;
import com.solegendary.reignofnether.unit.packets.UnitAnimationClientboundPacket;
import com.solegendary.reignofnether.util.MiscUtil;
import com.solegendary.reignofnether.util.MyMath;
import com.solegendary.reignofnether.util.ParticleUtil;
import com.solegendary.reignofnether.worldeffect.WorldEffectServerEvents;
import it.unimi.dsi.fastutil.objects.Object2ObjectArrayMap;
import net.minecraft.client.animation.AnimationDefinition;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.WitherSkeleton;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import oshi.util.tuples.Pair;

import javax.annotation.Nullable;
import java.util.*;

public class WitherbornUnit extends WitherSkeleton implements Unit, AttackerUnit, HeroUnit, KeyframeAnimated, RangeIndicator {
    public final Abilities ABILITIES = new Abilities(
            List.of(
                    new Pair<>(new EssenceDrain(), Keybindings.abilitySlot1),
                    new Pair<>(new WitheringMark(), Keybindings.abilitySlot2),
                    new Pair<>(new Castigation(), Keybindings.abilitySlot3),
                    new Pair<>(new WorldOfRot(), Keybindings.abilitySlot4)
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
    public ArrayList<Checkpoint> getCheckpoints() { return checkpoints; }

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

    private GenericTargetedSpellGoal castEssenceDrainGoal;
    public GenericTargetedSpellGoal getCastEssenceDrainGoal() {
        return castEssenceDrainGoal;
    }
    private GenericTargetedSpellGoal castWitheringMarkGoal;
    public GenericTargetedSpellGoal getCastWitheringMarkGoal() {
        return castWitheringMarkGoal;
    }
    private GenericUntargetedSpellGoal castCastigationGoal;
    public GenericUntargetedSpellGoal getCastCastigationGoal() {
        return castCastigationGoal;
    }
    private GenericUntargetedSpellGoal castWorldOfRotGoal;
    public GenericUntargetedSpellGoal getCastWorldOfRotGoal() {
        return castWorldOfRotGoal;
    }

    private MoveToTargetBlockGoal moveGoal;
    private SelectedTargetGoal<? extends LivingEntity> targetGoal;
    private ReturnResourcesGoal returnResourcesGoal;
    private AbstractMeleeAttackUnitGoal attackGoal;
    private MeleeAttackBuildingGoal attackBuildingGoal;

    public LivingEntity getFollowTarget() { return followTarget; }
    public boolean getHoldPosition() { return holdPosition; }
    public void setHoldPosition(boolean holdPosition) { this.holdPosition = holdPosition; }

    // if true causes moveGoal and attackGoal to work together to allow attack moving
    // moves to a block but will chase/attack nearby monsters in range up to a certain distance away
    private LivingEntity followTarget = null; // if nonnull, continuously moves to the target
    private boolean holdPosition = false;
    private BlockPos attackMoveTarget = null;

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
            SynchedEntityData.defineId(WitherbornUnit.class, EntityDataSerializers.STRING);

    // which scenario role does this unit use?
    public int getScenarioRoleIndex() { return this.entityData.get(scenarioRoleDataAccessor); }
    public void setScenarioRoleIndex(int index) { this.entityData.set(scenarioRoleDataAccessor, index); }
    public static final EntityDataAccessor<Integer> scenarioRoleDataAccessor =
            SynchedEntityData.defineId(WitherbornUnit.class, EntityDataSerializers.INT);

    public String getOnDeathCommand() { return this.entityData.get(onDeathCommandDataAccessor); }
    public void setOnDeathCommand(String command) { this.entityData.set(onDeathCommandDataAccessor, command); }
    public static final EntityDataAccessor<String> onDeathCommandDataAccessor =
            SynchedEntityData.defineId(WitherbornUnit.class, EntityDataSerializers.STRING);

    public boolean isCastigationEnabled() { return this.entityData.get(castigationEnabledAccessor); }
    public void setCastigationEnabled(boolean value) { this.entityData.set(castigationEnabledAccessor, value); }
    public static final EntityDataAccessor<Boolean> castigationEnabledAccessor =
            SynchedEntityData.defineId(WitherbornUnit.class, EntityDataSerializers.BOOLEAN);

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(ownerDataAccessor, "");
        this.entityData.define(scenarioRoleDataAccessor, -1);
        this.entityData.define(onDeathCommandDataAccessor, "");
        this.entityData.define(castigationEnabledAccessor, false);
    }

    @Nullable
    public ResourceCost getCost() {return ResourceCosts.WITHERBORN;}
    public boolean getWillRetaliate() {return willRetaliate;}
    public boolean getAggressiveWhenIdle() {return aggressiveWhenIdle && !isVehicle();}
    public BlockPos getAttackMoveTarget() { return attackMoveTarget; }
    public boolean canAttackBuildings() {return getAttackBuildingGoal() != null;}
    public Goal getAttackGoal() { return attackGoal; }
    public Goal getAttackBuildingGoal() { return attackBuildingGoal; }
    public void setAttackMoveTarget(@Nullable BlockPos bp) { this.attackMoveTarget = bp; }
    public void setFollowTarget(@Nullable LivingEntity target) { this.followTarget = target; }

    private EnemySearchBehaviour attackSearchBehaviour = EnemySearchBehaviour.NONE;
    public EnemySearchBehaviour getEnemySearchBehaviour() { return attackSearchBehaviour; }
    public void setEnemySearchBehaviour(EnemySearchBehaviour behaviour) { attackSearchBehaviour = behaviour; }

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
    final static private float baseMaxMana = 120;
    private float maxMana = baseMaxMana;
    private float mana = maxMana;
    final static private float manaRegenPerSecond = 0.7f;
    final static private float manaBonusPerLevel = 7;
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

    final static public float attackDamage = 5.0f;
    final static public float attackBonusPerLevel = 0.6f;
    final static public float attacksPerSecond = 0.35f;
    final static public float maxHealth = 150.0f;
    final static public float maxHealthBonusPerLevel = 14.0f;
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
    public final AnimationState attackAnimState = new AnimationState();
    public final AnimationState essenceDrainStartAnimState = new AnimationState();
    public final AnimationState essenceDrainLoopAnimState = new AnimationState();
    public final AnimationState essenceDrainEndAnimState = new AnimationState();
    public final AnimationState witheringMarkAnimState = new AnimationState();
    public final AnimationState worldOfRotAnimState = new AnimationState();

    private float ageInTicksOffset = 0;
    public float getAgeInTicksOffset() { return ageInTicksOffset; }
    public void setAgeInTicksOffset(float ticks) { ageInTicksOffset = ticks; }

    @Override
    public int getAttackWindupTicks() {
        return 16;
    }

    // non-looping animations
    public AnimationDefinition activeAnimDef = null;
    public AnimationState activeAnimState = null;

    public void stopAllAnimations() {
        idleAnimState.stop();
        walkAnimState.stop();
        attackAnimState.stop();
        essenceDrainStartAnimState.stop();
        essenceDrainLoopAnimState.stop();
        essenceDrainEndAnimState.stop();
        witheringMarkAnimState.stop();
        worldOfRotAnimState.stop();
    }
    public int animateTicks = 0;
    public float animateSpeed = 1.0f;
    public boolean stopActiveAnimation = false;
    public void setAnimateTicksLeft(int ticks) { animateTicks = ticks; }
    public int getAnimateTicksLeft() { return animateTicks; }

    public void playSingleAnimation(UnitAnimationAction animAction) {
        stopActiveAnimation = false;
        // a stopped/finished animation (eg. from a move command resetting the spell goals) leaves stale animateTicks and
        // started anim states behind, which startAnimation() and restart() would respect and so truncate or skip this one
        animateTicks = 0;
        stopAllAnimations();
        switch (animAction) {
            case ATTACK_UNIT, ATTACK_BUILDING -> {
                activeAnimDef = WitherbornAnimations.ATTACK;
                activeAnimState = attackAnimState;
                animateSpeed = 1.0f;
                startAnimation(activeAnimDef);
            }
            case CHARGE_SPELL -> {
                activeAnimDef = WitherbornAnimations.ESSENCE_DRAIN_START;
                activeAnimState = essenceDrainStartAnimState;
                animateSpeed = 1.0f;
                startAnimation(activeAnimDef);
            }
            case CAST_SPELL -> {
                activeAnimDef = WitherbornAnimations.ESSENCE_DRAIN_LOOP;
                activeAnimState = essenceDrainLoopAnimState;
                animateSpeed = 1.0f;
                startAnimation(activeAnimDef);
            }
            case END_SPELL -> {
                activeAnimDef = WitherbornAnimations.ESSENCE_DRAIN_END;
                activeAnimState = essenceDrainEndAnimState;
                animateSpeed = 1.0f;
                startAnimation(activeAnimDef);
            }
            case CAST_SPELL_ALT -> {
                activeAnimDef = WitherbornAnimations.WITHERING_MARK;
                activeAnimState = witheringMarkAnimState;
                animateSpeed = 0.75f;
                startAnimation(activeAnimDef);
            }
            case ULTIMATE -> {
                activeAnimDef = WitherbornAnimations.WORLD_OF_ROT;
                activeAnimState = worldOfRotAnimState;
                animateSpeed = 1.0f;
                startAnimation(activeAnimDef);
            }
            default ->  {
                stopActiveAnimation = true;
                animateSpeed = 1.0f;
            }
        }
    }

    @Nullable public LivingEntity essenceDrainTarget = null;
    public int essenceDrainTicksLeft = 0;
    public boolean renderEssenceDrainBeam = true; // temporarily turned off during portrait rendering
    public static final int ESSENCE_DRAIN_BEAM_FADE_TICKS = 3;
    // clientside only; the beam outlives essenceDrainTarget while it fades out
    @Nullable public LivingEntity essenceDrainBeamTarget = null;
    private int essenceDrainBeamFadeTicks = 0;
    private int essenceDrainBeamFadeTicksPrev = 0;

    public boolean isEssenceDrainBeamVisible() {
        return essenceDrainBeamTarget != null && essenceDrainBeamFadeTicks > 0;
    }

    public float getEssenceDrainBeamAlpha(float partialTick) {
        return Mth.lerp(partialTick, essenceDrainBeamFadeTicksPrev, essenceDrainBeamFadeTicks) / ESSENCE_DRAIN_BEAM_FADE_TICKS;
    }

    private void tickEssenceDrainBeamFade() {
        essenceDrainBeamFadeTicksPrev = essenceDrainBeamFadeTicks;
        if (essenceDrainTicksLeft > 0 && isEssenceDrainTargetValid()) {
            essenceDrainBeamTarget = essenceDrainTarget;
            essenceDrainBeamFadeTicks = Math.min(essenceDrainBeamFadeTicks + 1, ESSENCE_DRAIN_BEAM_FADE_TICKS);
        } else if (essenceDrainBeamFadeTicks > 0) {
            essenceDrainBeamFadeTicks -= 1;
            if (essenceDrainBeamFadeTicks <= 0)
                essenceDrainBeamTarget = null;
        }
    }
    private static final int ESSENCE_DRAIN_RETARGET_TICKS = 10;
    private static final float ESSENCE_DRAIN_MAX_TURN_DEGREES = 10f; // per tick
    private int essenceDrainRetargetTicksLeft = 0; // server only; counts down while searching for a new target after the old one died
    private boolean essenceDrainCastigated = false; // server only; whether castigation was active when the current drain started
    private int worldOfRotParticleTicksLeft = 0; // server only; counts down while spraying particles after casting world of rot

    public boolean isEssenceDrainInProgress() {
        return essenceDrainTicksLeft > 0;
    }

    @Override
    public boolean isChanneling() {
        return isEssenceDrainInProgress();
    }

    public WitherbornUnit(EntityType<? extends WitherSkeleton> entityType, Level level) {
        super(entityType, level);
        updateAbilityButtons();
        setStatsForLevel();
    }

    @Override
    public float getDamageAfterMagicAbsorb(DamageSource pSource, float pDamage) {
        pDamage = super.getDamageAfterMagicAbsorb(pSource, pDamage);
        if (MiscUtil.isMagicDamage(pSource))
            pDamage *= (1 - getUnitMagicArmorPercentage());
        return pDamage;
    }

    @Override
    public boolean removeWhenFarAway(double d) { return false; }

    public static AttributeSupplier.Builder createAttributes() {
        return HeroUnit.createDefaultAttributes()
                .add(Attributes.ATTACK_DAMAGE, WitherbornUnit.attackDamage)
                .add(Attributes.MOVEMENT_SPEED, WitherbornUnit.movementSpeed)
                .add(Attributes.MAX_HEALTH, WitherbornUnit.maxHealth)
                .add(Attributes.FOLLOW_RANGE, Unit.getFollowRange())
                .add(Attributes.ARMOR, WitherbornUnit.armorValue)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.5f)
                .add(AttributeRegistrar.BASE_MAX_HEALTH.get(), WitherbornUnit.maxHealth)
                .add(AttributeRegistrar.ATTACK_DAMAGE.get(), attackDamage)
                .add(AttributeRegistrar.ATTACKS_PER_SECOND.get(), attacksPerSecond)
                .add(AttributeRegistrar.ATTACK_RANGE.get(), attackRange)
                .add(AttributeRegistrar.AGGRO_RANGE.get(), aggroRange)
                .add(AttributeRegistrar.SIGHT_RANGE.get(), HeroUnit.DEFAULT_SIGHT_RANGE)
                .add(AttributeRegistrar.MAGIC_DAMAGE_RESIST.get(), magicDamageResist)
                .add(AttributeRegistrar.BASE_MAX_MANA.get(), baseMaxMana)
                .add(AttributeRegistrar.MANA_REGEN_PER_SECOND.get(), manaRegenPerSecond)
                .add(AttributeRegistrar.MAX_MANA_BONUS_PER_LEVEL.get(), manaBonusPerLevel)
                .add(AttributeRegistrar.MAX_HEALTH_BONUS_PER_LEVEL.get(), maxHealthBonusPerLevel)
                .add(AttributeRegistrar.ATTACK_DAMAGE_BONUS_PER_LEVEL.get(), attackBonusPerLevel);
    }

    @Override
    public void reassessWeaponGoal() { }
    @Override
    public boolean isSunBurnTick() { return false; }
    @Override
    public boolean isLeftHanded() { return false; }
    @Override // prevent vanilla logic for picking up items
    protected void pickUpItem(ItemEntity pItemEntity) { }
    @Override
    protected void customServerAiStep() { }
    @Override
    public LivingEntity getTarget() {
        return this.targetGoal.getTarget();
    }

    @Override protected SoundEvent getAmbientSound() {
        return SoundRegistrar.WITHERBORN_IDLE.get();
    }
    @Override public SoundAction getAttackSound() {
        return SoundAction.WITHERBORN_ATTACK;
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
        castEssenceDrainGoal.tick();
        castWitheringMarkGoal.tick();
        castCastigationGoal.tick();
        castWorldOfRotGoal.tick();

        this.castWorldOfRotGoal.setOnStartWindup(() -> {
            if (!this.level().isClientSide()) {
                SoundClientboundPacket.playSoundAtPos(SoundAction.WITHERBORN_WORLD_OF_ROT_START, blockPosition());
            }
        });

        if (level().isClientSide() && HudClientEvents.hudSelectedEntity == this) {
            if (!lastOnPos.equals(getOnPos())) {
                updateHighlightBps(level());
            }
            lastOnPos = getOnPos();
        }
        if (!level().isClientSide())
            tickWitheringMark();
        tickWorldOfRotParticles();
        tickEssenceDrain();
    }

    // the mark belongs to the witherborn, so it disappears when the witherborn dies
    @Override
    public void die(@NotNull DamageSource pDamageSource) {
        if (!level().isClientSide())
            clearWitheringMark();
        super.die(pDamageSource);
    }

    @Override
    public void remove(@NotNull RemovalReason pReason) {
        if (!level().isClientSide())
            clearWitheringMark();
        this.runOnDeathCommand(pReason);
        super.remove(pReason);
    }

    // can't be pushed while channelling
    @Override
    public void push(double x, double y, double z) {
        if (!isEssenceDrainInProgress())
            super.push(x,y,z);
    }

    private Set<BlockPos> highlightBps = new HashSet<>();
    private BlockPos lastOnPos = new BlockPos(0,0,0);

    @Override public Set<BlockPos> getHighlightBps() { return highlightBps; }
    @Override public void setHighlightBps(Set<BlockPos> bps) { highlightBps = bps; }

    @Override
    public void aiStep() {
        super.aiStep();

        // smooth travel up 1-high blocks from Ravager aiStep()s
        if (this.horizontalCollision) {
            boolean flag = false;
            AABB aabb = this.getBoundingBox().inflate(0.2);
            Iterator<BlockPos> var8 = BlockPos.betweenClosed(Mth.floor(aabb.minX), Mth.floor(aabb.minY), Mth.floor(aabb.minZ), Mth.floor(aabb.maxX), Mth.floor(aabb.maxY), Mth.floor(aabb.maxZ)).iterator();
            label62:
            while(true) {
                BlockPos blockpos;
                Block block;
                do {
                    if (!var8.hasNext()) {
                        if (!flag && this.onGround())
                            this.jumpFromGround();
                        break label62;
                    }
                    blockpos = var8.next();
                    BlockState blockstate = this.level().getBlockState(blockpos);
                    block = blockstate.getBlock();
                } while(!(block instanceof LeavesBlock));
            }
        }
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
        this.targetGoal = new SelectedTargetGoal<>(this, true, true);
        this.attackGoal = new MeleeWindupAttackUnitGoal(this, false);
        this.attackBuildingGoal = new MeleeWindupAttackBuildingGoal(this);
        this.itemGoal = new UnitItemGoal(this);
        this.castEssenceDrainGoal = new GenericTargetedSpellGoal(
                this,
                EssenceDrain.WINDUP_TICKS,
                EssenceDrain.RANGE,
                UnitAnimationAction.CHARGE_SPELL,
                UnitAnimationAction.END_SPELL,
                this::startEssenceDrain,
                null,
                null
        );
        this.castWitheringMarkGoal = new GenericTargetedSpellGoal(
                this,
                WitheringMark.CAST_TICKS,
                WitheringMark.RANGE,
                UnitAnimationAction.CAST_SPELL_ALT,
                this::witheringMark,
                null,
                null
        );
        this.castCastigationGoal = new GenericUntargetedSpellGoal(
                this,
                0,
                this::toggleCastigation,
                null,
                UnitAnimationAction.STOP,
                null
        );
        this.castWorldOfRotGoal = new GenericUntargetedSpellGoal(
                this,
                WorldOfRot.CAST_TICKS,
                this::worldOfRot,
                UnitAnimationAction.ULTIMATE,
                UnitAnimationAction.STOP,
                null
        );
        this.returnResourcesGoal = new ReturnResourcesGoal(this);
    }

    @Override
    protected void registerGoals() {
        initialiseGoals();
        this.goalSelector.addGoal(2, usePortalGoal);
        this.goalSelector.addGoal(1, new FloatGoal(this));
        this.goalSelector.addGoal(2, returnResourcesGoal);
        this.goalSelector.addGoal(2, attackGoal);
        this.goalSelector.addGoal(2, attackBuildingGoal);
        this.goalSelector.addGoal(2, itemGoal);
        this.targetSelector.addGoal(2, targetGoal);
        this.goalSelector.addGoal(3, moveGoal);
    }

    @Override
    @Nullable
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor pLevel, DifficultyInstance pDifficulty, MobSpawnType pReason, @Nullable SpawnGroupData pSpawnData, @Nullable CompoundTag pDataTag) {
        return pSpawnData;
    }

    @Override
    public void resetBehaviours() {
        this.castEssenceDrainGoal.stop();
        this.castWitheringMarkGoal.stop();
        this.castCastigationGoal.stop();
        this.castWorldOfRotGoal.stop();
        breakEssenceDrain();
    }

    public void tickEssenceDrain() {
        if (essenceDrainTicksLeft > 0) {
            essenceDrainTicksLeft -= 1;
            if (essenceDrainTarget != null) {
                if (level().isClientSide()) {
                    if (isEssenceDrainTargetValid())
                        lookAtEssenceDrainTarget();
                } else {
                    tickEssenceDrainServer();
                }
            }
        }
        if (essenceDrainTicksLeft <= 0 && essenceDrainTarget != null) {
            essenceDrainTarget = null;
            essenceDrainRetargetTicksLeft = 0;
            if (!level().isClientSide()) {
                SoundClientboundPacket.stopSoundWithId(getId());
                UnitAnimationClientboundPacket.sendBasicPacket(UnitAnimationAction.END_SPELL, this);
            }
        }
        if (level().isClientSide())
            tickEssenceDrainBeamFade();
    }

    private boolean isEssenceDrainTargetValid() {
        return essenceDrainTarget != null && essenceDrainTarget.isAlive() && !essenceDrainTarget.isRemoved();
    }

    private void lookAtEssenceDrainTarget() {
        MiscUtil.lookAtLimited(this, essenceDrainTarget.getX(),
                essenceDrainTarget.getY() + essenceDrainTarget.getBbHeight() / 2, essenceDrainTarget.getZ(),
                ESSENCE_DRAIN_MAX_TURN_DEGREES);
    }

    // server side
    private void tickEssenceDrainServer() {
        if (!isAlive()) {
            breakEssenceDrain();
            return;
        }
        if (!isEssenceDrainTargetValid()) {
            // target died: look for another withering mark to pass the drain onto for a few ticks, otherwise end it
            if (essenceDrainRetargetTicksLeft <= 0)
                essenceDrainRetargetTicksLeft = ESSENCE_DRAIN_RETARGET_TICKS;
            LivingEntity newTarget = findWitheringMarkTarget();
            if (newTarget != null) {
                essenceDrainTarget = newTarget;
                essenceDrainRetargetTicksLeft = 0;
                AbilityClientboundPacket.doAbility(getId(), UnitAction.ESSENCE_DRAIN_SET_TARGET, newTarget.getId());
                AbilityClientboundPacket.doAbility(getId(), UnitAction.ESSENCE_DRAIN_SET_DURATION, essenceDrainTicksLeft);
            } else {
                essenceDrainRetargetTicksLeft -= 1;
                if (essenceDrainRetargetTicksLeft <= 0)
                    breakEssenceDrain();
            }
            return;
        }
        if (MyMath.distance(getX(), getZ(), essenceDrainTarget.getX(), essenceDrainTarget.getZ()) > EssenceDrain.BREAK_RANGE) {
            breakEssenceDrain();
            return;
        }
        lookAtEssenceDrainTarget();

        if (essenceDrainTicksLeft % 20 == 0) {
            EssenceDrain essenceDrain = getHeroAbility(EssenceDrain.class);
            float manaCost = essenceDrain.getManaCostPerSecond(this, essenceDrainCastigated);
            if (getMana() < manaCost) {
                breakEssenceDrain();
                return;
            }
            setMana(getMana() - manaCost);

            // draining the marked unit heals more, by the same percent as the mark's lifesteal
            MobEffectInstance mark = essenceDrainTarget.getEffect(MobEffectRegistrar.WITHERING_MARK.get());
            float healMultiplier = 1f + (mark != null ? WitheringMark.getLifestealPercent(mark.getAmplifier()) / 100f : 0f);

            float healthBefore = essenceDrainTarget.getHealth();
            essenceDrainTarget.invulnerableTime = 0;
            essenceDrainTarget.hurt(damageSources().indirectMagic(this, this), essenceDrain.getDamagePerSecond(this));
            float damageDealt = healthBefore - essenceDrainTarget.getHealth();
            if (damageDealt > 0)
                heal(damageDealt * healMultiplier);
        }
        if (tickCount % 20 == 0) {
            AbilityClientboundPacket.doAbility(getId(), UnitAction.ESSENCE_DRAIN_SET_TARGET, essenceDrainTarget.getId());
            AbilityClientboundPacket.doAbility(getId(), UnitAction.ESSENCE_DRAIN_SET_DURATION, essenceDrainTicksLeft);
            revealToEssenceDrainTarget();
        }
    }

    // server side; the beam is only visible to the target's owner if the witherborn is out of the fog for them
    private void revealToEssenceDrainTarget() {
        if (essenceDrainTarget instanceof Unit targetUnit)
            FogOfWarClientboundPacket.revealRangedUnit(targetUnit.getOwnerName(), getId());
    }

    // server side; the clients follow via the duration packet, then the shared end logic in tickEssenceDrain()
    private void breakEssenceDrain() {
        // refund cooldown based on the remaining ticks
        EssenceDrain essenceDrain = getHeroAbility(EssenceDrain.class);
        float cdRefund = essenceDrainTicksLeft;
        essenceDrain.setCooldown(Math.max(0, essenceDrain.getCooldown(this) - cdRefund), this);
        essenceDrainTicksLeft = 0;
        if (!level().isClientSide()) {
            AbilityClientboundPacket.sendSetCooldownPacket(getId(), UnitAction.ESSENCE_DRAIN_SET_TARGET, essenceDrain.getCooldown(this));
            AbilityClientboundPacket.doAbility(getId(), UnitAction.ESSENCE_DRAIN_SET_DURATION, 0);
        }
    }

    // only follows this witherborn's own mark, and only if it's within range
    @Nullable
    private LivingEntity findWitheringMarkTarget() {
        LivingEntity marked = getWitheringMarkTarget();
        if (marked != null && marked != essenceDrainTarget &&
                MyMath.distance(getX(), getZ(), marked.getX(), marked.getZ()) <= EssenceDrain.RANGE)
            return marked;
        return null;
    }

    // client side
    public void setEssenceDrainTarget(int entityId) {
        Entity targetEntity = level().getEntity(entityId);
        if (targetEntity instanceof LivingEntity le) {
            essenceDrainTarget = le;
        }
    }

    public void setEssenceDrainDuration(int ticks) {
        essenceDrainTicksLeft = ticks;
    }

    // common side
    public void startEssenceDrain(LivingEntity target) {
        if (!level().isClientSide())
            getHeroAbility(EssenceDrain.class).applyHealthCost(this);
        if (!level().isClientSide() && target != null && target.isAlive()) {
            essenceDrainCastigated = isCastigationEnabled();
            essenceDrainTarget = target;
            essenceDrainRetargetTicksLeft = 0;
            essenceDrainTicksLeft = EssenceDrain.CHANNEL_SECONDS * 20;
            AbilityClientboundPacket.doAbility(getId(), UnitAction.ESSENCE_DRAIN_SET_TARGET, target.getId());
            AbilityClientboundPacket.doAbility(getId(), UnitAction.ESSENCE_DRAIN_SET_DURATION, essenceDrainTicksLeft);
            revealToEssenceDrainTarget();
            SoundClientboundPacket.playSoundAtPos(SoundAction.WITHERBORN_ESSENCE_DRAIN_START, blockPosition());
            SoundClientboundPacket.playFadeableLoopingSoundAtPos(SoundAction.WITHERBORN_ESSENCE_DRAIN_LOOP, blockPosition(), 1.0f, getId(), essenceDrainTicksLeft);
        }
    }

    // attackers of the marked unit gain WITHERING_FRENZY scaled by the mark's amplifier, which stores this witherborn's rank
    public void witheringMark(LivingEntity target) {
        if (!level().isClientSide()) {
            // only one target can be marked at a time
            clearWitheringMark();
            WitheringMark mark = getHeroAbility(WitheringMark.class);
            mark.applyHealthCost(this);
            int amplifier = Math.max(0, mark.getRank(this) - 1);

            target.addEffect(new MobEffectInstance(MobEffectRegistrar.WITHERING_MARK.get(), WitheringMark.DURATION_TICKS, amplifier, true, false));
            if (target instanceof HeroUnit)
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, WitheringMark.DURATION_TICKS, 0, true, false));
            else
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, WitheringMark.DURATION_TICKS, 1, true, false));
            witheringMarkTarget = target;
            SoundClientboundPacket.playSoundAtPos(SoundAction.WITHERBORN_WITHERING_MARK, target.blockPosition());
        }
    }

    // server only; the one unit this witherborn currently has marked
    @Nullable private LivingEntity witheringMarkTarget = null;

    // null if there's no mark, or it has expired or the target is gone
    @Nullable
    public LivingEntity getWitheringMarkTarget() {
        if (witheringMarkTarget != null && witheringMarkTarget.isAlive() && !witheringMarkTarget.isRemoved() &&
                witheringMarkTarget.hasEffect(MobEffectRegistrar.WITHERING_MARK.get()))
            return witheringMarkTarget;
        return null;
    }

    private void clearWitheringMark() {
        if (witheringMarkTarget != null) {
            witheringMarkTarget.removeEffect(MobEffectRegistrar.WITHERING_MARK.get());
            witheringMarkTarget = null;
        }
    }

    // server side
    private void tickWitheringMark() {
        if (witheringMarkTarget == null)
            return;
        if (!witheringMarkTarget.isAlive())
            transferWitheringMark(witheringMarkTarget);
        else if (witheringMarkTarget.isRemoved() || !witheringMarkTarget.hasEffect(MobEffectRegistrar.WITHERING_MARK.get()))
            witheringMarkTarget = null; // expired or removed
    }

    // when the marked unit dies, pass the rest of its mark onto the closest unmarked ally of the dead unit
    private void transferWitheringMark(LivingEntity dead) {
        witheringMarkTarget = null;
        MobEffectInstance mark = dead.getEffect(MobEffectRegistrar.WITHERING_MARK.get());
        if (mark == null || mark.getDuration() <= 0 || !(dead instanceof Unit deadUnit))
            return;

        LivingEntity closest = null;
        double closestDistSqr = WitheringMark.TRANSFER_RANGE * WitheringMark.TRANSFER_RANGE;
        for (LivingEntity le : level().getEntitiesOfClass(LivingEntity.class, dead.getBoundingBox().inflate(WitheringMark.TRANSFER_RANGE))) {
            if (le == dead || le instanceof WitherbornUnit || !le.isAlive() || !(le instanceof Unit) ||
                    le.hasEffect(MobEffectRegistrar.WITHERING_MARK.get()) ||
                    UnitServerEvents.getUnitToEntityRelationship(deadUnit, le) != Relationship.FRIENDLY)
                continue;
            double distSqr = le.distanceToSqr(dead);
            if (distSqr <= closestDistSqr) {
                closest = le;
                closestDistSqr = distSqr;
            }
        }
        if (closest != null) {
            dead.removeEffect(MobEffectRegistrar.WITHERING_MARK.get());
            closest.addEffect(new MobEffectInstance(MobEffectRegistrar.WITHERING_MARK.get(),
                    mark.getDuration(), mark.getAmplifier(), mark.isAmbient(), mark.isVisible()));
            witheringMarkTarget = closest;
        }
    }

    public void toggleCastigation() {
        setCastigationEnabled(!isCastigationEnabled());
        if (!level().isClientSide()) {
            AbilityClientboundPacket.doAbility(getId(), UnitAction.CASTIGATION_SET, isCastigationEnabled());
        }
    }

    public void worldOfRot() {
        if (!level().isClientSide()) {
            // another world effect may have started during the windup
            if (WorldEffectServerEvents.isWorldOfRotActive() || WorldEffectServerEvents.isBloodMoonActive())
                return;
            getHeroAbility(WorldOfRot.class).applyHealthCost(this);
            worldOfRotParticleTicksLeft = 60;
            WorldEffectServerEvents.startWorldOfRot(WorldOfRot.DURATION_SECONDS * ResourceCost.TICKS_PER_SECOND, this);
        }
    }

    // server side; sprays green particles in the direction the witherborn is facing after casting world of rot
    private void tickWorldOfRotParticles() {
        if (worldOfRotParticleTicksLeft <= 0 || !(level() instanceof ServerLevel serverLevel))
            return;
        worldOfRotParticleTicksLeft -= 1;

        Vec3 look = getLookAngle();
        Vec3 origin = getEyePosition().add(0, 0.5, 0);
        for (int i = 0; i < 6; i++) {
            double vx = look.x * 0.25f + random.nextGaussian() * 0.05;
            double vy = look.y * 0.25f + random.nextGaussian() * 0.05;
            double vz = look.z * 0.25f + random.nextGaussian() * 0.05;
            serverLevel.sendParticles(ParticleRegistrar.GREEN_WITCH.get(), origin.x, origin.y, origin.z, 0, vx, vy, vz, 1);
        }
        if (worldOfRotParticleTicksLeft == 50) {
            ParticleUtil.addParticleExplosion(ParticleRegistrar.GREEN_WITCH.get(), 30, level(), getEyePosition());
        }
    }

    @Override
    public AABB getInflatedSelectionBox() {
        AABB aabb = this.getBoundingBox().inflate(0.2f, 0, 0.2f);
        return aabb.setMaxY(aabb.maxY + 0.9f);
    }

    @Override
    public float getHealthBarYOffset() {
        return getHealthBarYOffsetAboveHead(82.6f / 16f * 0.75f); // crown top in model units / 16, renderer scale 0.75
    }
}
