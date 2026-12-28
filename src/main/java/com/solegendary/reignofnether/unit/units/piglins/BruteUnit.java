package com.solegendary.reignofnether.unit.units.piglins;

import com.solegendary.reignofnether.unit.UnitRole;
import java.util.Set;

import com.solegendary.reignofnether.ability.Abilities;
import com.solegendary.reignofnether.ability.Ability;
import com.solegendary.reignofnether.ability.abilities.Bloodlust;
import com.solegendary.reignofnether.ability.abilities.ToggleShield;
import com.solegendary.reignofnether.building.BuildingPlacement;
import com.solegendary.reignofnether.building.BuildingUtils;
import com.solegendary.reignofnether.building.buildings.piglins.BasaltSprings;
import com.solegendary.reignofnether.building.buildings.piglins.FlameSanctuary;
import com.solegendary.reignofnether.building.buildings.piglins.PiglinMarket;
import com.solegendary.reignofnether.building.production.ProductionItems;
import com.solegendary.reignofnether.hud.TooltipColours;
import com.solegendary.reignofnether.keybinds.Keybindings;
import com.solegendary.reignofnether.registrars.AttributeRegistrar;
import com.solegendary.reignofnether.research.ResearchServerEvents;
import com.solegendary.reignofnether.resources.ResourceCost;
import com.solegendary.reignofnether.resources.ResourceCosts;
import com.solegendary.reignofnether.unit.Checkpoint;
import com.solegendary.reignofnether.unit.EnemySearchBehaviour;
import com.solegendary.reignofnether.unit.Relationship;
import com.solegendary.reignofnether.unit.UnitServerEvents;
import com.solegendary.reignofnether.unit.goals.*;
import com.solegendary.reignofnether.unit.interfaces.AttackerUnit;
import com.solegendary.reignofnether.unit.interfaces.Unit;

import com.solegendary.reignofnether.util.MiscUtil;
import it.unimi.dsi.fastutil.objects.Object2ObjectArrayMap;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.piglin.PiglinBrute;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

import static com.ibm.icu.impl.ValidIdentifiers.Datatype.unit;
import static com.solegendary.reignofnether.util.MiscUtil.fcs;

public class BruteUnit extends PiglinBrute implements Unit, AttackerUnit {

    // what the AI uses this unit for and how it counters it (UnitRole)
    public static final Set<UnitRole> ROLES = Set.of(UnitRole.FRONTLINE);

    @Override
    public Set<UnitRole> getUnitRoles() {
        return ROLES;
    }
    public static final Abilities ABILITIES = new Abilities();
    static {
        ABILITIES.add(new ToggleShield(), Keybindings.abilitySlot1);
        ABILITIES.add(new Bloodlust(), Keybindings.abilitySlot2);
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
    public ReturnResourcesGoal getReturnResourcesGoal() {return returnResourcesGoal;}
    public int getMaxResources() {return maxResources;}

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
            SynchedEntityData.defineId(BruteUnit.class, EntityDataSerializers.STRING);

    // which scenario role does this unit use?
    public int getScenarioRoleIndex() { return this.entityData.get(scenarioRoleDataAccessor); }
    public void setScenarioRoleIndex(int index) { this.entityData.set(scenarioRoleDataAccessor, index); }
    public static final EntityDataAccessor<Integer> scenarioRoleDataAccessor =
            SynchedEntityData.defineId(BruteUnit.class, EntityDataSerializers.INT);
    
    public String getOnDeathCommand() { return this.entityData.get(onDeathCommandDataAccessor); }
    public void setOnDeathCommand(String command) { this.entityData.set(onDeathCommandDataAccessor, command); }
    public static final EntityDataAccessor<String> onDeathCommandDataAccessor =
        SynchedEntityData.defineId(BruteUnit.class, EntityDataSerializers.STRING);

    public boolean isHoldingUpShield() { return this.entityData.get(holdingUpShieldAccessor); }
    public void setHoldingUpShield(boolean value) { this.entityData.set(holdingUpShieldAccessor, value); }
    public static final EntityDataAccessor<Boolean> holdingUpShieldAccessor =
            SynchedEntityData.defineId(BruteUnit.class, EntityDataSerializers.BOOLEAN);

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(ownerDataAccessor, "");
        this.entityData.define(scenarioRoleDataAccessor, -1);
        this.entityData.define(onDeathCommandDataAccessor, "");
        this.entityData.define(holdingUpShieldAccessor, false);
    }

    @Override
    public float getSpeedModifier() {
        if (isHoldingUpShield()) {
            return ToggleShield.MOVESPEED_MULTIPLIER;
        }
        return 1.0f;
    }

    @Nullable
    public ResourceCost getCost() {return ResourceCosts.BRUTE;}
    public boolean getWillRetaliate() {return willRetaliate;}
    public boolean getAggressiveWhenIdle() {return aggressiveWhenIdle && !isVehicle();}
    public float getUnitAttackDamage() {return AttackerUnit.super.getUnitAttackDamage() + getSharpnessLevel();}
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

    final static public float attackDamage = 5.0f;
    final static public float attacksPerSecond = 0.5f;
    final static public float attackRange = 2; // only used by ranged units or melee building attackers
    final static public float aggroRange = 10;
    final static public boolean willRetaliate = true; // will attack when hurt by an enemy
    final static public boolean aggressiveWhenIdle = true;
    final static public float maxHealth = 55.0f;
    final static public float armorValue = 0.0f;
    final static public float movementSpeed = 0.28f;
    final static public float rangedDamageResist = 0.2f;

    public int maxResources = 100;

    private Abilities abilities = ABILITIES.clone();
    private final List<ItemStack> items = new ArrayList<>();

    public BruteUnit(EntityType<? extends PiglinBrute> entityType, Level level) {
        super(entityType, level);
        updateAbilityButtons();
    }

    @Override
    public double getUnitRangedArmorPercentage() {
        double baseResist = Unit.super.getUnitRangedArmorPercentage();
        if (isHoldingUpShield()) {
            return 1 - ((1 - ToggleShield.PROJECTILE_DAMAGE_RESIST) * (1 - baseResist));
        } else {
            return baseResist;
        }
    }

    public void toggleShield() {
        if (this.getItemBySlot(EquipmentSlot.OFFHAND).getItem() != Items.SHIELD)
            return;

        setHoldingUpShield(!isHoldingUpShield());
        if (!level().isClientSide()) {
            BlockPos bp = getMoveGoal().getMoveTarget();
            getMoveGoal().stopMoving();
            getMoveGoal().setMoveTarget(bp);
        }
    }

    @Override
    protected boolean onSoulSpeedBlock() {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double d) { return false; }

    public static AttributeSupplier.Builder createAttributes() {
        return Unit.createDefaultAttributes()
                .add(Attributes.ATTACK_DAMAGE, BruteUnit.attackDamage)
                .add(Attributes.MOVEMENT_SPEED, BruteUnit.movementSpeed)
                .add(Attributes.MAX_HEALTH, BruteUnit.maxHealth)
                .add(Attributes.FOLLOW_RANGE, Unit.getFollowRange())
                .add(Attributes.ARMOR, BruteUnit.armorValue)
                .add(AttributeRegistrar.ATTACK_DAMAGE.get(), attackDamage)
                .add(AttributeRegistrar.ATTACKS_PER_SECOND.get(), attacksPerSecond)
                .add(AttributeRegistrar.ATTACK_RANGE.get(), attackRange)
                .add(AttributeRegistrar.AGGRO_RANGE.get(), aggroRange)
                .add(AttributeRegistrar.SIGHT_RANGE.get(), Unit.DEFAULT_SIGHT_RANGE)
                .add(AttributeRegistrar.RANGED_DAMAGE_RESIST.get(), rangedDamageResist)
                .add(AttributeRegistrar.MAGIC_DAMAGE_RESIST.get(), 0);
    }

    @Override
    public boolean isLeftHanded() { return false; }
    @Override // prevent vanilla logic for picking up items
    protected void pickUpItem(ItemEntity pItemEntity) { }
    @Override
    public boolean isConverting() { return false; }
    @Override
    protected void customServerAiStep() { }
    @Override
    public LivingEntity getTarget() {
        return this.targetGoal.getTarget();
    }

    public void tick() {
        this.setCanPickUpLoot(true);
        super.tick();
        Unit.tick(this);
        AttackerUnit.tick(this);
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
        pCompound.putBoolean("isHoldingupShield", isHoldingUpShield());
    }

    @Override
    public void readAdditionalSaveData(@NotNull CompoundTag pCompound) {
        super.readAdditionalSaveData(pCompound);
        this.readUnitSaveData(pCompound);
        if (pCompound.contains("isHoldingupShield"))
            setHoldingUpShield(pCompound.getBoolean("isHoldingupShield"));
    }

    public void initialiseGoals() {
        this.usePortalGoal = new UsePortalGoal(this);
        this.moveGoal = new MoveToTargetBlockGoal(this, false, 0);
        this.targetGoal = new SelectedTargetGoal<>(this, true, true);
        this.garrisonGoal = new GarrisonGoal(this);
        this.itemGoal = new UnitItemGoal(this);
        this.attackGoal = new MeleeAttackUnitGoal(this, false);
        this.attackBuildingGoal = new MeleeAttackBuildingGoal(this);
        this.returnResourcesGoal = new ReturnResourcesGoal(this);

    }

    @Override
    protected void registerGoals() {
        initialiseGoals();
        this.goalSelector.addGoal(2, usePortalGoal);
        this.goalSelector.addGoal(1, new FloatGoal(this));
        this.goalSelector.addGoal(2, attackGoal);
        this.goalSelector.addGoal(2, returnResourcesGoal);
        this.goalSelector.addGoal(2, garrisonGoal);
        this.targetSelector.addGoal(2, targetGoal);
        this.goalSelector.addGoal(3, moveGoal);
        this.goalSelector.addGoal(4, new RandomLookAroundUnitGoal(this));
    }

    @Override
    public void setupEquipmentAndUpgradesClient() {

    }

    @Override
    public void setupEquipmentAndUpgradesServer() {
        if (!hasEnchantedNetheriteSword()) {
            ItemStack swordStack = new ItemStack(Items.GOLDEN_SWORD);
            AttributeModifier mod = new AttributeModifier(UUID.randomUUID().toString(), 0, AttributeModifier.Operation.ADDITION);
            swordStack.addAttributeModifier(Attributes.ATTACK_DAMAGE, mod, EquipmentSlot.MAINHAND);
            this.setItemSlot(EquipmentSlot.MAINHAND, swordStack);
        }
        if (ResearchServerEvents.playerHasResearch(this.getOwnerName(), ProductionItems.RESEARCH_BRUTE_SHIELDS)) {
            ItemStack shieldStack = new ItemStack(Items.SHIELD);
            this.setItemSlot(EquipmentSlot.OFFHAND, shieldStack);
        }
    }

    @Override
    public boolean fireImmune() {
        BuildingPlacement bpl = BuildingUtils.findBuilding(level().isClientSide(), getOnPos());
        return super.fireImmune() ||
                (bpl != null && (bpl.getBuilding() instanceof FlameSanctuary ||
                        bpl.getBuilding() instanceof BasaltSprings ||
                        bpl.getBuilding() instanceof PiglinMarket));
    }

    public boolean hasNetheriteChestplate() {
        ItemStack itemStack = this.getItemBySlot(EquipmentSlot.CHEST);
        return itemStack.getItem() == Items.NETHERITE_CHESTPLATE;
    }

    public boolean hasEnchantedNetheriteSword() {
        ItemStack itemStack = this.getItemBySlot(EquipmentSlot.MAINHAND);
        return itemStack.getItem() == Items.NETHERITE_SWORD && itemStack.isEnchanted();
    }

    @Override
    public boolean canPickUpEquipment(ItemStack itemStack) {
        Item item = itemStack.getItem();
        return (item == Items.GOLDEN_CHESTPLATE ||
                item == Items.GOLDEN_LEGGINGS ||
                item == Items.GOLDEN_BOOTS ||
                item == Items.GOLDEN_HELMET ||
                item == Items.NETHERITE_CHESTPLATE ||
                item == Items.NETHERITE_LEGGINGS ||
                item == Items.NETHERITE_BOOTS ||
                item == Items.NETHERITE_HELMET ||
                item == Items.NETHERITE_SWORD) &&
                getItemBySlot(getEquipmentSlotForItem(itemStack)).getItem() != item;
    }

    @Override
    public void onPickupEquipment(ItemStack itemStack) {
        if (itemStack.getItem() == Items.NETHERITE_SWORD) {
            AttributeModifier mod = new AttributeModifier(UUID.randomUUID().toString(), 2, AttributeModifier.Operation.ADDITION);
            itemStack.addAttributeModifier(Attributes.ATTACK_DAMAGE, mod, EquipmentSlot.MAINHAND);
        }
        setItemSlot(getEquipmentSlotForItem(itemStack), itemStack);
    }

    private static final float SWEEPING_EDGE_DAMAGE_MULT_PER_LEVEL = 0.25f;
    private static final int SWEEPING_EDGE_TARGETS = 2;

    private float hitDamageMultiplier = 1f;
    @Override public float getHitDamageMultiplier() { return hitDamageMultiplier; }

    public int getSweepingEdgeLevel() {
        return getItemBySlot(EquipmentSlot.MAINHAND).getEnchantmentLevel(Enchantments.SWEEPING_EDGE);
    }

    @Override
    public boolean doHurtTarget(@NotNull Entity pEntity) {
        boolean hurt = super.doHurtTarget(pEntity);
        int sweepingEdgeLevel = getSweepingEdgeLevel();
        if (hurt && sweepingEdgeLevel > 0 && level() instanceof ServerLevel serverLevel)
            sweepingEdgeAttack(serverLevel, pEntity, sweepingEdgeLevel);
        return hurt;
    }

    private void sweepingEdgeAttack(ServerLevel serverLevel, Entity primaryTarget, int sweepingEdgeLevel) {
        float damage = getUnitAttackDamage() * SWEEPING_EDGE_DAMAGE_MULT_PER_LEVEL * sweepingEdgeLevel;

        List<LivingEntity> targets = serverLevel.getEntitiesOfClass(LivingEntity.class,
                primaryTarget.getBoundingBox().inflate(1.0, 0.25, 1.0),
                le -> le != this && le != primaryTarget && le.isAlive() && le instanceof Unit unit &&
                        !MiscUtil.isAlliedOrOwned(level(), unit.getOwnerName(), getOwnerName()));
        targets.sort(Comparator.comparingDouble(le -> le.distanceToSqr(primaryTarget)));

        hitDamageMultiplier = SWEEPING_EDGE_DAMAGE_MULT_PER_LEVEL * sweepingEdgeLevel;
        try {
            for (LivingEntity target : targets.subList(0, Math.min(targets.size(), SWEEPING_EDGE_TARGETS)))
                target.hurt(damageSources().mobAttack(this), damage);
        } finally {
            hitDamageMultiplier = 1f;
        }

        double dx = -Mth.sin(getYRot() * Mth.DEG_TO_RAD);
        double dz = Mth.cos(getYRot() * Mth.DEG_TO_RAD);
        serverLevel.sendParticles(ParticleTypes.SWEEP_ATTACK, getX() + dx, getY(0.75), getZ() + dz, 0, dx, 0, dz, 0);
    }

    @Override
    public List<FormattedCharSequence> getAttackDamageStatTooltip() {
        return hasEnchantedNetheriteSword() ? List.of(
                fcs(I18n.get("unitstats.reignofnether.attack_damage"), true),
                fcs(I18n.get("unitstats.reignofnether.attack_damage_sweeping_edge",
                        (int) (SWEEPING_EDGE_DAMAGE_MULT_PER_LEVEL * Math.max(1, getSweepingEdgeLevel()) * 100), SWEEPING_EDGE_TARGETS))
        ) : List.of(
                fcs(I18n.get("unitstats.reignofnether.attack_damage"), true)
        );
    }

    public int getSharpnessLevel() {
        ItemStack itemStack = this.getItemBySlot(EquipmentSlot.MAINHAND);
        return itemStack.getEnchantmentLevel(Enchantments.SHARPNESS);
    }

    @Override
    public int getDamageTooltipColour() {
        return (hasEnchantedNetheriteSword() || getSharpnessLevel() > 0) ? TooltipColours.GREEN : TooltipColours.WHITE;
    }
}
