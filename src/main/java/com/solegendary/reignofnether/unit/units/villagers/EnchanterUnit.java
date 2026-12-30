package com.solegendary.reignofnether.unit.units.villagers;

import com.solegendary.reignofnether.ability.Abilities;
import com.solegendary.reignofnether.ability.Ability;
import com.solegendary.reignofnether.ability.AbilityClientboundPacket;
import com.solegendary.reignofnether.ability.HeroAbility;
import com.solegendary.reignofnether.ability.abilities.PromoteIllager;
import com.solegendary.reignofnether.ability.heroAbilities.enchanter.*;
import com.solegendary.reignofnether.alliance.AlliancesServerEvents;
import com.solegendary.reignofnether.blocks.RangeIndicator;
import com.solegendary.reignofnether.entities.EnchanterBookProjectile;
import com.solegendary.reignofnether.fogofwar.FogOfWarClientboundPacket;
import com.solegendary.reignofnether.hero.HeroClientboundPacket;
import com.solegendary.reignofnether.hud.HudClientEvents;
import com.solegendary.reignofnether.hud.HudClientboundPacket;
import com.solegendary.reignofnether.items.ItemUtil;
import com.solegendary.reignofnether.items.UnitInventory;
import com.solegendary.reignofnether.items.UnitItem;
import com.solegendary.reignofnether.keybinds.Keybindings;
import com.solegendary.reignofnether.registrars.AttributeRegistrar;
import com.solegendary.reignofnether.registrars.EnchantmentRegistrar;
import com.solegendary.reignofnether.registrars.MobEffectRegistrar;
import com.solegendary.reignofnether.registrars.ParticleRegistrar;
import com.solegendary.reignofnether.resources.ResourceCost;
import com.solegendary.reignofnether.resources.ResourceCosts;
import com.solegendary.reignofnether.sounds.SoundAction;
import com.solegendary.reignofnether.sounds.SoundClientboundPacket;
import com.solegendary.reignofnether.unit.*;
import com.solegendary.reignofnether.unit.goals.*;
import com.solegendary.reignofnether.unit.interfaces.AttackerUnit;
import com.solegendary.reignofnether.unit.interfaces.HeroUnit;
import com.solegendary.reignofnether.unit.interfaces.KeyframeAnimated;
import com.solegendary.reignofnether.unit.interfaces.RangedAttackerUnit;
import com.solegendary.reignofnether.unit.interfaces.Unit;
import com.solegendary.reignofnether.unit.modelling.animations.EnchanterAnimations;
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
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Vindicator;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import oshi.util.tuples.Pair;

import javax.annotation.Nullable;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class EnchanterUnit extends Vindicator implements AttackerUnit, RangedAttackerUnit, HeroUnit, KeyframeAnimated, RangeIndicator {
    public final Abilities ABILITIES = new Abilities(
            List.of(
                    new Pair<>(new EnchantedTether(), Keybindings.abilitySlot1),
                    new Pair<>(new MartialEnchantment(), Keybindings.abilitySlot2),
                    new Pair<>(new ProtectiveEnchantment(), Keybindings.abilitySlot3),
                    new Pair<>(new MarchOfProgress(), Keybindings.abilitySlot4)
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

    private GenericTargetedSpellGoal castEnchantedTetherGoal;
    public GenericTargetedSpellGoal getCastEnchantedTetherGoal() { return castEnchantedTetherGoal; }
    private GenericTargetedSpellGoal castEnchantMilitaryGoal;
    public GenericTargetedSpellGoal getCastEnchantMartialGoal() { return castEnchantMilitaryGoal; }
    private GenericTargetedSpellGoal castEnchantProtectiveGoal;
    public GenericTargetedSpellGoal getCastEnchantProtectiveGoal() { return castEnchantProtectiveGoal; }
    private GenericUntargetedSpellGoal castAuraGoal;
    public GenericUntargetedSpellGoal getCastAuraGoal() { return castAuraGoal; }

    private MoveToTargetBlockGoal moveGoal;
    private SelectedTargetGoal<? extends LivingEntity> targetGoal;
    private ReturnResourcesGoal returnResourcesGoal;
    private UnitRangedAttackGoal<? extends LivingEntity> attackGoal;
    private RangedAttackBuildingGoal<?> attackBuildingGoal;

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
            SynchedEntityData.defineId(EnchanterUnit.class, EntityDataSerializers.STRING);

    // which scenario role does this unit use?
    public int getScenarioRoleIndex() { return this.entityData.get(scenarioRoleDataAccessor); }
    public void setScenarioRoleIndex(int index) { this.entityData.set(scenarioRoleDataAccessor, index); }
    public static final EntityDataAccessor<Integer> scenarioRoleDataAccessor =
            SynchedEntityData.defineId(EnchanterUnit.class, EntityDataSerializers.INT);

    public String getOnDeathCommand() { return this.entityData.get(onDeathCommandDataAccessor); }
    public void setOnDeathCommand(String command) { this.entityData.set(onDeathCommandDataAccessor, command); }
    public static final EntityDataAccessor<String> onDeathCommandDataAccessor =
            SynchedEntityData.defineId(EnchanterUnit.class, EntityDataSerializers.STRING);

    public boolean isAuraEnabled() { return this.entityData.get(auraEnabledAccessor); }
    public void setAuraEnabled(boolean value) { this.entityData.set(auraEnabledAccessor, value); }
    public static final EntityDataAccessor<Boolean> auraEnabledAccessor =
            SynchedEntityData.defineId(EnchanterUnit.class, EntityDataSerializers.BOOLEAN);

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(ownerDataAccessor, "");
        this.entityData.define(scenarioRoleDataAccessor, -1);
        this.entityData.define(onDeathCommandDataAccessor, "");
        this.entityData.define(auraEnabledAccessor, false);
    }

    // combat stats
    public boolean getWillRetaliate() {return willRetaliate;}
    public boolean getAggressiveWhenIdle() {return aggressiveWhenIdle && !isVehicle();}

    @Nullable
    public ResourceCost getCost() {return ResourceCosts.ENCHANTER;}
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
    final static private float baseMaxMana = 150;
    private float maxMana = baseMaxMana;
    private float mana = maxMana;
    final static private float manaRegenPerSecond = 1f;
    final static private float manaBonusPerLevel = 10;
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

    final static public float attackDamage = 4.0f;
    final static public float attackBonusPerLevel = 0.4f;
    final static public float attacksPerSecond = 0.35f;
    final static public float maxHealth = 100.0f;
    final static public float maxHealthBonusPerLevel = 10.0f;
    final static public float armorValue = 0.0f;
    final static public float movementSpeed = 0.25f;
    final static public float attackRange = 12; // only used by ranged units or melee building attackers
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

    // matched to the point in EnchanterAnimations.ATTACK where the book is flung forward
    private static final int ATTACK_WINDUP_TICKS = 8;

    private int fogRevealDuration = 0;
    public int getFogRevealDuration() { return fogRevealDuration; }
    public void setFogRevealDuration(int duration) { fogRevealDuration = duration; }

    private static final double KNOCKBACK_RESISTANCE = 0.5d;
    private static final float AUTOCAST_ENCHANT_RANGE = 15;
    private static final int ENCHANT_EXP = 40;

    // tether bonus ratios (fraction of the enchanter's attack damage and item bonuses given to tethered units)
    private static final double TETHER_BONUS_RATIO = 1.0d;
    private static final double TETHER_BONUS_RATIO_AMPLIFIED = 1.5d;
    private static final String TETHER_ITEM_MOD_PREFIX = "reignofnether:tether_item:";

    // non-looping animations
    public AnimationDefinition activeAnimDef = null;
    public AnimationState activeAnimState = null;

    public boolean renderTether = true; // temporarily turned off during portrait rendering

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

    public final Set<LivingEntity> tetheredEntities = new HashSet<>();

    private record TetherItemMod(Attribute attribute, double amount, AttributeModifier.Operation operation) {}

    // target entity UUID -> attributes we have put tether item modifiers on (so stale ones can be cleaned up)
    private final Map<UUID, Set<Attribute>> tetherItemAttributes = new ConcurrentHashMap<>();

    public void playSingleAnimation(UnitAnimationAction animAction) {
        stopActiveAnimation = false;
        switch (animAction) {
            case ATTACK_UNIT, ATTACK_BUILDING -> {
                activeAnimDef = EnchanterAnimations.ATTACK;
                activeAnimState = attackAnimState;
                startAnimation(activeAnimDef);
            }
            case CAST_SPELL -> {
                activeAnimDef = EnchanterAnimations.SPELL_FAST;
                activeAnimState = spellChargeAnimState;
                startAnimation(activeAnimDef);
            }
            case ULTIMATE -> {
                if (isAuraEnabled()) {
                    activeAnimDef = EnchanterAnimations.ULTIMATE;
                    activeAnimState = spellActivateAnimState;
                    startAnimation(activeAnimDef);
                }
            }
            default -> stopActiveAnimation = true;
        }
    }

    public EnchanterUnit(EntityType<? extends Vindicator> entityType, Level level) {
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
    public boolean removeWhenFarAway(double d) { return false; }

    public static AttributeSupplier.Builder createAttributes() {
        return HeroUnit.createDefaultAttributes()
                .add(Attributes.MOVEMENT_SPEED, EnchanterUnit.movementSpeed)
                .add(Attributes.ATTACK_DAMAGE, EnchanterUnit.attackDamage)
                .add(Attributes.ARMOR, EnchanterUnit.armorValue)
                .add(Attributes.MAX_HEALTH, EnchanterUnit.maxHealth)
                .add(Attributes.KNOCKBACK_RESISTANCE, KNOCKBACK_RESISTANCE)
                .add(Attributes.FOLLOW_RANGE, Unit.getFollowRange())
                .add(AttributeRegistrar.BASE_MAX_HEALTH.get(), EnchanterUnit.maxHealth)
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
        this.castEnchantMilitaryGoal.tick();
        this.castEnchantProtectiveGoal.tick();
        this.castEnchantedTetherGoal.tick();
        this.castAuraGoal.tick();

        BlockPos targetBp = castEnchantMilitaryGoal.getCastTarget();
        if (targetBp != null && distanceToSqr(Vec3.atCenterOf(targetBp)) < 3) {
            double x0 = targetBp.getX() - this.getX();
            double z0 = targetBp.getZ() - this.getZ();
            float f = (float) (Mth.atan2(z0, x0) * 57.2957763671875) - 90.0F;
            this.setYRot(this.rotlerp(this.getYRot(), f, 10f));
        } else if (getTarget() != null && distanceToSqr(getTarget().position()) < 3) {
            double x0 = getTarget().getX() - this.getX();
            double z0 = getTarget().getZ() - this.getZ();
            float f = (float) (Mth.atan2(z0, x0) * 57.2957763671875) - 90.0F;
            this.setYRot(this.rotlerp(this.getYRot(), f, 10f));
        }

        if (tickCount % 30 == 0) {
            doAutocastEnchant();
        }
        if (isAuraEnabled() && tickCount % 20 == 0) {
            setMana(getMana() - MarchOfProgress.MANA_COST_PER_SECOND);
            if (getMana() <= 0) {
                setAuraEnabled(false);
                if (!level().isClientSide)
                    SoundClientboundPacket.playSoundAtPos(SoundAction.BEACON_DEACTIVATE, blockPosition(), 1.5f);
            } else {
                if (!level().isClientSide) {
                    SoundClientboundPacket.playSoundAtPos(SoundAction.BEACON_AMBIENT, blockPosition(), 1.5f);
                    for (Mob mob : MiscUtil.getEntitiesWithinRange(position(), MarchOfProgress.RADIUS, Mob.class, level())) {
                        if (UnitServerEvents.getUnitToEntityRelationship(this, mob) == Relationship.FRIENDLY &&
                                mob instanceof Unit unit && (unit.hasAnyEnchants() || tetheredEntities.contains(mob))) {
                            mob.addEffect(new MobEffectInstance(MobEffectRegistrar.ENCHANTMENT_AMPLIFIER.get(), 30, 0, true, false));
                        }
                    }
                }
            }
        }

        if (isAuraEnabled() && level().isClientSide && tickCount % 20 == 0) {
            List<Mob> mobs = MiscUtil.getEntitiesWithinRange(position(), MarchOfProgress.RADIUS, Mob.class, level());
            for (Mob mob : mobs) {
                if (mob.hasEffect(MobEffectRegistrar.ENCHANTMENT_AMPLIFIER.get()) ||
                        mob.hasEffect(MobEffectRegistrar.TEMPORARY_EFFICIENCY.get())) {
                    level().addParticle(
                            ParticleRegistrar.BIG_ENCHANT.get(),
                            mob.position().x,
                            mob.position().y + 2.0f,
                            mob.position().z,
                            position().x - mob.position().x,
                            position().y - mob.position().y,
                            position().z - mob.position().z
                    );
                }
            }
        }
        if (level().isClientSide() && HudClientEvents.hudSelectedEntity == this) {
            if (!lastOnPos.equals(getOnPos())) {
                updateHighlightBps(level());
            }
            lastOnPos = getOnPos();
        }

        if (tickCount % 20 == 0 && !level().isClientSide())
            updateTetheredEntities();
    }

    public Set<LivingEntity> getTetheredEntities() {
        return tetheredEntities;
    }

    public void updateTetheredEntities() {
        boolean removed = false;
        synchronized (tetheredEntities) {
            tetheredEntities.forEach(e -> {
                if (e.distanceTo(this) > EnchantedTether.BREAK_RANGE)
                    e.removeEffect(MobEffectRegistrar.ENCHANTED_TETHER.get());
            });
            removed = tetheredEntities.removeIf(e -> {
                boolean mismatch = e.getPersistentData().getInt("lastTetherSourceId") != getId();
                boolean lost = e.isRemoved() || !e.isAlive() || mismatch
                        || !e.hasEffect(MobEffectRegistrar.ENCHANTED_TETHER.get());
                if (lost) {
                    if (!mismatch) removeTetherBonuses(e);
                    AbilityClientboundPacket.doAbility(getId(), UnitAction.ENCHANTED_TETHER_REMOVE, e.getId());
                }
                return lost;
            });
            tetheredEntities.forEach(this::updateTetherBonuses);
        }
        if (removed) {
            SoundClientboundPacket.playSoundAtPos(SoundAction.BEACON_DEACTIVATE, blockPosition(), 1.5f);
        }
        for (Mob mob : MiscUtil.getEntitiesWithinRange(position(), EnchantedTether.BREAK_RANGE, Mob.class, level())) {
            CompoundTag tag = mob.getPersistentData();
            if (mob instanceof Unit unit && mob.hasEffect(MobEffectRegistrar.ENCHANTED_TETHER.get()) &&
                    tag.contains("lastTetherSourceId") && tag.getInt("lastTetherSourceId") == getId() &&
                    MiscUtil.isAlliedOrOwned(level(), getOwnerName(), unit.getOwnerName())) {
                tetheredEntities.add(mob);
                AbilityClientboundPacket.doAbility(getId(), UnitAction.ENCHANTED_TETHER, mob.getId());
            }
        }
    }

    // ---------------------------------------------------------------------------------------------
    // Tether bonuses: tethered units get a fraction of the enchanter's attack damage and held item
    // bonuses (50%, or 75% if the target has the enchantment amplifier effect).
    // ---------------------------------------------------------------------------------------------

    private double getTetherBonusRatio(LivingEntity target) {
        return target.hasEffect(MobEffectRegistrar.ENCHANTMENT_AMPLIFIER.get())
                ? TETHER_BONUS_RATIO_AMPLIFIED
                : TETHER_BONUS_RATIO;
    }

    private void updateTetherBonuses(LivingEntity target) {
        updateTetherAttackBonus(target);
        updateTetherItemBonuses(target);
    }

    private void removeTetherBonuses(LivingEntity target) {
        AttributeInstance inst = target.getAttribute(AttributeRegistrar.ATTACK_DAMAGE.get());
        if (inst != null)
            inst.removeModifier(MobEffectRegistrar.ENCHANTED_TETHER_UUID);
        removeTetherItemBonuses(target);
    }

    private void updateTetherAttackBonus(LivingEntity target) {
        AttributeInstance inst = target.getAttribute(AttributeRegistrar.ATTACK_DAMAGE.get());
        if (inst == null) return;

        double bonus = this.getUnitAttackDamage() * getTetherBonusRatio(target);
        AttributeModifier existing = inst.getModifier(MobEffectRegistrar.ENCHANTED_TETHER_UUID);
        if (existing != null) {
            if (existing.getAmount() == bonus) return; // already up to date
            inst.removeModifier(MobEffectRegistrar.ENCHANTED_TETHER_UUID);
        }
        inst.addTransientModifier(new AttributeModifier(
                MobEffectRegistrar.ENCHANTED_TETHER_UUID,
                "Enchanted Tether attack damage",
                bonus,
                AttributeModifier.Operation.ADDITION
        ));
    }

    private static UUID deriveTetherModifierUUID(UUID itemUuid, int modifierIndex) {
        return UUID.nameUUIDFromBytes(("tether:" + itemUuid + "#" + modifierIndex).getBytes(StandardCharsets.UTF_8));
    }

    private void updateTetherItemBonuses(LivingEntity target) {
        double ratio = getTetherBonusRatio(target);

        // work out what the target should currently have, based on the enchanter's held items
        Map<UUID, TetherItemMod> desired = new HashMap<>();
        Set<Attribute> nonStackableApplied = new HashSet<>();

        for (ItemStack stack : ((UnitInventory) this).getAllItems()) {
            if (stack.isEmpty()) continue;
            UnitItem unitItem = ItemUtil.getUnitItem(stack);
            CompoundTag tag = stack.getTag();
            if (unitItem == null || unitItem.attributes.isEmpty() || tag == null || !tag.hasUUID("uuid"))
                continue;

            UUID itemUuid = tag.getUUID("uuid");
            int i = 0;
            for (Map.Entry<Attribute, AttributeModifier> entry : unitItem.attributes.entrySet()) {
                Attribute attr = entry.getKey();
                AttributeModifier modifier = entry.getValue();
                int index = i++;

                // attack damage is already covered by the tether's own attack bonus (avoids double counting)
                if (attr == AttributeRegistrar.ATTACK_DAMAGE.get() || attr == Attributes.ATTACK_DAMAGE)
                    continue;

                // same non-stacking rules as ron$applyItemAttributes
                boolean nonStackable = attr == Attributes.MOVEMENT_SPEED || attr == AttributeRegistrar.EVASION_CHANCE.get();
                if (!nonStackable || nonStackableApplied.add(attr)) {
                    desired.put(deriveTetherModifierUUID(itemUuid, index), new TetherItemMod(
                            attr,
                            modifier.getAmount() * ratio,
                            modifier.getOperation()
                    ));
                }
            }
        }

        // remove modifiers that are stale or have changed amount
        Set<Attribute> previous = tetherItemAttributes.getOrDefault(target.getUUID(), Set.of());
        Set<Attribute> touched = new HashSet<>(previous);
        desired.values().forEach(m -> touched.add(m.attribute()));

        for (Attribute attr : touched) {
            AttributeInstance inst = target.getAttribute(attr);
            if (inst == null) continue;
            for (AttributeModifier mod : new ArrayList<>(inst.getModifiers())) {
                if (!mod.getName().startsWith(TETHER_ITEM_MOD_PREFIX)) continue;
                TetherItemMod want = desired.get(mod.getId());
                if (want == null || want.attribute() != attr ||
                        want.amount() != mod.getAmount() || want.operation() != mod.getOperation()) {
                    inst.removeModifier(mod.getId());
                }
            }
        }

        // add anything missing
        int n = 0;
        for (Map.Entry<UUID, TetherItemMod> entry : desired.entrySet()) {
            TetherItemMod m = entry.getValue();
            AttributeInstance inst = target.getAttribute(m.attribute());
            if (inst != null && inst.getModifier(entry.getKey()) == null) {
                inst.addTransientModifier(new AttributeModifier(
                        entry.getKey(), TETHER_ITEM_MOD_PREFIX + (n++), m.amount(), m.operation()));
            }
        }

        if (desired.isEmpty()) {
            tetherItemAttributes.remove(target.getUUID());
        } else {
            Set<Attribute> now = new HashSet<>();
            desired.values().forEach(m -> now.add(m.attribute()));
            tetherItemAttributes.put(target.getUUID(), now);
        }
    }

    private void removeTetherItemBonuses(LivingEntity target) {
        Set<Attribute> attrs = tetherItemAttributes.remove(target.getUUID());
        if (attrs == null) return;
        for (Attribute attr : attrs) {
            AttributeInstance inst = target.getAttribute(attr);
            if (inst == null) continue;
            for (AttributeModifier mod : new ArrayList<>(inst.getModifiers())) {
                if (mod.getName().startsWith(TETHER_ITEM_MOD_PREFIX))
                    inst.removeModifier(mod.getId());
            }
        }
        if (target.getHealth() > target.getMaxHealth())
            target.setHealth(target.getMaxHealth());
    }

    @Override
    public void remove(@NotNull RemovalReason pReason) {
        this.runOnDeathCommand(pReason);
        if (!this.level().isClientSide() && !tetheredEntities.isEmpty()) {
            SoundClientboundPacket.playSoundAtPos(SoundAction.BEACON_DEACTIVATE, blockPosition(), 1.5f);
        }
        synchronized (tetheredEntities) {
            tetheredEntities.forEach(le -> {
                removeTetherBonuses(le);
                le.removeEffect(MobEffectRegistrar.ENCHANTED_TETHER.get());
            });
            tetheredEntities.clear();
        }
        super.remove(pReason);
    }

    private Set<BlockPos> highlightBps = new HashSet<>();
    private BlockPos lastOnPos = new BlockPos(0,0,0);

    @Override public Set<BlockPos> getHighlightBps() { return highlightBps; }
    @Override public void setHighlightBps(Set<BlockPos> bps) { highlightBps = bps; }

    @Override
    public void updateHighlightBps(Level level) {
        RangeIndicator.super.updateHighlightBps(level());
        if (level().isClientSide()) {
            if (isAuraEnabled()) {
                int radius = MarchOfProgress.RADIUS;
                this.highlightBps.addAll(MiscUtil.getRangeIndicatorCircleBlocks(blockPosition(),
                        radius - 1,
                        level()
                ));
            }
        }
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

    public void initialiseGoals() {
        this.usePortalGoal = new UsePortalGoal(this);
        this.moveGoal = new MoveToTargetBlockGoal(this, false, 0);
        this.targetGoal = new SelectedTargetGoal<>(this, true, false);
        this.garrisonGoal = new GarrisonGoal(this);
        this.itemGoal = new UnitItemGoal(this);
        this.attackGoal = new UnitRangedAttackGoal<>(this, ATTACK_WINDUP_TICKS);
        this.attackBuildingGoal = new RangedAttackBuildingGoal<>(this, this.attackGoal, ATTACK_WINDUP_TICKS);
        this.returnResourcesGoal = new ReturnResourcesGoal(this);
        this.castEnchantProtectiveGoal = new GenericTargetedSpellGoal(
                this,
                0,
                10,
                UnitAnimationAction.CAST_SPELL,
                this::enchantArmour,
                null,
                null
        );
        this.castEnchantMilitaryGoal = new GenericTargetedSpellGoal(
                this,
                0,
                10,
                UnitAnimationAction.CAST_SPELL,
                this::enchantMilitary,
                null,
                null
        );
        this.castEnchantedTetherGoal = new GenericTargetedSpellGoal(
                this,
                0,
                10,
                UnitAnimationAction.CAST_SPELL,
                this::tether,
                null,
                null
        );
        this.castAuraGoal = new GenericUntargetedSpellGoal(
                this,
                0,
                this::toggleAura,
                null,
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
        this.castEnchantMilitaryGoal.stop();
        this.castEnchantProtectiveGoal.stop();
        this.castAuraGoal.stop();
    }

    @Override
    public void performUnitRangedAttack(LivingEntity pTarget, float velocity) {
        throwBook(pTarget.getX() - this.getX(),
                pTarget.getY(0.3333333333333333) - this.getEyeY(),
                pTarget.getZ() - this.getZ(),
                pTarget);

        if (!level().isClientSide() && pTarget instanceof Unit unit)
            FogOfWarClientboundPacket.revealRangedUnit(unit.getOwnerName(), this.getId());
    }

    // building attacks
    @Override
    public void performUnitRangedAttack(double x, double y, double z, float velocity) {
        throwBook(x - this.getX(), y - this.getEyeY(), z - this.getZ(), null);
    }

    // homes in on the target if there is one (buildings don't move, so those are thrown straight)
    private void throwBook(double dx, double dy, double dz, @Nullable LivingEntity target) {
        if (level().isClientSide())
            return;
        EnchanterBookProjectile book = new EnchanterBookProjectile(this.level(), this, dx, dy, dz);
        book.setPos(this.getEyePosition());
        book.setTarget(target);
        this.level().addFreshEntity(book);
    }

    private void playEnchantSound() {
        SoundClientboundPacket.playSoundAtPos(SoundAction.ENCHANT, blockPosition(), 1.5f);
    }

    private void doAutocastEnchant() {
        if (!isIdle()) {
            return;
        }
        for (Ability ability : abilities.get()) {
            if (ability instanceof AbstractEnchantment enchantAbility &&
                    enchantAbility.isAutocasting(this) &&
                    enchantAbility.getRank(this) > 0 &&
                    enchantAbility.getManaCost() < getMana() &&
                    enchantAbility.isOffCooldown(this)) {

                for (Mob mob : MiscUtil.getEntitiesWithinRange(this.position(), AUTOCAST_ENCHANT_RANGE, Mob.class, level())) {
                    if (enchantAbility.canEnchant(mob) && mob instanceof Unit unit && unit.getOwnerName().equals(getOwnerName())) {
                        enchantAbility.use(level(), this, mob);
                    }
                }
            }
        }
    }

    public void enchantCivilian(LivingEntity entity) {
        if (level().isClientSide) return;

        if (entity.getMainHandItem().getItem() != Items.AIR)
            entity.getMainHandItem().enchant(Enchantments.BLOCK_EFFICIENCY, 1);
        entity.addEffect(new MobEffectInstance(MobEffectRegistrar.TEMPORARY_EFFICIENCY.get(), CivilEnchantment.DURATION_SECONDS * 20));
        playEnchantSound();

        if (getHeroLevel() < HeroUnit.MAX_NEUTRAL_EXP_LEVEL)
            addExperience(ENCHANT_EXP);
    }

    private List<LivingEntity> getEnchantTargets(Class<? extends AbstractEnchantment> abilityClass, LivingEntity primary) {
        for (Ability ability : abilities.get()) {
            if (abilityClass.isInstance(ability))
                return ((AbstractEnchantment) ability).getTargets(this, primary);
        }
        return List.of(primary);
    }

    private void spawnEnchantParticles(LivingEntity target) {
        if (!level().isClientSide()) return;
        Vec3 targetPos = target.position().add(0, target.getBbHeight() / 2, 0);
        Vec3 offset = position().add(0, getBbHeight() / 2, 0).subtract(targetPos);
        for (int i = 0; i < 6; i++) {
            level().addParticle(
                    ParticleRegistrar.BIG_ENCHANT_FAST.get(),
                    targetPos.x + (random.nextDouble() - 0.5) * 0.4,
                    targetPos.y + (random.nextDouble() - 0.5) * 0.4,
                    targetPos.z + (random.nextDouble() - 0.5) * 0.4,
                    offset.x,
                    offset.y,
                    offset.z
            );
        }
    }

    public void enchantMilitary(LivingEntity primary) {
        for (LivingEntity entity : getEnchantTargets(MartialEnchantment.class, primary)) {
            spawnEnchantParticles(entity);
            Enchantment enchantment = MartialEnchantment.getEnchantmentForUnit(entity);
            if (enchantment != null) {
                entity.getMainHandItem().enchant(enchantment, 1);
                if (entity instanceof MilitiaUnit militiaUnit) {
                    if (militiaUnit.isUsingBow())
                        militiaUnit.bowEnchanted = true;
                    else
                        militiaUnit.swordEnchanted = true;
                }
                if (entity instanceof WindcallerUnit windcallerUnit) {
                    windcallerUnit.updateFlyingStates(false);
                }
                if (entity instanceof PillagerUnit pillagerUnit) {
                    pillagerUnit.unloadCrossbow();
                }
            }
        }
        if (!level().isClientSide)
            playEnchantSound();

        //if (getHeroLevel() < HeroUnit.MAX_NEUTRAL_EXP_LEVEL)
        //    addExperience(ENCHANT_EXP);
    }

    public void enchantArmour(LivingEntity primary) {
        List<LivingEntity> targets = getEnchantTargets(ProtectiveEnchantment.class, primary);
        if (level().isClientSide) {
            targets.forEach(this::spawnEnchantParticles);
            return;
        }
        for (LivingEntity entity : targets)
            entity.getItemBySlot(EquipmentSlot.CHEST).enchant(EnchantmentRegistrar.FORTYIFYING.get(), 1);
        playEnchantSound();

        //if (getHeroLevel() < HeroUnit.MAX_NEUTRAL_EXP_LEVEL)
        //    addExperience(ENCHANT_EXP);
    }

    // clientside
    public void tether(int id, boolean add) {
        Entity entity = level().getEntity(id);
        synchronized (tetheredEntities) {
            if (entity instanceof LivingEntity le) {
                if (add) {
                    tetheredEntities.add(le);
                } else {
                    tetheredEntities.remove(le);
                }
            }
        }
    }

    public void tether(LivingEntity entity) {
        if (level().isClientSide) return;

        MobEffectInstance mei = entity.getEffect(MobEffectRegistrar.ENCHANTED_TETHER.get());
        if (mei != null && mei.getDuration() > 200) {
            HudClientboundPacket.showTempMessageI18n(getOwnerName(), "abilities.reignofnether.enchanted_tether.error1");
            return;
        }
        if (!(entity instanceof Unit unit) || !AlliancesServerEvents.isAlliedOrOwned(getOwnerName(), unit.getOwnerName()) || entity instanceof HeroUnit) {
            HudClientboundPacket.showTempMessageI18n(getOwnerName(), "abilities.reignofnether.enchanted_tether.error2");
            return;
        }
        entity.addEffect(new MobEffectInstance(MobEffectRegistrar.ENCHANTED_TETHER.get(), EnchantedTether.DURATION_SECONDS * 20));
        entity.getPersistentData().putInt("lastTetherSourceId", getId());
        synchronized (tetheredEntities) {
            tetheredEntities.add(entity);
        }
        SoundClientboundPacket.playSoundAtPos(SoundAction.ENCHANTERS_TOME, blockPosition(), 1.5f);
        AbilityClientboundPacket.doAbility(getId(), UnitAction.ENCHANTED_TETHER, entity.getId());
    }

    public float getBeamAlpha(LivingEntity le) {
        MobEffectInstance mei = le.getEffect(MobEffectRegistrar.ENCHANTED_TETHER.get());
        if (mei != null) {
            if (mei.getDuration() < 100) {
                return MiscUtil.getOscillatingFloat(0, 1.0, 0, 500);
            } if (mei.getDuration() < 200) {
                return MiscUtil.getOscillatingFloat(0, 1.0, 0, 1000);
            } else {
                return 1.0f;
            }
        }
        return 0f;
    }

    public void toggleAura() {
        setAuraEnabled(!isAuraEnabled());
        if (level().isClientSide) {
            updateHighlightBps(level());
        } else {
            if (isAuraEnabled()) {
                AbilityClientboundPacket.doAbility(getId(), UnitAction.MARCH_OF_PROGRESS_SET, 1f);
                SoundClientboundPacket.playSoundAtPos(SoundAction.BEACON_ACTIVATE, blockPosition(), 2.0f);
            } else {
                AbilityClientboundPacket.doAbility(getId(), UnitAction.MARCH_OF_PROGRESS_SET, 0f);
                SoundClientboundPacket.playSoundAtPos(SoundAction.BEACON_DEACTIVATE, blockPosition(), 2.0f);
            }
        }
    }

    @Override
    public AABB getInflatedSelectionBox() {
        AABB aabb = this.getBoundingBox().inflate(0f, 0, 0f);
        return aabb.setMaxY(aabb.maxY + 0.5f);
    }

    @Override
    public float getHealthBarYOffset() {
        return getHealthBarYOffsetAboveHead(39.05f / 16f * 1.25f * getScale()); // hat top in model units / 16, renderer scale 1.25, bonus scale
    }
}