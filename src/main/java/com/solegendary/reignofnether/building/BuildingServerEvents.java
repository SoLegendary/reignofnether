package com.solegendary.reignofnether.building;

import com.google.common.collect.Sets;
import com.solegendary.reignofnether.ReignOfNether;
import com.solegendary.reignofnether.ability.AbilityClientboundPacket;
import com.solegendary.reignofnether.ability.EnchantAbility;
import com.solegendary.reignofnether.ability.BuildingAbilityClientboundPacket;
import com.solegendary.reignofnether.ability.EquipAbility;
import com.solegendary.reignofnether.ability.heroAbilities.golemsmith.BuildCobbleColossus;
import com.solegendary.reignofnether.alliance.AlliancesServerEvents;
import com.solegendary.reignofnether.building.addon.GarrisonableBuildingAddon;
import com.solegendary.reignofnether.building.addon.ItemShopAddon;
import com.solegendary.reignofnether.building.addon.NetherConvertingAddon;
import com.solegendary.reignofnether.building.addon.NightSourceAddon;
import com.solegendary.reignofnether.building.buildings.monsters.Dungeon;
import com.solegendary.reignofnether.building.buildings.neutral.NeutralTransportPortal;
import com.solegendary.reignofnether.building.buildings.piglins.FlameSanctuary;
import com.solegendary.reignofnether.building.buildings.placements.*;
import com.solegendary.reignofnether.building.buildings.shared.AbstractBridge;
import com.solegendary.reignofnether.building.buildings.villagers.Blacksmith;
import com.solegendary.reignofnether.building.buildings.villagers.CobbleColossusBuilding;
import com.solegendary.reignofnether.building.buildings.villagers.IronGolemBuilding;
import com.solegendary.reignofnether.building.buildings.villagers.Library;
import com.solegendary.reignofnether.building.custombuilding.CustomBuildingServerEvents;
import com.solegendary.reignofnether.building.data.DataType;
import com.solegendary.reignofnether.building.production.ActiveProduction;
import com.solegendary.reignofnether.commands.rtsapi.ResourceObjectiveCriteria;
import com.solegendary.reignofnether.entities.AdjustablePrimedTnt;
import com.solegendary.reignofnether.fogofwar.FrozenChunkClientboundPacket;
import com.solegendary.reignofnether.hud.HudClientboundPacket;
import com.solegendary.reignofnether.player.PlayerServerEvents;
import com.solegendary.reignofnether.registrars.GameRuleRegistrar;
import com.solegendary.reignofnether.research.ResearchServerEvents;
import com.solegendary.reignofnether.resources.*;
import com.solegendary.reignofnether.sandbox.SandboxServer;
import com.solegendary.reignofnether.survival.SurvivalServerEvents;
import com.solegendary.reignofnether.unit.Relationship;
import com.solegendary.reignofnether.unit.UnitAction;
import com.solegendary.reignofnether.unit.UnitServerEvents;
import com.solegendary.reignofnether.unit.goals.BuildRepairGoal;
import com.solegendary.reignofnether.unit.interfaces.AttackerUnit;
import com.solegendary.reignofnether.unit.interfaces.Unit;
import com.solegendary.reignofnether.unit.interfaces.WorkerUnit;
import com.solegendary.reignofnether.unit.units.monsters.CreeperUnit;
import com.solegendary.reignofnether.unit.units.piglins.GhastUnit;
import com.solegendary.reignofnether.unit.units.villagers.GolemSmithUnit;
import com.solegendary.reignofnether.unit.units.villagers.PillagerUnit;
import com.solegendary.reignofnether.util.MiscUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.projectile.LargeFireball;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.TntBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.Objective;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.EntityTravelToDimensionEvent;
import net.minecraftforge.event.entity.living.MobSpawnEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.level.ExplosionEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import javax.annotation.Nullable;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import it.unimi.dsi.fastutil.objects.Object2IntArrayMap;

public class BuildingServerEvents {
    
    public static final DataType<Set<String>> BUILDING_TAGS = DataType.createRegistered(
        ResourceLocation.fromNamespaceAndPath(ReignOfNether.MOD_ID, "building_tags"),
        (tag, server) -> {
            Set<String> tags = Sets.newHashSet();
            if (tag.contains("tags", Tag.TAG_LIST)) {
                ListTag tagList = tag.getList("tags", Tag.TAG_STRING);
                for (int i = 0; i < tagList.size(); i++) {
                    tags.add(tagList.getString(i));
                }
            }
            return tags;
        },
        tags -> {
            CompoundTag nbt = new CompoundTag();
            ListTag tagList = new ListTag();
            for (String tagName : tags) {
                tagList.add(StringTag.valueOf(tagName));
            }
            nbt.put("tags", tagList);
            return nbt;
        },
        Sets::newHashSet
    );
    public static final DataType<ArrayList<BuildingCommand>> BUILDING_COMMANDS = DataType.createRegistered(
        ResourceLocation.fromNamespaceAndPath(ReignOfNether.MOD_ID, "building_commands"),
        (tag, server) -> {
            ArrayList<BuildingCommand> commands = new ArrayList<>();
            if (tag.contains("commands", Tag.TAG_LIST)) {
                ListTag commandList = tag.getList("commands", Tag.TAG_COMPOUND);
                for (int i = 0; i < commandList.size(); i++) {
                    CompoundTag commandTag = commandList.getCompound(i);
                    commands.add(BuildingCommand.getFromNbt(commandTag));
                }
            }
            return commands;
        },
        commands -> {
            CompoundTag nbt = new CompoundTag();
            ListTag commandList = new ListTag();
            for (BuildingCommand command : commands) {
                CompoundTag commandTag = new CompoundTag();
                commandTag.putInt("tickCooldown", command.tickCooldown);
                commandTag.putInt("tickCooldownMax", command.tickCooldownMax);
                commandTag.putString("commandStr", command.commandStr);
                commandTag.putString("condition", command.condition.name());
                commandList.add(commandTag);
            }
            nbt.put("commands", commandList);
            return nbt;
        },
        ArrayList::new
    );
    private static final int BUILDING_SYNC_TICKS_MAX = 20; // how often we send out unit syncing packets
    private static int buildingSyncTicks = BUILDING_SYNC_TICKS_MAX;

    private static final int TNT_BUILDING_BASE_DAMAGE = 20;
    private static final int MAX_SCAFFOLD_DEPTH = 5;

    private static @Nullable ServerLevel serverLevel = null;

    public static @Nullable ServerLevel getServerLevel() { return serverLevel; }

    // buildings that currently exist serverside
    private static final ArrayList<BuildingPlacement> buildings = new ArrayList<>();
    
    public static Object2IntArrayMap<String> populations = new Object2IntArrayMap<>();
    public static final ArrayList<NetherZone> netherZones = new ArrayList<>();

    public static ArrayList<BuildingPlacement> getBuildings() {
        return buildings;
    }

    public static List<BuildingPlacement> getGarrisonableBuildings() {
        ArrayList<BuildingPlacement> garrs = new ArrayList<>();
        for (BuildingPlacement bpl : buildings)
            if (bpl.getBuilding().hasActiveAddon(GarrisonableBuildingAddon.class))
                garrs.add(bpl);
        return garrs;
    }

    public static final Random random = new Random();

    private static final int SAVE_TICKS_MAX = 600;
    private static int saveTicks = 0;
    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent evt) {
        if (evt.phase != TickEvent.Phase.END)
            return;
        saveTicks += 1;
        if (saveTicks >= SAVE_TICKS_MAX) {
            ServerLevel level = evt.getServer().getLevel(Level.OVERWORLD);
            if (level != null) {
                saveBuildings(level);
                saveNetherZones(level);
                saveTicks = 0;
            }
        }
    }

    public static void saveBuildings(ServerLevel level) {
        if (level == null)
            return;
        BuildingSaveData buildingData = BuildingSaveData.getInstance(level);
        buildingData.buildings.clear();

        getBuildings().forEach(b -> {
            b.getDataStorage().setData(BUILDING_TAGS, b.tags);
            b.getDataStorage().setData(BUILDING_COMMANDS, b.commands);

            ItemShopAddon itemShopAddon = b.getBuilding().getActiveAddon(ItemShopAddon.class);
            if (itemShopAddon != null) {
                b.getDataStorage().setData(ItemShopAddon.STOCKED_ITEMS, b.getDataStorage().getData(ItemShopAddon.STOCKED_ITEMS));
            }
            
            PortalPlacement.PortalType portalType = null;
            if (b instanceof PortalPlacement portal) {
                portalType = portal.getPortalType();
            }
            if (b instanceof CustomBuildingPlacement cb) {
                cb.packCommandsNbt();
            }
            buildingData.buildings.add(new BuildingSave(b.originPos,
                    level,
                    b.getBuilding(),
                    b.ownerName,
                    b.rotation,
                    b instanceof ProductionPlacement pb ? pb.getFinalRallyPoint() : b.originPos,
                    b.isDiagonalBridge,
                    b.isBuilt,
                    b.getUpgradeLevel(),
                    portalType,
                    b instanceof PortalPlacement portal && portal.hasDestination() ? portal.destination : new BlockPos(0,0,0),
                    b.scenarioRoleIndex,
                    b.getDataStorage(),
                    b.partialBlocksDestroyed,
                    b instanceof CustomBuildingPlacement cb ? cb.commandsNbt : new ListTag()
            ));
            //ReignOfNether.LOGGER.info("saved buildings/nether in serverevents: " + b.originPos);
        });

        // deduplicate saved buildings by removing any additional buildings with the same originPos
        Set<BlockPos> seenOriginPoses = new HashSet<>();
        buildingData.buildings.removeIf(b -> !seenOriginPoses.add(b.originPos));

        buildingData.save();
        level.getDataStorage().save();
    }

    public static void saveNetherZones(ServerLevel level) {
        NetherZoneSaveData netherData = NetherZoneSaveData.getInstance(level);
        netherData.netherZones.clear();
        netherData.netherZones.addAll(netherZones);
        netherData.save();
        level.getDataStorage().save();

        ReignOfNether.LOGGER.info("saved " + netherZones.size() + " netherzones in serverevents");
    }

    @SubscribeEvent
    public static void loadBuildingsAndNetherZones(ServerStartedEvent evt) {
        ServerLevel level = evt.getServer().getLevel(Level.OVERWORLD);

        if (level != null) {
            CustomBuildingServerEvents.loadCustomBuildings(level);
            BuildingSaveData buildingData = BuildingSaveData.getInstance(level);
            NetherZoneSaveData netherData = NetherZoneSaveData.getInstance(level);
            ArrayList<BlockPos> placedNZs = new ArrayList<>();
            BuildingServerEvents.getBuildings().clear();
            buildingData.buildings.forEach(b -> {
                BuildingPlacement building = BuildingUtils.getNewBuildingPlacement(b.building,
                    level,
                    b.originPos,
                    b.rotation,
                    b.ownerName,
                    b.isDiagonalBridge
                );

                if (building != null) {
                    building.partialBlocksDestroyed = b.partialBlocksDestroyed;
                    building.dataStorage = b.dataStorage;
                    
                    building.tags = b.dataStorage.getData(BUILDING_TAGS);
                    building.commands = b.dataStorage.getData(BUILDING_COMMANDS);
                    
                    building.scenarioRoleIndex = b.scenarioRoleIndex;
                    building.isBuilt = b.isBuilt;
                    BuildingServerEvents.getBuildings().add(building);
                    if (building instanceof ProductionPlacement pb) {
                        pb.setRallyPoint(b.rallyPoint);
                    }

                    if (b.upgradeLevel > 0) {
                        if (building instanceof PortalPlacement portal) {
                            if (!(building.getBuilding() instanceof NeutralTransportPortal)) {
                                portal.changePortalStructure(b.portalType);
                            }
                            if (b.portalDestination != null && !b.portalDestination.equals(new BlockPos(0, 0, 0))) {
                                portal.destination = b.portalDestination;
                            }
                        } else if (building instanceof BeaconPlacement beacon) {
                            beacon.changeBeaconStructure(b.upgradeLevel);
                        } else {
                            String upgradedStructureName = building.getBuilding().getUpgradedStructureName(b.upgradeLevel);
                            if (!upgradedStructureName.equals(building.getBuilding().structureName)) {
                                building.changeStructure(upgradedStructureName);
                            }
                        }
                    }
                    // setNetherZone can only be run once - this supercedes where it normally happens in tick() ->
                    // onBuilt()
                    NetherConvertingAddon ncb;
                    if ((ncb = building.getBuilding().getActiveAddon(NetherConvertingAddon.class)) != null && ncb.getMaxNetherRange(building) > 0) {
                        for (NetherZone nz : netherData.netherZones)
                            if (building.isPosInsideBuilding(nz.getOrigin())) {
                                ncb.setNetherZone(building, nz, false);
                                placedNZs.add(nz.getOrigin());
                                ReignOfNether.LOGGER.info("loaded netherzone for: " + b.building.name + "|" + b.originPos);
                                break;
                            }
                    }
                    if (building instanceof CustomBuildingPlacement cb) {
                        cb.setAndUnpackCommandsNbt(b.commandsNbt);
                    }

                    ReignOfNether.LOGGER.info("loaded building in serverevents: " + b.building.name + "|" + b.originPos);
                }
            });
            netherData.netherZones.forEach(nz -> {
                if (!placedNZs.contains(nz.getOrigin())) {
                    BuildingServerEvents.netherZones.add(nz);
                    nz.startRestoring();
                    ReignOfNether.LOGGER.info("loaded orphaned netherzone: " + nz.getOrigin());
                }
            });
            saveNetherZones(level);
        }
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent evt) {
        ServerLevel level = evt.getServer().getLevel(Level.OVERWORLD);
        if (level != null) {
            for (BuildingPlacement bp : getBuildings()) {
                if (bp instanceof ProductionPlacement pp)
                    for (ActiveProduction activeProd : new ArrayList<>(pp.productionQueue))
                        pp.cancelProductionItem(activeProd.item, true);
            }
            saveNetherZones(level);
            saveBuildings(level);
            netherZones.clear();
            buildings.clear();
        }
        populations.clear();
    }

    @Nullable
    public static BuildingPlacement placeBuilding(
        Building building,
        BlockPos originPos,
        Rotation rotation,
        String ownerName,
        int[] builderUnitIds,
        boolean queue, // shift-queue the building for assigned workers
        boolean isDiagonalBridge,
        boolean fromCommand, // ignore resources, terrain or any other restrictions and self-build
        boolean ignoreFog
    ) {
        if (serverLevel == null)
            return null;

        BuildingPlacement newBuilding = BuildingUtils.getNewBuildingPlacement(building,
            serverLevel,
            originPos,
            rotation,
            ownerName,
            isDiagonalBridge
        );
        return placeBuilding(newBuilding, originPos, rotation, ownerName, builderUnitIds, queue, isDiagonalBridge, fromCommand, ignoreFog);
    }

    public static BuildingPlacement placeBuilding(
        BuildingPlacement newBuilding,
        BlockPos originPos,
        Rotation rotation,
        String ownerName,
        int[] builderUnitIds,
        boolean queue, // shift-queue the building for assigned workers
        boolean isDiagonalBridge,
        boolean fromCommand, // ignore resources, terrain or any other restrictions and self-build
        boolean ignoreFog
    ) {
        boolean buildingExists = false;
        for (BuildingPlacement placement : buildings) {
            if (placement.originPos.equals(originPos)) {
                buildingExists = true;
                break;
            }
        }
        GolemSmithUnit colossusCaster = null; // set below if this is a Cobble Colossus placement; charged on success
        if (newBuilding != null && !buildingExists && serverLevel != null) {

            // Handle special building (Cobble Colossus): require one of the builders to be a golem smith who has
            // the ability ready (rank, cooldown, mana) - it pays the ability's cost once placement succeeds below
            if (newBuilding.getBuilding() instanceof CobbleColossusBuilding) {
                for (int id : builderUnitIds) {
                    Entity entity = serverLevel.getEntity(id);
                    if (entity instanceof GolemSmithUnit golemSmith && golemSmith.getOwnerName().equals(ownerName)) {
                        BuildCobbleColossus ability = golemSmith.getHeroAbility(BuildCobbleColossus.class);
                        if (ability != null && ability.getRank(golemSmith) >= 1 &&
                            (ability.isOffCooldown(golemSmith) || ability.canBypassCooldown(golemSmith)) &&
                            golemSmith.getMana() >= ability.getManaCost(golemSmith)) {
                            colossusCaster = golemSmith;
                            break;
                        }
                    }
                }
                if (colossusCaster == null && !fromCommand) {
                    FogBuildingClientboundPacket.removeFogQueuedBuilding(originPos);
                    return null;
                }
            }

            // Handle special building (Iron Golem)
            if (newBuilding.getBuilding() instanceof IronGolemBuilding) {
                int currentPop = UnitServerEvents.getCurrentPopulation(ownerName);
                int popSupply = BuildingServerEvents.getTotalPopulationSupply(ownerName);

                boolean canAffordPop = false;
                for (Resources resources : ResourcesServerEvents.resourcesList) {
                    if (resources.ownerName.equals(ownerName)
                            && (currentPop + ResourceCosts.IRON_GOLEM.population) <= popSupply) {
                        canAffordPop = true;
                        break;
                    }
                }
                if (!canAffordPop && !fromCommand) {
                    ResourcesClientboundPacket.warnInsufficientPopulation(ownerName);
                    FogBuildingClientboundPacket.removeFogQueuedBuilding(originPos);
                    return null;
                }
            }

            boolean canAfford = fromCommand || newBuilding.canAfford(ownerName);
            if (!canAfford) {
                warnInsufficientResources(newBuilding);
                FogBuildingClientboundPacket.removeFogQueuedBuilding(originPos);
                return null;
            }

            boolean isSandbox = SandboxServer.isAnyoneASandboxPlayer();
            if (!fromCommand && !isSandbox && !BuildingValidators.isInBrightChunk(serverLevel, newBuilding.centrePos, ownerName) && !ignoreFog) {
                for (int id : builderUnitIds) {
                    Entity entity = serverLevel.getEntity(id);
                    if (entity instanceof WorkerUnit workerUnit) {
                        if (!queue) {
                            Unit.fullResetBehaviours((Unit) entity);
                        }
                        workerUnit.getExploreBuildLocationGoal().getFogQueuedBuildings().add(newBuilding);
                    }
                }
                return null;
            } else if (!fromCommand) {
                String errorMsgKey = BuildingValidators.getPlacementValidityError(serverLevel, newBuilding.getBuilding(), originPos, ownerName, rotation, isDiagonalBridge, isSandbox, true);
                if (errorMsgKey != null) {
                    HudClientboundPacket.showTempMessageI18n(ownerName, errorMsgKey);
                    FogBuildingClientboundPacket.removeFogQueuedBuilding(originPos);
                    return null;
                }
            }

            if (fromCommand ||
                    (serverLevel.getGameRules().getRule(GameRuleRegistrar.SLANTED_BUILDING).get() &&
                            !(newBuilding.getBuilding() instanceof AbstractBridge))) {
                BuildingUtils.clearBuildingArea(newBuilding);
            }
            buildings.add(newBuilding);
            newBuilding.forceChunk(true);
            int minY = BuildingUtils.getMinCorner(newBuilding.blocks).getY();

            if (!(newBuilding.getBuilding() instanceof AbstractBridge))
                for (BuildingBlock block : newBuilding.blocks)
                    if (block.getBlockPos().getY() == minY && !block.getBlockState().isAir())
                        placeScaffoldingUnder(block, newBuilding);

            boolean hasFastBuildCheat = ResearchServerEvents.playerHasCheat(ownerName, "warpten") ||
                    SandboxServer.soleSandboxPlayerHasCheat("warpten");

            if (SandboxServer.isAnyoneASandboxPlayer() && hasFastBuildCheat) {
                newBuilding.maxBlocksPerTick = 4;
                newBuilding.queueAllBlocks(serverLevel);
            } else {
                // speed up first capitol
                if (newBuilding.isCapitol && BuildingUtils.getTotalCompletedBuildingsOwned(false, ownerName) == 0) {
                    newBuilding.blocksPerBuild = 2;
                    newBuilding.maxBlocksPerTick = 2;
                }
                for (BuildingBlock block : newBuilding.blocks) {
                    if (block.getBlockPos().getY() <= minY + (newBuilding.getBuilding().foundationYLayers - 1)
                            && newBuilding.getBuilding().startingBlockTypes.contains(block.getBlockState().getBlock())) {
                        newBuilding.addToBlockPlaceQueue(block);
                    }
                }
            }

            BuildingClientboundPacket.placeBuilding(originPos,
                    newBuilding.getBuilding(),
                    rotation,
                    newBuilding.getBuilding() instanceof AbstractBridge ? "" : ownerName,
                    -1,
                    newBuilding.blockPlaceQueue.size(),
                    isDiagonalBridge,
                    0,
                    false,
                    PortalPlacement.PortalType.BASIC,
                    originPos
            );
            if (!fromCommand) {
                ResourcesServerEvents.addSubtractResources(new Resources(ownerName,
                        -newBuilding.getBuilding().cost.food,
                        -newBuilding.getBuilding().cost.wood,
                        -newBuilding.getBuilding().cost.ore
                ));
            }

            if (SandboxServer.isAnyoneASandboxPlayer() && (ownerName.isEmpty() || ownerName.equals("Enemy")))
                newBuilding.selfBuilding = true;

            assignBuilderUnits(builderUnitIds, queue, newBuilding);

            // charge the golem smith that cast the ability only once the colossus is actually placed, and
            // remember it so cancelling the building can refund mana/cooldown proportionally (see cancelBuilding)
            if (colossusCaster != null && newBuilding instanceof CobbleColossusPlacement ccp) {
                BuildCobbleColossus ability = colossusCaster.getHeroAbility(BuildCobbleColossus.class);
                if (ability != null) {
                    ccp.casterUnitId = colossusCaster.getId();
                    colossusCaster.setMana(colossusCaster.getMana() - ability.getManaCost(colossusCaster));
                    ability.setToMaxCooldown(colossusCaster);
                    AbilityClientboundPacket.sendSetCooldownPacket(colossusCaster.getId(), ability.action, ability.cooldownMax);
                }
            }

            for (LivingEntity entity : UnitServerEvents.getAllUnits()) {
                if (entity instanceof Unit unit && unit.getOwnerName().equals(ownerName) &&
                        newBuilding.isPosInsideBuilding(entity.getOnPos().above().above()) &&
                        (unit.getMoveGoal().getMoveTarget() == null ||
                                newBuilding.isPosInsideBuilding(unit.getMoveGoal().getMoveTarget()))) {
                    moveNonBuildersAwayFromBuildingFoundations(entity, builderUnitIds, newBuilding);
                }
            }
            moveAnimalsAwayFromBuildingFoundations(newBuilding);

            if (newBuilding.getBuilding() instanceof AbstractBridge)
                newBuilding.ownerName = "";

            if (SandboxServer.isAnyoneASandboxPlayer() && builderUnitIds.length == 0) {
                newBuilding.getBuilding().shouldDestroyOnReset = false;
                saveBuildings(serverLevel);
            }
            return newBuilding;
        }
        return null;
    }

    private static void placeScaffoldingUnder(BuildingBlock block, BuildingPlacement newBuilding) {
        BlockPos basePos = block.getBlockPos();
        int yBelow = 0;
        BlockState bsBelow;

        // Search downward for a solid block up to -5 levels below
        while (yBelow > -MAX_SCAFFOLD_DEPTH) {
            yBelow--;
            BlockPos bpBelow = basePos.offset(0, yBelow, 0);
            if (MiscUtil.isSolidBlocking(newBuilding.level, bpBelow)) {
                break; // Found a solid block, exit loop
            }
        }
        if (yBelow <= -MAX_SCAFFOLD_DEPTH) {
            return;
        }

        // Place scaffolding from the lowest point back to the original block's level
        for (int y = yBelow + 1; y < 0; y++) {
            BlockPos scaffoldPos = basePos.offset(0, y, 0);
            BuildingBlock scaffold = new BuildingBlock(scaffoldPos, Blocks.SCAFFOLDING.defaultBlockState());
            newBuilding.getScaffoldBlocks().add(scaffold);
            newBuilding.addToBlockPlaceQueue(scaffold);
        }
    }


    private static void assignBuilderUnits(int[] builderUnitIds, boolean queue, BuildingPlacement newBuilding) {
        if (serverLevel == null)
            return;

        for (int id : builderUnitIds) {
            Entity entity = serverLevel.getEntity(id);
            if (entity instanceof Unit unit && unit.getBuildRepairGoal() != null) {
                BuildRepairGoal goal = unit.getBuildRepairGoal();
                if (queue) {
                    if (goal.queuedBuildings.isEmpty()) {
                        unit.resetBehaviours();
                        if (entity instanceof WorkerUnit workerUnit)
                            WorkerUnit.resetBehavioursExceptExploreBuild(workerUnit);
                    }
                    goal.queuedBuildings.add(newBuilding);
                    if (goal.getBuildingTarget() == null) {
                        goal.startNextQueuedBuilding();
                    }
                } else {
                    unit.resetBehaviours();
                    if (entity instanceof WorkerUnit workerUnit)
                        WorkerUnit.resetBehavioursExceptExploreBuild(workerUnit);
                    goal.setBuildingTarget(newBuilding);
                }
            }
        }
    }

    private static void warnInsufficientResources(BuildingPlacement newBuilding) {
        ResourcesClientboundPacket.warnInsufficientResources(newBuilding.ownerName,
            ResourcesServerEvents.canAfford(newBuilding.ownerName, ResourceName.FOOD, newBuilding.getBuilding().cost.food),
            ResourcesServerEvents.canAfford(newBuilding.ownerName, ResourceName.WOOD, newBuilding.getBuilding().cost.wood),
            ResourcesServerEvents.canAfford(newBuilding.ownerName, ResourceName.ORE, newBuilding.getBuilding().cost.ore),
            ResourcesServerEvents.canAfford(newBuilding.ownerName, ResourceName.EMERALD, newBuilding.getBuilding().cost.emerald)
        );
    }

    private static void moveNonBuildersAwayFromBuildingFoundations(
        LivingEntity entity, int[] builderUnitIds, BuildingPlacement newBuilding
    ) {
        boolean b = true;
        for (int id : builderUnitIds) {
            if (id == entity.getId()) {
                b = false;
                break;
            }
        }
        if (b) {
            UnitServerEvents.addActionItem(((Unit) entity).getOwnerName(),
                UnitAction.MOVE,
                -1,
                new int[] { entity.getId() },
                newBuilding.getClosestGroundPos(entity.getOnPos(), 3, true),
                new BlockPos(0, 0, 0)
            );
        }
    }

    private static void moveAnimalsAwayFromBuildingFoundations(BuildingPlacement newBuilding) {
        List<Mob> mobs = MiscUtil.getEntitiesWithinRange(newBuilding.centrePos.getCenter(), 10, Mob.class, newBuilding.level);
        for (Mob mob : mobs) {
            if (ResourceSources.isHuntableAnimal(mob)) {
                BlockPos bp = newBuilding.getClosestGroundPos(mob.getOnPos(), 3, true);
                Path path = mob.getNavigation().createPath(bp.getX(), bp.getY(), bp.getZ(), 0);
                mob.getNavigation().moveTo(path, 1);
            }
        }
    }

    public static void cancelBuilding(BuildingPlacement building, String playerName) {
        if (building == null)
            return;
        if (building.isBuilt && !SandboxServer.isSandboxPlayer(playerName) &&
            BuildingUtils.getTotalCompletedBuildingsOwned(false, building.ownerName) == 1) {
            HudClientboundPacket.showTempMessageI18n(playerName,"hud.helperbuttons.reignofnether.cancel.error");
            return;
        }
        if (building.getBuilding().capturable && !SandboxServer.isAnyoneASandboxPlayer()) {
            HudClientboundPacket.showTempMessageI18n(playerName,"hud.helperbuttons.reignofnether.cancel.error");
            return;
        }
        NightSourceAddon nsa = building.getBuilding().getActiveAddon(NightSourceAddon.class);
        if (nsa != null && nsa.getNightRange(building) > 0 && building.isBuilt && !SandboxServer.isAnyoneASandboxPlayer()) {
            HudClientboundPacket.showTempMessageI18n(playerName,"hud.helperbuttons.reignofnether.cancel.error");
            return;
        }

        // remove from tracked buildings, all of its leftover queued blocks and then blow it up
        buildings.remove(building);
        NetherConvertingAddon ncb;
        if ((ncb = building.getBuilding().getActiveAddon(NetherConvertingAddon.class)) != null && ncb.getMaxNetherRange(building) > 0 && ncb.getNetherZone(building) != null) {
            NetherZone nz = ncb.getNetherZone(building);
            if (nz != null)
                nz.startRestoring();
            saveNetherZones(serverLevel);
        }
        FrozenChunkClientboundPacket.setBuildingDestroyedServerside(building.originPos);

        // AOE2-style refund: return the % of the non-built portion of the building
        // eg. cancelling a building at 70% completion will refund only 30% cost
        // in survival, refund 50% of this amount
        if (!building.isBuilt || SurvivalServerEvents.isEnabled()) {

            float buildPercent = building.getBlocksPlacedPercent();
            int food = Math.round(building.getBuilding().cost.food * (1 - buildPercent));
            int wood = Math.round(building.getBuilding().cost.wood * (1 - buildPercent));
            int ore = Math.round(building.getBuilding().cost.ore * (1 - buildPercent));

            if (building.isBuilt && SurvivalServerEvents.isEnabled()) {
                food = Math.round(building.getBuilding().cost.food * 0.5f * buildPercent);
                wood = Math.round(building.getBuilding().cost.wood * 0.5f * buildPercent);
                ore = Math.round(building.getBuilding().cost.ore * 0.5f * buildPercent);
            }
            if (food > 0 || wood > 0 || ore > 0) {
                Resources res = new Resources(building.ownerName, food, wood, ore);
                ResourcesServerEvents.addSubtractResources(res);
                ResourcesClientboundPacket.showFloatingText(res, building.centrePos);
            }

            // the Cobble Colossus building has no resource cost, so cancelling it instead refunds mana and
            // cooldown to the golem smith that placed it, using the same (1 - buildPercent) ratio as above
            if (!building.isBuilt && building instanceof CobbleColossusPlacement ccp && serverLevel != null) {
                Entity casterEntity = serverLevel.getEntity(ccp.casterUnitId);
                if (casterEntity instanceof GolemSmithUnit golemSmith) {
                    BuildCobbleColossus ability = golemSmith.getHeroAbility(BuildCobbleColossus.class);
                    if (ability != null) {
                        golemSmith.setMana(golemSmith.getMana() + ability.getManaCost(golemSmith) * (1 - buildPercent));
                        float newCooldown = Math.max(0, golemSmith.getCooldown(ability) - ability.cooldownMax * (1 - buildPercent));
                        golemSmith.setCooldown(ability, newCooldown);
                        AbilityClientboundPacket.sendSetCooldownPacket(golemSmith.getId(), ability.action, newCooldown);
                    }
                }
            }
        }
        building.destroy((ServerLevel) building.getLevel());
    }

    public static int getTotalPopulationSupply(String ownerName) {
        if (ResearchServerEvents.playerHasCheat(ownerName, "foodforthought")) {
            return UnitServerEvents.maxPopulation;
        }

        int totalPopulationSupply = 0;
        for (BuildingPlacement building : buildings)
            if (building.ownerName.equals(ownerName) && building.isBuilt) {
                totalPopulationSupply += building.getBuilding().cost.population;
            }
        return Math.min(UnitServerEvents.maxPopulation, totalPopulationSupply);
    }

    // similar to BuildingClientEvents getPlayerToBuildingRelationship: given a Unit and Building, what is the
    // relationship between them
    public static Relationship getUnitToBuildingRelationship(Unit unit, BuildingPlacement building) {
        if (unit.getOwnerName().equals(building.ownerName)) {
            return Relationship.OWNED;
        } else {
            return Relationship.HOSTILE;
        }
    }

    private static void placeBuildingsClientside() {
        for (BuildingPlacement building : buildings) {
            BuildingClientboundPacket.placeBuilding(building.originPos,
                    building.getBuilding(),
                    building.rotation,
                    building.ownerName,
                    building.scenarioRoleIndex,
                    building.blockPlaceQueue.size(),
                    building.getBuilding() instanceof AbstractBridge && building.isDiagonalBridge,
                    building.getUpgradeLevel(),
                    building.isBuilt,
                    building instanceof PortalPlacement p ? p.getPortalType() : PortalPlacement.PortalType.BASIC,
                    building instanceof PortalPlacement p && p.hasDestination() ? p.destination : new BlockPos(0, 0, 0)
            );

            if (building.getBuilding() instanceof Library) {
                for (EnchantAbility ability : building.getDataStorage().getData(Library.AUTO_CAST_ENCHANTS)) {
                    BuildingAbilityClientboundPacket.doAbility(ability.action, building.originPos);
                }
            }else if (building.getBuilding() instanceof Blacksmith) {
                EquipAbility ability = building.getDataStorage().getData(Blacksmith.AUTO_CAST_EQUIP);
                if (ability != null) {
                    BuildingAbilityClientboundPacket.doAbility(ability.action, building.originPos);
                }
            }
        }
    }

    public static void placeBuildingClientside(BlockPos pos) {
        for (BuildingPlacement building : buildings) {
            if (building.originPos.equals(pos)) {
                BuildingClientboundPacket.placeBuilding(building.originPos,
                        building.getBuilding(),
                        building.rotation,
                        building.ownerName,
                        building.scenarioRoleIndex,
                        building.blockPlaceQueue.size(),
                        building.getBuilding() instanceof AbstractBridge && building.isDiagonalBridge,
                        building.getUpgradeLevel(),
                        building.isBuilt,
                        building instanceof PortalPlacement p ? p.getPortalType() : PortalPlacement.PortalType.BASIC,
                        building instanceof PortalPlacement p && p.hasDestination() ? p.destination : new BlockPos(0, 0, 0)
                );
            }
            break;
        }
    }

    @SubscribeEvent
    public static void onPlayerJoin(PlayerEvent.PlayerLoggedInEvent evt) {
        if (!PlayerServerEvents.rtsSyncingEnabled) {
            return;
        }
        MinecraftServer server = evt.getEntity().level().getServer();
        if (server == null || !server.isDedicatedServer()) {
            CompletableFuture.delayedExecutor(1000, TimeUnit.MILLISECONDS).execute(BuildingServerEvents::placeBuildingsClientside);
        } else {
            placeBuildingsClientside();
        }
        //ReignOfNether.LOGGER.info("Synced " + buildings.size() + " buildings with player logged in");
    }

    // prevent players from breaking blocks of invulnerable buildings
    // runs before onPlayerBlockBreak so that cancelled breaks don't trigger building damage
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onPlayerBlockBreakInvulnerable(BlockEvent.BreakEvent evt) {
        if (evt.getLevel().isClientSide())
            return;

        BuildingPlacement bpl = BuildingUtils.findBuilding(evt.getLevel().isClientSide(), evt.getPos());
        if (bpl != null && bpl.getBuilding().invulnerable && bpl.isPosPartOfBuilding(evt.getPos(), true))
            evt.setCanceled(true);
    }

    // if blocks are destroyed manually by a player then help it along by causing periodic explosions
    @SubscribeEvent
    public static void onPlayerBlockBreak(BlockEvent.BreakEvent evt) {
        if (!evt.getLevel().isClientSide()) {
            for (BuildingPlacement building : buildings)
                if (building.isPosPartOfBuilding(evt.getPos(), true)) {
                    building.onBlockBreak((ServerLevel) evt.getLevel(), evt.getPos(), true);
                }
        }
    }

    // prevent dungeons spawners from actually spawning
    @SubscribeEvent
    public static void onLivingSpawn(MobSpawnEvent.FinalizeSpawn evt) {
        if (evt.getSpawnType() == MobSpawnType.SPAWNER) {
            if (evt.getSpawner() != null && evt.getSpawner().getSpawnerBlockEntity() != null) {
                BlockPos bp = evt.getSpawner().getSpawnerBlockEntity().getBlockPos();
                BuildingPlacement bpl = BuildingUtils.findBuilding(false, bp);
                if (bpl != null &&
                   (bpl.getBuilding() instanceof Dungeon ||
                    bpl.getBuilding() instanceof FlameSanctuary)) {
                    evt.getEntity().discard();
                }
            }
        }
    }

    @SubscribeEvent
    public static void onWorldTick(TickEvent.LevelTickEvent evt) {
        if (evt.phase != TickEvent.Phase.END || evt.level.isClientSide() || evt.level.dimension() != Level.OVERWORLD) {
            return;
        }

        serverLevel = (ServerLevel) evt.level;

        buildingSyncTicks -= 1;
        if (buildingSyncTicks <= 0) {
            buildingSyncTicks = BUILDING_SYNC_TICKS_MAX;
            for (BuildingPlacement building : buildings) {
                BuildingClientboundPacket.syncBuilding(building.originPos, building.getBlocksPlaced(),
                        building.partialBlocksDestroyed, building.ownerName, building.scenarioRoleIndex);
                if (building.getBuilding() instanceof GuardedTowerAddon)
                    BuildingClientboundPacket.syncGuardRespawn(building.originPos, building.guardRespawnTicks);
            }
        }
        // need to remove from the list first as destroy() will read it to check defeats
        List<BuildingPlacement> buildingsToDestroy = new ArrayList<>();
        for (BuildingPlacement buildingPlacement : buildings) {
            if (buildingPlacement.shouldBeDestroyed()) {
                buildingsToDestroy.add(buildingPlacement);
            }
        }
        buildings.removeIf(b -> {
            if (b.shouldBeDestroyed()) {
                NetherConvertingAddon ncb;
                if ((ncb = b.getBuilding().getActiveAddon(NetherConvertingAddon.class)) != null && ncb.getMaxNetherRange(b) > 0 && ncb.getNetherZone(b) != null) {
                    NetherZone nz = ncb.getNetherZone(b);
                    if (nz != null)
                        nz.startRestoring();
                    saveNetherZones(serverLevel);
                }
                FrozenChunkClientboundPacket.setBuildingDestroyedServerside(b.originPos);
                return true;
            }
            return false;
        });

        for (BuildingPlacement building : buildingsToDestroy)
            building.destroy(serverLevel);

        ArrayList<BuildingPlacement> bpls = new ArrayList<>(buildings);
        for (BuildingPlacement building : bpls)
            building.tick(serverLevel);

        for (NetherZone netherConversionZone : netherZones)
            netherConversionZone.tick(serverLevel);

        int nzSizeBefore = netherZones.size();
        netherZones.removeIf(NetherZone::isDone);
        int nzSizeAfter = netherZones.size();
        if (nzSizeBefore != nzSizeAfter) {
            saveNetherZones(serverLevel);
        }

        String playerName;
        if (serverLevel.getServer().getTickCount() % 10 == 0) {
            for (Objective objective : serverLevel.getScoreboard().getObjectives()) {
                if (objective.getCriteria().equals(ResourceObjectiveCriteria.POPULATION))
                    for (ServerPlayer player : serverLevel.players()) {
                        playerName = player.getName().getString();
                        int currentPopulation = UnitServerEvents.getCurrentPopulation(playerName);
                        if (serverLevel != null && currentPopulation != populations.getInt(playerName)) {
                            populations.put(playerName, currentPopulation);
	                        serverLevel.getScoreboard().forAllObjectives(ResourceObjectiveCriteria.POPULATION, playerName, (p_9178_) -> p_9178_.setScore(currentPopulation));
                        }
                    }
            }
            
            for (BuildingPlacement bpl : getBuildings()) {
                if (bpl instanceof GraveyardPlacement gy && gy.getUpgradeLevel() > 0 && gy.autoRelease) {
                    playerName = gy.ownerName;
                    int currentPop = UnitServerEvents.getCurrentPopulation(playerName);
                    int popSupply = BuildingServerEvents.getTotalPopulationSupply(gy.ownerName);
                    if (popSupply > currentPop)
                        gy.releaseNextUnit();
                }
            }
        }
    }

    // cancel all explosion damage to non-building blocks
    // cancel damage to entities and non-building blocks if it came from a non-entity source such as:
    // - building block breaks
    // - beds (vanilla)
    // - respawn anchors (vanilla)
    @SubscribeEvent
    public static void onExplosion(ExplosionEvent.Detonate evt) {
        Explosion exp = evt.getExplosion();

        GhastUnit ghastUnit = null;
        CreeperUnit creeperUnit = null;
        PillagerUnit pillagerUnit = null;

        if (evt.getExplosion().getExploder() instanceof CreeperUnit cUnit) {
            creeperUnit = cUnit;
        }
        else if (evt.getExplosion().getExploder() instanceof PillagerUnit pUnit) {
            pillagerUnit = pUnit;
        } else if (evt.getExplosion().getExploder() instanceof LargeFireball fireball && fireball.getOwner() instanceof GhastUnit gUnit) {
            ghastUnit = gUnit;
        }

        if (exp.getExploder() == null && ghastUnit == null) {
            evt.getAffectedEntities().clear();
        }

        // apply creeper, ghast and mounted pillager attack damage as bonus damage to buildings
        // this is dealt in addition to the actual blocks destroyed by the explosion itself
        if (creeperUnit != null || ghastUnit != null || pillagerUnit != null || exp.getExploder() instanceof PrimedTnt) {
            Set<BuildingPlacement> affectedBuildings = new HashSet<>();

            if (pillagerUnit != null) {
                Vec3 pos = evt.getExplosion().getPosition();
                evt.getAffectedBlocks().add(new BlockPos((int) pos.x, (int) pos.y - 1, (int) pos.z));
            }

            for (BlockPos bp : evt.getAffectedBlocks()) {
                BuildingPlacement building = BuildingUtils.findBuilding(false, bp);

                if (building != null) {
                    // prevent enemy ghasts friendly firing their own buildings
                    if (!(SurvivalServerEvents.isEnabled() && ghastUnit != null &&
                            SurvivalServerEvents.ENEMY_OWNER_NAME.equals(ghastUnit.getOwnerName()) &&
                            SurvivalServerEvents.ENEMY_OWNER_NAME.equals(building.ownerName)))
                        affectedBuildings.add(building);
                }
            }
            for (BuildingPlacement building : affectedBuildings) {
                float atkDmg = 0;
                if (ghastUnit != null) {
                    atkDmg = ghastUnit.getUnitAttackDamage();
                    building.lastAttacker = ghastUnit;
                } else if (creeperUnit != null) {
                    atkDmg = creeperUnit.getUnitAttackDamage();
                    if (creeperUnit.isPowered()) {
                        atkDmg *= CreeperUnit.CHARGED_DAMAGE_MULT;
                    }
                    building.lastAttacker = creeperUnit;
                } else if (pillagerUnit != null) {
                    atkDmg = pillagerUnit.getUnitAttackDamage() / 2;
                    building.lastAttacker = pillagerUnit;
                } else if (exp.getExploder() instanceof AdjustablePrimedTnt aTNT) {
                    float mult = 1.0f;
                    if (aTNT.getOwner() instanceof AttackerUnit aUnit) {
                        mult = aUnit.getBuildingDamageMultiplier();
                    }
                    atkDmg = aTNT.getExplosionBuildingDamage() * mult;
                } else if (exp.getExploder() instanceof PrimedTnt tnt) {
                    float mult = 1.0f;
                    if (tnt.getOwner() instanceof AttackerUnit aUnit) {
                        mult = aUnit.getBuildingDamageMultiplier();
                    }
                    atkDmg = TNT_BUILDING_BASE_DAMAGE * mult;
                }

                if (atkDmg > 0) {
                    // all explosion damage will directly hit all occupants at an average of 1/4 rate
                    GarrisonableBuildingAddon garr;
                    if ((garr = building.getBuilding().getActiveAddon(GarrisonableBuildingAddon.class)) != null) {
                        for (LivingEntity le : garr.getOccupants(building))
                            le.hurt(exp.getDamageSource(), (random.nextFloat(atkDmg + 1)) / 2f);
                    }
                    building.damage(atkDmg * 2);
                }

            }
        }
        // don't do any block damage apart from the scripted building damage above or damage to leaves/tnt
        if (serverLevel == null || !serverLevel.getGameRules().getRule(GameRuleRegistrar.DO_UNIT_GRIEFING).get()) {
            evt.getAffectedBlocks().removeIf(bp -> {
                BlockState bs = evt.getLevel().getBlockState(bp);
                return !(bs.getBlock() instanceof LeavesBlock) && !(bs.getBlock() instanceof TntBlock);
            });
        }

    }

    @SubscribeEvent
    public static void onEntityTravelToDimension(EntityTravelToDimensionEvent evt) {
        BuildingPlacement building = BuildingUtils.findBuilding(evt.getEntity().level().isClientSide(), evt.getEntity().getOnPos());
        if (building != null) {
            evt.setCanceled(true);

            if (evt.getEntity() instanceof ServerPlayer player &&
                !player.isSpectator() &&
                (AlliancesServerEvents.isAllied(player.getName().getString(), building.ownerName) ||
                building.getBuilding() instanceof NeutralTransportPortal ||
                player.getName().getString().equals(building.ownerName)) &&
                building instanceof PortalPlacement portal &&
                portal.hasDestination()) {

                player.teleportTo(portal.destination.getX(), portal.destination.getY(), portal.destination.getZ());
                building.level.playSound(null, building.centrePos, SoundEvents.ENDERMAN_TELEPORT,
                        player.getSoundSource(), 1.0F, 1.0F);
                building.level.playSound(null, portal.destination, SoundEvents.ENDERMAN_TELEPORT,
                        player.getSoundSource(), 1.0F, 1.0F);
            }
        }
    }

    @SubscribeEvent
    public static void onCropTrample(BlockEvent.FarmlandTrampleEvent evt) {
        if (BuildingUtils.isPosInsideAnyBuilding(evt.getEntity().level().isClientSide(), evt.getPos())) {
            evt.setCanceled(true);
        }
    }

    // prevent crops from becoming items when a farm is damaged
    @SubscribeEvent
    public static void onItemDrop(EntityJoinLevelEvent evt) {
        if (evt.getEntity() instanceof ItemEntity ie && BuildingUtils.isPosInsideFarm(evt.getLevel().isClientSide(), ie.getOnPos())) {
            Item item = ie.getItem().getItem();
            if (List.of(Items.NETHER_WART, Items.WHEAT, Items.CARROT, Items.BEETROOT, Items.POTATO).contains(item)) {
                evt.setCanceled(true);
            }
        }
    }

    public static void replaceClientBuilding(BlockPos buildingPos) {
        if (!PlayerServerEvents.rtsSyncingEnabled) {
            return;
        }
        for (BuildingPlacement building : buildings) {
            if (building.originPos.equals(buildingPos)) {
                BuildingClientboundPacket.placeBuilding(
                        building.originPos,
                        building.getBuilding(),
                        building.rotation,
                        building.ownerName,
                        building.scenarioRoleIndex,
                        building.blockPlaceQueue.size(),
                        building.getBuilding() instanceof AbstractBridge && building.isDiagonalBridge,
                        building.getUpgradeLevel(),
                        building.isBuilt,
                        building instanceof PortalPlacement p ? p.getPortalType() : PortalPlacement.PortalType.BASIC,
                        building instanceof PortalPlacement p && p.getPortalType() == PortalPlacement.PortalType.TRANSPORT ? p.destination : new BlockPos(0,0,0)
                );
                return;
            }
        }
    }
}
