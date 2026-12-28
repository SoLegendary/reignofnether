package com.solegendary.reignofnether.unit.units.monsters;

import com.solegendary.reignofnether.unit.UnitRole;

import com.solegendary.reignofnether.ability.Abilities;
import com.solegendary.reignofnether.ability.Ability;
import com.solegendary.reignofnether.ability.abilities.SonicBoom;
import com.solegendary.reignofnether.building.BuildingPlacement;
import com.solegendary.reignofnether.blocks.RangeIndicator;
import com.solegendary.reignofnether.building.buildings.placements.SculkCatalystPlacement;
import com.solegendary.reignofnether.building.production.ProductionItems;
import com.solegendary.reignofnether.hud.HudClientEvents;
import com.solegendary.reignofnether.keybinds.Keybindings;
import com.solegendary.reignofnether.registrars.AttributeRegistrar;
import com.solegendary.reignofnether.research.ResearchClient;
import com.solegendary.reignofnether.research.ResearchServerEvents;
import com.solegendary.reignofnether.research.researchItems.ResearchSculkAmplifiers;
import com.solegendary.reignofnether.resources.ResourceCost;
import com.solegendary.reignofnether.resources.ResourceCosts;
import com.solegendary.reignofnether.unit.Checkpoint;
import com.solegendary.reignofnether.unit.EnemySearchBehaviour;
import com.solegendary.reignofnether.unit.Relationship;
import com.solegendary.reignofnether.unit.UnitServerEvents;
import com.solegendary.reignofnether.unit.goals.*;
import com.solegendary.reignofnether.unit.interfaces.AttackerUnit;
import com.solegendary.reignofnether.unit.interfaces.Unit;
import com.solegendary.reignofnether.registrars.MobEffectRegistrar;
import com.solegendary.reignofnether.util.MiscUtil;
import it.unimi.dsi.fastutil.objects.Object2ObjectArrayMap;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.joml.Vector3d;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class WardenUnit extends Warden implements Unit, AttackerUnit, RangeIndicator {

    // what the AI uses this unit for and how it counters it (UnitRole)
    public static final Set<UnitRole> ROLES = Set.of(UnitRole.FRONTLINE);

    @Override
    public Set<UnitRole> getUnitRoles() {
        return ROLES;
    }
    public static final Abilities ABILITIES = new Abilities();
    static {
        ABILITIES.add(new SonicBoom(), Keybindings.abilitySlot1);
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
            SynchedEntityData.defineId(WardenUnit.class, EntityDataSerializers.STRING);

    // which scenario role does this unit use?
    public int getScenarioRoleIndex() { return this.entityData.get(scenarioRoleDataAccessor); }
    public void setScenarioRoleIndex(int index) { this.entityData.set(scenarioRoleDataAccessor, index); }
    public static final EntityDataAccessor<Integer> scenarioRoleDataAccessor =
            SynchedEntityData.defineId(WardenUnit.class, EntityDataSerializers.INT);
    
    public String getOnDeathCommand() { return this.entityData.get(onDeathCommandDataAccessor); }
    public void setOnDeathCommand(String command) { this.entityData.set(onDeathCommandDataAccessor, command); }
    public static final EntityDataAccessor<String> onDeathCommandDataAccessor =
        SynchedEntityData.defineId(WardenUnit.class, EntityDataSerializers.STRING);

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(ownerDataAccessor, "");
        this.entityData.define(scenarioRoleDataAccessor, -1);
        this.entityData.define(onDeathCommandDataAccessor, "");
    }

    // combat stats
    public boolean getWillRetaliate() {return willRetaliate;}
    public boolean getAggressiveWhenIdle() {return aggressiveWhenIdle && !isVehicle();}

    @Nullable
    public ResourceCost getCost() {return ResourceCosts.WARDEN;}
    public boolean canAttackBuildings() {return getAttackBuildingGoal() != null;}

    public void setAttackMoveTarget(@Nullable BlockPos bp) { this.attackMoveTarget = bp; }
    public void setFollowTarget(@Nullable LivingEntity target) { this.followTarget = target; }

    // endregion

    final static public float attackDamage = 8.0f;
    final static public float attacksPerSecond = 0.6f;
    final static public float maxHealth = 150.0f;
    final static public float armorValue = 0.0f;
    final static public float movementSpeed = 0.28f;
    final static public float attackRange = 2; // only used by ranged units or melee building attackers
    final static public float aggroRange = 10;
    final static public boolean willRetaliate = true; // will attack when hurt by an enemy
    final static public boolean aggressiveWhenIdle = true;

    public int maxResources = 100;

    private AbstractMeleeAttackUnitGoal attackGoal;
    private MeleeAttackBuildingGoal attackBuildingGoal;
    private SonicBoomGoal sonicBoomGoal;

    public SonicBoomGoal getSonicBoomGoal() { return sonicBoomGoal; }

    @Nullable
    public SonicBoom getSonicBoom() {
        for (Ability ability : getAbilities().get())
            if (ability instanceof SonicBoom sonicBoom)
                return sonicBoom;
        return null;
    }

    private Abilities abilities = ABILITIES.clone();
    private final List<ItemStack> items = new ArrayList<>();

    public static final float SONIC_BOOM_DAMAGE = 75f;
    public static final int SONIC_BOOM_RANGE = 10;
    public static final int SONIC_BOOM_WINDUP_TICKS = 2 * ResourceCost.TICKS_PER_SECOND;

    public WardenUnit(EntityType<? extends Warden> entityType, Level level) {
        super(entityType, level);

        updateAbilityButtons();
    }

    @Override
    public boolean removeWhenFarAway(double d) { return false; }

    @Override // prevent vanilla logic for picking up items
    protected void pickUpItem(ItemEntity pItemEntity) { }

    public static AttributeSupplier.Builder createAttributes() {
        return Unit.createDefaultAttributes()
                .add(Attributes.MOVEMENT_SPEED, WardenUnit.movementSpeed)
                .add(Attributes.ATTACK_DAMAGE, WardenUnit.attackDamage)
                .add(Attributes.ARMOR, WardenUnit.armorValue)
                .add(Attributes.MAX_HEALTH, WardenUnit.maxHealth)
                .add(Attributes.FOLLOW_RANGE, Unit.getFollowRange())
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.ATTACK_KNOCKBACK, 1.5)
                .add(AttributeRegistrar.ATTACK_DAMAGE.get(), attackDamage)
                .add(AttributeRegistrar.ATTACKS_PER_SECOND.get(), attacksPerSecond)
                .add(AttributeRegistrar.ATTACK_RANGE.get(), attackRange)
                .add(AttributeRegistrar.AGGRO_RANGE.get(), aggroRange)
                .add(AttributeRegistrar.SIGHT_RANGE.get(), 12)
                .add(AttributeRegistrar.RANGED_DAMAGE_RESIST.get(), 0)
                .add(AttributeRegistrar.MAGIC_DAMAGE_RESIST.get(), 0);
    }

    // override new AI types and use unit goals instead
    @Override
    protected void customServerAiStep() { }
    @Override
    public void increaseAngerAt(@Nullable Entity pEntity, int pOffset, boolean pPlayListeningSound) {}
    @Override
    public LivingEntity getTarget() { return this.targetGoal.getTarget(); }
    @Override
    public void setAttackTarget(LivingEntity pAttackTarget) { }

    public void tick() {
        this.setCanPickUpLoot(true);
        super.tick();
        Unit.tick(this);
        AttackerUnit.tick(this);
        this.sonicBoomGoal.tick();
        tickSonicBoomAutocast();

        if (level().isClientSide() && HudClientEvents.hudSelectedEntity == this) {
            if (!lastOnPos.equals(getOnPos())) {
                updateHighlightBps(level());
            }
            lastOnPos = getOnPos();
        }
    }

    // fires at the closest enemy unit in range while idle, attack moving or auto-attacking (but not on a forced attack or move)
    private void tickSonicBoomAutocast() {
        if (level().isClientSide())
            return;

        // stand still while winding up, as the melee attack goal and attack-moving would otherwise walk us around
        if (sonicBoomGoal.isCasting()) {
            getMoveGoal().stopMoving();
            return;
        }

        SonicBoom sonicBoom = getSonicBoom();
        if (sonicBoom == null || tickCount % 4 != 0 || !sonicBoom.isAutocasting(this) || !sonicBoom.isOffCooldown(this) ||
                isCasting() || isChanneling() || hasEffect(MobEffectRegistrar.STUN.get()))
            return;

        boolean autoAttacking = hasLivingTarget() && !getTargetGoal().forced;
        if (!isIdle() && getAttackMoveTarget() == null && !autoAttacking)
            return;

        LivingEntity target = MiscUtil.findClosestAttackableEntity(this, SONIC_BOOM_RANGE, (ServerLevel) level());
        if (target instanceof Unit)
            sonicBoom.use(level(), this, target);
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

    @Override
    public SunlightEffect getSunlightEffect() {
        return SunlightEffect.SLOWNESS_II;
    }

    public void initialiseGoals() {
        this.usePortalGoal = new UsePortalGoal(this);
        this.moveGoal = new MoveToTargetBlockGoal(this, false, 0);
        this.targetGoal = new SelectedTargetGoal<>(this, true, true);
        this.itemGoal = new UnitItemGoal(this);
        this.attackGoal = new MeleeAttackUnitGoal(this, false);
        this.attackBuildingGoal = new MeleeAttackBuildingGoal(this);
        this.returnResourcesGoal = new ReturnResourcesGoal(this);
        this.sonicBoomGoal = new SonicBoomGoal(this, SONIC_BOOM_WINDUP_TICKS, SONIC_BOOM_RANGE, this::doEntitySonicBoom, this::doBuildingSonicBoom);
    }

    @Override
    protected void registerGoals() {
        initialiseGoals();
        this.goalSelector.addGoal(2, usePortalGoal);

        // movegoal must be lower priority than attacks so that attack-moving works correctly
        this.goalSelector.addGoal(1, new FloatGoal(this));
        this.goalSelector.addGoal(2, sonicBoomGoal);
        this.goalSelector.addGoal(2, attackGoal);
        this.goalSelector.addGoal(2, attackBuildingGoal);
        this.targetSelector.addGoal(2, targetGoal);
        this.goalSelector.addGoal(3, moveGoal);
        this.goalSelector.addGoal(4, new RandomLookAroundUnitGoal(this));
    }

    @Override
    public void resetBehaviours() {
        this.sonicBoomAnimationState.stop();
        this.sonicBoomGoal.stop();
    }

    public void doEntitySonicBoom(LivingEntity targetEntity) {
        doEntitySonicBoom(targetEntity, this.position().add(0, 1.6, 0), 1.0f);
    }

    public void doEntitySonicBoom(LivingEntity targetEntity, Vec3 startPos, float damageMult) {
        Vec3 targetPos = targetEntity.getEyePosition().subtract(startPos);
        Vec3 normTargetPos = targetPos.normalize();

        this.playSound(SoundEvents.WARDEN_SONIC_BOOM, 3.0F, 1.0F);
        if (!this.level().isClientSide()) {
            ServerLevel level = (ServerLevel) this.level();
            for(int i = 1; i < Mth.floor(targetPos.length()) + 5; ++i) {
                Vec3 particlePos = startPos.add(normTargetPos.scale(i));
                level.sendParticles(ParticleTypes.SONIC_BOOM, particlePos.x, particlePos.y, particlePos.z, 1, 0,0,0,0);
            }
        }
        targetEntity.hurt(damageSources().sonicBoom(this), SONIC_BOOM_DAMAGE * damageMult);
        double knockbackY = 0.5 * (1.0 - targetEntity.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE));
        double knockbackXZ = 2.0 * (1.0 - targetEntity.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE));
        targetEntity.push(normTargetPos.x() * knockbackXZ, normTargetPos.y() * knockbackY, normTargetPos.z() * knockbackXZ);
    }

    public void doBuildingSonicBoom(BuildingPlacement targetBuilding) {
        Vec3 startPos = this.position().add(0, 1.6, 0);
        Vec3 targetPos = new Vec3(
                targetBuilding.centrePos.getX() + 0.5f,
                targetBuilding.minCorner.getY() + 1.5f,
                targetBuilding.centrePos.getZ() + 0.5f)
                .subtract(startPos);
        Vec3 normTargetPos = targetPos.normalize();

        this.playSound(SoundEvents.WARDEN_SONIC_BOOM, 3.0F, 1.0F);
        if (!this.level().isClientSide()) {
            ServerLevel level = (ServerLevel) this.level();
            for(int i = 1; i < Mth.floor(targetPos.length()) + 7; ++i) {
                Vec3 particlePos = startPos.add(normTargetPos.scale(i));
                level.sendParticles(ParticleTypes.SONIC_BOOM, particlePos.x, particlePos.y, particlePos.z, 1, 0,0,0,0);
            }
        }
        boolean hasResearch;
        if (this.level().isClientSide())
            hasResearch = ResearchClient.hasResearch(ProductionItems.RESEARCH_SCULK_AMPLIFIERS);
        else
            hasResearch = ResearchServerEvents.playerHasResearch(getOwnerName(), ProductionItems.RESEARCH_SCULK_AMPLIFIERS);

        if (hasResearch && targetBuilding instanceof SculkCatalystPlacement && targetBuilding.isBuilt) {
            List<Mob> nearbyEnemies = new ArrayList<>();
            for (Mob mob : MiscUtil.getEntitiesWithinRange(
                    new Vector3d(targetBuilding.centrePos.getX(), targetBuilding.centrePos.getY(), targetBuilding.centrePos.getZ()),
                    ResearchSculkAmplifiers.SPLIT_BOOM_RANGE, Mob.class, this.level())) {
                if (mob instanceof Unit &&
                    UnitServerEvents.getUnitToEntityRelationship(this, mob) == Relationship.HOSTILE) {
                    nearbyEnemies.add(mob);
                }
            }

            for (int i = 0; i < ResearchSculkAmplifiers.SPLIT_BOOM_AMOUNT; i++)
                if (nearbyEnemies.size() > i)
                    doEntitySonicBoom(nearbyEnemies.get(i), Vec3.atCenterOf(targetBuilding.centrePos), ResearchSculkAmplifiers.SPLIT_BOOM_DAMAGE_MULT);
        }
        else if (!(targetBuilding instanceof SculkCatalystPlacement)) {
            float damage = (SONIC_BOOM_DAMAGE * targetBuilding.getMagicDamageMult());
            targetBuilding.damage(damage);
        }
    }

    public void startSonicBoomAnimation() {
        this.sonicBoomAnimationState.start(this.tickCount);
    }

    public void stopSonicBoomAnimation() {
        this.sonicBoomAnimationState.stop();
    }




}
