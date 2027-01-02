package com.solegendary.reignofnether.unit;

import com.mojang.datafixers.util.Pair;
import com.solegendary.reignofnether.ability.Ability;
import com.solegendary.reignofnether.ability.HeroAbility;
import com.solegendary.reignofnether.alliance.AlliancesClient;
import com.solegendary.reignofnether.alliance.AlliancesServerEvents;
import com.solegendary.reignofnether.building.BuildingPlacement;
import com.solegendary.reignofnether.building.BuildingUtils;
import com.solegendary.reignofnether.building.addon.GarrisonableBuildingAddon;
import com.solegendary.reignofnether.building.buildings.placements.FarmPlacement;
import com.solegendary.reignofnether.building.buildings.placements.PortalPlacement;
import com.solegendary.reignofnether.building.buildings.shared.AbstractBridge;
import com.solegendary.reignofnether.hud.HudClientEvents;
import com.solegendary.reignofnether.registrars.MobEffectRegistrar;
import com.solegendary.reignofnether.resources.ResourceName;
import com.solegendary.reignofnether.resources.ResourceSources;
import com.solegendary.reignofnether.sandbox.SandboxClientEvents;
import com.solegendary.reignofnether.sandbox.SandboxServer;
import com.solegendary.reignofnether.unit.goals.*;
import com.solegendary.reignofnether.unit.interfaces.*;
import com.solegendary.reignofnether.unit.units.villagers.CobbleColossusUnit;
import com.solegendary.reignofnether.unit.units.villagers.GolemSmithUnit;
import com.solegendary.reignofnether.util.LanguageUtil;
import com.solegendary.reignofnether.util.MiscUtil;
import com.solegendary.reignofnether.util.TowerGuardUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.Path;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class UnitActionItem {
    private final String ownerName;
    private final UnitAction action;
    private final int unitId; // preselected unit (usually the target)
    private final int[] unitIds; // selected unit(s)
    private final BlockPos preselectedBlockPos;
    private final BlockPos selectedBuildingPos;
    private final boolean groupMove; // issuing player held ctrl: MOVE / ATTACK_MOVE units move as a pack (GroupPace)

    public final UnitAction getAction() { return action; }
    public final int[] getUnitIds() { return unitIds; }
    public final String getOwnerName() { return ownerName; }
    public final BlockPos getPreselectedBlockPos() { return preselectedBlockPos; }

    public boolean equals(UnitActionItem unitActionItem) {
        if (unitActionItem == null)
            return false;
        return (
            ownerName == null && unitActionItem.ownerName == null || (ownerName != null && ownerName.equals(unitActionItem.ownerName)) &&
            action == null && unitActionItem.action == null || (action != null && action.equals(unitActionItem.action)) &&
            preselectedBlockPos == null && unitActionItem.preselectedBlockPos == null || (preselectedBlockPos != null && preselectedBlockPos.equals(unitActionItem.preselectedBlockPos)) &&
            selectedBuildingPos == null && unitActionItem.selectedBuildingPos == null || (selectedBuildingPos != null && selectedBuildingPos.equals(unitActionItem.selectedBuildingPos)) &&
            unitId == unitActionItem.unitId &&
            groupMove == unitActionItem.groupMove &&
            Arrays.equals(unitIds, unitActionItem.unitIds)
        );
    }

    private final List<UnitAction> nonAbilityActions = List.of(UnitAction.STOP,
        UnitAction.HOLD,
        UnitAction.GARRISON,
        UnitAction.UNGARRISON,
        UnitAction.MOVE,
        UnitAction.ATTACK_MOVE,
        UnitAction.ATTACK,
        UnitAction.ATTACK_BUILDING,
        UnitAction.FOLLOW,
        UnitAction.BUILD_REPAIR,
        UnitAction.FARM,
        UnitAction.RETURN_RESOURCES,
        UnitAction.RETURN_RESOURCES_TO_CLOSEST,
        UnitAction.DELETE,
        UnitAction.DISCARD
    );

    public UnitActionItem(
            String ownerName,
            UnitAction action,
            int unitId,
            int[] unitIds
    ) {
        this.ownerName = ownerName;
        this.action = action;
        this.unitId = unitId;
        this.unitIds = unitIds;
        this.preselectedBlockPos = new BlockPos(0,0,0);
        this.selectedBuildingPos = new BlockPos(0,0,0);
        this.groupMove = false;
    }

    public UnitActionItem(
        String ownerName,
        UnitAction action,
        int unitId,
        int[] unitIds,
        BlockPos preselectedBlockPos,
        BlockPos selectedBuildingPos
    ) {
        this(ownerName, action, unitId, unitIds, preselectedBlockPos, selectedBuildingPos, false);
    }

    public UnitActionItem(
        String ownerName,
        UnitAction action,
        int unitId,
        int[] unitIds,
        BlockPos preselectedBlockPos,
        BlockPos selectedBuildingPos,
        boolean groupMove
    ) {
        this.ownerName = ownerName;
        this.action = action;
        this.unitId = unitId;
        this.unitIds = unitIds;
        this.preselectedBlockPos = preselectedBlockPos;
        this.selectedBuildingPos = selectedBuildingPos;
        this.groupMove = groupMove;
    }

    private boolean canAffordManaCost(Ability ability, Unit unit) {
        if (ability instanceof HeroAbility heroAbility && unit instanceof HeroUnit hero) {
            return heroAbility.getManaCost(hero) <= hero.getMana();
        }
        return true;
    }

    private boolean isRedundantMove(Unit unit, BlockPos targetPos) {
        LivingEntity le = (LivingEntity) unit;
        MoveToTargetBlockGoal goal = unit.getMoveGoal();

        if (goal != null && !le.level().isClientSide()) {
            BlockPos bp = goal.getMoveTarget();
            if (bp != null) {
                double distToTarget = bp.distSqr(le.getOnPos());
                if (distToTarget > 400) {
                    double ignoreDist = Math.min(5, Math.sqrt(distToTarget) / 10);
                    return bp.distSqr(targetPos) < ignoreDist * ignoreDist;
                } else {
                    return bp.equals(targetPos);
                }
            }
        }
        return false;
    }

    // can be done server or clientside - but only serverside will have an effect on the world
    // clientside actions are purely for tracking data
    public void action(Level level) {
        Ability usedAbility = null;
        LivingEntity targetEntity = level.getEntity(unitId) instanceof LivingEntity e ? e : null;

        boolean isSandboxPlayer = true;
        if (this.ownerName != null) {
            if (level.isClientSide())
                isSandboxPlayer = SandboxClientEvents.isSandboxPlayer(this.ownerName);
            else
                isSandboxPlayer = SandboxServer.isSandboxOp(this.ownerName);
        }

        // filter out unowned units and non-unit entities
        ArrayList<Unit> actionableUnits = new ArrayList<>();
        for (int id : unitIds) {
            Entity entity = level.getEntity(id);

            if (entity instanceof Unit unit) {
                boolean alliedControl;
                boolean fullControl;
                if (level.isClientSide()) {
                    alliedControl = AlliancesClient.canControlAlly(unit.getOwnerName());
                    fullControl = NonUnitClientEvents.canControlAllMobs();
                } else {
                    alliedControl = AlliancesServerEvents.canControlAlly(this.ownerName, unit.getOwnerName());
                    fullControl = NonUnitServerEvents.canControlAllMobs(entity.level(), this.ownerName);
                }
                if (this.ownerName == null || unit.getOwnerName().equals(this.ownerName) || isSandboxPlayer || alliedControl || fullControl) {
                    actionableUnits.add(unit);
                }
            }
        }

        ArrayList<Unit> formationUnits = new ArrayList<>();
        ArrayList<Unit> groupMovers = new ArrayList<>(); // MOVE / ATTACK_MOVE units that get speed matched

        actionableUnitsLoop:
        for (Unit unit : actionableUnits) {

            if (((LivingEntity) unit).getEffect(MobEffectRegistrar.STUN.get()) != null ||
                ((LivingEntity) unit).getEffect(MobEffectRegistrar.FREEZE.get()) != null) {
                Unit.fullResetBehaviours(unit);
                continue;
            } else if (((LivingEntity) unit).getEffect(MobEffectRegistrar.UNCONTROLLABLE.get()) != null) {
                continue;
            } else if (action == UnitAction.UNGARRISON && unit.isTowerGuard()) {
                continue;
            } else if (unit.ignoreNonStopCommands() && action != UnitAction.STOP) {
                if (level.isClientSide() && unit instanceof CobbleColossusUnit colossus)
                    colossus.showPendingCheckpoint(action, targetEntity, preselectedBlockPos);
                continue;
            }
            // recalculating pathfinding can be expensive, so check if we actually need to first
            if (action == UnitAction.MOVE && isRedundantMove(unit, preselectedBlockPos)) {
                continue;
            }

            // have to do this before resetBehaviours so we can assign the correct resourceName first
            if (action == UnitAction.TOGGLE_GATHER_TARGET) {
                if (unit instanceof WorkerUnit workerUnit) {
                    GatherResourcesGoal goal = workerUnit.getGatherResourceGoal();
                    if (goal != null) {
                        ResourceName targetResourceName = goal.getTargetResourceName();
                        Unit.fullResetBehaviours(unit);
                        if (targetResourceName != null) {
                            switch (targetResourceName) {
                                case NONE -> goal.setTargetResourceName(ResourceName.FOOD);
                                case FOOD -> goal.setTargetResourceName(ResourceName.WOOD);
                                case WOOD -> goal.setTargetResourceName(ResourceName.ORE);
                                case ORE -> goal.setTargetResourceName(ResourceName.NONE);
                            }
                        }
                    }
                }
            } else {
                // if we are issuing a redundant unit attack command then don't resetBehaviours or else the unit will
                // pause unnecessarily
                // also don't reset if the action is an ability and the ability wasn't found on this unit
                if ((
                    action != UnitAction.ATTACK || unit.getTargetGoal().getTarget() == null
                        || unit.getTargetGoal().getTarget().getId() != unitId
                )) {

                    boolean foundAbility = false;
                    boolean shouldResetBehaviours = true;
                    for (Ability ability : unit.getAbilities().get()) {
                        if (ability.action == action && !TowerGuardUtil.isAbilityBlocked(unit, ability)) {
                            foundAbility = true;
                            shouldResetBehaviours = ability.shouldResetBehaviours();
                            break;
                        }
                    }
                    //if (unit instanceof MagmaCubeUnit && unit.getMoveGoal().getMoveTarget() != null) {
                    //    shouldResetBehaviours = false;
                    //}
                    if (shouldResetBehaviours && (nonAbilityActions.contains(action) || foundAbility) && action != UnitAction.RETURN_RESOURCES_TO_CLOSEST) {
                        Unit.fullResetBehaviours(unit);
                    }
                }
            }
            switch (action) {
                case STOP -> {
                    Entity passenger = ((Entity) unit).getFirstPassenger();
                    if (passenger instanceof Unit unitPassenger) {
                        Unit.fullResetBehaviours(unitPassenger);
                    }
                }
                case HOLD -> {
                    unit.setHoldPosition(true);
                }
                case GARRISON -> {
                    if (unit.canGarrison() && unit.getGarrisonGoal() != null) {
                        unit.getGarrisonGoal().setBuildingTarget(preselectedBlockPos);
                    }
                }
                case UNGARRISON -> {
                    BuildingPlacement placement = GarrisonableBuildingAddon.getGarrison(unit);
                    GarrisonableBuildingAddon garr = placement != null ? placement.getBuilding().getActiveAddon(GarrisonableBuildingAddon.class) : null;
                    if (garr != null && garr.getExitPosition(placement) != null ) {
                        BlockPos bp = garr.getExitPosition(placement);
                        ((LivingEntity) unit).teleportTo(bp.getX() + 0.5f, bp.getY() + 0.5f, bp.getZ() + 0.5f);
                    }
                }
                case MOVE -> {
                    ResourceName resName = ResourceSources.getBlockResourceName(preselectedBlockPos, level);
                    BuildingPlacement buildingAtPos = BuildingUtils.findBuilding(((Entity) unit).level().isClientSide(),
                        preselectedBlockPos
                    );

                    if (unit instanceof WorkerUnit workerUnit && resName != ResourceName.NONE
                        && (buildingAtPos == null || buildingAtPos.getBuilding() instanceof AbstractBridge)) {
                        GatherResourcesGoal goal = workerUnit.getGatherResourceGoal();
                        if (goal != null) {
                            goal.setTargetResourceName(resName);
                            goal.setMoveTarget(preselectedBlockPos);
                            if (Unit.atMaxResources((Unit) workerUnit)) {
                                if (level.isClientSide()) {
                                    HudClientEvents.showTemporaryMessage(LanguageUtil.getTranslation("hud.reignofnether.worker_inv_full"));
                                }
                                goal.saveAndReturnResources();
                            }
                        }
                    } else if (buildingAtPos instanceof PortalPlacement portal
                        && portal.getPortalType() == PortalPlacement.PortalType.TRANSPORT && unit.canUsePortal()) {
                        if (unit.getUsePortalGoal() instanceof FlyingUsePortalGoal flyingUsePortalGoal)
                            flyingUsePortalGoal.setBuildingTarget(preselectedBlockPos);
                        if (unit.getUsePortalGoal() instanceof UsePortalGoal usePortalGoal)
                            usePortalGoal.setBuildingTarget(preselectedBlockPos);
                    } else if (actionableUnits.size() == 1) {
                        unit.setMoveTarget(preselectedBlockPos);
                    } else {
                        formationUnits.add(unit);
                        groupMovers.add(unit);
                    }
                }
                case ATTACK_MOVE -> {
                    groupMovers.add(unit);
                    // if the unit can't actually attack just treat this as a move action
                    if (unit instanceof AttackerUnit attackerUnit) {
                        MiscUtil.addUnitCheckpoint(unit, preselectedBlockPos, false);
                        attackerUnit.setAttackMoveTarget(preselectedBlockPos);
                        if (((LivingEntity) unit).getFirstPassenger() instanceof RangedAttackerUnit rau &&
                            rau.getRangedAttackGroundGoal() != null) {
                            rau.getRangedAttackGroundGoal().setGroundTarget(null);
                        }
                    } else {
                        unit.setMoveTarget(preselectedBlockPos);
                    }
                }
                case ATTACK -> {
                    LivingEntity le = targetEntity;
                    if (level.isClientSide() && le != null && ((LivingEntity) unit).getFirstPassenger() instanceof AttackerUnit paUnit && paUnit.isBelowMinAttackRange(le))
                        HudClientEvents.showTemporaryMessage(LanguageUtil.getTranslation("hud.reignofnether.target_too_close"));

                    if (unit instanceof AttackerUnit attackerUnit) {
                        if (unit instanceof WorkerUnit && ResourceSources.isHuntableAnimal(le) && Unit.atMaxResources(unit)) {
                            if (level.isClientSide()) {
                                HudClientEvents.showTemporaryMessage(LanguageUtil.getTranslation("hud.reignofnether.worker_inv_full"));
                            } else {
                                UnitServerEvents.getUnitActionSlowQueue().add(0, new UnitActionItem(
                                        unit.getOwnerName(),
                                        UnitAction.ATTACK,
                                        unitId,
                                        unitIds
                                ));
                                UnitServerEvents.getUnitActionSlowQueue().add(0, new UnitActionItem(
                                        unit.getOwnerName(),
                                        UnitAction.RETURN_RESOURCES_TO_CLOSEST,
                                        -1,
                                        unitIds
                                ));
                            }
                        } else if (le != null) {
                            attackerUnit.setUnitAttackTargetForced(le);
                            if (unit instanceof WorkerUnit && ResourceSources.isHuntableAnimal(le)) {
                                // insert a drop-off command without disrupting other queued commands
                                boolean hasDropOffCommandQueued = false;
                                for (UnitActionItem uai : UnitServerEvents.getUnitActionSlowQueue()) {
                                    for (int id : uai.getUnitIds()) {
                                        if (id == ((Entity) unit).getId() && (
                                                uai.getAction() == UnitAction.RETURN_RESOURCES_TO_CLOSEST ||
                                                uai.getAction() == UnitAction.RETURN_RESOURCES)) {
                                            hasDropOffCommandQueued = true;
                                            break;
                                        }
                                    }
                                }
                                if (!hasDropOffCommandQueued) {
                                    UnitServerEvents.getUnitActionSlowQueue().add(0, new UnitActionItem(
                                            unit.getOwnerName(),
                                            UnitAction.RETURN_RESOURCES_TO_CLOSEST,
                                            -1,
                                            new int[]{((Entity) unit).getId()}
                                    ));
                                }
                            }
                        }
                    } else if (le != null) { // if the unit can't actually attack just treat this as a follow action
                        unit.setFollowTarget(le);
                    }
                }
                case ATTACK_BUILDING -> {
                    // if the unit can't actually attack just treat this as a move action
                    if (unit instanceof AttackerUnit attackerUnit) {
                        attackerUnit.setAttackBuildingTarget(preselectedBlockPos);
                    } else {
                        unit.setMoveTarget(preselectedBlockPos);
                    }
                }
                case FOLLOW -> {
                    LivingEntity livingEntity = targetEntity;
                    if (livingEntity != null) {
                        MiscUtil.addUnitCheckpoint(unit, unitId, true);
                    }
                    unit.setFollowTarget(livingEntity);
                }
                case BUILD_REPAIR -> {
                    // if the unit can't actually build/repair just treat this as a move action
                    if (unit instanceof WorkerUnit workerUnit) {
                        BuildingPlacement building = BuildingUtils.findBuilding(level.isClientSide(), preselectedBlockPos);
                        if (building != null) {
                            workerUnit.getBuildRepairGoal().setBuildingTarget(building);
                        }
                    } else if (unit instanceof GolemSmithUnit golemSmith) {
                        // golem smiths only build/repair golems
                        BuildingPlacement building = BuildingUtils.findBuilding(level.isClientSide(), preselectedBlockPos);
                        if (building != null && GolemSmithUnit.isGolemBuilding(building.getBuilding())) {
                            golemSmith.getBuildRepairGoal().setBuildingTarget(building);
                        }
                    } else {
                        unit.setMoveTarget(preselectedBlockPos);
                    }
                }
                case ENABLE_AUTOCAST_BUILD_REPAIR, DISABLE_AUTOCAST_BUILD_REPAIR -> {
                    // if the unit can't actually build/repair just treat this as a move action
                    if (unit instanceof WorkerUnit workerUnit && workerUnit.getBuildRepairGoal() != null) {
                        workerUnit.getBuildRepairGoal().autocastRepair =
                                action == UnitAction.ENABLE_AUTOCAST_BUILD_REPAIR;
                    }
                }
                case FARM -> {
                    if (unit instanceof WorkerUnit workerUnit) {
                        GatherResourcesGoal goal = workerUnit.getGatherResourceGoal();
                        if (goal != null) {
                            goal.setTargetResourceName(ResourceName.FOOD);
                            goal.setMoveTarget(preselectedBlockPos);
                            BuildingPlacement building = BuildingUtils.findBuilding(level.isClientSide(), preselectedBlockPos);
                            if (building instanceof FarmPlacement) {
                                goal.setTargetFarm(building);
                                if (Unit.atMaxResources((Unit) workerUnit)) {
                                    if (level.isClientSide()) {
                                        HudClientEvents.showTemporaryMessage(LanguageUtil.getTranslation(
                                            "hud.reignofnether.worker_inv_full"));
                                    }
                                    goal.saveAndReturnResources();
                                }
                            }
                        }
                    }
                }
                case RETURN_RESOURCES -> {
                    if (unit instanceof WorkerUnit workerUnit) { // if we manually did this, ignore automated return
                        // to gather
                        GatherResourcesGoal goal = workerUnit.getGatherResourceGoal();
                        if (goal != null && goal.saveData != null) {
                            goal.saveData.delete();
                        }
                    }
                    ReturnResourcesGoal returnResourcesGoal = unit.getReturnResourcesGoal();
                    BuildingPlacement building = BuildingUtils.findBuilding(false, preselectedBlockPos);
                    if (returnResourcesGoal != null && building != null) {
                        returnResourcesGoal.setBuildingTarget(building);
                    }
                }
                case RETURN_RESOURCES_TO_CLOSEST -> { // drop resources off early and return to work
                    if (unit instanceof WorkerUnit workerUnit) {
                        GatherResourcesGoal goal = workerUnit.getGatherResourceGoal();
                        if (goal != null)
                            goal.saveAndReturnResources(); // saves gather state, then returns
                    } else if (unit.getReturnResourcesGoal() != null) {
                        unit.getReturnResourcesGoal().returnToClosestBuilding();
                    }
                }
                case DELETE -> {
                    ((LivingEntity) unit).kill();
                }
                case DISCARD -> {
                    if (unit instanceof ConvertableUnit cUnit) {
                        cUnit.setShouldDiscard(true);
                    }
                }
                // any other Ability not explicitly defined here
                default -> {
                    for (Ability ability : unit.getAbilities().get()) {
                        if (ability.action == action &&
                            (ability.isOffCooldown(unit) || ability.canBypassCooldown(unit)) &&
                            canAffordManaCost(ability, unit) &&
                            !TowerGuardUtil.isAbilityBlocked(unit, ability)
                        ) {
                            if (ability.canTargetEntities && this.unitId > 0) {
                                if (targetEntity != null) {
                                    ability.use(level, unit, targetEntity);
                                    usedAbility = ability;
                                    if (ability.oneClickOneUse) {
                                        break actionableUnitsLoop;
                                    }
                                }
                            } else {
                                ability.use(level, unit, preselectedBlockPos);
                                usedAbility = ability;
                                if (ability.oneClickOneUse) {
                                    break actionableUnitsLoop;
                                }
                            }
                        } else if (ability.autocastEnableAction == action) {
                            ability.setAutocast(true, unit);
                        } else if (ability.autocastDisableAction == action) {
                            ability.setAutocast(false, unit);
                        }
                    }
                }
            }
        }

        // a group's ground units move as a pack (GroupPace); flyers keep their own speed (they don't path with the group)
        if (!level.isClientSide() && groupMove) {
            List<Unit> walkers = groupMovers.stream().filter(u -> !u.isFlyingUnit()).toList();
            if (walkers.size() >= 2) {
                GroupPace pace = new GroupPace(walkers, preselectedBlockPos);
                for (Unit u : walkers)
                    u.getMoveGoal().pace = pace;
            }
        }

        // if we have multiple units performing the same MOVE action, calculate a spread of blockPoses for them to go to
        if (!formationUnits.isEmpty()) {
            List<LivingEntity> list = new ArrayList<>();
            for (Unit u : formationUnits) {
                if (u instanceof LivingEntity livingEntity) list.add(livingEntity);
            }
            List<Pair<LivingEntity, BlockPos>> formationPairs = UnitFormations.getMoveFormation(
                level, new ArrayList<>(list), preselectedBlockPos
            );
            // Filter out redundant moves once, then either dispatch immediately (small groups)
            // or queue for time-sliced dispatch on the server (large groups) so we don't run
            // N concurrent A* searches in the same tick.
            List<Pair<LivingEntity, BlockPos>> filtered = new ArrayList<>(formationPairs.size());
            for (Pair<LivingEntity, BlockPos> pair : formationPairs) {
                if (!isRedundantMove((Unit) pair.getFirst(), pair.getSecond()))
                    filtered.add(pair);
            }
            // Dispatch immediately on the client, when RTS pathfinding is on, or for small groups. The
            // time-sliced queue is ONLY needed to spread out vanilla's synchronous main-thread A* for a
            // large group; the RTS pathfinder already queues + backpressures requests off-thread, so it
            // doesn't need the stagger - and staggering leaves units idle for a few ticks after their
            // combat state was reset, in which the aggressive-when-idle scan re-acquires the enemy they
            // were just ordered away from (the "team move-away snaps back to attacking" bug).
            if (level.isClientSide() || UnitServerEvents.rtsPathfinding || filtered.size() <= 20) {
                for (Pair<LivingEntity, BlockPos> pair : filtered) {
                    if (pair.getFirst() instanceof Unit unit) {
                        unit.getMoveGoal().setMoveTarget(pair.getSecond());
                    }
                }
            } else {
                UnitServerEvents.queueFormationMove(filtered);
            }
        }

        if (level.isClientSide() && usedAbility != null && usedAbility.oneClickOneUse) {
            HudClientEvents.setLowestCdHudEntity();
        }

        BuildingPlacement actionableBuilding = null;
        if (!this.selectedBuildingPos.equals(new BlockPos(0, 0, 0))) {
            actionableBuilding = BuildingUtils.findBuilding(level.isClientSide(), this.selectedBuildingPos);
        }

        if (actionableBuilding != null && (
            actionableBuilding.ownerName.equals(ownerName) ||
            SandboxServer.isSandboxOp(ownerName) ||
            AlliancesServerEvents.canControlAlly(ownerName, actionableBuilding.ownerName))
        ) {
            for (Ability ability : actionableBuilding.getAbilities()) {
                if (ability.action == action && (ability.isOffCooldown(actionableBuilding) || ability.canBypassCooldown(actionableBuilding))) {
                    if (ability.canTargetEntities && this.unitId > 0) {
                        if (targetEntity != null)
                            ability.use(level, actionableBuilding, targetEntity);
                    } else {
                        ability.use(level, actionableBuilding, preselectedBlockPos);
                    }
                } else if (ability.autocastEnableAction == action) {
                    ability.setAutocast(true, actionableBuilding);
                } else if (ability.autocastDisableAction == action) {
                    ability.setAutocast(false, actionableBuilding);
                }
            }
        }

        ArrayList<PathfinderMob> actionableNonUnits = new ArrayList<>();
        for (int id : unitIds) {
            Entity entity = level.getEntity(id);
            if (entity instanceof PathfinderMob mob) {
                actionableNonUnits.add(mob);
            }
        }

        if ((level.isClientSide() && NonUnitClientEvents.canControlAllMobs()) ||
            (!level.isClientSide() && NonUnitServerEvents.canControlAllMobs(level, ownerName))) {

            for (PathfinderMob mob : actionableNonUnits) {
                if (mob instanceof Unit)
                    continue;

                mob.getNavigation().stop();
                mob.setTarget(null);

                if (!level.isClientSide()) {
                    synchronized (NonUnitServerEvents.nonUnitMoveTargets) {
                        NonUnitServerEvents.nonUnitMoveTargets.removeIf(p -> p.getFirst() == mob);
                    }
                }

                if (List.of(UnitAction.MOVE, UnitAction.FOLLOW, UnitAction.ATTACK_MOVE).contains(action)) {
                    BlockPos bp = preselectedBlockPos;
                    Path path = mob.getNavigation().createPath(bp.getX(), bp.getY(), bp.getZ(), 0);
                    mob.getNavigation().moveTo(path, 1);
                    if (!level.isClientSide()) {
                        synchronized (NonUnitServerEvents.nonUnitMoveTargets) {
                            NonUnitServerEvents.nonUnitMoveTargets.add(new Pair<>(mob, preselectedBlockPos));
                        }
                    }
                } else if (action == UnitAction.ATTACK) {
                    if (level.getEntity(unitId) instanceof LivingEntity le) {
                        mob.setTarget(le);
                    }
                }
                if (!level.isClientSide()) {
                    if (action != UnitAction.ATTACK_MOVE) {
                        NonUnitServerEvents.attackSuppressedNonUnits.add(mob);
                    }
                    NonUnitServerEvents.moveSuppressedNonUnits.add(mob);
                } else {
                    NonUnitClientEvents.isMoveCheckpointGreen = action != UnitAction.ATTACK_MOVE;
                }
            }
        }
    }
}