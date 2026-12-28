package com.solegendary.reignofnether.unit.units.villagers;

import com.solegendary.reignofnether.unit.UnitRole;

import com.solegendary.reignofnether.ability.Abilities;
import com.solegendary.reignofnether.ability.Ability;
import com.solegendary.reignofnether.ability.AbilityClientboundPacket;
import com.solegendary.reignofnether.ability.abilities.*;
import com.solegendary.reignofnether.alliance.AlliancesServerEvents;
import com.solegendary.reignofnether.building.addon.GarrisonableBuildingAddon;
import com.solegendary.reignofnether.blocks.RangeIndicator;
import com.solegendary.reignofnether.hud.HudClientEvents;
import com.solegendary.reignofnether.keybinds.Keybindings;
import com.solegendary.reignofnether.registrars.AttributeRegistrar;
import com.solegendary.reignofnether.resources.ResourceCost;
import com.solegendary.reignofnether.resources.ResourceCosts;
import com.solegendary.reignofnether.unit.Checkpoint;
import com.solegendary.reignofnether.unit.EnemySearchBehaviour;
import com.solegendary.reignofnether.unit.goals.*;
import com.solegendary.reignofnether.unit.interfaces.AttackerUnit;
import com.solegendary.reignofnether.unit.interfaces.RangedAttackerUnit;
import com.solegendary.reignofnether.unit.interfaces.Unit;
import com.solegendary.reignofnether.faction.Faction;
import com.solegendary.reignofnether.util.MiscUtil;
import it.unimi.dsi.fastutil.objects.Object2ObjectArrayMap;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.Witch;
import net.minecraft.world.entity.projectile.ThrownPotion;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class WitchUnit extends Witch implements Unit, AttackerUnit, RangedAttackerUnit, RangeIndicator {

    // what the AI uses this unit for and how it counters it (UnitRole)
    public static final Set<UnitRole> ROLES = Set.of(UnitRole.HEALER, UnitRole.CASTER, UnitRole.AOE, UnitRole.HARMING);

    @Override
    public Set<UnitRole> getUnitRoles() {
        return ROLES;
    }
    public static final Abilities ABILITIES = new Abilities();
    static {
        ABILITIES.add(new ThrowLingeringHarmingPotion(8), Keybindings.abilitySlot1);
        ABILITIES.add(new ThrowLingeringRegenPotion(8), Keybindings.abilitySlot2);
        ABILITIES.add(new ThrowHealingPotion(8), Keybindings.abilitySlot3);
        ABILITIES.add(new ThrowWaterPotion(8), Keybindings.abilitySlot4);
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
    @Override
    public void setAutocast(Ability autocast) {
        this.autocast = autocast;
        syncAttackCooldown();
    }
    @Override public Object2ObjectArrayMap<Ability, Integer> getAbilityCharges() { return charges; }

    Ability autocast;

    //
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
    public ReturnResourcesGoal getReturnResourcesGoal() {return returnResourcesGoal;}
    public int getMaxResources() {return maxResources;}

    private MoveToTargetBlockGoal moveGoal;
    private SelectedTargetGoal<? extends LivingEntity> targetGoal;
    public BuildRepairGoal buildRepairGoal;
    public GatherResourcesGoal gatherResourcesGoal;
    private ReturnResourcesGoal returnResourcesGoal;

    public LivingEntity getFollowTarget() { return followTarget; }
    public boolean getHoldPosition() { return holdPosition; }
    public void setHoldPosition(boolean holdPosition) { this.holdPosition = holdPosition; }

    // if true causes moveGoal and attackGoal to work together to allow attack moving
    // moves to a block but will chase/attack nearby monsters in range up to a certain distance away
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
            SynchedEntityData.defineId(WitchUnit.class, EntityDataSerializers.STRING);

    // which scenario role does this unit use?
    public int getScenarioRoleIndex() { return this.entityData.get(scenarioRoleDataAccessor); }
    public void setScenarioRoleIndex(int index) { this.entityData.set(scenarioRoleDataAccessor, index); }
    public static final EntityDataAccessor<Integer> scenarioRoleDataAccessor =
            SynchedEntityData.defineId(WitchUnit.class, EntityDataSerializers.INT);
    
    public String getOnDeathCommand() { return this.entityData.get(onDeathCommandDataAccessor); }
    public void setOnDeathCommand(String command) { this.entityData.set(onDeathCommandDataAccessor, command); }
    public static final EntityDataAccessor<String> onDeathCommandDataAccessor =
        SynchedEntityData.defineId(WitchUnit.class, EntityDataSerializers.STRING);

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(ownerDataAccessor, "");
        this.entityData.define(scenarioRoleDataAccessor, -1);
        this.entityData.define(onDeathCommandDataAccessor, "");
    }

    @Nullable
    public ResourceCost getCost() {return ResourceCosts.WITCH;}

    public void setFollowTarget(@Nullable LivingEntity target) { this.followTarget = target; }

    // endregion

    private ThrowPotionGoal throwPotionGoal;
    public ThrowPotionGoal getThrowPotionGoal() {
        return throwPotionGoal;
    }

    // "attacking" is throwing the autocasted potion at a valid target for it (see findPotionTarget)
    // attack damage is 0 while attack speed and range follow the autocasted potion's cooldown and range
    private UnitRangedAttackGoal<? extends LivingEntity> attackGoal;
    @Override public Goal getAttackGoal() { return attackGoal; }
    @Override public Goal getAttackBuildingGoal() { return null; }
    @Override public boolean canAttackBuildings() { return false; }
    @Override public boolean getWillRetaliate() { return false; } // retaliating would ignore the potion's valid targets
    @Override public boolean getAggressiveWhenIdle() { return true; }

    private BlockPos attackMoveTarget = null;
    @Override public BlockPos getAttackMoveTarget() { return attackMoveTarget; }
    @Override public void setAttackMoveTarget(@Nullable BlockPos bp) { this.attackMoveTarget = bp; }

    private EnemySearchBehaviour attackSearchBehaviour = EnemySearchBehaviour.NONE;
    @Override public EnemySearchBehaviour getEnemySearchBehaviour() { return attackSearchBehaviour; }
    @Override public void setEnemySearchBehaviour(EnemySearchBehaviour behaviour) { attackSearchBehaviour = behaviour; }

    public int fogRevealDuration = 0;
    @Override public int getFogRevealDuration() { return fogRevealDuration; }
    @Override public void setFogRevealDuration(int duration) { fogRevealDuration = duration; }

    @Nullable
    public Ability getAutocastPotion() {
        // registerGoals() runs in the super constructor before abilities is initialised, and the goals read our attack stats
        if (abilities == null)
            return null;
        for (Ability ability : getAbilities().get())
            if (ability.isAutocasting(this))
                return ability;
        return null;
    }

    @Override
    public float getNonBaseAttacksPerSecond() {
        Ability potionAbility = getAutocastPotion();
        return potionAbility != null && potionAbility.cooldownMax > 0 ? 20f / potionAbility.cooldownMax : 0f;
    }
    @Override public float getBaseAttacksPerSecond() { return getNonBaseAttacksPerSecond(); }

    @Override
    public float getAttackRange() {
        return getAutocastPotion() != null ? getPotionThrowRange() : 0f;
    }
    @Override
    public float getBaseAttackRange() {
        Ability potionAbility = getAutocastPotion();
        return potionAbility != null ? potionAbility.range : 0f;
    }

    private static Potion getPotion(Ability potionAbility) {
        if (potionAbility instanceof ThrowLingeringHarmingPotion harming)
            return harming.potion;
        if (potionAbility instanceof ThrowLingeringRegenPotion regen)
            return regen.potion;
        if (potionAbility instanceof ThrowHealingPotion healing)
            return healing.potion;
        if (potionAbility instanceof ThrowWaterPotion water)
            return water.potion;
        return null;
    }

    private boolean isFriendly(Unit unit) {
        return unit.getOwnerName().equals(getOwnerName()) ||
                AlliancesServerEvents.isAllied(unit.getOwnerName(), getOwnerName());
    }

    // harming: non-undead enemies
    // regen: hurt friendlies
    // healing: enemy undead, then hurt non-undead friendlies
    // water: burning friendlies (fire blocks are handled by ThrowPotionGoal as they aren't entities)
    public boolean isValidPotionTarget(Ability potionAbility, LivingEntity target) {
        if (target == this || !target.isAlive() || !(target instanceof Unit unit))
            return false;
        boolean friendly = isFriendly(unit);
        boolean undead = target.getMobType() == MobType.UNDEAD;
        boolean hurt = target.getHealth() < target.getMaxHealth();

        if (potionAbility instanceof ThrowLingeringHarmingPotion)
            return !friendly && !undead;
        if (potionAbility instanceof ThrowLingeringRegenPotion)
            return friendly && hurt;
        if (potionAbility instanceof ThrowHealingPotion)
            return (!friendly && undead) || (friendly && !undead && hurt);
        if (potionAbility instanceof ThrowWaterPotion)
            return friendly && target.isOnFire();
        return false;
    }

    @Override
    public LivingEntity findClosestTarget(float targetLockRange, ServerLevel level) {
        Ability potionAbility = getAutocastPotion();
        if (potionAbility == null)
            return null;

        List<LivingEntity> targets = new ArrayList<>();
        for (LivingEntity le : MiscUtil.getEntitiesWithinRange(position(), targetLockRange, LivingEntity.class, level))
            if (isValidPotionTarget(potionAbility, le))
                targets.add(le);

        Comparator<LivingEntity> byDistance = Comparator.comparingDouble(le -> le.distanceToSqr(this));
        Comparator<LivingEntity> byHealth = Comparator.comparingDouble(le -> le.getHealth() / le.getMaxHealth());
        if (potionAbility instanceof ThrowLingeringHarmingPotion)
            targets.sort(byDistance);
        else if (potionAbility instanceof ThrowHealingPotion) // enemy undead first
            targets.sort(Comparator.comparing((LivingEntity le) -> isFriendly((Unit) le)).thenComparing(
                    (a, b) -> isFriendly((Unit) a) ? byHealth.compare(a, b) : byDistance.compare(a, b)));
        else
            targets.sort(byHealth);

        return targets.isEmpty() ? null : targets.get(0);
    }

    // drop the target once it's no longer valid for the potion, eg. it was healed or the autocast was changed
    private void dropInvalidPotionTarget() {
        LivingEntity target = getTargetGoal().getTarget();
        if (target == null || getTargetGoal().forced)
            return;
        Ability potionAbility = getAutocastPotion();
        if (potionAbility == null || !isValidPotionTarget(potionAbility, target)) {
            getTargetGoal().setTarget(null);
            getNavigation().stop();
        }
    }

    public void setPotionCooldowns() {
        for (Ability potionAbility : getAbilities().get())
            AbilityClientboundPacket.sendSetCooldownPacket(getId(), potionAbility.action, potionAbility.cooldownMax);
    }

    // the attack goal's cooldown mirrors the autocasted potion's remaining cooldown, so manual throws also delay attacks
    private void syncAttackCooldown() {
        if (attackGoal != null) {
            Ability potionAbility = getAutocastPotion();
            attackGoal.setAttackCooldown(potionAbility != null ? (int) Math.max(0, potionAbility.getCooldown(this)) : 0);
        }
    }

    @Override
    public void performUnitRangedAttack(LivingEntity pTarget, float velocity) {
        Ability potionAbility = getAutocastPotion();
        if (level().isClientSide() || potionAbility == null)
            return;
        if (!potionAbility.isOffCooldown(this)) {
            syncAttackCooldown();
            return;
        }
        throwPotion(pTarget.position(), getPotion(potionAbility));
        setPotionCooldowns();
    }

    final static public float maxHealth = 40.0f;
    final static public float armorValue = 0.0f;
    final static public float movementSpeed = 0.25f;
    final static public double magicDamageResist = 0.6d;
    final static public float aggroRange = 12; // potion range + 4
    public int maxResources = 100;

    final static public int LINGERING_POTION_DURATION = 5 * ResourceCost.TICKS_PER_SECOND;
    final static public int LINGERING_POTION_DURATION_EXTENDED = 10 * ResourceCost.TICKS_PER_SECOND;

    private Abilities abilities = ABILITIES.clone();
    private final List<ItemStack> items = new ArrayList<>();

    public WitchUnit(EntityType<? extends Witch> entityType, Level level) {
        super(entityType, level);

        updateAbilityButtons();
    }

    @Override
    public float getDamageAfterMagicAbsorb(DamageSource pSource, float pDamage) {
        pDamage = super.getDamageAfterMagicAbsorb(pSource, pDamage);
        if (pSource.is(DamageTypeTags.WITCH_RESISTANT_TO)) {
            pDamage *= 2.67; // 0.4 (60% less damage) after super's * 0.15
        }
        else if (MiscUtil.isMagicDamage(pSource)) {
            pDamage *= (1 - getUnitMagicArmorPercentage());
        }
        return pDamage;
    }

    public int getPotionThrowRange() {
        if (GarrisonableBuildingAddon.getGarrison(this) != null)
            return 16;
        return 8;
    }

    @Override
    public boolean removeWhenFarAway(double d) { return false; }

    public void throwPotion(Vec3 targetBp, Potion potion) {
        ThrownPotion thrownPotion = new ThrownPotion(this.level(), this);

        if (potion == Potions.STRONG_HARMING || potion == Potions.STRONG_REGENERATION)
            thrownPotion.setItem(PotionUtils.setPotion(new ItemStack(Items.LINGERING_POTION), potion));
        else
            thrownPotion.setItem(PotionUtils.setPotion(new ItemStack(Items.SPLASH_POTION), potion));

        Vec3 dMove = targetBp.subtract(this.getEyePosition())
                .multiply(1,0,1)
                .scale(0.05)
                .add(0,0.5,0);
        thrownPotion.setDeltaMovement(dMove);

        if (!this.isSilent())
            this.level().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.WITCH_THROW, this.getSoundSource(), 1.0F, 0.8F + this.random.nextFloat() * 0.4F);
        this.level().addFreshEntity(thrownPotion);
    }

    @Override // prevent vanilla logic for picking up items
    protected void pickUpItem(ItemEntity pItemEntity) { }

    public static AttributeSupplier.Builder createAttributes() {
        return Unit.createDefaultAttributes()
                .add(Attributes.MOVEMENT_SPEED, WitchUnit.movementSpeed)
                .add(Attributes.MAX_HEALTH, WitchUnit.maxHealth)
                .add(Attributes.FOLLOW_RANGE, Unit.getFollowRange())
                .add(Attributes.ARMOR, WitchUnit.armorValue)
                .add(Attributes.ATTACK_DAMAGE, 0)
                .add(AttributeRegistrar.ATTACK_DAMAGE.get(), 0)
                .add(AttributeRegistrar.ATTACKS_PER_SECOND.get(), 0) // overridden by the autocasted potion's cooldown
                .add(AttributeRegistrar.ATTACK_RANGE.get(), 0) // overridden by the autocasted potion's range
                .add(AttributeRegistrar.AGGRO_RANGE.get(), aggroRange)
                .add(AttributeRegistrar.SIGHT_RANGE.get(), Unit.DEFAULT_SIGHT_RANGE)
                .add(AttributeRegistrar.RANGED_DAMAGE_RESIST.get(), 0)
                .add(AttributeRegistrar.MAGIC_DAMAGE_RESIST.get(), magicDamageResist);
    }

    public void tick() {
        this.setCanPickUpLoot(true);
        super.tick();
        Unit.tick(this);
        AttackerUnit.tick(this);
        this.throwPotionGoal.tick();
        if (!level().isClientSide() && tickCount % 10 == 0)
            dropInvalidPotionTarget();
        PromoteIllager.checkAndApplyBuff(this);

        if (level().isClientSide() && HudClientEvents.hudSelectedEntity == this) {
            if (!lastOnPos.equals(getOnPos())) {
                updateHighlightBps(level());
            }
            lastOnPos = getOnPos();
        }
    }

    @Override
    public void remove(@NotNull RemovalReason pReason) {
        this.runOnDeathCommand(pReason);
        super.remove(pReason);
    }

    private Set<BlockPos> highlightBps = new HashSet<>();
    private BlockPos lastOnPos = new BlockPos(0,0,0);

    @Override public Set<BlockPos> getHighlightBps() { return highlightBps; }
    @Override public void setHighlightBps(Set<BlockPos> bps) { highlightBps = bps; }

    @Override
    public void addAdditionalSaveData(@NotNull CompoundTag pCompound) {
        super.addAdditionalSaveData(pCompound);
        this.addUnitSaveData(pCompound);
    }

    @Override
    public void readAdditionalSaveData(@NotNull CompoundTag pCompound) {
        super.readAdditionalSaveData(pCompound);
        this.readUnitSaveData(pCompound);
    }

    public void initialiseGoals() {
        this.usePortalGoal = new UsePortalGoal(this);
        this.moveGoal = new MoveToTargetBlockGoal(this, false, 0);
        this.targetGoal = new SelectedTargetGoal<>(this, true, true);
        this.garrisonGoal = new GarrisonGoal(this);
        this.itemGoal = new UnitItemGoal(this);
        this.returnResourcesGoal = new ReturnResourcesGoal(this);
        this.throwPotionGoal = new ThrowPotionGoal(this);
        this.attackGoal = new UnitRangedAttackGoal<>(this, 1);
    }

    @Override
    public void resetBehaviours() {
        this.throwPotionGoal.stop();
    }

    @Override
    protected void registerGoals() {
        initialiseGoals();
        this.goalSelector.addGoal(2, usePortalGoal);

        this.goalSelector.addGoal(1, new FloatGoal(this));
        this.goalSelector.addGoal(2, returnResourcesGoal);
        this.targetSelector.addGoal(2, targetGoal);
        this.goalSelector.addGoal(2, attackGoal);
        this.goalSelector.addGoal(2, throwPotionGoal);
        this.goalSelector.addGoal(2, garrisonGoal);
        this.goalSelector.addGoal(3, moveGoal);
        this.goalSelector.addGoal(4, new RandomLookAroundUnitGoal(this));
    }

    @Override
    public void aiStep() {
        super.aiStep();

        // prevent drinking potions as defined by vanilla code
        if (this.getItemBySlot(EquipmentSlot.MAINHAND) != ItemStack.EMPTY) {
            this.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
            this.setUsingItem(false);
            AttributeInstance attr = this.getAttribute(Attributes.MOVEMENT_SPEED);
            if (attr != null) {
                attr.removeModifier(Witch.SPEED_MODIFIER_DRINKING);
                this.getEntityData().set(Witch.DATA_USING_ITEM, false);
            }
        }
    }
}
