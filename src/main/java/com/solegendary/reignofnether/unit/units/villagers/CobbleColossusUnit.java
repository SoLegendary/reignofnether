package com.solegendary.reignofnether.unit.units.villagers;

import com.solegendary.reignofnether.ability.Abilities;
import com.solegendary.reignofnether.ability.Ability;
import com.solegendary.reignofnether.ability.abilities.AttackGround;
import com.solegendary.reignofnether.blocks.RangeIndicator;
import com.solegendary.reignofnether.building.BuildingPlacement;
import com.solegendary.reignofnether.building.BuildingUtils;
import com.solegendary.reignofnether.cursor.CursorClientEvents;
import com.solegendary.reignofnether.keybinds.Keybindings;
import com.solegendary.reignofnether.registrars.AttributeRegistrar;
import com.solegendary.reignofnether.registrars.MobEffectRegistrar;
import com.solegendary.reignofnether.registrars.SoundRegistrar;
import com.solegendary.reignofnether.sounds.SoundClientboundPacket;
import com.solegendary.reignofnether.unit.UnitAction;
import com.solegendary.reignofnether.unit.UnitActionItem;
import com.solegendary.reignofnether.unit.controls.CobbleColossusMoveControl;
import com.solegendary.reignofnether.resources.ResourceCost;
import com.solegendary.reignofnether.resources.ResourceCosts;
import com.solegendary.reignofnether.sounds.SoundAction;
import com.solegendary.reignofnether.unit.Checkpoint;
import com.solegendary.reignofnether.unit.EnemySearchBehaviour;
import com.solegendary.reignofnether.unit.UnitAnimationAction;
import com.solegendary.reignofnether.unit.UnitClientEvents;
import com.solegendary.reignofnether.unit.UnitServerEvents;
import com.solegendary.reignofnether.unit.goals.*;
import com.solegendary.reignofnether.unit.interfaces.AttackerUnit;
import com.solegendary.reignofnether.unit.interfaces.KeyframeAnimated;
import com.solegendary.reignofnether.unit.interfaces.Unit;
import com.solegendary.reignofnether.unit.modelling.animations.CobbleColossusAnimations;
import com.solegendary.reignofnether.unit.packets.UnitAnimationClientboundPacket;
import com.solegendary.reignofnether.util.MiscUtil;
import it.unimi.dsi.fastutil.objects.Object2ObjectArrayMap;
import net.minecraft.client.animation.AnimationDefinition;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.NotNull;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

// placeholder melee golem unit, a larger/stronger upgrade of CobbleGolemUnit, crafted by the GolemSmith
public class CobbleColossusUnit extends PathfinderMob implements Unit, AttackerUnit, KeyframeAnimated, RangeIndicator {
    public static final Abilities ABILITIES = new Abilities();
    static {
        ABILITIES.add(new AttackGround(CobbleColossusUnit.attackRange), Keybindings.abilitySlot1);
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
    private CobbleColossusAttackGoal attackGoal;
    private CobbleColossusAttackBuildingGoal attackBuildingGoal;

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
            SynchedEntityData.defineId(CobbleColossusUnit.class, EntityDataSerializers.STRING);

    public int getScenarioRoleIndex() { return this.entityData.get(scenarioRoleDataAccessor); }
    public void setScenarioRoleIndex(int index) { this.entityData.set(scenarioRoleDataAccessor, index); }
    public static final EntityDataAccessor<Integer> scenarioRoleDataAccessor =
            SynchedEntityData.defineId(CobbleColossusUnit.class, EntityDataSerializers.INT);

    public String getOnDeathCommand() { return this.entityData.get(onDeathCommandDataAccessor); }
    public void setOnDeathCommand(String command) { this.entityData.set(onDeathCommandDataAccessor, command); }
    public static final EntityDataAccessor<String> onDeathCommandDataAccessor =
        SynchedEntityData.defineId(CobbleColossusUnit.class, EntityDataSerializers.STRING);

    // built by the Golem Smith's Cobble Colossus building: costs no population
    // synced so the client sees the zero population cost too
    public boolean isSummoned() { return this.entityData.get(isSummonedDataAccessor); }
    public void setSummoned(boolean summoned) { this.entityData.set(isSummonedDataAccessor, summoned); }
    public static final EntityDataAccessor<Boolean> isSummonedDataAccessor =
        SynchedEntityData.defineId(CobbleColossusUnit.class, EntityDataSerializers.BOOLEAN);

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(ownerDataAccessor, "");
        this.entityData.define(scenarioRoleDataAccessor, -1);
        this.entityData.define(onDeathCommandDataAccessor, "");
        this.entityData.define(isSummonedDataAccessor, false);
    }

    public boolean getWillRetaliate() {return willRetaliate;}
    public boolean getAggressiveWhenIdle() {return aggressiveWhenIdle && !isVehicle();}

    // used by the Cobble Colossus ability to pause its cooldown while one is still alive
    public static boolean isAlive(boolean isClientSide, String ownerName) {
        List<LivingEntity> units = isClientSide ? UnitClientEvents.getAllUnits() : UnitServerEvents.getAllUnits();
        for (LivingEntity entity : units) {
            if (entity instanceof CobbleColossusUnit colossus && colossus.isAlive() &&
                colossus.getOwnerName().equals(ownerName))
                return true;
        }
        return false;
    }

    @Nullable
    public ResourceCost getCost() {
        return isSummoned() ? ResourceCost.Unit(0,0,0,0,0) : ResourceCosts.COBBLE_COLOSSUS;
    }
    @Override
    public ResourceCost getOriginalCost() { return ResourceCosts.COBBLE_COLOSSUS; }
    public boolean canAttackBuildings() {return getAttackBuildingGoal() != null;}
    public CobbleColossusAttackGoal getAttackGoal() { return attackGoal; }
    public CobbleColossusAttackBuildingGoal getAttackBuildingGoal() { return attackBuildingGoal; }
    public void setAttackMoveTarget(@Nullable BlockPos bp) { this.attackMoveTarget = bp; }
    public void setFollowTarget(@Nullable LivingEntity target) { this.followTarget = target; }

    @Override
    public SoundAction getAttackSound() {
        return SoundAction.COBBLE_COLOSSUS_ATTACK;
    }

    // endregion

    final static public float attackDamage = 25.0f;
    final static public float attacksPerSecond = 0.2f;
    final static public float attackRange = 4f;
    final static public float aggroRange = 10;
    final static public boolean willRetaliate = true;
    final static public boolean aggressiveWhenIdle = true;
    final static public float maxHealth = 500.0f;
    final static public float armorValue = 0.0f;
    final static public float movementSpeed = 0.2f;
    final static public float rangedDamageResist = 0.3f;
    final static public float magicDamageResist = 0.3f;

    // the slam hits every enemy in a rectangle in front of the colossus' centre
    final static public float SLAM_START_OFFSET = 0.0f; // blocks between the colossus' centre and the near edge of the area
    final static public float SLAM_LENGTH = 8.0f; // from the near edge to the far edge
    final static public float SLAM_WIDTH = 5.0f;
    // attack-ground walks until the target spot is this close, so that it ends up inside the slam area
    final static public float GROUND_ATTACK_REACH = SLAM_START_OFFSET + SLAM_LENGTH - 1.5f;

    final static private float ATTACK_ANIM_SPEED = 0.8f; // the Attack animation plays 20% slower than it was authored
    final static private int ATTACK_TOTAL_TICKS = 87; // 3.5s Attack animation length / ATTACK_ANIM_SPEED
    final static private int ATTACK_HIT_TICKS = 49; // the slam lands 1.9583s into the Attack animation / ATTACK_ANIM_SPEED

    public int maxResources = 100;

    private Abilities abilities = ABILITIES.clone();
    private final List<ItemStack> items = new ArrayList<>();

    public final AnimationState idleAnimState = new AnimationState();
    public final AnimationState walkAnimState = new AnimationState();
    public final AnimationState attackAnimState = new AnimationState();

    private float ageInTicksOffset = 0;
    public float getAgeInTicksOffset() { return ageInTicksOffset; }
    public void setAgeInTicksOffset(float ticks) { ageInTicksOffset = ticks; }

    @Override
    public int getAttackWindupTicks() {
        return ATTACK_HIT_TICKS;
    }

    @Override
    public float getAnimationSpeed() {
        return ATTACK_ANIM_SPEED;
    }

    // the slam (see startAttack) is only ever driven from here so nothing can cancel it once it starts
    private int attackTicksLeft = 0; // serverside only
    private float attackYRot = 0;
    private BuildingPlacement attackBuilding = null;

    // true while a slam is in progress: the colossus can't turn, move or be given new commands
    public boolean isAttackLocked() {
        if (level().isClientSide())
            return activeAnimDef == CobbleColossusAnimations.Attack && animateTicks > 0 && !stopActiveAnimation;
        return attackTicksLeft > 0;
    }

    // the latest command given during a slam, run as soon as it finishes (serverside only)
    private UnitActionItem pendingAction = null;

    public void setPendingAction(UnitActionItem action) { pendingAction = action; }

    // clientside: commands are ignored mid-slam, so show the checkpoint that the held command would have made
    // like a shift-queued one, except that a new command replaces the previous held command's checkpoint
    private Checkpoint pendingCheckpoint = null;
    // checkpoints of the commands that the held command replaces, cleared once it starts when the slam ends
    private final List<Checkpoint> replacedCheckpoints = new ArrayList<>();
    private boolean wasAttackLocked = false;

    public void showPendingCheckpoint(UnitAction action, @Nullable LivingEntity target, BlockPos bp) {
        Checkpoint checkpoint = switch (action) {
            case MOVE -> new Checkpoint(bp, true);
            case ATTACK_MOVE, ATTACK_BUILDING, ATTACK_GROUND -> new Checkpoint(bp, false);
            case ATTACK -> target != null ? new Checkpoint(target, false) : null;
            case FOLLOW -> target != null ? new Checkpoint(target, true) : null;
            default -> null;
        };
        if (checkpoint == null)
            return;
        boolean queueing = Keybindings.shiftMod.isDown();
        if (!queueing) {
            checkpoints.remove(pendingCheckpoint);
            replacedCheckpoints.clear();
            replacedCheckpoints.addAll(checkpoints);
        }
        checkpoints.add(checkpoint);
        if (!queueing)
            pendingCheckpoint = checkpoint;
    }

    // clientside: the slam ended, so the held command (if it wasn't cancelled) has started and replaced the old ones
    private void onSlamEndedClient() {
        if (pendingCheckpoint == null)
            return;
        if (hasEffect(MobEffectRegistrar.STUN.get()) || hasEffect(MobEffectRegistrar.FREEZE.get()))
            checkpoints.remove(pendingCheckpoint);
        else
            checkpoints.removeAll(replacedCheckpoints);
        clearPendingCheckpoint();
    }

    private void clearPendingCheckpoint() {
        pendingCheckpoint = null;
        replacedCheckpoints.clear();
    }

    // not idle (so no auto-aggro or retaliating) while slamming or attack-grounding
    @Override
    public boolean isChanneling() {
        return isAttackLocked() || (attackGoal != null && attackGoal.getGroundTarget() != null);
    }

    // attack-grounding can still be interrupted by any command
    @Override
    public boolean ignoreNonStopCommands() {
        return isAttackLocked();
    }

    @Override
    public void resetBehaviours() {
        attackGoal.setGroundTarget(null); // a slam that's already in progress still finishes
        pendingAction = null;
        clearPendingCheckpoint();
    }

    public float turnTowards(double x, double z) {
        return ((CobbleColossusMoveControl) getMoveControl()).turnTowards(x, z);
    }

    // serverside only: begin a slam in the direction we're facing, optionally damaging a building as well
    public void startAttack(@Nullable BuildingPlacement building) {
        if (level().isClientSide() || isAttackLocked())
            return;
        attackTicksLeft = ATTACK_TOTAL_TICKS;
        attackYRot = getYRot();
        attackBuilding = building;
        UnitAnimationClientboundPacket.sendBasicPacket(UnitAnimationAction.ATTACK_UNIT, this);
        SoundClientboundPacket.playSoundAtPos(getAttackSound(), blockPosition());
    }

    private void tickAttack() {
        if (attackTicksLeft <= 0)
            return;
        // stuns and freezes are the only thing that can interrupt a slam
        if (hasEffect(MobEffectRegistrar.STUN.get()) || hasEffect(MobEffectRegistrar.FREEZE.get())) {
            attackTicksLeft = 0;
            attackBuilding = null;
            pendingAction = null;
            UnitAnimationClientboundPacket.sendBasicPacket(UnitAnimationAction.STOP, this);
            return;
        }
        // lock rotation (including the previous values the renderer interpolates from)
        setYRot(attackYRot);
        yRotO = attackYRot;
        yBodyRot = attackYRot;
        yBodyRotO = attackYRot;
        yHeadRot = attackYRot;
        yHeadRotO = attackYRot;
        getNavigation().stop();

        attackTicksLeft -= 1;
        if (attackTicksLeft == ATTACK_TOTAL_TICKS - ATTACK_HIT_TICKS)
            onAttackHit();

        if (attackTicksLeft == 0 && pendingAction != null) {
            UnitActionItem action = pendingAction;
            pendingAction = null;
            action.action(level());
        }
    }

    private void onAttackHit() {
        this.swing(InteractionHand.MAIN_HAND);
        doSlamParticles();
        for (LivingEntity target : getSlamTargets(attackYRot))
            this.doHurtTarget(target);
        Set<BuildingPlacement> buildings = getSlamBuildings();
        if (attackBuilding != null)
            buildings.add(attackBuilding);
        for (BuildingPlacement building : buildings)
            attackBuildingGoal.damageBuilding(building);
        attackBuilding = null;
        attackGoal.onSlamHit();
    }

    // non-allied buildings with a block in any column of the slam area, from just below to just above our feet
    private Set<BuildingPlacement> getSlamBuildings() {
        Set<BuildingPlacement> buildings = new HashSet<>();
        for (BlockPos columnBp : getSlamAreaBps(level(), getX(), getZ(), attackYRot)) {
            for (int y = getBlockY() - 1; y <= getBlockY() + 2; y++) {
                BuildingPlacement building = BuildingUtils.findBuilding(false, new BlockPos(columnBp.getX(), y, columnBp.getZ()));
                if (building != null && building.isAttackable() && !MiscUtil.isAlliedOrOwned(level(), getOwnerName(), building.ownerName))
                    buildings.add(building);
            }
        }
        return buildings;
    }

    // debris from the solid block under every column of the slam area (particles only, as the break-block level event
    // would play a break sound for each block)
    private void doSlamParticles() {
        if (!(level() instanceof ServerLevel serverLevel))
            return;
        for (BlockPos topBp : getSlamAreaBps(serverLevel, getX(), getZ(), attackYRot)) {
            BlockPos groundBp = topBp;
            for (int i = 0; i < 4 && !MiscUtil.isSolidBlocking(serverLevel, groundBp); i++)
                groundBp = groundBp.below();
            if (!MiscUtil.isSolidBlocking(serverLevel, groundBp))
                continue;
            serverLevel.sendParticles(
                    new BlockParticleOption(ParticleTypes.BLOCK, serverLevel.getBlockState(groundBp)),
                    groundBp.getX() + 0.5, groundBp.getY() + 1.05, groundBp.getZ() + 0.5,
                    6, 0.3, 0.1, 0.3, 0.1
            );
        }
    }

    // runs on both sides: serverside for the actual hit, clientside to warn of what a slam winding up now would hit
    private List<LivingEntity> getSlamTargets(float yRot) {
        List<LivingEntity> targets = new ArrayList<>();
        AABB searchArea = getBoundingBox().inflate(SLAM_START_OFFSET + SLAM_LENGTH + 1, 2, SLAM_START_OFFSET + SLAM_LENGTH + 1);
        for (LivingEntity entity : level().getEntitiesOfClass(LivingEntity.class, searchArea)) {
            if (entity == this || !entity.isAlive() || entity.isSpectator() ||
                (entity instanceof Player player && player.isCreative()) ||
                (entity instanceof Unit unit && unit.isGarrisoned()))
                continue;
            // allied units are only hit if we're deliberately attacking them
            if (isFriendly(entity) && getTarget() != entity)
                continue;
            if (entity.getY() >= getY() + 2 || entity.getBoundingBox().maxY <= getY() - 1)
                continue;
            if (isInSlamArea(getX(), getZ(), yRot, entity.getX(), entity.getZ(), entity.getBbWidth() / 2))
                targets.add(entity);
        }
        return targets;
    }

    private boolean isFriendly(LivingEntity entity) {
        String entityOwnerName = entity instanceof Player player ? player.getName().getString() :
                entity instanceof Unit unit ? unit.getOwnerName() : null;
        return entityOwnerName != null && MiscUtil.isAlliedOrOwned(level(), getOwnerName(), entityOwnerName);
    }

    // clientside: colossi that are winding up a slam which hasn't landed yet, and what it would hit if it landed now.
    // EntityMixin outlines these in red. Cleared in PlayerClientEvents.resetAll()
    private static final Set<CobbleColossusUnit> windingUpSlams = new HashSet<>();
    private List<LivingEntity> slamWarningTargets = List.of();

    public static void clearWindingUpSlams() {
        windingUpSlams.clear();
    }

    private boolean isSlamWindingUp() {
        return isAttackLocked() && animateTicks > ATTACK_TOTAL_TICKS - ATTACK_HIT_TICKS;
    }

    public static boolean isAtRiskOfSlam(LivingEntity entity) {
        for (CobbleColossusUnit colossus : windingUpSlams)
            if (colossus.slamWarningTargets.contains(entity))
                return true;
        return false;
    }

    // whether a point is inside the slam rectangle of a colossus at the given origin and facing, grown by margin on all sides
    public static boolean isInSlamArea(double originX, double originZ, float yRot, double x, double z, double margin) {
        double yawRad = Math.toRadians(yRot);
        double forwardX = -Math.sin(yawRad);
        double forwardZ = Math.cos(yawRad);
        double dx = x - originX;
        double dz = z - originZ;
        double forward = dx * forwardX + dz * forwardZ;
        double sideways = dx * forwardZ - dz * forwardX;
        return forward >= SLAM_START_OFFSET - margin && forward <= SLAM_START_OFFSET + SLAM_LENGTH + margin &&
                Math.abs(sideways) <= SLAM_WIDTH / 2 + margin;
    }

    private static Set<BlockPos> getSlamAreaBps(Level level, double originX, double originZ, float yRot) {
        Set<BlockPos> bps = new HashSet<>();
        int extent = (int) Math.ceil(Math.hypot(SLAM_START_OFFSET + SLAM_LENGTH, SLAM_WIDTH / 2));
        for (int x = Mth.floor(originX) - extent; x <= Mth.floor(originX) + extent; x++) {
            for (int z = Mth.floor(originZ) - extent; z <= Mth.floor(originZ) + extent; z++) {
                if (isInSlamArea(originX, originZ, yRot, x + 0.5, z + 0.5, 0))
                    bps.add(new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z) - 1, z));
            }
        }
        return bps;
    }

    // RangeIndicator: while choosing an attack-ground target, highlight the slam area as it would land once the colossus
    // has walked up to the cursor and turned to face it
    private Set<BlockPos> highlightBps = new HashSet<>();
    private BlockPos lastOnPos = new BlockPos(0,0,0);
    private BlockPos lastCursorPos = new BlockPos(0,0,0);

    @Override public float[] getHighlightRgb() { return new float[]{0.8f, 0f, 0f}; }
    @Override public Set<BlockPos> getHighlightBps() { return highlightBps; }
    @Override public void setHighlightBps(Set<BlockPos> bps) { highlightBps = bps; }

    private boolean isPreviewingAttackGround() {
        return CursorClientEvents.getLeftClickAction() == UnitAction.ATTACK_GROUND &&
                CursorClientEvents.getPreselectedBlockPos() != null &&
                UnitClientEvents.getSelectedUnits().contains(this);
    }

    // while slamming the area is shown to everyone who can see the colossus, not just whoever has it selected
    @Override
    public boolean showOnlyWhenSelected() {
        return !isAttackLocked();
    }

    @Override
    public void updateHighlightBps(Level level) {
        if (level == null || !level.isClientSide())
            return;
        Set<BlockPos> bps = new HashSet<>();
        if (isAttackLocked()) {
            // rotation is locked so our own facing is where the slam will land
            bps = getSlamAreaBps(level, getX(), getZ(), getYRot());
        } else if (isPreviewingAttackGround()) {
            BlockPos cursor = CursorClientEvents.getPreselectedBlockPos();
            double dx = cursor.getX() + 0.5 - getX();
            double dz = cursor.getZ() + 0.5 - getZ();
            double dist = Math.hypot(dx, dz);
            if (dist > 0.01) {
                float yRot = (float) (Mth.atan2(dz, dx) * (180F / (float) Math.PI)) - 90.0F;
                double standDist = Math.max(0, dist - GROUND_ATTACK_REACH);
                bps = getSlamAreaBps(level, getX() + dx / dist * standDist, getZ() + dz / dist * standDist, yRot);
            }
        }
        setHighlightBps(bps);
    }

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
                activeAnimDef = CobbleColossusAnimations.Attack;
                activeAnimState = attackAnimState;
                startAnimation(activeAnimDef);
            }
            default -> stopActiveAnimation = true;
        }
    }

    public CobbleColossusUnit(EntityType<? extends PathfinderMob> entityType, Level level) {
        super(entityType, level);
        updateAbilityButtons();
        this.moveControl = new CobbleColossusMoveControl(this);
    }

    @Override
    public boolean removeWhenFarAway(double d) { return false; }

    @Override // prevent vanilla logic for picking up items
    protected void pickUpItem(ItemEntity pItemEntity) { }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundRegistrar.COBBLE_COLOSSUS_IDLE.get();
    }
    @Override
    public void playAmbientSound() {
        super.playAmbientSound();
        this.playSound(SoundRegistrar.COBBLE_COLOSSUS_BREATHE.get(), this.getSoundVolume() * 1.25f, this.getVoicePitch());
    }
    @Override
    protected SoundEvent getHurtSound(DamageSource pDamageSource) {
        return SoundRegistrar.COBBLE_COLOSSUS_HURT.get();
    }
    @Override
    protected SoundEvent getDeathSound() {
        return SoundRegistrar.COBBLE_COLOSSUS_DEATH.get();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Unit.createDefaultAttributes()
                .add(Attributes.ATTACK_DAMAGE, CobbleColossusUnit.attackDamage)
                .add(Attributes.MOVEMENT_SPEED, CobbleColossusUnit.movementSpeed)
                .add(Attributes.MAX_HEALTH, CobbleColossusUnit.maxHealth)
                .add(Attributes.FOLLOW_RANGE, Unit.getFollowRange())
                .add(Attributes.ARMOR, CobbleColossusUnit.armorValue)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0f)
                .add(Attributes.ATTACK_KNOCKBACK, 0.8f) // adds half of this on top of the 0.4 every hit already has, doubling it
                .add(AttributeRegistrar.ATTACK_DAMAGE.get(), attackDamage)
                .add(AttributeRegistrar.ATTACKS_PER_SECOND.get(), attacksPerSecond)
                .add(AttributeRegistrar.ATTACK_RANGE.get(), attackRange)
                .add(AttributeRegistrar.AGGRO_RANGE.get(), aggroRange)
                .add(AttributeRegistrar.SIGHT_RANGE.get(), Unit.DEFAULT_SIGHT_RANGE)
                .add(AttributeRegistrar.RANGED_DAMAGE_RESIST.get(), rangedDamageResist)
                .add(AttributeRegistrar.MAGIC_DAMAGE_RESIST.get(), magicDamageResist)
                .add(AttributeRegistrar.BUILDING_DAMAGE_BONUS.get(), 1.0);
    }

    // can't be pushed, but still retains collision and can push others
    @Override
    public void push(double x, double y, double z) { }

    @Override
    public boolean uninterruptable() {
        return true;
    }

    @Override
    public Set<MobEffect> getImmuneEffects() {
        return Set.of(
                MobEffects.LEVITATION,
                MobEffectRegistrar.FEARFUL.get(),
                MobEffectRegistrar.UNCONTROLLABLE.get(),
                MobEffectRegistrar.FREEZE.get(),
                MobEffectRegistrar.STUN.get()
        );
    }

    public void tick() {
        this.setCanPickUpLoot(true);
        super.tick();
        tickAttack();
        Unit.tick(this);
        AttackerUnit.tick(this);

        if (level().isClientSide()) {
            if (animateTicks > 0)
                animateTicks -= 1;

            boolean attackLocked = isAttackLocked();
            if (wasAttackLocked && !attackLocked)
                onSlamEndedClient();
            wasAttackLocked = attackLocked;

            if (isSlamWindingUp()) {
                windingUpSlams.add(this);
                slamWarningTargets = getSlamTargets(getYRot());
            } else {
                windingUpSlams.remove(this);
                slamWarningTargets = List.of();
            }

            // the slam area stays shown for as long as the slam is in progress (refreshed every tick as our client-side
            // facing can still be settling at the start), otherwise the attack-ground indicator follows the cursor
            boolean previewing = isPreviewingAttackGround();
            if (isAttackLocked() ? true :
                    previewing ? (!lastOnPos.equals(getOnPos()) || !lastCursorPos.equals(CursorClientEvents.getPreselectedBlockPos()))
                               : !highlightBps.isEmpty()) {
                updateHighlightBps(level());
            }
            lastOnPos = getOnPos();
            if (previewing)
                lastCursorPos = CursorClientEvents.getPreselectedBlockPos();
        }
    }

    @Override
    public void remove(@NotNull RemovalReason pReason) {
        if (level().isClientSide())
            windingUpSlams.remove(this);
        this.runOnDeathCommand(pReason);
        super.remove(pReason);
    }

    @Override
    public void addAdditionalSaveData(@NotNull CompoundTag pCompound) {
        super.addAdditionalSaveData(pCompound);
        this.addUnitSaveData(pCompound);
        pCompound.putBoolean("isSummoned", isSummoned());
    }

    @Override
    public void readAdditionalSaveData(@NotNull CompoundTag pCompound) {
        super.readAdditionalSaveData(pCompound);
        this.readUnitSaveData(pCompound);
        if (pCompound.contains("isSummoned"))
            setSummoned(pCompound.getBoolean("isSummoned"));
    }

    public void initialiseGoals() {
        this.usePortalGoal = new UsePortalGoal(this);
        this.moveGoal = new MoveToTargetBlockGoal(this, false, 0);
        this.targetGoal = new SelectedTargetGoal<>(this, true, true);
        this.itemGoal = new UnitItemGoal(this);
        this.attackGoal = new CobbleColossusAttackGoal(this);
        this.attackBuildingGoal = new CobbleColossusAttackBuildingGoal(this);
        this.returnResourcesGoal = new ReturnResourcesGoal(this);
    }

    @Override
    protected void registerGoals() {
        initialiseGoals();
        this.goalSelector.addGoal(2, usePortalGoal);
        this.goalSelector.addGoal(1, new FloatGoal(this));
        this.goalSelector.addGoal(2, attackGoal);
        this.goalSelector.addGoal(2, attackBuildingGoal);
        this.goalSelector.addGoal(2, returnResourcesGoal);
        this.targetSelector.addGoal(2, targetGoal);
        this.goalSelector.addGoal(3, moveGoal);
    }

    @Override
    public AABB getInflatedSelectionBox() {
        float inflate = (EntityType.IRON_GOLEM.getWidth() + 3.0f - getBbWidth()) / 2;
        AABB aabb = this.getBoundingBox().inflate(inflate, 0, inflate);
        return aabb.setMaxY(aabb.minY + EntityType.IRON_GOLEM.getHeight() + 2.0f);
    }

    @Override
    public float getHealthBarYOffset() {
        return 2.0f + EntityType.IRON_GOLEM.getHeight() - getBbHeight();
    }
}
