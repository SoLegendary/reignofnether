package com.solegendary.reignofnether.survival.special;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.solegendary.reignofnether.ReignOfNether;
import com.solegendary.reignofnether.ability.abilities.FirewallShot;
import com.solegendary.reignofnether.ability.Ability;
import com.solegendary.reignofnether.ability.heroAbilities.enchanter.MartialEnchantment;
import com.solegendary.reignofnether.ability.heroAbilities.necromancer.BloodMoon;
import com.solegendary.reignofnether.ability.heroAbilities.piglinmerchant.GreedIsGoodPassive;
import com.solegendary.reignofnether.api.ReignOfNetherRegistries;
import com.solegendary.reignofnether.building.Building;
import com.solegendary.reignofnether.building.BuildingPlacement;
import com.solegendary.reignofnether.building.buildings.placements.ItemShopPlacement;
import com.solegendary.reignofnether.building.buildings.shared.AbstractMarket;
import com.solegendary.reignofnether.items.StockedShopItem;
import com.solegendary.reignofnether.items.UnitItem;
import com.solegendary.reignofnether.building.BuildingServerEvents;
import com.solegendary.reignofnether.building.Buildings;
import com.solegendary.reignofnether.building.buildings.placements.PortalPlacement;
import com.solegendary.reignofnether.building.production.ProductionItems;
import com.solegendary.reignofnether.items.unititems.EdibleFoodItem;
import com.solegendary.reignofnether.items.UnitItems;
import com.solegendary.reignofnether.player.PlayerServerEvents;
import com.solegendary.reignofnether.registrars.AttributeRegistrar;
import com.solegendary.reignofnether.registrars.EnchantmentRegistrar;
import com.solegendary.reignofnether.registrars.EntityRegistrar;
import com.solegendary.reignofnether.registrars.MobEffectRegistrar;
import com.solegendary.reignofnether.research.ResearchServerEvents;
import com.solegendary.reignofnether.sounds.SoundAction;
import com.solegendary.reignofnether.sounds.SoundClientboundPacket;
import com.solegendary.reignofnether.survival.SurvivalServerEvents;
import com.solegendary.reignofnether.survival.Wave;
import com.solegendary.reignofnether.survival.WaveEnemy;
import com.solegendary.reignofnether.survival.WavePortal;
import com.solegendary.reignofnether.survival.spawners.IllagerWaveSpawner;
import com.solegendary.reignofnether.survival.spawners.MonsterWaveSpawner;
import com.solegendary.reignofnether.survival.spawners.PiglinWaveSpawner;
import com.solegendary.reignofnether.survival.spawners.WaveSpawner;
import com.solegendary.reignofnether.unit.UnitAction;
import com.solegendary.reignofnether.unit.UnitServerEvents;
import com.solegendary.reignofnether.unit.interfaces.HeroUnit;
import com.solegendary.reignofnether.unit.interfaces.Unit;
import com.solegendary.reignofnether.unit.interfaces.WorkerUnit;
import com.solegendary.reignofnether.ability.abilities.ThrowHealingPotion;
import com.solegendary.reignofnether.ability.abilities.ThrowLingeringHarmingPotion;
import com.solegendary.reignofnether.ability.heroAbilities.golemsmith.ConstructSidekick;
import com.solegendary.reignofnether.ability.heroAbilities.golemsmith.PocketGolems;
import com.solegendary.reignofnether.building.buildings.neutral.CapturableBeacon;
import com.solegendary.reignofnether.building.production.ProductionItem;
import com.solegendary.reignofnether.building.buildings.placements.BeaconPlacement;
import com.solegendary.reignofnether.entities.GhastUnitFireball;
import com.solegendary.reignofnether.unit.units.piglins.*;
import com.solegendary.reignofnether.unit.units.villagers.*;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.*;
import java.util.function.Consumer;

/**
 * Special waves and hero waves for wave defense.
 * Hooked into the existing survival code at Wave.start, WavePortal.tick and WaveEnemy.tick.
 */
public class WaveDirector {

    static final String ENEMY = SurvivalServerEvents.ENEMY_OWNER_NAME;
    private static final Random random = new Random();

    private static final String TAG_FIRE_ASPECT = "ronWaveFireAspect";
    private static final String TAG_MILITIA_CAPTAIN = "ronWaveMilitiaCaptain";

    private static final int MAX_WAVE_UNITS = 150;
    private static final int BASTION_TRICKLE_TICKS = 300;
    private static final int PORTAL_TRICKLE_TICKS = 600;
    private static final int MARKET_RESTOCK_TICKS = 600 * 20;

    private static WaveType active = null; // null = nothing started since this world was opened
    private static WaveType forced = null; // set by /rts-wave
    private static boolean moonResearchGiven = false;
    private static long ticks = 0;
    private static int portalUnitCount = 0;
    private static int moonSummonCount = 0;

    private static class PortalState { int initialPop; int crewSpawned; long ticks; }
    private static final Map<WavePortal, PortalState> portalStates = new IdentityHashMap<>();

    private record MiniBase(BuildingPlacement bastion, List<BuildingPlacement> portals) { }
    private static final List<MiniBase> miniBases = new ArrayList<>();

    // headhunters that man a bastion instead of attacking, by entity id
    private static final int BASTION_CREW = 5; // a bastion's garrison capacity
    private static final String TAG_DEFENDER = "ronWaveDefender";
    private static final Map<Integer, MiniBase> defenders = new HashMap<>();

    // hunt: hoglins that raid workers, run off, and come back
    private static final String TAG_HUNTER = "ronWaveHunter";
    private static final int HUNT_FIGHT_TICKS = 100;
    private static final int HUNT_FLEE_TICKS = 180;
    private static class Hunt { BlockPos home; LivingEntity target; long contact = -1; long fleeUntil = -1; long nextOrder; }
    private static final Map<Integer, Hunt> hunts = new HashMap<>();

    private static final String TAG_WEAKNESS_ARROWS = "ronWaveWeaknessArrows";
    private static final int WEAKNESS_TICKS = 200;

    private static final int METEORS = 5;
    private static final int METEOR_HEIGHT = 45;
    private static int meteorsLeft = 0;
    private static long nextMeteor = 0;
    private record Meteor(Entity fireball, Entity shooter, long expires) { }
    private static final List<Meteor> meteors = new ArrayList<>();

    // upgrades that the enemy only has for the current wave
    private static final Set<ResourceLocation> borrowedResearch = new HashSet<>();

    private static final int BEACON_WAVE = 5;
    private static final Set<BuildingPlacement> countedBeacons = Collections.newSetFromMap(new WeakHashMap<>());

    private static final int NEXT_WAVE_COOLDOWN = 200;
    private static long nextWaveAllowed = 0;

    // wave sizes before the "more pop" modifier
    private static final Map<Wave, Integer> normalPops = new WeakHashMap<>();

    static WaveType getActive() {
        if (active == null)
            return WaveType.of(Math.max(1, SurvivalServerEvents.nextWave.number - 1));
        return active;
    }

    // ------------------------------------------------------------------ called by the rest of the mod

    // Wave.start: returns true if the wave was handled here
    public static boolean startWave(Wave wave, ServerLevel level) {
        WaveType type = forced != null ? forced : WaveType.of(wave.number);
        int normalPop = normalPops.computeIfAbsent(wave, w -> w.population);
        wave.population = Math.round(normalPop * (1 + Run.MORE_POP * Run.count(Run.Bad.POP)));
        // after loading a world this can still be a wave from before the seed was set
        wave.faction = WaveType.factionOf(Wave.randomSeed, wave.number);
        forced = null;
        active = type;
        portalUnitCount = 0;
        portalStates.clear();
        meteorsLeft = 0;
        for (ResourceLocation research : borrowedResearch)
            ResearchServerEvents.removeResearch(ENEMY, research);
        borrowedResearch.clear();
        ReignOfNether.LOGGER.info("starting wave " + wave.number + " of type " + type);
        rotateMarkets(true);

        if (type == WaveType.NORMAL)
            return false;

        PlayerServerEvents.sendMessageToAllPlayers(type.nameKey(), type.isHero() ? 0xFFAA00 : 0xFF5555, true);
        PlayerServerEvents.sendMessageToAllPlayersNoNewlines(type.descriptionKey());
        SoundClientboundPacket.playSoundForAllPlayers(SoundAction.RANDOM_CAVE_AMBIENCE);

        switch (type) {
            case BASTION -> spawnBastions(level, wave);
            case HUNT -> spawnHunt(level, wave);
            case RAID -> spawnRaid(level, wave);
            case MILITIA -> spawnMilitia(level, wave);
            case FULL_MOON -> spawnFullMoon(level, wave);
            case BREWING -> spawnBrewing(level, wave);
            case METEOR -> {
                PiglinWaveSpawner.spawnPiglinWave(level, wave);
                meteorsLeft = METEORS;
                nextMeteor = ticks + 200;
            }
            case WEBBED_MOON -> spawnWebbedMoon(level, wave);
            default -> spawnHeroWave(level, wave, type);
        }
        return true;
    }

    // WavePortal.tick: returns true if the portal was handled here
    public static boolean portalTick(WavePortal portal, long ticksToAdd) {
        WaveType type = getActive();
        if (type != WaveType.BASTION && type != WaveType.HERO_MERCHANT && type != WaveType.HERO_WILDFIRE &&
                type != WaveType.HERO_WITHERBORN)
            return false;
        if (!portal.portal.isBuilt)
            return true;

        PortalState state = portalStates.get(portal);
        if (state == null) {
            state = new PortalState();
            // currentWave is empty if the world was reloaded mid-wave: the first group has already come through
            if (SurvivalServerEvents.currentWave != null)
                state.initialPop = type == WaveType.BASTION ? 4 : waveUnits(portal.wave) / portal.wave.getNumPortals() / 2;
            portalStates.put(portal, state);
        }
        // the crew comes out first, so that the bastion is manned as soon as it's finished
        MiniBase base = type == WaveType.BASTION ? baseOf(portal.portal) : null;
        boolean needsCrew = base != null && base.portals.get(0) == portal.portal && crewSize(base) < BASTION_CREW;
        if (needsCrew && state.initialPop > 0 && state.crewSpawned < BASTION_CREW) {
            state.crewSpawned += 1;
            spawnDefender(portal, base);
            return true;
        }
        if (state.initialPop > 0) {
            state.initialPop -= spawnFromPortal(portal, type);
            return true;
        }
        state.ticks += ticksToAdd;
        if (state.ticks >= (type == WaveType.BASTION ? BASTION_TRICKLE_TICKS : PORTAL_TRICKLE_TICKS)) {
            state.ticks = 0;
            if (SurvivalServerEvents.getTotalEnemyPopulation() < waveUnits(portal.wave) * 2) {
                // every other reinforcement replaces a fallen defender
                if (needsCrew && portalUnitCount++ % 2 == 0)
                    spawnDefender(portal, base);
                else
                    spawnFromPortal(portal, type);
            }
        }
        return true;
    }

    // WaveEnemy.tick: returns true if this enemy should not follow its normal orders right now
    public static boolean overrideOrders(WaveEnemy enemy) {
        return defenders.containsKey(enemy.getEntity().getId()) || hunts.containsKey(enemy.getEntity().getId()) || HeroBrain.controls(enemy.unit);
    }

    // GreedIsGoodPassive: the wave merchant always gets the full bonus without spending anything
    public static int freeGreed(int spent, HeroUnit hero, GreedIsGoodPassive greed) {
        return ENEMY.equals(((Unit) hero).getOwnerName()) ? greed.getRank(hero) : spent;
    }

    // ------------------------------------------------------------------ events

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent evt) {
        active = null;
        forced = null;
        moonResearchGiven = false;
        portalStates.clear();
        miniBases.clear();
        defenders.clear();
        hunts.clear();
        meteors.clear();
        meteorsLeft = 0;
        borrowedResearch.clear();
        countedBeacons.clear();
        nextWaveAllowed = 0;
        ticks = 0;
        HeroBrain.reset();
    }

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent evt) {
        if (evt.phase != TickEvent.Phase.END || evt.level.isClientSide() || !WaveUtils.overworld(evt.level) ||
                !SurvivalServerEvents.isEnabled())
            return;
        ticks += 1;
        if (ticks % 10 != 5) // offset from SurvivalServerEvents' own tick
            return;

        ServerLevel level = (ServerLevel) evt.level;
        List<LivingEntity> enemies = unitsOf(true);

        HeroBrain.tick(level, enemies);

        if (ticks % 20 == 5) {
            adoptStrays(enemies);
            tickMilitiaCaptains(enemies);
            tickMiniBases(level);
            tickDefenders(level, enemies);
            tickHunters(level, enemies);
            tickBeacons();
        }
        tickMeteors(level);
        if (ticks % 100 == 5) {
            tickFullMoon(enemies);
            rotateMarkets(false);
        }
        if (getActive() == WaveType.HERO_WILDFIRE || Run.is(Run.Bad.FIRE_WALLS))
            tickFireWalls(level, enemies);
    }

    // blood moon summons join the wave: fewer of them, with less health
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onEntityJoin(EntityJoinLevelEvent evt) {
        if (evt.getLevel().isClientSide())
            return;
        if (evt.getEntity() instanceof Arrow arrow && arrow.getOwner() instanceof LivingEntity shooter &&
                WaveUtils.tag(shooter, TAG_WEAKNESS_ARROWS))
            arrow.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, WEAKNESS_TICKS, 0));
        if (!HeroBrain.isWaveBloodMoon())
            return;
        if (evt.getEntity() instanceof LivingEntity living && living instanceof Unit unit &&
                BloodMoon.ENEMY_NAME.equals(unit.getOwnerName())) {
            moonSummonCount += 1;
            if (moonSummonCount % 2 == 0) {
                evt.setCanceled(true);
                return;
            }
            unit.setOwnerName(ENEMY);
            WaveUtils.addMaxHealth(living, -10);
        }
    }

    @SubscribeEvent
    public static void onLivingHurt(LivingHurtEvent evt) {
        Entity attacker = evt.getSource().getEntity();
        if (attacker instanceof Unit && attacker != evt.getEntity() && WaveUtils.tag(attacker, TAG_FIRE_ASPECT))
            evt.getEntity().setSecondsOnFire(4);
    }

    @SubscribeEvent
    public static void onRegisterCommand(RegisterCommandsEvent evt) {
        LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal("rts-wave");
        root.requires(s -> s.hasPermission(2));
        for (WaveType type : WaveType.values()) {
            LiteralArgumentBuilder<CommandSourceStack> option = Commands.literal(type.id());
            option.executes(ctx -> {
                if (!SurvivalServerEvents.isEnabled())
                    return 0;
                forced = type;
                PlayerServerEvents.sendMessageToAllPlayersNoNewlines("survival.reignofnether.special.forced", false, type.id());
                return 1;
            });
            root.then(option);
        }
        LiteralArgumentBuilder<CommandSourceStack> now = Commands.literal("now");
        now.executes(ctx -> {
            if (!SurvivalServerEvents.isEnabled())
                return 0;
            ctx.getSource().getLevel().setDayTime(12450);
            return 1;
        });
        root.then(now);
        evt.getDispatcher().register(root);

        // what the next wave button sends: any player in the match may use it
        LiteralArgumentBuilder<CommandSourceStack> next = Commands.literal("rts-next-wave");
        next.executes(ctx -> {
            CommandSourceStack source = ctx.getSource();
            if (!SurvivalServerEvents.isEnabled() || !SurvivalServerEvents.isStarted() || ticks < nextWaveAllowed ||
                    source.getEntity() == null)
                return 0;
            String name = source.getEntity().getName().getString();
            ServerLevel level = source.getLevel();
            if (!PlayerServerEvents.isRTSPlayer(name) || !WaveUtils.overworld(level))
                return 0;
            nextWaveAllowed = ticks + NEXT_WAVE_COOLDOWN;
            PlayerServerEvents.sendMessageToAllPlayersNoNewlines("survival.reignofnether.special.next_wave_called", true, name);
            level.setDayTime(12450); // just before nightfall, which starts the wave
            return 1;
        });
        evt.getDispatcher().register(next);
    }

    // ------------------------------------------------------------------ periodic effects

    // units that turned into slimes, drowned etc. never get registered as wave enemies by themselves
    private static void adoptStrays(List<LivingEntity> enemies) {
        Set<Entity> known = Collections.newSetFromMap(new IdentityHashMap<>());
        for (WaveEnemy e : SurvivalServerEvents.getCurrentEnemies())
            known.add(e.getEntity());
        for (LivingEntity le : enemies)
            if (!known.contains(le))
                SurvivalServerEvents.getCurrentEnemies().add(new WaveEnemy((Unit) le));
    }

    // Every market has one extra slot with a random item, which changes whenever a wave starts.
    // The slot is simply whichever item isn't part of that market's normal stock.
    private static void rotateMarkets(boolean newWave) {
        for (BuildingPlacement b : BuildingServerEvents.getBuildings()) {
            if (!(b instanceof ItemShopPlacement shop) || !(b.getBuilding() instanceof AbstractMarket market))
                continue;
            Set<String> normal = new HashSet<>();
            for (StockedShopItem s : market.getStartingStockedItems())
                normal.add(s.item.descId);
            for (StockedShopItem s : market.getUpgradedStockedItems())
                normal.add(s.item.descId);

            ArrayList<StockedShopItem> stock = new ArrayList<>(shop.getStockedItems());
            String previous = null;
            for (StockedShopItem s : stock)
                if (!normal.contains(s.item.descId))
                    previous = s.item.descId;
            if (previous != null && !newWave)
                continue;

            List<UnitItem> choices = new ArrayList<>();
            for (UnitItem item : UnitItems.ITEMS)
                if (item != UnitItems.EMPTY && item != UnitItems.MERCHANT_TRIDENT && item != UnitItems.MERCHANT_SWORD &&
                        item != UnitItems.MERCHANT_CHESTPLATE && item.buyCost > 0 &&
                        !normal.contains(item.descId) && !item.descId.equals(previous))
                    choices.add(item);
            if (choices.isEmpty())
                continue;
            stock.removeIf(s -> !normal.contains(s.item.descId));
            stock.add(new StockedShopItem(pick(choices), 1, MARKET_RESTOCK_TICKS));
            shop.setStockedItems(stock);
        }
    }

    private static void tickMilitiaCaptains(List<LivingEntity> enemies) {
        for (LivingEntity captain : enemies) {
            if (!WaveUtils.tag(captain, TAG_MILITIA_CAPTAIN))
                continue;
            for (LivingEntity le : enemies)
                if (le instanceof MilitiaUnit && WaveUtils.dist(captain, le) <= 20)
                    WaveUtils.effect(le, MobEffects.MOVEMENT_SPEED, 60, 0);
        }
    }

    private static void tickMiniBases(ServerLevel level) {
        List<BuildingPlacement> existing = BuildingServerEvents.getBuildings();
        // the world was reloaded mid-wave: work out again which portals belong to which bastion
        if (active == null && miniBases.isEmpty() && getActive() == WaveType.BASTION)
            for (BuildingPlacement b : existing)
                if (ENEMY.equals(b.ownerName) && b.getBuilding() == Buildings.BASTION) {
                    List<BuildingPlacement> portals = new ArrayList<>();
                    for (BuildingPlacement p : existing)
                        if (ENEMY.equals(p.ownerName) && p instanceof PortalPlacement &&
                                p.centrePos.distSqr(b.centrePos) < 24 * 24 &&
                                miniBases.stream().noneMatch(other -> other.portals.contains(p)))
                            portals.add(p);
                    if (!portals.isEmpty())
                        miniBases.add(new MiniBase(b, portals));
                }
        for (MiniBase base : new ArrayList<>(miniBases)) {
            boolean anyPortal = false;
            for (BuildingPlacement portal : base.portals)
                if (existing.contains(portal))
                    anyPortal = true;
            if (!anyPortal) {
                miniBases.remove(base);
                if (base.bastion != null && existing.contains(base.bastion))
                    base.bastion.destroy(level);
            }
        }
    }

    private static void tickDefenders(ServerLevel level, List<LivingEntity> enemies) {
        List<BuildingPlacement> existing = BuildingServerEvents.getBuildings();
        defenders.keySet().retainAll(enemies.stream().map(Entity::getId).toList());
        // once their bastion or its portals fall they join the attack like everyone else
        defenders.values().removeIf(base -> !miniBases.contains(base) || !existing.contains(base.bastion));

        for (LivingEntity le : enemies) {
            if (!WaveUtils.tag(le, TAG_DEFENDER))
                continue;
            Unit unit = (Unit) le;
            MiniBase base = defenders.get(le.getId());
            if (base == null) {
                for (MiniBase b : miniBases)
                    if (b.bastion != null && existing.contains(b.bastion) && crewSize(b) < BASTION_CREW &&
                            b.bastion.centrePos.distSqr(le.getOnPos()) < 40 * 40)
                        base = b;
                if (base == null)
                    continue;
                defenders.put(le.getId(), base);
            }
            if (unit.isGarrisoned() || !unit.canGarrison())
                continue;
            BlockPos centre = base.bastion.centrePos;
            if (base.bastion.isBuilt) {
                // asked again now and then in case something interrupted them
                if (unit.getGarrisonGoal().getBuildingTarget() == null || ticks % 200 == 5)
                    order(unit, UnitAction.GARRISON, centre);
            } else if (centre.distSqr(le.getOnPos()) > 14 * 14) {
                order(unit, UnitAction.MOVE, WaveUtils.ground(level, centre.getX(), centre.getZ() + 8));
            }
        }
    }

    // the hunt goes for workers, fights for a few seconds, runs back to where it came from and then does it again
    private static void tickHunters(ServerLevel level, List<LivingEntity> enemies) {
        hunts.keySet().retainAll(enemies.stream().map(Entity::getId).toList());
        List<LivingEntity> foes = null;
        for (LivingEntity le : enemies) {
            if (!WaveUtils.tag(le, TAG_HUNTER))
                continue;
            if (foes == null) {
                foes = unitsOf(false);
                foes.removeIf(f -> ((Unit) f).isGarrisoned());
            }
            Hunt hunt = hunts.get(le.getId());
            if (hunt == null) {
                if (foes.isEmpty())
                    continue; // nobody to hunt: normal orders, so it attacks buildings
                hunt = new Hunt();
                hunt.home = le.getOnPos();
                hunts.put(le.getId(), hunt);
            }
            if (ticks < hunt.fleeUntil) {
                if (ticks >= hunt.nextOrder) {
                    order((Unit) le, UnitAction.MOVE, hunt.home);
                    hunt.nextOrder = ticks + 60;
                }
                continue;
            }
            boolean targetGone = hunt.target == null || !WaveUtils.alive(hunt.target) || ((Unit) hunt.target).isGarrisoned();
            boolean fought = hunt.contact >= 0 && (targetGone || ticks - hunt.contact >= HUNT_FIGHT_TICKS);
            if (fought) {
                hunt.target = null;
                hunt.contact = -1;
                hunt.fleeUntil = ticks + HUNT_FLEE_TICKS;
                order((Unit) le, UnitAction.MOVE, hunt.home);
                hunt.nextOrder = ticks + 60;
                continue;
            }
            if (targetGone) {
                hunt.target = pickPrey(le, foes);
                hunt.nextOrder = 0;
                if (hunt.target == null) {
                    hunts.remove(le.getId());
                    continue;
                }
            }
            if (hunt.contact < 0 && WaveUtils.dist(le, hunt.target) < 5)
                hunt.contact = ticks;
            if (ticks >= hunt.nextOrder) {
                UnitServerEvents.addActionItem(ENEMY, UnitAction.ATTACK, hunt.target.getId(),
                        new int[]{le.getId()}, hunt.target.getOnPos(), new BlockPos(0, 0, 0));
                hunt.nextOrder = ticks + 100;
            }
        }
    }

    // four times out of five a worker, if there are any: one of the closest few, so that they spread out
    private static LivingEntity pickPrey(LivingEntity hunter, List<LivingEntity> foes) {
        List<LivingEntity> workers = new ArrayList<>(foes.stream().filter(f -> f instanceof WorkerUnit).toList());
        List<LivingEntity> prey = !workers.isEmpty() && random.nextInt(5) > 0 ? workers : new ArrayList<>(foes);
        if (prey.isEmpty())
            return null;
        prey.sort(Comparator.comparingDouble(f -> WaveUtils.dist(hunter, f)));
        return prey.get(random.nextInt(Math.min(4, prey.size())));
    }

    // finishing a beacon skips ahead to wave 5 (it never moves the waves back)
    private static void tickBeacons() {
        for (BuildingPlacement b : BuildingServerEvents.getBuildings()) {
            if (!(b instanceof BeaconPlacement) || b.getBuilding() instanceof CapturableBeacon || !b.isBuilt ||
                    b.ownerName.isBlank() || ENEMY.equals(b.ownerName) || !countedBeacons.add(b))
                continue;
            if (SurvivalServerEvents.nextWave.number < BEACON_WAVE) {
                SurvivalServerEvents.setWaveNumber(BEACON_WAVE);
                PlayerServerEvents.sendMessageToAllPlayers("survival.reignofnether.special.beacon_jump", 0xFFAA00, true);
            }
        }
    }

    private static void tickMeteors(ServerLevel level) {
        // each fireball is shot by a ghast that never enters the world; get rid of it once the fireball has landed
        for (Meteor m : new ArrayList<>(meteors))
            if (!WaveUtils.alive(m.fireball) || ticks > m.expires) {
                if (WaveUtils.alive(m.fireball))
                    m.fireball.discard();
                m.shooter.discard();
                meteors.remove(m);
            }
        if (meteorsLeft <= 0 || ticks < nextMeteor)
            return;
        meteorsLeft -= 1;
        nextMeteor = ticks + 60;

        List<BlockPos> targets = new ArrayList<>();
        if (random.nextBoolean())
            for (LivingEntity le : unitsOf(false))
                targets.add(le.getOnPos());
        if (targets.isEmpty())
            for (BuildingPlacement b : BuildingServerEvents.getBuildings())
                if (!b.ownerName.isBlank() && !ENEMY.equals(b.ownerName))
                    targets.add(b.centrePos);
        if (targets.isEmpty())
            return;
        BlockPos target = pick(targets);
        Entity shooter = EntityRegistrar.GHAST_UNIT.get().create(level);
        if (!(shooter instanceof GhastUnit ghast))
            return;
        ghast.setOwnerName(ENEMY);
        double dx = random.nextInt(31) - 15, dz = random.nextInt(31) - 15;
        double x = target.getX() + 0.5 + dx, y = target.getY() + METEOR_HEIGHT, z = target.getZ() + 0.5 + dz;
        ghast.setPos(x, y, z);
        GhastUnitFireball fireball = new GhastUnitFireball(level, ghast, -dx, -METEOR_HEIGHT, -dz, GhastUnit.EXPLOSION_POWER);
        fireball.setInvulnerable(true); // can't be knocked away
        fireball.setPos(x, y, z);
        level.addFreshEntity(fireball);
        meteors.add(new Meteor(fireball, ghast, ticks + 200));
    }

    private static void borrowResearch(ProductionItem item) {
        ResourceLocation research = ReignOfNetherRegistries.PRODUCTION_ITEM.getKey(item);
        if (!ResearchServerEvents.playerHasResearch(ENEMY, research)) {
            ResearchServerEvents.addResearch(ENEMY, research);
            borrowedResearch.add(research);
        }
    }

    private static void order(Unit unit, UnitAction action, BlockPos bp) {
        UnitServerEvents.addActionItem(unit.getOwnerName(), action, -1,
                new int[]{((LivingEntity) unit).getId()}, bp, new BlockPos(0, 0, 0));
    }

    private static MiniBase baseOf(BuildingPlacement portal) {
        for (MiniBase base : miniBases)
            if (base.bastion != null && base.portals.contains(portal))
                return BuildingServerEvents.getBuildings().contains(base.bastion) ? base : null;
        return null;
    }

    private static int crewSize(MiniBase base) {
        return (int) defenders.values().stream().filter(b -> b == base).count();
    }

    private static void tickFullMoon(List<LivingEntity> enemies) {
        boolean moon = getActive() == WaveType.FULL_MOON && !enemies.isEmpty();
        ResourceLocation research = ReignOfNetherRegistries.PRODUCTION_ITEM.getKey(ProductionItems.RESEARCH_SLIME_CONVERSION);
        if (moon) {
            // without this research infected units die normally instead of becoming slimes
            if (!ResearchServerEvents.playerHasResearch(ENEMY, research)) {
                ResearchServerEvents.addResearch(ENEMY, research);
                moonResearchGiven = true;
            }
            for (LivingEntity le : unitsOf(false))
                WaveUtils.effect(le, MobEffectRegistrar.SLIME_INFECTED.get(), 200, 0);
        } else if (moonResearchGiven) {
            ResearchServerEvents.removeResearch(ENEMY, research);
            moonResearchGiven = false;
        }
    }

    private static void tickFireWalls(ServerLevel level, List<LivingEntity> enemies) {
        List<LivingEntity> foes = unitsOf(false);
        for (LivingEntity le : enemies) {
            if (!(le instanceof BlazeUnit blaze))
                continue;
            LivingEntity target = nearest(blaze, foes, 13);
            if (target == null)
                continue;
            for (Ability ability : ((Unit) blaze).getAbilities().get())
                if (ability instanceof FirewallShot && ability.isOffCooldown((Unit) blaze))
                    ability.use(level, (Unit) blaze, target);
        }
    }

    // ------------------------------------------------------------------ special waves

    // one big base: bastions down the middle, portals around them (x, z offsets from its centre)
    private static final int[][] BASTION_LAYOUT = {{0, 0}, {0, -28}, {0, 28}};
    private static final int[][] PORTAL_LAYOUT = {{15, 0}, {-15, 0}, {15, -14}, {-15, 14}, {15, 14}, {-15, -14}, {15, -28}, {-15, 28}, {-15, -28}};

    private static void spawnBastions(ServerLevel level, Wave wave) {
        PiglinWaveSpawner.checkAndApplyUpgrades(wave.highestUnitTier);
        int bastionCount = Math.min(BASTION_LAYOUT.length, 1 + wave.number / 8);
        int portalCount = Math.min(PORTAL_LAYOUT.length, Run.portals(Math.min(PORTAL_LAYOUT.length - 1, Math.max(bastionCount, 2 + wave.number / 4))));

        BlockPos centre = findBaseSpot(level);
        if (centre == null) {
            PlayerServerEvents.sendMessageToAllPlayers("survival.reignofnether.failed_spawn_portals", false, portalCount);
            return;
        }
        List<BuildingPlacement> bastions = new ArrayList<>();
        for (int i = 0; i < bastionCount; i++)
            bastions.add(placeAround(level, centre, BASTION_LAYOUT[i], Buildings.BASTION, 4, 4));
        List<List<BuildingPlacement>> portals = new ArrayList<>();
        for (int i = 0; i < bastionCount; i++)
            portals.add(new ArrayList<>());
        for (int i = 0; i < portalCount; i++) {
            BuildingPlacement portal = placeAround(level, centre, PORTAL_LAYOUT[i], Buildings.PORTAL_MILITARY, 4, 2);
            if (portal != null)
                portals.get(i % bastionCount).add(portal);
        }
        for (int i = 0; i < bastionCount; i++)
            if (!portals.get(i).isEmpty())
                miniBases.add(new MiniBase(bastions.get(i), portals.get(i)));
    }

    private static BuildingPlacement placeAround(ServerLevel level, BlockPos centre, int[] offset, Building building, int halfX, int halfZ) {
        int x = centre.getX() + offset[0], z = centre.getZ() + offset[1];
        BlockPos ground = WaveUtils.ground(level, x, z);
        return WaveSpawner.spawnBuilding(building, ground.offset(-halfX, 0, -halfZ));
    }

    // the flattest of several spots that's also well away from every player building
    private static BlockPos findBaseSpot(ServerLevel level) {
        BlockPos best = null;
        double bestScore = Double.MAX_VALUE;
        for (int attempt = 0; attempt < 8; attempt++) {
            List<BlockPos> spots = WaveSpawner.getValidSpawnPoints(1, level, false, 8);
            if (spots.isEmpty())
                break;
            BlockPos spot = spots.get(0);
            int low = 999, high = -999;
            for (int dx = -18; dx <= 18; dx += 9)
                for (int dz = -32; dz <= 32; dz += 8) {
                    int y = WaveUtils.ground(level, spot.getX() + dx, spot.getZ() + dz).getY();
                    low = Math.min(low, y);
                    high = Math.max(high, y);
                }
            double score = high - low;
            for (BuildingPlacement b : BuildingServerEvents.getBuildings())
                if (!ENEMY.equals(b.ownerName) && !b.ownerName.isBlank() && b.centrePos.distSqr(spot) < 70 * 70)
                    score += 5;
            if (score < bestScore) {
                best = spot;
                bestScore = score;
            }
            if (score <= 4)
                break;
        }
        return best;
    }

    private static final double CAPTAIN_POWER = 2;  // health and damage
    private static final double CAPTAIN_SIZE = 1.3;

    private static void spawnHunt(ServerLevel level, Wave wave) {
        PiglinWaveSpawner.checkAndApplyUpgrades(wave.highestUnitTier);
        // a hoglin and its rider are worth about 5 population together
        if (Run.is(Run.Bad.PORTAL)) // hunts don't have portals otherwise
            for (BlockPos spot : WaveSpawner.getValidSpawnPoints(Run.count(Run.Bad.PORTAL), level, false, 8))
                WaveSpawner.spawnBuilding(Buildings.PORTAL_MILITARY, spot.offset(0, 1, 0));
        int riders = clampUnits(Math.max(3, waveUnits(wave) / 5));
        int packs = Math.max(1, Math.min(4, riders / 6));
        List<BlockPos> spots = WaveSpawner.getValidSpawnPoints(packs, level, false, 4);
        if (spots.isEmpty())
            return;
        for (int i = 0; i < riders + 1; i++) {
            BlockPos bp = spread(level, spots.get(i % spots.size()), i / spots.size(), 3);
            Entity hoglin = UnitServerEvents.spawnMob(EntityRegistrar.HOGLIN_UNIT.get(), level, bp, ENEMY);
            Entity rider = UnitServerEvents.spawnMob(EntityRegistrar.HEADHUNTER_UNIT.get(), level, bp, ENEMY);
            if (rider instanceof LivingEntity living) {
                PiglinWaveSpawner.checkAndApplyArmour(living, wave.highestUnitTier);
                if (i == 0) {
                    makeCaptain(living, CAPTAIN_POWER, CAPTAIN_SIZE);
                    WaveUtils.equip(living, EquipmentSlot.HEAD, WaveUtils.snoutBanner());
                    if (hoglin instanceof LivingEntity mount) // same size as its rider
                        WaveUtils.setBase(mount, AttributeRegistrar.SCALE.get(), CAPTAIN_SIZE);
                }
                if (hoglin != null) {
                    WaveUtils.setTag(hoglin, TAG_HUNTER);
                    rider.startRiding(hoglin);
                }
            }
        }
    }

    private static void spawnRaid(ServerLevel level, Wave wave) {
        IllagerWaveSpawner.checkAndApplyUpgrades(wave.highestUnitTier);
        List<EntityType<?>> pool = new ArrayList<>(List.of(
                EntityRegistrar.PILLAGER_UNIT.get(), EntityRegistrar.PILLAGER_UNIT.get(),
                EntityRegistrar.VINDICATOR_UNIT.get(), EntityRegistrar.VINDICATOR_UNIT.get()));
        if (wave.number >= 5)
            pool.add(EntityRegistrar.EVOKER_UNIT.get());
        if (wave.number >= 8)
            pool.add(EntityRegistrar.RAVAGER_UNIT.get());
        pool = Run.extras(pool);

        int pop = waveUnits(wave);
        List<BlockPos> spots = WaveSpawner.getValidSpawnPoints(clampUnits(pop), level, true, 0);
        for (BlockPos spot : spots) {
            if (pop <= 0)
                break;
            Entity entity = spawn(level, pick(pool), spot.offset(0, 1, 0));
            if (entity instanceof LivingEntity living)
                IllagerWaveSpawner.checkAndApplyEnchants(living, wave.highestUnitTier);
            WaveSpawner.placeIceOrMagma(spot, level);
            pop -= cost(entity);
        }
    }

    private static void spawnMilitia(ServerLevel level, Wave wave) {
        // units cost about 2 population each, and every one of them becomes two militia
        int militia = clampUnits(waveUnits(wave));
        List<BlockPos> spots = WaveSpawner.getValidSpawnPoints(1, level, true, 6);
        if (spots.isEmpty())
            return;
        for (int i = 0; i < militia + 1; i++) {
            Entity entity = spawn(level, EntityRegistrar.MILITIA_UNIT.get(), spread(level, spots.get(0), i, 1));
            if (!(entity instanceof MilitiaUnit unit))
                continue;
            if (i == 0) {
                unit.isCaptain = true;
                WaveUtils.setTag(unit, TAG_MILITIA_CAPTAIN);
                WaveUtils.setBase(unit, AttributeRegistrar.SCALE.get(), 1.4);
                WaveUtils.addMaxHealth(unit, 30);
                WaveUtils.equip(unit, EquipmentSlot.HEAD, Items.IRON_HELMET);
                WaveUtils.equip(unit, EquipmentSlot.CHEST, Items.IRON_CHESTPLATE);
            } else {
                unit.swapWeapons(i % 3 == 0); // a third of them carry bows
            }
        }
    }

    private static void spawnFullMoon(ServerLevel level, Wave wave) {
        MonsterWaveSpawner.spawnMonsterWave(level, wave);
        tickFullMoon(unitsOf(true));
    }

    private static void spawnBrewing(ServerLevel level, Wave wave) {
        IllagerWaveSpawner.checkAndApplyUpgrades(wave.highestUnitTier);
        int[] pillagers = {0};
        spawnGroups(level, wave, List.of(
                EntityRegistrar.WITCH_UNIT.get(), EntityRegistrar.WITCH_UNIT.get(), EntityRegistrar.WITCH_UNIT.get(), EntityRegistrar.WITCH_UNIT.get(),
                EntityRegistrar.PILLAGER_UNIT.get(), EntityRegistrar.PILLAGER_UNIT.get(), EntityRegistrar.PILLAGER_UNIT.get(), EntityRegistrar.PILLAGER_UNIT.get(),
                EntityRegistrar.VINDICATOR_UNIT.get()), le -> {
            IllagerWaveSpawner.checkAndApplyEnchants(le, wave.highestUnitTier);
            if (le instanceof PillagerUnit && pillagers[0]++ % 2 == 0)
                WaveUtils.setTag(le, TAG_WEAKNESS_ARROWS);
            if (le instanceof WitchUnit witch) {
                // witches only throw the potion that's on autocast: a quarter of them heal, the rest attack
                boolean healer = random.nextInt(4) == 0;
                for (Ability ability : ((Unit) witch).getAbilities().get())
                    if (healer ? ability instanceof ThrowHealingPotion : ability instanceof ThrowLingeringHarmingPotion)
                        ability.setAutocast(true, (Unit) witch);
            }
        });
    }

    private static void spawnWebbedMoon(ServerLevel level, Wave wave) {
        int tier = wave.highestUnitTier;
        MonsterWaveSpawner.checkAndApplyUpgrades(tier);
        // webs normally only come with later waves
        borrowResearch(ProductionItems.RESEARCH_SPIDER_WEBS);
        EntityType<?> second = tier >= 3 ? EntityRegistrar.POISON_SPIDER_UNIT.get() : EntityRegistrar.SPIDER_UNIT.get();
        spawnGroups(level, wave, List.of(
                EntityRegistrar.SPIDER_UNIT.get(), EntityRegistrar.SPIDER_UNIT.get(), EntityRegistrar.SPIDER_UNIT.get(), EntityRegistrar.SPIDER_UNIT.get(),
                second, second, second, second,
                EntityRegistrar.ZOMBIE_UNIT.get(), EntityRegistrar.SKELETON_UNIT.get()),
                le -> MonsterWaveSpawner.checkAndApplyArmour(le, tier));
    }

    // the whole wave in one to four groups around the players
    private static void spawnGroups(ServerLevel level, Wave wave, List<EntityType<?>> units, Consumer<LivingEntity> setup) {
        List<EntityType<?>> pool = Run.extras(units);
        int pop = waveUnits(wave);
        List<BlockPos> spots = WaveSpawner.getValidSpawnPoints(Math.max(1, Math.min(4, pop / 15)), level, true, 4);
        if (spots.isEmpty())
            return;
        for (int i = 0; pop > 0 && i < MAX_WAVE_UNITS; i++) {
            BlockPos bp = spread(level, spots.get(i % spots.size()), i / spots.size(), 2);
            Entity entity = spawn(level, pick(pool), bp);
            WaveSpawner.placeIceOrMagma(bp, level);
            if (entity instanceof LivingEntity living)
                setup.accept(living);
            pop -= cost(entity);
        }
    }

    // ------------------------------------------------------------------ hero waves

    private static void spawnHeroWave(ServerLevel level, Wave wave, WaveType type) {
        int tier = wave.highestUnitTier;
        switch (type) {
            case HERO_ROYAL_GUARD -> {
                IllagerWaveSpawner.checkAndApplyUpgrades(tier);
                List<EntityType<?>> pool = new ArrayList<>(List.of(
                        EntityRegistrar.VINDICATOR_UNIT.get(), EntityRegistrar.VINDICATOR_UNIT.get(),
                        EntityRegistrar.VINDICATOR_UNIT.get(), EntityRegistrar.RAVAGER_UNIT.get()));
                if (tier >= 3)
                    pool.add(EntityRegistrar.IRON_GOLEM_UNIT.get());
                spawnArmy(level, wave, EntityRegistrar.ROYAL_GUARD_UNIT.get(), pool, le -> {
                    IllagerWaveSpawner.checkAndApplyEnchants(le, tier);
                    if (le instanceof VindicatorUnit && random.nextInt(5) < 2)
                        ironArmour(le);
                });
            }
            case HERO_ENCHANTER -> {
                IllagerWaveSpawner.checkAndApplyUpgrades(tier);
                int[] count = {0};
                spawnArmy(level, wave, EntityRegistrar.ENCHANTER_UNIT.get(), List.of(
                        EntityRegistrar.VINDICATOR_UNIT.get(), EntityRegistrar.VINDICATOR_UNIT.get(),
                        EntityRegistrar.PILLAGER_UNIT.get(), EntityRegistrar.PILLAGER_UNIT.get(),
                        EntityRegistrar.WINDCALLER_UNIT.get(), EntityRegistrar.EVOKER_UNIT.get()), le -> {
                    // the chestplate is what the protective enchantment goes on
                    WaveUtils.equip(le, EquipmentSlot.CHEST, Items.IRON_CHESTPLATE);
                    if (count[0]++ % 2 == 0)
                        fullyEnchant(le);
                });
            }
            case HERO_NECROMANCER -> spawnArmy(level, wave, EntityRegistrar.NECROMANCER_UNIT.get(), List.of(
                    EntityRegistrar.ZOMBIE_UNIT.get(), EntityRegistrar.SKELETON_UNIT.get()),
                    le -> MonsterWaveSpawner.checkAndApplyArmour(le, tier));
            case HERO_WRAITH -> spawnArmy(level, wave, EntityRegistrar.WRETCHED_WRAITH_UNIT.get(), List.of(
                    EntityRegistrar.STRAY_UNIT.get(), EntityRegistrar.WRAITH_UNIT.get()),
                    le -> MonsterWaveSpawner.checkAndApplyArmour(le, tier));
            case HERO_GOLEM_SMITH -> {
                List<EntityType<?>> pool = new ArrayList<>(List.of(
                        EntityRegistrar.COBBLE_GOLEM_UNIT.get(), EntityRegistrar.COBBLE_GOLEM_UNIT.get(), EntityRegistrar.COBBLE_GOLEM_UNIT.get(),
                        EntityRegistrar.PLANK_GOLEM_UNIT.get(), EntityRegistrar.PLANK_GOLEM_UNIT.get(), EntityRegistrar.PLANK_GOLEM_UNIT.get(),
                        EntityRegistrar.IRON_GOLEM_UNIT.get()));
                if (tier >= 3)
                    pool.add(EntityRegistrar.IRON_GOLEM_UNIT.get());
                List<LivingEntity> golems = new ArrayList<>();
                if (spawnArmy(level, wave, EntityRegistrar.GOLEM_SMITH_UNIT.get(), pool, golems::add) instanceof GolemSmithUnit smith)
                    rankGolems(smith, golems);
            }
            case HERO_MERCHANT, HERO_WILDFIRE, HERO_WITHERBORN -> {
                if (type == WaveType.HERO_WITHERBORN)
                    borrowResearch(ProductionItems.RESEARCH_WITHER_CLOUDS);
                // normal piglin portals, but portalTick decides what comes out of them
                PiglinWaveSpawner.spawnPiglinWave(level, wave);
                BlockPos bp = null;
                for (BuildingPlacement b : BuildingServerEvents.getBuildings())
                    if (ENEMY.equals(b.ownerName) && b instanceof PortalPlacement)
                        bp = WaveUtils.ground(level, b.centrePos.getX() + 6, b.centrePos.getZ() + 6).offset(0, 1, 0);
                if (bp == null) {
                    List<BlockPos> spots = WaveSpawner.getValidSpawnPoints(1, level, false, 4);
                    if (!spots.isEmpty())
                        bp = spots.get(0).offset(0, 1, 0);
                }
                if (bp != null)
                    spawnHero(level, wave, switch (type) {
                        case HERO_MERCHANT -> EntityRegistrar.PIGLIN_MERCHANT_UNIT.get();
                        case HERO_WILDFIRE -> EntityRegistrar.WILDFIRE_UNIT.get();
                        default -> EntityRegistrar.WITHERBORN_UNIT.get();
                    }, bp);
            }
            default -> { }
        }
    }

    // the golems that come with the smith are as good as the ones he makes himself
    private static void rankGolems(GolemSmithUnit smith, List<LivingEntity> golems) {
        int plank = Math.max(1, smith.getHeroAbility(ConstructSidekick.class).getRank(smith));
        int cobble = Math.max(1, smith.getHeroAbility(PocketGolems.class).getRank(smith));
        for (LivingEntity le : golems) {
            if (le instanceof PlankGolemUnit golem)
                golem.applyRank(plank, ConstructSidekick.getAttackDamageForRank(plank), ConstructSidekick.getHealthForRank(plank));
            else if (le instanceof CobbleGolemUnit golem)
                golem.applyRank(cobble, PocketGolems.getAttackDamageForRank(cobble), PocketGolems.getHealthForRank(cobble));
        }
    }

    // returns the hero
    private static Entity spawnArmy(ServerLevel level, Wave wave, EntityType<?> hero, List<EntityType<?>> units,
                                  Consumer<LivingEntity> setup) {
        List<BlockPos> spots = WaveSpawner.getValidSpawnPoints(1, level, true, 6);
        List<EntityType<?>> pool = Run.extras(units);
        if (spots.isEmpty())
            return null;
        BlockPos centre = spots.get(0);
        int pop = waveUnits(wave);
        for (int i = 1; pop > 0 && i <= MAX_WAVE_UNITS; i++) {
            BlockPos bp = spread(level, centre, i, 2);
            Entity entity = spawn(level, pick(pool), bp);
            WaveSpawner.placeIceOrMagma(bp, level);
            if (entity instanceof LivingEntity living)
                setup.accept(living);
            pop -= cost(entity);
        }
        return spawnHero(level, wave, hero, spread(level, centre, 0, 2));
    }

    private static Entity spawnHero(ServerLevel level, Wave wave, EntityType<?> type, BlockPos bp) {
        Entity entity = spawn(level, type, bp);
        if (entity instanceof HeroUnit hero) {
            HeroBrain.setLevel(hero, Math.min(HeroUnit.MAX_LEVEL, wave.number));
            PlayerServerEvents.sendMessageToAllPlayersNoNewlines("survival.reignofnether.special.hero_level", false, hero.getHeroLevel());
        }
        return entity;
    }

    private static void spawnDefender(WavePortal wavePortal, MiniBase base) {
        Entity entity = wavePortal.portal.produceUnit((ServerLevel) wavePortal.portal.getLevel(),
                EntityRegistrar.HEADHUNTER_UNIT.get(), ENEMY, true);
        if (!(entity instanceof LivingEntity living) || !(entity instanceof Unit unit))
            return;
        WaveUtils.setTag(living, TAG_DEFENDER);
        defenders.put(living.getId(), base);
        SurvivalServerEvents.getCurrentEnemies().add(new WaveEnemy(unit));
        PiglinWaveSpawner.checkAndApplyArmour(living, wavePortal.wave.highestUnitTier);
    }

    // returns the population used
    @SuppressWarnings("unchecked")
    private static int spawnFromPortal(WavePortal wavePortal, WaveType type) {
        int tier = wavePortal.wave.highestUnitTier;
        EntityType<?> mob = switch (type) {
            case HERO_MERCHANT -> pick(List.of(
                    EntityRegistrar.HEADHUNTER_UNIT.get(), EntityRegistrar.BRUTE_UNIT.get(),
                    EntityRegistrar.HOGLIN_UNIT.get(), EntityRegistrar.MARAUDER_UNIT.get()));
            case HERO_WILDFIRE -> pick(List.of(
                    EntityRegistrar.BRUTE_UNIT.get(), EntityRegistrar.HEADHUNTER_UNIT.get(),
                    EntityRegistrar.BLAZE_UNIT.get(), EntityRegistrar.BLAZE_UNIT.get(), EntityRegistrar.BLAZE_UNIT.get(),
                    EntityRegistrar.MAGMA_CUBE_UNIT.get(), EntityRegistrar.MAGMA_CUBE_UNIT.get(), EntityRegistrar.MAGMA_CUBE_UNIT.get()));
            case HERO_WITHERBORN -> pick(List.of(
                    EntityRegistrar.WITHER_SKELETON_UNIT.get(), EntityRegistrar.WITHER_SKELETON_UNIT.get(), EntityRegistrar.WITHER_SKELETON_UNIT.get(), EntityRegistrar.WITHER_SKELETON_UNIT.get(),
                    EntityRegistrar.HEADHUNTER_UNIT.get(), EntityRegistrar.HEADHUNTER_UNIT.get(), EntityRegistrar.HEADHUNTER_UNIT.get(), EntityRegistrar.HEADHUNTER_UNIT.get(),
                    EntityRegistrar.BRUTE_UNIT.get()));
            default -> PiglinWaveSpawner.getRandomUnitOfTier(tier);
        };
        ServerLevel level = (ServerLevel) wavePortal.portal.getLevel();
        Entity entity = wavePortal.portal.produceUnit(level, (EntityType<? extends Unit>) mob, ENEMY, true);
        if (!(entity instanceof LivingEntity living) || !(entity instanceof Unit unit))
            return 1;
        // produceUnit sets the owner after spawning, so it has to be added to the wave by hand
        SurvivalServerEvents.getCurrentEnemies().add(new WaveEnemy(unit));
        PiglinWaveSpawner.checkAndApplyArmour(living, tier);
        if (living instanceof MagmaCubeUnit cube)
            cube.setSize(Math.max(2, tier), true);

        portalUnitCount += 1;
        if (portalUnitCount % 2 == 0) {
            if (type == WaveType.HERO_MERCHANT)
                merchantGift(living);
            else if (type == WaveType.HERO_WILDFIRE)
                wildfireGift(living);
        }
        return cost(entity);
    }

    private static void merchantGift(LivingEntity le) {
        boolean canWear = le instanceof BruteUnit || le instanceof HeadhunterUnit || le instanceof MarauderUnit;
        if (canWear && random.nextInt(3) > 0) {
            WaveUtils.equip(le, EquipmentSlot.CHEST, UnitItems.MERCHANT_CHESTPLATE.getNewItemStack());
            if (le instanceof BruteUnit && random.nextBoolean())
                WaveUtils.equip(le, EquipmentSlot.MAINHAND, UnitItems.MERCHANT_SWORD.getNewItemStack());
        } else {
            // same effect as a unit eating an enchanted golden apple
            int absorb = EdibleFoodItem.ENCHANTED_GOLDEN_APPLE_ABSORB;
            WaveUtils.effect(le, MobEffects.ABSORPTION, 999999, (absorb / 4) - 1);
            le.setAbsorptionAmount(absorb);
        }
    }

    private static void wildfireGift(LivingEntity le) {
        if (le instanceof BlazeUnit)
            WaveUtils.effect(le, MobEffectRegistrar.SOULS_AFLAME.get(), 999999, 0);
        else
            WaveUtils.setTag(le, TAG_FIRE_ASPECT);
    }

    // ------------------------------------------------------------------ helpers

    private static void makeCaptain(LivingEntity le, double multiplier, double size) {
        WaveUtils.setBase(le, AttributeRegistrar.SCALE.get(), size);
        WaveUtils.scaleBase(le, AttributeRegistrar.ATTACK_DAMAGE.get(), multiplier);
        WaveUtils.scaleBase(le, Attributes.MAX_HEALTH, multiplier);
        le.setHealth(le.getMaxHealth());
    }

    private static void ironArmour(LivingEntity le) {
        WaveUtils.equip(le, EquipmentSlot.HEAD, Items.IRON_HELMET);
        WaveUtils.equip(le, EquipmentSlot.CHEST, Items.IRON_CHESTPLATE);
        WaveUtils.equip(le, EquipmentSlot.LEGS, Items.IRON_LEGGINGS);
    }

    private static void fullyEnchant(LivingEntity le) {
        Enchantment weapon = MartialEnchantment.getEnchantmentForUnit(le);
        ItemStack held = le.getItemBySlot(EquipmentSlot.MAINHAND);
        if (weapon != null && !held.isEmpty())
            held.enchant(weapon, 1);
        ItemStack chest = le.getItemBySlot(EquipmentSlot.CHEST);
        if (!chest.isEmpty())
            chest.enchant(EnchantmentRegistrar.FORTYIFYING.get(), 1);
        if (le instanceof WindcallerUnit windcaller)
            windcaller.updateFlyingStates(false);
    }

    private static int waveUnits(Wave wave) {
        return wave.population * Math.max(1, PlayerServerEvents.rtsPlayers.size());
    }

    private static int clampUnits(int amount) { return Math.max(1, Math.min(MAX_WAVE_UNITS, amount)); }

    private static int cost(Entity entity) {
        return entity instanceof Unit unit ? WaveSpawner.getModifiedPopCost(unit) : 1;
    }

    private static <T> T pick(List<? extends T> list) { return list.get(random.nextInt(list.size())); }

    @SuppressWarnings("unchecked")
    private static Entity spawn(ServerLevel level, EntityType<?> type, BlockPos bp) {
        return UnitServerEvents.spawnMob((EntityType<? extends Mob>) type, level, bp, ENEMY);
    }

    // the index-th position of a square spiral around the centre, on the ground
    private static BlockPos spread(ServerLevel level, BlockPos centre, int index, int spacing) {
        int x = 0, z = 0, dx = 0, dz = -1;
        for (int i = 0; i < index; i++) {
            if (x == z || (x < 0 && x == -z) || (x > 0 && x == 1 - z)) {
                int t = dx;
                dx = -dz;
                dz = t;
            }
            x += dx;
            z += dz;
        }
        return WaveUtils.ground(level, centre.getX() + x * spacing, centre.getZ() + z * spacing);
    }

    // living units owned by the wave, or by the players
    static List<LivingEntity> unitsOf(boolean waveEnemies) {
        List<LivingEntity> list = new ArrayList<>();
        for (LivingEntity le : new ArrayList<>(UnitServerEvents.getAllUnits())) {
            if (!(le instanceof Unit unit) || !WaveUtils.alive(le))
                continue;
            String owner = unit.getOwnerName();
            if (waveEnemies ? ENEMY.equals(owner) :
                    !owner.isBlank() && !ENEMY.equals(owner) && !BloodMoon.ENEMY_NAME.equals(owner))
                list.add(le);
        }
        return list;
    }

    static LivingEntity nearest(LivingEntity from, List<LivingEntity> list, double range) {
        LivingEntity best = null;
        double bestDist = range;
        for (LivingEntity le : list) {
            double d = WaveUtils.dist(from, le);
            if (le != from && d <= bestDist) {
                best = le;
                bestDist = d;
            }
        }
        return best;
    }
}
