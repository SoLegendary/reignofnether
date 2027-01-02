package com.solegendary.reignofnether.unit;

import com.mojang.datafixers.util.Pair;
import com.solegendary.reignofnether.ReignOfNether;
import com.solegendary.reignofnether.ability.heroAbilities.witherborn.WorldOfRot;
import com.solegendary.reignofnether.worldeffect.WorldEffectServerEvents;
import com.solegendary.reignofnether.ability.AbilityClientboundPacket;
import com.solegendary.reignofnether.ability.heroAbilities.necromancer.SoulSiphonPassive;
import com.solegendary.reignofnether.ability.heroAbilities.wildfire.ScorchingGaze;
import com.solegendary.reignofnether.ability.heroAbilities.witherborn.WitheringMark;
import com.solegendary.reignofnether.alliance.AlliancesServerEvents;
import com.solegendary.reignofnether.building.BuildingPlacement;
import com.solegendary.reignofnether.building.BuildingServerEvents;
import com.solegendary.reignofnether.building.BuildingUtils;
import com.solegendary.reignofnether.building.buildings.monsters.SculkCatalyst;
import com.solegendary.reignofnether.building.buildings.placements.GraveyardPlacement;
import com.solegendary.reignofnether.building.buildings.placements.ProductionPlacement;
import com.solegendary.reignofnether.building.buildings.placements.SculkCatalystPlacement;
import com.solegendary.reignofnether.building.buildings.villagers.IronGolemBuilding;
import com.solegendary.reignofnether.building.production.ActiveProduction;
import com.solegendary.reignofnether.building.production.ProductionItems;
import com.solegendary.reignofnether.entities.AdjustablePrimedTnt;
import com.solegendary.reignofnether.entities.BlazeUnitFireball;
import com.solegendary.reignofnether.entities.GhastUnitFireball;
import com.solegendary.reignofnether.entities.SculkRootDrill;
import com.solegendary.reignofnether.entities.WindcallerProjectile;
import com.solegendary.reignofnether.hero.HeroServerEvents;
import com.solegendary.reignofnether.items.ItemClientboundPacket;
import com.solegendary.reignofnether.items.ItemServerEvents;
import com.solegendary.reignofnether.items.UnitInventory;
import com.solegendary.reignofnether.items.UnitItems;
import com.solegendary.reignofnether.player.PlayerServerEvents;
import com.solegendary.reignofnether.registrars.*;
import com.solegendary.reignofnether.research.ResearchServerEvents;
import com.solegendary.reignofnether.resources.*;
import com.solegendary.reignofnether.sandbox.SandboxServer;
import com.solegendary.reignofnether.sounds.SoundAction;
import com.solegendary.reignofnether.sounds.SoundClientboundPacket;
import com.solegendary.reignofnether.unit.interfaces.*;
import com.solegendary.reignofnether.unit.packets.*;
import com.solegendary.reignofnether.unit.units.monsters.*;
import com.solegendary.reignofnether.unit.units.neutral.BeeUnit;
import com.solegendary.reignofnether.unit.units.piglins.*;
import com.solegendary.reignofnether.unit.units.villagers.*;
import com.solegendary.reignofnether.util.EnchantmentUtil;
import com.solegendary.reignofnether.util.MiscUtil;
import com.solegendary.reignofnether.util.ParticleUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.TickTask;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Vex;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.BlockPathTypes;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.IPlantable;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.*;
import net.minecraftforge.event.entity.living.*;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.joml.Vector3d;

import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Predicate;

import static com.solegendary.reignofnether.player.PlayerServerEvents.isRTSPlayer;
import static com.solegendary.reignofnether.player.PlayerServerEvents.serverLevel;
import static com.solegendary.reignofnether.resources.ResourcesServerEvents.*;

public class UnitServerEvents {

    private static final int UNIT_SYNC_TICKS_MAX = 20; // how often we send out unit syncing packets
    private static int unitSyncTicks = UNIT_SYNC_TICKS_MAX;

    // max possible pop you can have regardless of buildings, adjustable via /gamerule maxPopulation
    public static int maxPopulation = ResourceCosts.DEFAULT_MAX_POPULATION;

    // server-side mirror of the rtsPathfinding gamerule: when true, units route through the RTS
    // grid A* pathfinder (with walkability caching + worker pool); when false they use vanilla
    // pathfinding and the caching/worker work is skipped. Kept in sync by GameruleServerEvents.
    public static boolean rtsPathfinding = false;

    // actioned only when the associated unit is idle, one at a time
    private static final int MAX_QUEUED_ACTIONS_PER_OWNER = 4096;
    private static final List<UnitActionItem> unitActionSlowQueue = Collections.synchronizedList(new ArrayList<>());
    // actioned ASAP regardless of what the unit was doing
    private static final List<UnitActionItem> unitActionFastQueue = Collections.synchronizedList(new ArrayList<>());

    public static List<UnitActionItem> getUnitActionSlowQueue() { return unitActionSlowQueue; }

    private static final ArrayList<LivingEntity> allUnits = new ArrayList<>();

    private static final Random RANDOM = new Random();

    // Time-sliced formation dispatch: VANILLA-ONLY (rtsPathfinding off). Large group MOVE commands
    // are spread across ticks to avoid the spike from N units all running vanilla's synchronous main-thread
    // A* in the same tick. With RTS pathfinding on, moves dispatch immediately (UnitActionItem) since the
    // worker pool queues + backpressures off-thread, so this queue stays empty. LinkedHashMap preserves
    // insertion order while letting a re-queued unit overwrite its old target (supersession).
    private static final int FORMATION_DISPATCH_PER_TICK = 5;
    // unit -> formation slot. Queued so a large vanilla selection's moves dispatch time-sliced across ticks
    // instead of running N concurrent synchronous A* searches in one tick.
    private record FormationOrder(LivingEntity unit, BlockPos target) {}
    private static final LinkedHashMap<Integer, FormationOrder> formationDispatchQueue = new LinkedHashMap<>();

    public static void queueFormationMove(List<Pair<LivingEntity, BlockPos>> pairs) {
        synchronized (formationDispatchQueue) {
            for (Pair<LivingEntity, BlockPos> p : pairs) {
                formationDispatchQueue.put(p.getFirst().getId(), new FormationOrder(p.getFirst(), p.getSecond()));
            }
        }
    }

    public static ArrayList<LivingEntity> getAllUnits() {
        return allUnits;
    }

    public static void healAllNeutralUnits() {
        for (LivingEntity le : allUnits) {
            if (le instanceof Unit unit && unit.getOwnerName().isEmpty() && le.isAlive())
                le.setHealth(le.getMaxHealth());
        }
    }

    public static final ArrayList<TargetResourcesSave> savedTargetResources = new ArrayList<>();

    private static boolean isServerStopping = false;

    private static final int SAVE_TICKS_MAX = 600;
    private static int saveTicks = 0;
    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent evt) {
        if (evt.phase != TickEvent.Phase.END)
            return;
        UnitChunkTickets.cleanupRestoredTickets(evt.getServer());
        saveTicks += 1;
        if (saveTicks >= SAVE_TICKS_MAX) {
            ServerLevel level = evt.getServer().getLevel(Level.OVERWORLD);
            if (level != null) {
                saveGatherTargets(level);
                saveTicks = 0;
            }
        }
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent evt) {
        isServerStopping = true;
        UnitChunkTickets.clear();
        ServerLevel level = evt.getServer().getLevel(Level.OVERWORLD);
        if (level != null) {
            saveFallenHeroUnits(level);
            saveGatherTargets(level);
            allUnits.clear();
        }
    }

    // statics outlive the world: clear them so the next world opened in this game starts clean
    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent evt) {
        UnitChunkTickets.clear();
        HeroServerEvents.fallenHeroes.clear();
        savedTargetResources.clear();
        unitActionSlowQueue.clear();
        formationDispatchQueue.clear();
        knockbackIgnoreIds.clear();
        rtsPathfinding = false;
    }

    @SubscribeEvent
    public static void onLevelUnload(LevelEvent.Unload evt) {
        if (evt.getLevel() instanceof ServerLevel level)
            UnitChunkTickets.clear(level);
    }

    public static void addUnitPoofs(Level level, Entity entity) {
        ParticleUtil.addParticleExplosion(ParticleTypes.POOF, 35, level, entity.position());
    }

    public static void saveFallenHeroUnits(ServerLevel level) {
        HeroUnitSaveData data = HeroUnitSaveData.getInstance(level);
        data.heroUnits.clear();
        data.heroUnits.addAll(HeroServerEvents.fallenHeroes);
        data.save();
        level.getDataStorage().save();
        ReignOfNether.LOGGER.info("Saved " + data.heroUnits.size() + " fallen hero units");
    }

    public static void saveGatherTargets(ServerLevel level) {
        TargetResourcesSaveData data = TargetResourcesSaveData.getInstance(level);
        data.targetData.clear();
        AtomicInteger numWorkersSaved = new AtomicInteger();
        getAllUnits().forEach(e -> { // if currently gathering, save that gather data
            if (e instanceof WorkerUnit wUnit) {
                if (wUnit.getGatherResourceGoal().data.hasData()) {
                    wUnit.getGatherResourceGoal().data.unitUUID = e.getStringUUID();
                    data.targetData.add(wUnit.getGatherResourceGoal().data);
                    numWorkersSaved.addAndGet(1);
                } else if (wUnit.getGatherResourceGoal().saveData.hasData()) {
                    wUnit.getGatherResourceGoal().saveData.unitUUID = e.getStringUUID();
                    data.targetData.add(wUnit.getGatherResourceGoal().saveData);
                    numWorkersSaved.addAndGet(1);
                }
            }
        });
        data.save();
        level.getDataStorage().save();
        //ReignOfNether.LOGGER.info("Saved " + numWorkersSaved + " gatherTargets");
    }

    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent evt) {
        ServerLevel level = evt.getServer().getLevel(Level.OVERWORLD);
        isServerStopping = false;

        if (level != null) {
            HeroUnitSaveData heroData = HeroUnitSaveData.getInstance(level);
            HeroServerEvents.fallenHeroes.clear(); // don't carry over the previous world's heroes
            Set<String> seenHeroes = new HashSet<>();
            for (HeroUnitSave hero : heroData.heroUnits)
                if (seenHeroes.add(hero.ownerName + "|" + hero.name)) // drop duplicates from already-bloated saves
                    HeroServerEvents.fallenHeroes.add(hero);
            if (HeroServerEvents.fallenHeroes.size() < heroData.heroUnits.size())
                saveFallenHeroUnits(level); // rewrite the save without the duplicates
            ReignOfNether.LOGGER.info("Loaded " + HeroServerEvents.fallenHeroes.size() + " hero units in serverevents");

            synchronized (savedTargetResources) {
                TargetResourcesSaveData data = TargetResourcesSaveData.getInstance(level);
                savedTargetResources.addAll(data.targetData); // actually assign the data in TickEvent as entities don't exist here yet
                ReignOfNether.LOGGER.info("Loaded " + data.targetData.size() + " gatherTargets in serverevents");
            }
        }
    }

    // convert all entities that match the condition to the given unit type
    public static void convertAllToUnit(
        String ownerName,
        ServerLevel level,
        Predicate<LivingEntity> entityCondition,
        EntityType<? extends Unit> entityType
    ) {
        ArrayList<Integer> oldIds = new ArrayList<>();
        ArrayList<Integer> newIds = new ArrayList<>();
        ArrayList<LivingEntity> unitsToConvert = new ArrayList<>();

        for (LivingEntity unit : UnitServerEvents.getAllUnits())
            if (entityCondition.test(unit)) {
                unitsToConvert.add(unit);
            }

        for (LivingEntity unit : unitsToConvert) {
            if (unit instanceof ConvertableUnit cUnit) {
                oldIds.add(unit.getId());
                LivingEntity newEntity = cUnit.convertToUnit(entityType);
                if (newEntity != null)
                    newIds.add(newEntity.getId());
            }
        }
        if (oldIds.size() == newIds.size() && oldIds.size() > 0) {
            UnitConvertClientboundPacket.syncConvertedUnits(ownerName, oldIds, newIds);
        }
    }

    public static int getCurrentPopulation(String ownerName) {
        int currentPopulation = 0;
        for (LivingEntity entity : allUnits)
            if (entity instanceof Unit unit) {
                if (unit.getOwnerName().equals(ownerName)) {
                    currentPopulation += unit.getCost().population;
                }
            }
        for (BuildingPlacement building : BuildingServerEvents.getBuildings())
            if (building.ownerName.equals(ownerName)) {
                if (building instanceof ProductionPlacement prodPlacement) {
                    for (ActiveProduction prodItem : prodPlacement.productionQueue)
                        if (!(prodPlacement instanceof GraveyardPlacement gy) || gy.getUpgradeLevel() <= 0)
                            currentPopulation += prodItem.item.getCost(false, ownerName).population;
                } else if (building.getBuilding() instanceof IronGolemBuilding) {
                    currentPopulation += ResourceCosts.IRON_GOLEM.population;
                }
            }
        return currentPopulation;
    }

    // manually provide all the variables required to do unit actions
    public static void addActionItem(
        String ownerName,
        UnitAction action,
        int unitId,
        int[] unitIds,
        BlockPos preselectedBlockPos,
        BlockPos selectedBuildingPos
    ) {
        addActionItem(ownerName, action, unitId, unitIds, preselectedBlockPos, selectedBuildingPos, false);
    }

    public static void addActionItem(
        String ownerName,
        UnitAction action,
        int unitId,
        int[] unitIds,
        BlockPos preselectedBlockPos,
        BlockPos selectedBuildingPos,
        boolean shiftQueue
    ) {
        addActionItem(ownerName, action, unitId, unitIds, preselectedBlockPos, selectedBuildingPos, shiftQueue, false);
    }

    public static void addActionItem(
        String ownerName,
        UnitAction action,
        int unitId,
        int[] unitIds,
        BlockPos preselectedBlockPos,
        BlockPos selectedBuildingPos,
        boolean shiftQueue,
        boolean groupMove
    ) {
        if (shiftQueue) {
            synchronized(unitActionSlowQueue) {
                long queued = unitActionSlowQueue.stream().filter(uai -> Objects.equals(ownerName, uai.getOwnerName())).count();
                for (int actionableUnitId : unitIds) {
                    if (queued++ >= MAX_QUEUED_ACTIONS_PER_OWNER)
                        break;
                    unitActionSlowQueue.add(
                        new UnitActionItem(ownerName,
                                action,
                                unitId,
                                new int[] {actionableUnitId},
                                preselectedBlockPos,
                                selectedBuildingPos,
                                groupMove
                        )
                    );
                    //System.out.println("added item to shiftQueue: " + action.name() + "|" + actionableUnitId + "|" + preselectedBlockPos);
                }
            }
        } else {
            synchronized(unitActionSlowQueue) {
                for (int actionableUnitId : unitIds)
                    unitActionSlowQueue.removeIf(uai -> uai.getUnitIds().length > 0 && uai.getUnitIds()[0] == actionableUnitId);
            }
            // units locked into an attack ignore commands, so hold the latest one (replacing any older) to run once it ends
            if (action != UnitAction.STOP) {
                for (LivingEntity entity : getAllUnits()) {
                    if (entity instanceof CobbleColossusUnit colossus && colossus.isAttackLocked() &&
                        Arrays.stream(unitIds).anyMatch(id -> id == colossus.getId())) {
                        colossus.setPendingAction(new UnitActionItem(ownerName,
                                action,
                                unitId,
                                new int[] {colossus.getId()},
                                preselectedBlockPos,
                                selectedBuildingPos,
                                groupMove
                        ));
                    }
                }
            }
            synchronized (unitActionFastQueue) {
                UnitActionItem uai = new UnitActionItem(ownerName,
                        action,
                        unitId,
                        unitIds,
                        preselectedBlockPos,
                        selectedBuildingPos,
                        groupMove
                );
                if (!(!unitActionFastQueue.isEmpty() && unitActionFastQueue.get(0).equals(uai) && action == UnitAction.MOVE))
                    unitActionFastQueue.add(uai);
            }
        }
    }

    public static Relationship getUnitToEntityRelationship(Unit unit, Level level, int unitId) {
        return getUnitToEntityRelationship(unit, level.getEntity(unitId));
    }

    public static Relationship getRl(Unit unit, Entity entity) {
        return getUnitToEntityRelationship(unit, entity);
    }

    public static Relationship getUnitToEntityRelationship(Unit unit, Entity entity) {
        String ownerName1 = unit.getOwnerName();
        String ownerName2 = "";

        if (entity instanceof ItemEntity item && item.getOwner() instanceof Unit unitItemOwner) {
            ownerName2 = unitItemOwner.getOwnerName();
        } else if (entity instanceof Player player) {
            ownerName2 = player.getName().getString();
        } else if (entity instanceof Unit) {
            ownerName2 = ((Unit) entity).getOwnerName();
        } else {
            return Relationship.NEUTRAL;
        }

        // Check if the owners are allied first
        if (AlliancesServerEvents.isAllied(ownerName1, ownerName2)) {
            return Relationship.FRIENDLY;
        }
        // If not allied, check if the owners are the same
        if (ownerName1.equals(ownerName2)) {
            return Relationship.FRIENDLY;
        } else if (ownerName1.isBlank() || ownerName2.isBlank()) {
            return Relationship.NEUTRAL;
        } else {
            return Relationship.HOSTILE;
        }
    }
    // similar to UnitClientEvents getUnitRelationship: given a Unit and Entity, what is the relationship between them
    public static Relationship getUnitToBuildingRelationship(Unit unit, BuildingPlacement building) {
        String unitOwnerName = unit.getOwnerName();
        String buildingOwnerName = building.ownerName;

        if (unitOwnerName.equals(buildingOwnerName)) {
            return Relationship.OWNED;
        } else if (buildingOwnerName.isBlank() || unitOwnerName.isBlank()) {
            return Relationship.NEUTRAL;
        } else if (AlliancesServerEvents.isAllied(unitOwnerName, buildingOwnerName)) {
            return Relationship.FRIENDLY;
        } else {
            return Relationship.HOSTILE;
        }
    }

    @SubscribeEvent
    public static void onEntityJoin(EntityJoinLevelEvent evt) {
        // serverside only: the clientside join also fires when an existing entity is merely discovered (fog,
        // render distance), and the server's particles already reach every player who can see the spawn
        if (!evt.getLevel().isClientSide() && evt.getEntity() instanceof LivingEntity le &&
                (ResourceSources.isHuntableAnimal(le) || le instanceof PhantomSummon || le instanceof Unit))
            addUnitPoofs(evt.getLevel(), le);

        if (evt.getEntity() instanceof Unit && evt.getEntity() instanceof Mob mob) {
            if (mob instanceof BabyHoglinUnit)
                mob.setBaby(true);
            else
                mob.setBaby(false);

            mob.setPathfindingMalus(BlockPathTypes.WATER, -1.0f);
            mob.setPathfindingMalus(BlockPathTypes.DANGER_FIRE, 1.0f);
            mob.setPathfindingMalus(BlockPathTypes.DAMAGE_FIRE, 1.0f);
            mob.setPathfindingMalus(BlockPathTypes.STICKY_HONEY, 1.0f);
            mob.setPathfindingMalus(BlockPathTypes.STICKY_HONEY, 1.0f);
        }

        // for some reason some units need to be nudged a little on spawn or they can't move
        if (!evt.getLevel().isClientSide() && evt.getEntity() instanceof Unit && evt.getEntity() instanceof LivingEntity le) {
            boolean bool1 = le.getRandom().nextBoolean();
            boolean bool2 = le.getRandom().nextBoolean();
            evt.getEntity().push(0.005d * (bool1 ? -1 : 1), 0, 0.005d * (bool2 ? -1 : 1));
        }

        if (evt.getEntity() instanceof Unit unit && evt.getEntity() instanceof LivingEntity entity
            && !evt.getLevel().isClientSide) {
            allUnits.add(entity);

            if (unit instanceof WorkerUnit wUnit) {
                synchronized (savedTargetResources) {
                    savedTargetResources.removeIf(sr -> {
                        if (sr.unitUUID.equals(entity.getStringUUID())) {
                            wUnit.getGatherResourceGoal().saveData = sr;
                            wUnit.getGatherResourceGoal().loadState();
                            ReignOfNether.LOGGER.info("loaded gatherTarget in serverevents: " + sr.gatherTarget);
                            return true;
                        }
                        return false;
                    });
                }
            }
            ((Unit) entity).setupEquipmentAndUpgradesServer();

            boolean isChristmas = MiscUtil.isChristmasSeason();
            boolean isWearingPumpkin = entity.getItemBySlot(EquipmentSlot.HEAD).getItem() == Items.CARVED_PUMPKIN;
            if (isChristmas && MiscUtil.canWearChristmasHat(entity) && !unit.isTowerGuard()) {
                entity.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.CARVED_PUMPKIN));
            } else if (isWearingPumpkin) {
                entity.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.AIR));
            }

            UnitChunkTickets.update(entity);
        }

        if (evt.getEntity() instanceof Projectile proj) {
            proj.getPersistentData().putFloat("accuracyRoll", RANDOM.nextFloat());
        }
    }

    @SubscribeEvent
    public static void onEntityLeave(EntityLeaveLevelEvent evt) {
        if (isServerStopping) return;

        if (evt.getEntity() instanceof Unit && evt.getEntity() instanceof LivingEntity entity
            && !evt.getLevel().isClientSide) {

            allUnits.removeIf(e -> e.getId() == entity.getId());
            UnitSyncClientboundPacket.sendLeavePacket(entity);

            UnitChunkTickets.remove((ServerLevel) evt.getLevel(), entity);
        }

        // if a player has no more units, then they are defeated
        synchronized (allUnits) {
            try {
                if (evt.getEntity() instanceof Unit unit) {
                    var unitsOwned = 0;
                    for (LivingEntity u : allUnits) {
                        if ((u instanceof Unit unit1 && unit1.getOwnerName().equals(unit.getOwnerName()))) unitsOwned++;
                    }
                    if (!SandboxServer.isSandboxPlayer(unit.getOwnerName()) &&
                            unitsOwned == 0 && isRTSPlayer(unit.getOwnerName())
                            && BuildingUtils.getTotalCompletedBuildingsOwned(false, unit.getOwnerName()) == 0) {
                        PlayerServerEvents.defeat(unit.getOwnerName(), Component.translatable("server.reignofnether.lost_all").getString());
                    }
                }
            } catch (ConcurrentModificationException e) {
                ReignOfNether.LOGGER.error("Caught ConcurrentModificationException in UnitServerEvents EntityLeaveLevelEvent", e);
            }
        }
    }

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent evt) {
        // Convert nearby blocks arond a death into something that is sculk convertible
        // supposed to add to sculk_spreadable.json tag under the data/minecraft/tags/blocks
        // but doesn't work for some reason
        MinecraftServer server = evt.getEntity().level().getServer();
        if (server != null) {
            server.tell(new TickTask(
                server.getTickCount() + 1,
                () -> {
                    for (BuildingPlacement building : BuildingServerEvents.getBuildings()) {
                        if (building instanceof SculkCatalystPlacement sc && evt.getEntity().distanceToSqr(Vec3.atCenterOf(sc.centrePos))
                                < SculkCatalyst.ESTIMATED_RANGE * SculkCatalyst.ESTIMATED_RANGE) {
                            Level level = evt.getEntity().level();
                            BlockPos bp = evt.getEntity().getOnPos();

                            if (level.getBlockState(bp).getBlock() == Blocks.DIRT_PATH) {
                                level.setBlockAndUpdate(bp, Blocks.DIRT.defaultBlockState());
                            }
                            if (level.getBlockState(bp.above()).getBlock() instanceof IPlantable) {
                                level.destroyBlock(bp.above(), false);
                            }

                            for (int x = -3; x <= 3; x++) {
                                for (int y = -3; y <= 3; y++) {
                                    for (int z = -3; z <= 3; z++) {
                                        BlockPos bp2 = bp.offset(x, y, z);
                                        BlockState bs = level.getBlockState(bp2);
                                        if (bp2.distManhattan(bp) > 3) {
                                            continue;
                                        }
                                        if (bs.getBlock() == Blocks.DIRT_PATH) {
                                            level.setBlockAndUpdate(bp2, Blocks.DIRT.defaultBlockState());
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            ));
        }
        // drop all resources held
        if (evt.getEntity() instanceof Unit unit) {
            List<ItemStack> itemStacks = unit.getItems();
            for (ItemStack itemStack : itemStacks)
                evt.getEntity().spawnAtLocation(itemStack);
        }

        // enemies dying while rotting prolong the world of rot by their population
        if (!evt.getEntity().level().isClientSide() && evt.getEntity() instanceof Unit unit &&
                evt.getEntity().hasEffect(MobEffectRegistrar.WORLD_OF_ROT.get())) {
            int extendTicks = (unit.getOriginalCost().population * WorldOfRot.EXTEND_TICKS_PER_POP) + WorldOfRot.EXTEND_TICKS_BASE;
            WorldEffectServerEvents.extendWorldOfRot(extendTicks);
        }

        // for some reason, if we discard() creepers en masse via exploding them,
        // /rts-reset fails to run
        if (evt.getEntity() instanceof CreeperUnit creeperUnit &&
            !PlayerServerEvents.rtsPlayers.isEmpty()) {
            creeperUnit.explodeCreeper();
        }

        LivingEntity lastHurtByMob = evt.getEntity().getLastHurtByMob();

        boolean drownedInfected = evt.getEntity().getActiveEffectsMap().containsKey(MobEffectRegistrar.ZOMBIE_INFECTED.get()) ||
                lastHurtByMob instanceof DrownedUnit;
        boolean slimeInfected = (evt.getEntity().getActiveEffectsMap().containsKey(MobEffectRegistrar.SLIME_INFECTED.get()) ||
                ((lastHurtByMob instanceof SlimeUnit) && !(lastHurtByMob instanceof MagmaCubeUnit)));
        boolean lastHurtByAlly = lastHurtByMob instanceof Unit unit && evt.getEntity() instanceof Unit unit2 &&
                AlliancesServerEvents.isAlliedOrOwned(unit.getOwnerName(), unit2.getOwnerName());

        if (lastHurtByMob instanceof Unit unit && (drownedInfected || slimeInfected) && !lastHurtByAlly &&
                !PlayerServerEvents.rtsPlayers.isEmpty()) {

            EntityType<? extends Unit> entityType = null;

            if (drownedInfected) {
                if (evt.getEntity() instanceof GruntUnit || evt.getEntity() instanceof BruteUnit
                        || evt.getEntity() instanceof HeadhunterUnit || evt.getEntity() instanceof MarauderUnit) {
                    entityType = EntityRegistrar.ZOMBIE_PIGLIN_UNIT.get();
                } else if (evt.getEntity() instanceof HoglinUnit) {
                    entityType = EntityRegistrar.ZOGLIN_UNIT.get();
                } else if (evt.getEntity() instanceof VillagerUnit || evt.getEntity() instanceof MilitiaUnit) {
                    entityType = EntityRegistrar.ZOMBIE_VILLAGER_UNIT.get();
                } else if (evt.getEntity() instanceof VindicatorUnit || evt.getEntity() instanceof PillagerUnit || evt.getEntity() instanceof EvokerUnit ||
                        evt.getEntity() instanceof WitchUnit || evt.getEntity() instanceof WindcallerUnit) {
                    entityType = EntityRegistrar.DROWNED_UNIT.get();
                }
            }
            if (slimeInfected && entityType == null && ResearchServerEvents.playerHasResearch(unit.getOwnerName(), ProductionItems.RESEARCH_SLIME_CONVERSION)) {
                entityType = EntityRegistrar.SLIME_UNIT.get();
            }

            if (entityType != null && evt.getEntity().level() instanceof ServerLevel serverLevel) {
                Entity entity = entityType.spawn(serverLevel,
                        (CompoundTag) null,
                    null,
                    evt.getEntity().getOnPos(),
                    MobSpawnType.SPAWNER,
                    true,
                    false
                );
                if (entity instanceof SlimeUnit sUnit && evt.getEntity() instanceof Unit originalEntity) {
                    sUnit.setSize(Mth.clamp(originalEntity.getOriginalCost().population - 1, 1, 5), true);
                }
                if (entity instanceof Unit convertedUnit) {
                    convertedUnit.setOwnerName(unit.getOwnerName());
                    entity.setYRot(evt.getEntity().getYRot());
                }
            }
        }

        if (evt.getSource().getEntity() instanceof VillagerUnit vUnit &&
            ResourceSources.isHuntableAnimal(evt.getEntity())) {
            vUnit.incrementHunterExp();
            if (!(evt.getEntity() instanceof Chicken))
                vUnit.incrementHunterExp();
        }

        String killerName = "";
        CompoundTag tag = evt.getEntity().getPersistentData();
        Entity directEntity = evt.getSource().getDirectEntity();
        Entity sourceEntity = evt.getSource().getEntity();

        if (evt.getSource().getEntity() instanceof Unit unit)
            killerName = unit.getOwnerName();
        else if (tag.contains("lastHurtByRTSPlayer"))
            killerName = tag.getString("lastHurtByRTSPlayer");
        else if (directEntity != null && directEntity.getPersistentData().contains("ownerName"))
            killerName = directEntity.getPersistentData().getString("ownerName");
        else if (sourceEntity != null && sourceEntity.getPersistentData().contains("ownerName"))
            killerName = sourceEntity.getPersistentData().getString("ownerName");

        if (evt.getEntity() instanceof Unit unitKilled && !killerName.isBlank()) {
            float bountyPercent = 0;
            if (unitKilled.getOwnerName().isEmpty()) {
                bountyPercent = NEUTRAL_UNIT_BOUNTY_PERCENT;
            } else if (!AlliancesServerEvents.isAlliedOrOwned(unitKilled.getOwnerName(), killerName) && evt.getSource().getEntity() instanceof Unit unit) {
                int lootingLevel = ((LivingEntity) unit).getMainHandItem().getEnchantmentLevel(Enchantments.MOB_LOOTING);
                bountyPercent = lootingLevel * UNIT_BOUNTY_PERCENT_PER_LOOTING_LEVEL;
            }
            if (bountyPercent > 0) {
                ResourceCost cost = unitKilled.getOriginalCost();
                Resources resources;
                int food = (int) (cost.food * bountyPercent);
                int wood = (int) (cost.wood * bountyPercent);
                int ore = (int) (cost.ore * bountyPercent);
                if (ItemServerEvents.ENABLED) {
                    CompoundTag etag = evt.getEntity().getPersistentData();
                    if (etag.contains("emeraldBounty")) {
                        resources = Resources.emeralds(killerName, etag.getInt("emeraldBounty"));
                    } else if (unitKilled instanceof HeroUnit heroUnit) { // heroes are worth 0 normally
                        int heroValue = HeroUnit.NEUTRAL_HERO_BOUNTY_VALUE_BASE + (HeroUnit.NEUTRAL_HERO_BOUNTY_VALUE_PER_LEVEL * heroUnit.getHeroLevel());
                        resources = Resources.emeralds(killerName, (int) (heroValue * bountyPercent));
                    } else {
                        resources = Resources.emeralds(killerName, food + wood + ore);
                    }
                } else {
                    resources = new Resources(killerName, food, wood, ore);
                }

                if (resources.getTotalValue() > 0) {
                    ResourcesClientboundPacket.showFloatingText(resources, evt.getEntity().getOnPos());
                    ResourcesServerEvents.addSubtractResources(resources);
                }
            }
        }

        if (!(evt.getEntity() instanceof NecromancerUnit) && !evt.getEntity().level().isClientSide()) {
            Vec3 pos = evt.getEntity().position();
            List<NecromancerUnit> necromancers = MiscUtil.getEntitiesWithinRange(
                    new Vector3d(pos.x, pos.y, pos.z),
                    SoulSiphonPassive.RANGE,
                    NecromancerUnit.class,
                    evt.getEntity().level());

            for (NecromancerUnit necromancerUnit : necromancers) {
                SoulSiphonPassive soulSiphon = necromancerUnit.getSoulSiphon();
                if (soulSiphon != null) {
                    soulSiphon.checkAndGainSouls(evt.getEntity(), necromancers.size(), necromancerUnit);
                    AbilityClientboundPacket.doAbility(necromancerUnit.getId(), UnitAction.SOUL_SIPHON_UPDATE, necromancerUnit.souls);
                }
            }
        }

        if (evt.getEntity().hasEffect(MobEffectRegistrar.SCORCHING_FIRE.get())) {
            List<Mob> mobs = MiscUtil.getEntitiesWithinRange(evt.getEntity().position(), ScorchingGaze.SPREAD_RANGE, Mob.class, evt.getEntity().level());
            ArrayList<Mob> friendlyUnits = new ArrayList<>();
            for (Mob mob : mobs) {
                if (mob instanceof Unit unit1 && evt.getEntity() instanceof Unit unit2 &&
                    getUnitToEntityRelationship(unit1, evt.getEntity()) == Relationship.FRIENDLY && unit1 != unit2) {
                    friendlyUnits.add((Mob) unit1);
                }
            }
            friendlyUnits.sort(Comparator.comparing(le -> le.position().distanceToSqr(evt.getEntity().position())));
            if (!friendlyUnits.isEmpty()) {
                int durationSeconds = evt.getEntity().getEffect(MobEffectRegistrar.SCORCHING_FIRE.get()).getAmplifier() - 2;
                int durationTicks = durationSeconds * 20;
                if (durationSeconds > 0 && friendlyUnits.get(0).addEffect(new MobEffectInstance(MobEffectRegistrar.SCORCHING_FIRE.get(), durationTicks, durationSeconds))) {
                    ParticleUtil.addParticleExplosion(ParticleTypes.LAVA, 12, evt.getEntity().level(), evt.getEntity().position());
                    SoundClientboundPacket.playSoundAtPos(SoundAction.WILDFIRE_SCORCHING_GAZE_END, friendlyUnits.get(0).blockPosition());
                    friendlyUnits.get(0).addEffect(new MobEffectInstance(MobEffects.GLOWING, durationTicks,0, true, true));
                    if (evt.getEntity().hasEffect(MobEffectRegistrar.SOULS_AFLAME.get())) {
                        friendlyUnits.get(0).addEffect(new MobEffectInstance(MobEffectRegistrar.SOULS_AFLAME.get(), durationTicks + 20, 0, true, true));
                    }
                }
            }
        }

        if (evt.getEntity() instanceof Unit unit) {
            for (Mob mob : MiscUtil.getEntitiesWithinRange(evt.getEntity().position(), UnitItems.SOUL_COLLECTOR_RADIUS, Mob.class, evt.getEntity().level())) {
                if (mob instanceof HeroUnit heroUnit && mob instanceof UnitInventory inv && inv.isHolding(UnitItems.SOUL_COLLECTOR)) {
                    float manaRestored = (unit.getOriginalCost().population * 2) + 3;
                    heroUnit.setMana(heroUnit.getMana() + manaRestored);
                    ParticleUtil.addParticleExplosion(ParticleRegistrar.MANA.get(), (int) (manaRestored / 3), mob.level(), mob.getEyePosition());
                }
            }
        }
    }

    // prevent onDropItem firing twice if the same animal is killed by two workers on the same tick
    private static int lastHuntedAnimalId = -1;

    // animal hunting
    @SubscribeEvent
    public static void onDropItem(LivingDropsEvent evt) {
        evt.getDrops().removeIf(drop -> Unit.isGarrisonHat(drop.getItem()));

        if (ResourceSources.isHuntableAnimal(evt.getEntity()) && !evt.getSource().is(DamageTypeTags.WITCH_RESISTANT_TO) && evt.getSource()
            .getEntity() instanceof Unit unit && evt.getSource().getEntity() instanceof WorkerUnit && evt.getSource()
            .getEntity() instanceof Mob mob && mob.canPickUpLoot()) {

            if (!Unit.atMaxResources(unit))
                evt.setCanceled(true);

            if (lastHuntedAnimalId != evt.getEntity().getId()) {

                if (!Unit.atMaxResources(unit)) {
                    for (ItemStack itemStack : ResourceSources.getFoodItemsFromAnimal((Animal) evt.getEntity())) {
                        ResourceSource res = ResourceSources.getFromItem(itemStack.getItem());
                        if (res != null)
                            unit.getItems().add(itemStack);
                    }
                }
            } else {
                lastHuntedAnimalId = evt.getEntity().getId();
            }
        }
    }

    @SubscribeEvent
    public static void onFormationDispatchTick(TickEvent.LevelTickEvent evt) {
        if (evt.phase != TickEvent.Phase.END || evt.level.isClientSide() || evt.level.dimension() != Level.OVERWORLD)
            return;
        synchronized (formationDispatchQueue) {
            if (formationDispatchQueue.isEmpty())
                return;
            int processed = 0;
            Iterator<FormationOrder> it = formationDispatchQueue.values().iterator();
            while (processed < FORMATION_DISPATCH_PER_TICK && it.hasNext()) {
                FormationOrder order = it.next();
                it.remove();
                LivingEntity le = order.unit();
                if (le != null && le.isAlive() && le instanceof Unit unit) {
                    unit.getMoveGoal().setMoveTarget(order.target());
                }
                processed += 1;
            }
        }
    }

    // for some reason we have to use the level in the same tick as the unit actions or else level.getEntity returns
    // null
    // remember to always reset targets so that users' actions always overwrite any existing action
    @SubscribeEvent
    public static void onWorldTick(TickEvent.LevelTickEvent evt) {
        if (evt.phase != TickEvent.Phase.END || evt.level.isClientSide() || evt.level.dimension() != Level.OVERWORLD) {
            return;
        }
        unitSyncTicks -= 1;
        if (unitSyncTicks <= 0) {
            unitSyncTicks = UNIT_SYNC_TICKS_MAX;
            UnitIdleWorkerClientBoundPacket.sendIdleWorkerPacket();

            for (LivingEntity entity : allUnits) {
                if (entity instanceof Unit unit && evt.level.getServer() != null) {
                    UnitSyncClientboundPacket.sendSyncResourcesPacket(unit);
                    UnitSyncClientboundPacket.sendSyncStatsPacket(evt.level.getServer().getPlayerList().getPlayers(), entity);

                    if (unit.getAnchor() != null)
                        UnitSyncClientboundPacket.sendSyncAnchorPosPacket(entity, unit.getAnchor());
                    else
                        UnitSyncClientboundPacket.sendRemoveAnchorPosPacket(entity);
                    if (entity instanceof VillagerUnit vUnit && vUnit.isVeteran())
                        UnitSyncClientboundPacket.makeVillagerVeteran(vUnit);
                }
                if (entity instanceof WorkerUnit || (entity instanceof Unit u && u.getBuildRepairGoal() != null)) {
                    UnitSyncWorkerClientBoundPacket.sendSyncWorkerPacket(entity);
                }
                if (entity instanceof UnitInventory inv) {
                    ItemClientboundPacket.syncInventory(entity, inv.getAllItems());
                }
            }
        }
        synchronized (unitActionSlowQueue) {
            UnitActionItem actionedItem = null;

            for (UnitActionItem uai : unitActionSlowQueue) {
                if (uai.getUnitIds().length > 0) {
                    Entity entity = evt.level.getEntity(uai.getUnitIds()[0]);
                    if (entity instanceof Unit unit && unit.isIdle()) {
                        uai.action(evt.level);
                        actionedItem = uai;
                        //System.out.println("actioned item from queue: " + uai.getAction().name() + "|" + uai.getUnitIds()[0] + "|" + uai.getPreselectedBlockPos());
                        break;
                    }
                }
            }
            if (actionedItem != null)
                unitActionSlowQueue.remove(actionedItem);
        }
        synchronized (unitActionFastQueue) {
            for (UnitActionItem actionItem : unitActionFastQueue)
                actionItem.action(evt.level);
            unitActionFastQueue.clear();
        }
    }

    @SubscribeEvent
    // assign unit owner when spawned with an egg based on whoever is closest
    public static void onMobSpawn(MobSpawnEvent.FinalizeSpawn evt) {
        if (!evt.getSpawnType().equals(MobSpawnType.SPAWN_EGG)) {
            return;
        }

        Entity entity = evt.getEntity();
        if (evt.getEntity() instanceof Unit) {

            Vec3 pos = entity.position();
            List<Player> nearbyPlayers = MiscUtil.getEntitiesWithinRange(new Vector3d(pos.x, pos.y, pos.z),
                10,
                Player.class,
                evt.getEntity().level()
            );

            float closestPlayerDist = 10;
            Player closestPlayer = null;
            for (Player player : nearbyPlayers) {
                if (player.distanceTo(entity) < closestPlayerDist && isRTSPlayer(player.getName().getString())) {
                    closestPlayerDist = player.distanceTo(entity);
                    closestPlayer = player;
                }
            }
            if (closestPlayer != null) {
                ((Unit) entity).setOwnerName(closestPlayer.getName().getString());
            }
        }
    }

    private static boolean shouldIgnoreKnockback(LivingDamageEvent evt) {
        Entity directEntity = evt.getSource().getDirectEntity();
        Entity sourceEntity = evt.getSource().getEntity();

        if (sourceEntity instanceof LivingEntity le && (le.getMainHandItem().getEnchantmentLevel(Enchantments.PUNCH_ARROWS) > 0)) {
            return false;
        }

        if (sourceEntity instanceof WretchedWraithUnit)
            return true;
        if (sourceEntity instanceof WraithUnit)
            return true;
        // essence drain only; the witherborn's melee attacks keep their knockback
        if (sourceEntity instanceof WitherbornUnit && evt.getSource().is(DamageTypes.INDIRECT_MAGIC))
            return true;
        if (sourceEntity instanceof SlimeUnit slimeUnit && slimeUnit.isTiny())
            return true;
        if (directEntity instanceof Fireball && sourceEntity instanceof BlazeUnit)
            return true;
        if (directEntity instanceof AbstractArrow)
            return true;
        if (directEntity instanceof WindcallerProjectile)
            return true;
        // the drill spawns inside its target, so vanilla would knock the target back in a random direction
        if (directEntity instanceof SculkRootDrill)
            return true;
        if (directEntity instanceof BlazeUnitFireball)
            return true;
        if (sourceEntity instanceof WorkerUnit &&
            sourceEntity instanceof Mob mob &&
            ResourceSources.isHuntableAnimal(mob.getTarget()))
            return true;

        return evt.getSource().is(DamageTypeTags.WITCH_RESISTANT_TO) && evt.getSource().isIndirect()
                && (!(sourceEntity instanceof EvokerUnit));
    }

    public static Entity spawnMob(
            EntityType<? extends Mob> entityType, ServerLevel level, Vec3i pos, String ownerName
    ) {
        ArrayList<Entity> entities = UnitServerEvents.spawnMobs(entityType, level, pos,1, ownerName);
        if (entities.isEmpty())
            return null;
        else {
            if (entities.get(0) instanceof SlimeUnit slimeUnit)
                slimeUnit.setSize(2, true);
            return entities.get(0);
        }

    }

    public static ArrayList<Entity> spawnMobs(
        EntityType<? extends Mob> entityType, ServerLevel level, Vec3i pos, int qty, String ownerName
    ) {
        ArrayList<Entity> entities = new ArrayList<>();
        if (level != null) {
            for (int i = 0; i < qty; i++) {
                Entity entity = entityType.create(level);
                if (entity != null) {
                    entity.moveTo(
                            pos.above().getX() + 0.5f + i,
                            pos.above().getY(),
                            pos.above().getZ() + 0.5f
                    );
                    entities.add(entity);
                    if (entity instanceof Unit unit) {
                        unit.setOwnerName(ownerName);
                    }
                    level.addFreshEntity(entity);
                }
            }
        }
        return entities;
    }

    // LivingEntityMixin.actuallyHurt ignores the amount returned from LivingDamageEvent for unit attacks,
    // so damage that must apply to them is modified here instead
    @SubscribeEvent
    public static void onEntityHurt(LivingHurtEvent evt) {
        // wide-angle multishot extras deal quarter damage; other multishot extras and piercing arrows (after their first target) deal half
        if (evt.getSource().getDirectEntity() instanceof AbstractArrow arrow) {
            if (arrow.getTags().contains(RangedAttackerUnit.WIDE_MULTISHOT_ARROW_TAG))
                evt.setAmount(evt.getAmount() / 4);
            else if (arrow.getTags().contains(RangedAttackerUnit.MULTISHOT_ARROW_TAG) ||
                     arrow.getTags().contains(RangedAttackerUnit.DEALT_DAMAGE_ARROW_TAG))
                evt.setAmount(evt.getAmount() / 2);
        }

        if (evt.getSource().getDirectEntity() instanceof BlazeUnitFireball &&
                evt.getSource().getEntity() instanceof BlazeUnit blazeUnit && blazeUnit.hasSearingSkies() &&
                evt.getEntity() instanceof Unit target && target.isFlyingUnit()) {
            evt.setAmount(evt.getAmount() + BlazeUnit.SEARING_SKIES_FLYING_BONUS_DAMAGE);
        }

        if (evt.getEntity() instanceof WorkerUnit && evt.getSource().getEntity() instanceof AttackerUnit aUnit && aUnit.getWorkerDamageBonus() > 0) {
            evt.setAmount(evt.getAmount() * aUnit.getWorkerDamageMultiplier());
        }

        if (evt.getEntity().hasEffect(MobEffectRegistrar.ENCHANTED_TETHER.get())) {
            evt.setAmount(evt.getAmount() / 2);
        }

        if (evt.getEntity().hasEffect(MobEffectRegistrar.INVINCIBLE.get())) {
            evt.setCanceled(true);
        }

        if (!evt.isCanceled() && evt.getSource().getEntity() instanceof LivingEntity attacker &&
                attacker != evt.getEntity() &&
                attacker.hasEffect(MobEffectRegistrar.SOULFIRE_ASPECT.get()) &&
                (evt.getSource().is(DamageTypes.MOB_ATTACK) || evt.getSource().is(DamageTypeTags.IS_PROJECTILE))) {
            evt.getEntity().addEffect(new MobEffectInstance(MobEffectRegistrar.SOULS_AFLAME.get(), SOULFIRE_ASPECT_TICKS, 0, false, false));
            evt.getEntity().setSecondsOnFire(SOULFIRE_ASPECT_TICKS / 20);
        }
    }

    private static final int SOULFIRE_ASPECT_TICKS = 2 * 20;

    @SubscribeEvent
    public static void onEntityDamaged(LivingDamageEvent evt) {

        if (evt.getEntity() instanceof WretchedWraithUnit wraith && wraith.isFrostBlinkInProgress()) {
            evt.setCanceled(true);
        }

        if (shouldIgnoreKnockback(evt)) {
            knockbackIgnoreIds.add(evt.getEntity().getId());
        }

        // halve friendly fire from your own/friendly creepers (but still cause knockback)
        if (evt.getSource().getEntity() instanceof CreeperUnit creeperUnit &&
                getUnitToEntityRelationship(creeperUnit, evt.getEntity()) == Relationship.FRIENDLY) {
            evt.setAmount(evt.getAmount() / 2);

            if (evt.getEntity() instanceof CreeperUnit)
                evt.setAmount(evt.getAmount() / 3);
        }

        if (evt.getEntity() instanceof Unit && (
            evt.getSource() == evt.getEntity().damageSources().sweetBerryBush() || evt.getSource() == evt.getEntity().damageSources().cactus()
        )) {
            evt.setCanceled(true);
            return;
        }

        // support ghast bonus strength and normalise it to tooltip damage (actual direct hit does about 10-11 damage, tooltip is 8)
        if (evt.getSource().getEntity() instanceof GhastUnit ghastUnit) {
            evt.setAmount(evt.getAmount() * 0.75f * ghastUnit.getEffectiveDamageMultiplier());
        }

        // checked via tag rather than the pillager's current state, as it may have dismounted or died since firing
        if (evt.getSource().getDirectEntity() instanceof Arrow arrow &&
                arrow.getTags().contains(RangedAttackerUnit.SIEGE_ARROW_TAG)) {
            evt.setCanceled(true); // rely on explosion damage for primary siege arrows
        } else if (evt.getSource().getEntity() instanceof PillagerUnit pillagerUnit && pillagerUnit.isSieging() &&
                evt.getSource().is(DamageTypes.PLAYER_EXPLOSION)) {
            evt.setAmount(evt.getAmount() * pillagerUnit.getEffectiveDamageMultiplier());
        }

        // ignore added weapon damage for workers
        if (evt.getSource().getEntity() instanceof WorkerUnit && evt.getSource()
            .getEntity() instanceof AttackerUnit attackerUnit) {
            evt.setAmount(attackerUnit.getUnitAttackDamage());
        }

        if (evt.getSource() == evt.getEntity().damageSources().lightningBolt()) {
            if (evt.getEntity() instanceof CreeperUnit) {
                evt.setCanceled(true);
            } else {
                evt.setAmount(LIGHTNING_DAMAGE); // after armour, so every strike deals exactly this
            }
        }

        if (evt.getEntity() instanceof Unit && (evt.getSource() == evt.getEntity().damageSources().inWall())) {
            evt.setCanceled(true);
        }

        // prevent friendly fire damage from ranged units (unless specifically targeted)
        if (evt.getSource().is(DamageTypeTags.IS_PROJECTILE) && evt.getSource().getEntity() instanceof Unit unit) {
            if (getUnitToEntityRelationship(unit, evt.getEntity()) == Relationship.FRIENDLY
                && unit.getTargetGoal().getTarget() != evt.getEntity()) {
                evt.setCanceled(true);
            }
        }

        MinecraftServer server = evt.getEntity().level().getServer();
        if (evt.getEntity().getAbsorptionAmount() > 0 && server != null)
            UnitSyncClientboundPacket.sendSyncStatsPacket(server.getPlayerList().getPlayers(), evt.getEntity());

        if (evt.getSource().getEntity() instanceof LivingEntity le) {
            int breachLevel = le.getMainHandItem().getEnchantmentLevel(EnchantmentRegistrar.BREACHING.get());
            MobEffectInstance existingDmgIncrease = evt.getEntity().getEffect(MobEffectRegistrar.DAMAGE_TAKEN_INCREASE.get());
            if (breachLevel > 0) {
                int amp = existingDmgIncrease != null ? (breachLevel * 2) + existingDmgIncrease.getAmplifier() : Math.max(0, (breachLevel * 2) - 1);
                evt.getEntity().addEffect(new MobEffectInstance(MobEffectRegistrar.DAMAGE_TAKEN_INCREASE.get(), 100, amp));
            }
        }
        if (evt.getSource().getEntity() instanceof Vex vex && vex.getOwner() instanceof EvokerUnit evokerUnit) {
            int zealLevel = evokerUnit.getMainHandItem().getEnchantmentLevel(EnchantmentRegistrar.ZEAL.get());
            if (zealLevel > 0) {
                evt.setAmount(evt.getAmount() + zealLevel);
            }
        }
        if (evt.getSource().getEntity() instanceof EvokerUnit evokerUnit) {
            int zealLevel = evokerUnit.getMainHandItem().getEnchantmentLevel(EnchantmentRegistrar.ZEAL.get());
            if (zealLevel > 0) {
                evt.setAmount(evt.getAmount() + zealLevel);
            }
        }

        if (evt.getSource().is(DamageTypeTags.IS_FIRE)) {
            Level level = evt.getEntity().level();
            Block block = level.getBlockState(evt.getEntity().getOnPos().above()).getBlock();
            if (block == Blocks.SOUL_FIRE || block == BlockRegistrar.UNEXTINGUISHABLE_SOUL_FIRE.get()) {
                evt.getEntity().addEffect(new MobEffectInstance(MobEffectRegistrar.SOULS_AFLAME.get(), 120, 0, true, true));
            }
        }

        if (evt.getEntity().hasEffect(MobEffectRegistrar.SCORCHING_FIRE.get()) && evt.getSource().is(DamageTypes.ON_FIRE)) {
            evt.setAmount(evt.getAmount() * 3);
        }

        if (evt.getEntity().hasEffect(MobEffectRegistrar.SOULS_AFLAME.get()) && evt.getSource().is(DamageTypes.ON_FIRE)) {
            evt.setAmount(evt.getAmount() * 2);
        }

        if (evt.getEntity() instanceof HeroUnit && evt.getSource().getEntity() instanceof PhantomSummon) {
            evt.setAmount(evt.getAmount() * PhantomSummon.HERO_BUILDING_DAMAGE_MULT);
        }

        if (evt.getSource().getDirectEntity() instanceof GhastUnitFireball) {
            evt.setAmount(evt.getAmount() / 2);
        }

        if (evt.getSource().getEntity() instanceof AttackerUnit aUnit) {
            if (!evt.getSource().is(DamageTypes.EXPLOSION) &&
                !evt.getSource().is(DamageTypes.PLAYER_EXPLOSION) &&
                RANDOM.nextFloat() < aUnit.getExplosiveChance() && evt.getAmount() > 0.1f) {
                doExplosiveHit((LivingEntity) aUnit, evt.getEntity());
            }
            if (evt.getSource().is(DamageTypes.MOB_ATTACK) ||
                    evt.getSource().is(DamageTypes.MOB_PROJECTILE) ||
                    evt.getSource().is(DamageTypes.TRIDENT) ||
                    evt.getSource().is(DamageTypes.ARROW)) {
                // before lifesteal is read, so the hit that triggers it also benefits
                WitheringMark.applyFrenzy((LivingEntity) aUnit, evt.getEntity());
                float lifeDmgPerc = aUnit.getLifeStealPercent();
                if (lifeDmgPerc > 0) {
                    ((LivingEntity) aUnit).heal(evt.getAmount() * lifeDmgPerc);
                    ParticleUtil.addParticleExplosion(ParticleRegistrar.FLOATING_HEART.get(), (int) (evt.getAmount() * lifeDmgPerc) + 1,
                            ((Entity) aUnit).level(), ((Entity) aUnit).getEyePosition());
                }
                float manaDmgPerc = aUnit.getManaOnHitPercent();
                if (manaDmgPerc > 0 && aUnit instanceof HeroUnit heroUnit) {
                    heroUnit.setMana(heroUnit.getMana() + (evt.getAmount() * manaDmgPerc));
                    ParticleUtil.addParticleExplosion(ParticleRegistrar.MANA.get(), (int) (evt.getAmount() * manaDmgPerc) + 1,
                            ((Entity) aUnit).level(), ((Entity) aUnit).getEyePosition());
                }
            }
        }

        WitheringMark.doFrenzySplash(evt.getEntity(), Math.min(evt.getAmount(), evt.getEntity().getHealth()));

        if (evt.getEntity() instanceof UnitInventory inv && evt.getEntity() instanceof Unit unit && inv.isHolding(UnitItems.BEENEST_ARMOUR)) {
            // Overkill damage shouldn't count: cap at the wearer's current health
            float effectiveDamage = Math.min(evt.getAmount(), evt.getEntity().getHealth());

            for (ItemStack itemStack : inv.getAllItems()) {
                if (itemStack.getItem() == ItemRegistrar.BEENEST_ARMOUR.get()) {
                    CompoundTag tag = itemStack.getOrCreateTag();

                    float dmg = effectiveDamage + tag.getFloat("damageTaken");

                    // Record overflow damage
                    while (dmg >= UnitItems.BEENEST_ARMOUR_DAMAGE_PER_BEE) {
                        Entity entity = UnitServerEvents.spawnMob(EntityRegistrar.BEE_UNIT.get(),
                                serverLevel, evt.getEntity().blockPosition().above(), unit.getOwnerName());
                        if (entity instanceof BeeUnit beeUnit) {
                            beeUnit.setIsSummoned(true);
                        }
                        dmg -= UnitItems.BEENEST_ARMOUR_DAMAGE_PER_BEE;
                    }
                    tag.putFloat("damageTaken", dmg);
                }
            }
        }

        if (evt.getSource().getDirectEntity() instanceof AdjustablePrimedTnt tnt) {
            if (tnt.getExplosionPower() == 2.0f) // lvl 1 piglin TNT
                evt.setAmount(evt.getAmount() * 1.2f);
            else if (tnt.getExplosionPower() >= 4.0f) // lvl 3 piglin TNT or TNT items
                evt.setAmount(evt.getAmount() * 0.9f);
        }
    }

    private static final float EXPLOSIVE_HIT_SPLASH_MULT = 0.5f;
    private static final float EXPLOSIVE_HIT_SPLASH_RADIUS = 2.5f;
    private static final float EXPLOSIVE_HIT_KNOCKBACK = 0.5f;

    private static void doExplosiveHit(LivingEntity attacker, LivingEntity pEntity) {
        attacker.level().explode(attacker, null, null, pEntity.getX(), pEntity.getEyeY(), pEntity.getZ(),
                1.0f, false, Level.ExplosionInteraction.NONE);

        if (attacker instanceof AttackerUnit aUnit) {
            for (LivingEntity hitEntity : MiscUtil.getEntitiesWithinRange(pEntity.getEyePosition(), EXPLOSIVE_HIT_SPLASH_RADIUS, LivingEntity.class, attacker.level())) {
                if (hitEntity instanceof Unit unit) {
                    var relationShip = UnitServerEvents.getUnitToEntityRelationship(unit, attacker);
                    if (relationShip.equals(Relationship.OWNED)) continue;
                    if (relationShip.equals(Relationship.FRIENDLY)) continue;
                }
                if (hitEntity == pEntity)
                    continue;
                boolean hurt = hitEntity.hurt(attacker.damageSources().explosion(attacker, attacker), aUnit.getUnitAttackDamage() * EXPLOSIVE_HIT_SPLASH_MULT);
                if (hurt) {
                    hitEntity.knockback(EXPLOSIVE_HIT_KNOCKBACK, Mth.sin(attacker.getYRot() * 0.017453292F), -Mth.cos(attacker.getYRot() * 0.017453292F));
                    attacker.setDeltaMovement(attacker.getDeltaMovement().multiply(0.6, 1.0, 0.6));
                    attacker.setLastHurtMob(hitEntity);
                }
            }
        }
    }

    private static final float LIGHTNING_DAMAGE = 4;
    private static final int LIGHTNING_STRIKE_COOLDOWN_TICKS = 20;
    private static final String LAST_LIGHTNING_STRIKE_TAG = "ron_last_lightning_strike_tick";
    private static final int LIGHTNING_MAX_CHARGED_CREEPERS = 3;
    private static final String CREEPERS_CHARGED_TAG = "ron_creepers_charged";

    @SubscribeEvent
    public static void onLightningStrike(EntityStruckByLightningEvent evt) {
        // a bolt strikes everything in range again on each of its flashes (and several bolts may land together),
        // so only let one strike through per mob per LIGHTNING_STRIKE_COOLDOWN_TICKS
        Entity struck = evt.getEntity();
        long now = struck.level().getGameTime();
        if (struck.getPersistentData().contains(LAST_LIGHTNING_STRIKE_TAG) &&
                now - struck.getPersistentData().getLong(LAST_LIGHTNING_STRIKE_TAG) < LIGHTNING_STRIKE_COOLDOWN_TICKS) {
            evt.setCanceled(true);
            return;
        }

        // each bolt can only charge a limited number of creepers
        if (struck instanceof Creeper creeper && !creeper.isPowered()) {
            CompoundTag boltData = evt.getLightning().getPersistentData();
            int numCharged = boltData.getInt(CREEPERS_CHARGED_TAG);
            if (numCharged >= LIGHTNING_MAX_CHARGED_CREEPERS) {
                evt.setCanceled(true);
                return;
            }
            boltData.putInt(CREEPERS_CHARGED_TAG, numCharged + 1);
        }
        struck.getPersistentData().putLong(LAST_LIGHTNING_STRIKE_TAG, now);

        if (evt.getEntity() instanceof CreeperUnit creeperUnit) {
            creeperUnit.setSecondsOnFire(0);
        }
    }

    // prevent friendly fire from ranged units (unless specifically targeted)
    // (just allows piercing, damage is cancelled in LivingDamageEvent)
    @SubscribeEvent
    public static void onProjectileHit(ProjectileImpactEvent evt) {
        Entity owner = evt.getProjectile().getOwner();
        Entity hit = null;
        if (evt.getRayTraceResult().getType() == HitResult.Type.ENTITY) {
            hit = ((EntityHitResult) evt.getRayTraceResult()).getEntity();
        }

        // prevent fireballs actually directly hitting anything, except other flying units
        // instead just relying on splash damage and fire creation
        if (owner instanceof GhastUnit && hit != null) {
            if (!(hit instanceof Unit unit && unit.isFlyingUnit())) {
                evt.setImpactResult(ProjectileImpactEvent.ImpactResult.SKIP_ENTITY);
            }
        }

        if (owner instanceof Unit unit && hit != null) {
            if (getUnitToEntityRelationship(unit, hit) == Relationship.FRIENDLY
                && unit.getTargetGoal().getTarget() != hit) {
                // for some reason, if we try to cancel a pierced arrow, it loops here forever
                if (evt.getProjectile() instanceof AbstractArrow arrow && arrow.getPierceLevel() > 0) {
                    return;
                }
                evt.setImpactResult(ProjectileImpactEvent.ImpactResult.SKIP_ENTITY);
            }
        }

        if (hit instanceof Unit unit && evt.getProjectile().getPersistentData().contains("accuracyRoll")) {
            float accuracyRoll = evt.getProjectile().getPersistentData().getFloat("accuracyRoll");
            if (accuracyRoll < unit.getEvasionChance())
                evt.setImpactResult(ProjectileImpactEvent.ImpactResult.SKIP_ENTITY);
        }
    }

    @SubscribeEvent
    public static void onMobEffectAdded(MobEffectEvent.Added evt) {
        // double level of all enchants
        if (evt.getEffectInstance().getEffect() == MobEffectRegistrar.ENCHANTMENT_AMPLIFIER.get() &&
            evt.getOldEffectInstance() == null) {
            EnchantmentUtil.updateEnchantLevels(evt.getEntity(), false);
        }
        if (!evt.getEntity().level().isClientSide())
            UnitSyncMobEffectsClientboundPacket.addEffectClientside(evt.getEntity(), evt.getEffectInstance());
    }

    @SubscribeEvent
    public static void onMobEffectRemoved(MobEffectEvent.Remove evt) {
        onMobEffectGone(evt);
    }

    @SubscribeEvent
    public static void onMobEffectExpired(MobEffectEvent.Expired evt) {
        onMobEffectGone(evt);
    }

    private static void onMobEffectGone(MobEffectEvent evt) {
        if (evt.getEffectInstance() == null) return;

        // halve level of all enchants
        MobEffect effect = evt.getEffectInstance().getEffect();
        if (effect == MobEffectRegistrar.ENCHANTMENT_AMPLIFIER.get()) {
            EnchantmentUtil.updateEnchantLevels(evt.getEntity(), true);
        } else if (effect == MobEffectRegistrar.TEMPORARY_EFFICIENCY.get()) {
            EnchantmentHelper.setEnchantments(new HashMap<>(), evt.getEntity().getMainHandItem());
        }
        if (!evt.getEntity().level().isClientSide())
            UnitSyncMobEffectsClientboundPacket.removeEffectClientside(evt.getEntity(), evt.getEffectInstance().getEffect());

        if (evt.getEffectInstance().getEffect() == MobEffectRegistrar.ENCHANTED_TETHER.get()) {
            AttributeInstance inst = evt.getEntity().getAttribute(AttributeRegistrar.ATTACK_DAMAGE.get());
            if (inst != null)
                inst.removeModifier(MobEffectRegistrar.ENCHANTED_TETHER_UUID);
        }
    }

    @SubscribeEvent
    public static void onMobEffectApplicable(MobEffectEvent.Applicable evt) {
        // allow undead to be poisoned
        if (evt.getEntity().getMobType() == MobType.UNDEAD &&
            evt.getEntity() instanceof Unit &&
            (evt.getEffectInstance().getEffect() == MobEffects.POISON ||
            evt.getEffectInstance().getEffect() == MobEffects.REGENERATION)) {
            evt.setResult(Event.Result.ALLOW);
        }
        // uninterruptable units ignore stun, freeze, etc.
        if (evt.getEntity() instanceof Unit unit &&
                MobEffectRegistrar.isInterrupt(evt.getEffectInstance().getEffect()) &&
                unit.uninterruptable()) {
            evt.setResult(Event.Result.DENY);
        }
        if (evt.getEntity() instanceof Unit unit &&
            unit.getImmuneEffects().contains(evt.getEffectInstance().getEffect())) {
            evt.setResult(Event.Result.DENY);
        }
    }

    public static ArrayList<Integer> knockbackIgnoreIds = new ArrayList<>();

    @SubscribeEvent
    public static void onLivingKnockBack(LivingKnockBackEvent evt) {
        if (evt.getEntity().getEffect(MobEffectRegistrar.FREEZE.get()) != null)
            evt.setCanceled(true);
        if (evt.getEntity() instanceof GhastUnit)
            evt.setCanceled(true);
        else if (evt.getEntity() instanceof WraithUnit)
            evt.setCanceled(true);
        else if (evt.getEntity() instanceof BruteUnit bruteUnit && bruteUnit.isHoldingUpShield())
            evt.setCanceled(true);
        else if (knockbackIgnoreIds.removeIf(i -> i == evt.getEntity().getId()))
            evt.setCanceled(true);
    }

    public static void debug1(BlockPos pos) {
        //BlockUtils.placeWraithSnow(serverLevel, pos.above());
    }

    public static void debug2() {
    }
}
