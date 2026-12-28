package com.solegendary.reignofnether.survival.special;

import com.solegendary.reignofnether.ReignOfNether;
import com.solegendary.reignofnether.ability.AbilityClientboundPacket;
import com.solegendary.reignofnether.ability.HeroAbility;
import com.solegendary.reignofnether.ability.heroAbilities.enchanter.*;
import com.solegendary.reignofnether.ability.heroAbilities.golemsmith.*;
import com.solegendary.reignofnether.ability.heroAbilities.necromancer.*;
import com.solegendary.reignofnether.ability.heroAbilities.piglinmerchant.*;
import com.solegendary.reignofnether.ability.heroAbilities.royalguard.*;
import com.solegendary.reignofnether.ability.heroAbilities.wildfire.*;
import com.solegendary.reignofnether.ability.heroAbilities.witherborn.*;
import com.solegendary.reignofnether.ability.heroAbilities.wretchedwraith.*;
import com.solegendary.reignofnether.blocks.BlockServerEvents;
import com.solegendary.reignofnether.building.BuildingPlacement;
import com.solegendary.reignofnether.building.BuildingServerEvents;
import com.solegendary.reignofnether.building.Buildings;
import com.solegendary.reignofnether.building.buildings.villagers.CobbleColossusBuilding;
import com.solegendary.reignofnether.player.PlayerServerEvents;
import com.solegendary.reignofnether.registrars.MobEffectRegistrar;
import com.solegendary.reignofnether.survival.SurvivalServerEvents;
import com.solegendary.reignofnether.survival.WaveEnemy;
import com.solegendary.reignofnether.unit.UnitAction;
import com.solegendary.reignofnether.unit.UnitServerEvents;
import com.solegendary.reignofnether.unit.interfaces.AttackerUnit;
import com.solegendary.reignofnether.unit.interfaces.HeroUnit;
import com.solegendary.reignofnether.unit.interfaces.RangedAttackerUnit;
import com.solegendary.reignofnether.unit.interfaces.Unit;
import com.solegendary.reignofnether.unit.interfaces.WorkerUnit;
import com.solegendary.reignofnether.unit.units.monsters.NecromancerUnit;
import com.solegendary.reignofnether.unit.units.monsters.WretchedWraithUnit;
import com.solegendary.reignofnether.unit.units.piglins.PiglinMerchantUnit;
import com.solegendary.reignofnether.unit.units.piglins.HoglinUnit;
import com.solegendary.reignofnether.unit.units.piglins.WildfireUnit;
import com.solegendary.reignofnether.unit.units.piglins.WitherbornUnit;
import com.solegendary.reignofnether.unit.units.villagers.CobbleColossusUnit;
import com.solegendary.reignofnether.unit.units.villagers.GolemSmithUnit;
import com.solegendary.reignofnether.unit.units.villagers.PlankGolemUnit;
import com.solegendary.reignofnether.unit.units.villagers.EnchanterUnit;
import com.solegendary.reignofnether.unit.units.villagers.RoyalGuardUnit;
import com.solegendary.reignofnether.unit.units.villagers.VindicatorUnit;
import com.solegendary.reignofnether.worldeffect.WorldEffectServerEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Rotation;

import java.lang.reflect.Field;
import java.util.*;

/** Decides when the heroes of a wave use their abilities, and where the ones that stay out of melee stand. */
class HeroBrain {

    private static final Random random = new Random();

    private static class Memory {
        boolean wasCasting = false;
        HeroAbility pending = null; // ordered, but may still be walking into range
        int pendingTicks = 0;
        BlockPos lastOrder = null;
        int ticksSinceOrder = 999;
        int ticksAlive = 0;
        int fleeTicks = 0;
        int ticksSinceThrow = 999;
        Map<Integer, Double> foeDistances = new HashMap<>();
    }
    private static final Map<Integer, Memory> memories = new HashMap<>();

    // wounded units walking to the merchant for food, and how long they keep trying
    private static final Map<Integer, Integer> hungry = new HashMap<>();
    private static final Set<Integer> backliners = new HashSet<>();

    private static int moonNecroId = -1;

    static void reset() {
        memories.clear();
        hungry.clear();
        backliners.clear();
        moonNecroId = -1;
    }

    static boolean isWaveBloodMoon() { return moonNecroId >= 0; }

    // true if the unit should ignore the wave's usual attack orders
    static boolean controls(Unit unit) {
        int id = ((LivingEntity) unit).getId();
        if (hungry.getOrDefault(id, 0) > 0)
            return true;
        if (!(unit instanceof HeroUnit hero))
            return false;
        Memory memory = memories.get(id);
        return isCasting(hero) || backliners.contains(id) || (memory != null && memory.pending != null);
    }

    // ------------------------------------------------------------------ levels

    static void setLevel(HeroUnit hero, int level) {
        int exp = 0;
        while (HeroUnit.getHeroLevel(exp) < level && exp < 100000)
            exp += 10;
        hero.setExperience(exp);
        hero.setSkillPoints(level);
        hero.setStatsForLevel();

        // ultimate first if the level allows it, then spread the points evenly
        boolean ranked = true;
        while (hero.getSkillPoints() > 0 && ranked) {
            ranked = false;
            HeroAbility best = null;
            for (HeroAbility ability : hero.getHeroAbilities()) {
                if (!usesAbility(ability) || ability.getRank(hero) >= ability.maxRank ||
                        hero.getHeroLevel() < ability.getLevelRequirement(hero))
                    continue;
                if (ability.maxRank == 1) {
                    best = ability;
                    break;
                }
                if (best == null || ability.getRank(hero) < best.getRank(hero))
                    best = ability;
            }
            if (best != null)
                ranked = best.rankUp(hero);
        }
        hero.setSkillPoints(0);
        LivingEntity le = (LivingEntity) hero;
        le.setHealth(le.getMaxHealth());
        hero.setMana(hero.getMaxMana());
        hero.syncToClients();
    }

    // ultimates that waves never use
    private static boolean usesAbility(HeroAbility ability) {
        return !(ability instanceof LootExplosion) && !(ability instanceof SoulsAflame) && !(ability instanceof MarchOfProgress) &&
                !(ability instanceof WorldOfRot);
    }

    // ------------------------------------------------------------------ main loop, every 10 ticks

    static void tick(ServerLevel level, List<LivingEntity> enemies) {
        List<LivingEntity> foes = WaveDirector.unitsOf(false);
        Set<Integer> alive = new HashSet<>();
        for (LivingEntity le : enemies)
            alive.add(le.getId());

        memories.keySet().retainAll(alive);
        backliners.retainAll(alive);
        hungry.keySet().retainAll(alive);
        hungry.replaceAll((id, left) -> left - 10);
        hungry.values().removeIf(left -> left <= -400); // after giving up, wait a while before trying again

        if (moonNecroId >= 0 && !alive.contains(moonNecroId))
            endBloodMoon();

        for (LivingEntity le : enemies) {
            if (!(le instanceof HeroUnit hero))
                continue;
            Memory memory = memories.computeIfAbsent(le.getId(), k -> new Memory());
            memory.ticksAlive += 10;
            memory.ticksSinceOrder += 10;
            memory.fleeTicks -= 10;
            memory.ticksSinceThrow += 10;
            if (memory.ticksAlive % 100 == 0)
                hero.syncToClients(); // players may only just have come close enough to see it

            if (hero instanceof WretchedWraithUnit)
                snowfall(level, le);

            if (isCasting(hero)) {
                memory.wasCasting = true;
                continue;
            }
            if (memory.pending != null) {
                memory.pendingTicks -= 10;
                if (memory.pendingTicks > 0 && memory.pending.isOffCooldown((Unit) hero))
                    continue;
                memory.pending = null;
            }
            if (memory.wasCasting) {
                memory.wasCasting = false;
                memory.lastOrder = null;
                if (!backliners.contains(le.getId())) {
                    resumeAttack(hero);
                    continue; // orders are carried out next tick and would cancel anything cast now
                }
            }
            try {
                think(level, hero, le, memory, enemies, foes);
            } catch (Exception e) {
                ReignOfNether.LOGGER.error("Wave hero could not act", e);
            }
            rememberDistances(le, foes, memory);
        }
    }

    private static void think(ServerLevel level, HeroUnit hero, LivingEntity le, Memory memory,
                              List<LivingEntity> enemies, List<LivingEntity> foes) {
        if (hero instanceof RoyalGuardUnit)
            royalGuard(level, hero, le, memory, foes);
        else if (hero instanceof EnchanterUnit)
            enchanter(level, hero, le, memory, enemies, foes);
        else if (hero instanceof NecromancerUnit)
            necromancer(level, hero, le, foes);
        else if (hero instanceof WretchedWraithUnit)
            wraith(level, hero, le, foes);
        else if (hero instanceof PiglinMerchantUnit)
            merchant(level, hero, le, memory, enemies, foes);
        else if (hero instanceof WildfireUnit)
            wildfire(level, hero, le, foes);
        else if (hero instanceof GolemSmithUnit smith)
            golemSmith(level, smith, memory, enemies, foes);
        else if (hero instanceof WitherbornUnit witherborn)
            witherborn(level, witherborn, foes);
    }

    // ------------------------------------------------------------------ Royal Guard

    private static void royalGuard(ServerLevel level, HeroUnit hero, LivingEntity le, Memory memory, List<LivingEntity> foes) {
        Avatar avatar = hero.getHeroAbility(Avatar.class);
        if (WaveUtils.healthPercent(le) < 0.35f && offCooldown(hero, avatar)) {
            // always has the mana for this one
            hero.setMana(Math.max(hero.getMana(), avatar.getManaCost(hero)));
            cast(level, hero, avatar, le.getOnPos());
            return;
        }
        MaceSlam slam = hero.getHeroAbility(MaceSlam.class);
        if (ready(hero, slam)) {
            LivingEntity target = WaveDirector.nearest(le, foes.stream().filter(HeroBrain::isMilitary).toList(), 4.5);
            if (target != null) {
                cast(level, hero, slam, target.getOnPos());
                return;
            }
        }
        TauntingCry taunt = hero.getHeroAbility(TauntingCry.class);
        if (ready(hero, taunt)) {
            for (LivingEntity foe : foes) {
                double now = WaveUtils.dist(le, foe);
                Double before = memory.foeDistances.get(foe.getId());
                boolean retreating = before != null && now - before > 0.6 && !hasTarget(foe);
                if (now <= TauntingCry.RANGE && retreating && isMilitary(foe)) {
                    cast(level, hero, taunt, le.getOnPos());
                    return;
                }
            }
        }
    }

    // ------------------------------------------------------------------ Enchanter

    private static void enchanter(ServerLevel level, HeroUnit hero, LivingEntity le, Memory memory,
                                  List<LivingEntity> enemies, List<LivingEntity> foes) {
        List<LivingEntity> army = army(le, enemies);
        EnchantedTether tether = hero.getHeroAbility(EnchantedTether.class);
        if (ready(hero, tether)) {
            LivingEntity best = null;
            for (LivingEntity ally : army) {
                if (WaveUtils.dist(le, ally) > EnchantedTether.RANGE + 6 || !hasTarget(ally) ||
                        ally.hasEffect(MobEffectRegistrar.ENCHANTED_TETHER.get()))
                    continue;
                boolean vindicator = ally instanceof VindicatorUnit;
                if (best == null || (vindicator && !(best instanceof VindicatorUnit)))
                    best = ally;
            }
            if (best != null) {
                cast(level, hero, tether, best);
                return;
            }
        }
        for (AbstractEnchantment enchantment : List.of(
                hero.getHeroAbility(MartialEnchantment.class), hero.getHeroAbility(ProtectiveEnchantment.class))) {
            if (!ready(hero, enchantment))
                continue;
            LivingEntity target = WaveDirector.nearest(le, army.stream().filter(enchantment::canEnchant).toList(), 16);
            if (target != null) {
                cast(level, hero, enchantment, target);
                return;
            }
        }
        // move last: a move order would cancel a cast made at the same time
        stayBehind(level, hero, le, memory, army, foes, 10);
    }

    // ------------------------------------------------------------------ Necromancer

    private static void necromancer(ServerLevel level, HeroUnit hero, LivingEntity le, List<LivingEntity> foes) {
        BloodMoon moon = hero.getHeroAbility(BloodMoon.class);
        if (moonNecroId == le.getId()) {
            // keep it up for as long as the necromancer lives (multiple of the spawn interval, so its rhythm stays the same)
            int left = moonTicks();
            if (left > 0 && left < 600)
                setMoonTicks(left + BloodMoon.SPAWN_INTERVAL_TICKS * 10);
        } else if (moonNecroId < 0 && offCooldown(hero, moon) &&
                !WorldEffectServerEvents.isBloodMoonActive() && !WorldEffectServerEvents.isWorldOfRotActive()) {
            BuildingPlacement target = nearestPlayerBuilding(le);
            if (target != null && hero.getMana() >= Math.min(moon.getManaCost(hero), hero.getMaxMana())) {
                hero.setMana(hero.getMana() - moon.getManaCost(hero));
                moonNecroId = le.getId();
                WorldEffectServerEvents.startBloodMoon(BloodMoon.SPAWN_INTERVAL_TICKS * 10, hero, target.centrePos);
                AbilityClientboundPacket.sendSetCooldownPacket(le.getId(), moon.action, moon.cooldownMax);
                AbilityClientboundPacket.doAbility(le.getId(), UnitAction.BLOOD_MOON, BloodMoon.SPAWN_INTERVAL_TICKS * 10, target.centrePos);
                return;
            }
        }
        InsomniaCurse phantoms = hero.getHeroAbility(InsomniaCurse.class);
        if (ready(hero, phantoms)) {
            LivingEntity target = nearestHero(le, foes, 24);
            if (target == null)
                target = toughest(le, foes, 20, 60);
            if (target != null) {
                cast(level, hero, phantoms, target);
                return;
            }
        }
        RaiseDead raise = hero.getHeroAbility(RaiseDead.class);
        if (ready(hero, raise))
            cast(level, hero, raise, le.getOnPos());
    }

    private static Field moonField = null;

    private static Field moonField() throws ReflectiveOperationException {
        if (moonField == null) {
            moonField = WorldEffectServerEvents.class.getDeclaredField("bloodMoonTicksLeft");
            moonField.setAccessible(true);
        }
        return moonField;
    }
    private static int moonTicks() {
        try {
            return moonField().getInt(null);
        } catch (ReflectiveOperationException e) {
            return 0;
        }
    }
    private static void setMoonTicks(int amount) {
        try {
            moonField().setInt(null, amount);
        } catch (ReflectiveOperationException e) {
            ReignOfNether.LOGGER.error("Could not change the blood moon", e);
        }
    }
    private static void endBloodMoon() {
        moonNecroId = -1;
        if (moonTicks() > 1)
            setMoonTicks(1); // runs out by itself next tick, which also tells the players
    }

    // ------------------------------------------------------------------ Wretched Wraith

    private static void wraith(ServerLevel level, HeroUnit hero, LivingEntity le, List<LivingEntity> foes) {
        Blizzard blizzard = hero.getHeroAbility(Blizzard.class);
        ChillingScreech screech = hero.getHeroAbility(ChillingScreech.class);
        FrostBlink blink = hero.getHeroAbility(FrostBlink.class);

        LivingEntity backline = null;
        double backlineScore = 0;
        int nearby = 0;
        for (LivingEntity foe : foes) {
            double d = WaveUtils.dist(le, foe);
            if (d <= 8)
                nearby += 1;
            if (d > blink.range || d < 4)
                continue;
            double score = d + (foe instanceof RangedAttackerUnit || foe instanceof WorkerUnit ? 20 : 0);
            if (score > backlineScore) {
                backline = foe;
                backlineScore = score;
            }
        }
        boolean inBackline = backline == null || backlineScore < 20 && nearby > 0;
        if (!inBackline && ready(hero, blink)) {
            cast(level, hero, blink, backline.getOnPos());
            return;
        }
        if (nearby >= 2 && ready(hero, blizzard)) {
            cast(level, hero, blizzard, le.getOnPos());
            return;
        }
        if (ready(hero, screech) && WaveDirector.nearest(le, foes, screechRadius(hero, screech)) != null)
            cast(level, hero, screech, le.getOnPos());
    }

    private static double screechRadius(HeroUnit hero, ChillingScreech screech) {
        return switch (screech.getRank(hero)) {
            case 3 -> ChillingScreech.RADIUS_RANK_3;
            case 2 -> ChillingScreech.RADIUS_RANK_2;
            default -> ChillingScreech.RADIUS_RANK_1;
        };
    }

    // snow slowly settles across whichever biome the wraith is standing in
    private static void snowfall(ServerLevel level, LivingEntity wraith) {
        Object biome = level.getBiome(wraith.getOnPos());
        for (int i = 0; i < 5; i++) {
            double x = wraith.getX() + random.nextInt(-40, 41);
            double z = wraith.getZ() + random.nextInt(-40, 41);
            if (!level.hasChunkAt(new BlockPos((int) x, 64, (int) z)))
                continue;
            BlockPos ground = WaveUtils.ground(level, x, z);
            if (!biome.equals(level.getBiome(ground)))
                continue;
            BlockServerEvents.placeWraithSnow(level, ground.offset(0, 1, 0), wraith.getId(), false);
            WaveUtils.snowflakes(level, x, ground.getY() + 8, z, 6, 4);
        }
        for (ServerPlayer player : PlayerServerEvents.players) {
            if (player.level() != level || !biome.equals(level.getBiome(player.getOnPos())))
                continue;
            WaveUtils.snowflakes(level, player.getX(), player.getY() - 4, player.getZ(), 20, 12);
        }
    }

    // ------------------------------------------------------------------ Piglin Merchant

    private static void merchant(ServerLevel level, HeroUnit hero, LivingEntity le, Memory memory,
                                 List<LivingEntity> enemies, List<LivingEntity> foes) {
        GreedIsGoodPassive greed = hero.getHeroAbility(GreedIsGoodPassive.class);
        if (greed != null && greed.getRank(hero) > 0 && !greed.isAutocasting(hero))
            greed.setAutocast(true, hero);

        List<LivingEntity> army = army(le, enemies);
        FancyFeast feast = hero.getHeroAbility(FancyFeast.class);

        for (LivingEntity ally : army)
            if (WaveUtils.healthPercent(ally) >= 0.5f && hungry.getOrDefault(ally.getId(), 0) > 0)
                hungry.put(ally.getId(), 0);

        // wounded units come over to be fed
        if (feast != null && feast.getRank(hero) > 0 && feast.getCooldown(hero) < 100) {
            LivingEntity patient = null;
            for (LivingEntity ally : army) {
                if (WaveUtils.healthPercent(ally) >= 0.5f || ally.isPassenger())
                    continue;
                double d = WaveUtils.dist(le, ally);
                if (d <= 7)
                    patient = ally;
                else if (d <= 40 && !hungry.containsKey(ally.getId())) {
                    hungry.put(ally.getId(), 200);
                    move((Unit) ally, le.getOnPos());
                }
            }
            if (patient != null && ready(hero, feast)) {
                cast(level, hero, feast, patient.getOnPos());
                return;
            }
        }

        LivingEntity threat = WaveDirector.nearest(le, foes, 13);
        ThrowTNT tnt = hero.getHeroAbility(ThrowTNT.class);
        if (memory.fleeTicks <= 0 && ready(hero, tnt)) {
            LivingEntity target = WaveDirector.nearest(le, foes, ThrowTNT.RANGE + 8);
            if (target != null) {
                memory.fleeTicks = 120; // then run
                cast(level, hero, tnt, target);
                return;
            }
        }
        if (threat != null && memory.fleeTicks > 0) {
            backliners.add(le.getId());
            BlockPos away = awayFrom(level, le, threat, 14);
            orderMove(hero, le, memory, away, 5);
            return;
        }
        stayBehind(level, hero, le, memory, army, foes, 6);
    }

    // ------------------------------------------------------------------ Wildfire

    private static void wildfire(ServerLevel level, HeroUnit hero, LivingEntity le, List<LivingEntity> foes) {
        MoltenBomb bomb = hero.getHeroAbility(MoltenBomb.class);
        if (ready(hero, bomb)) {
            double radius = switch (bomb.getRank(hero)) {
                case 3 -> MoltenBomb.RADIUS_RANK_3;
                case 2 -> MoltenBomb.RADIUS_RANK_2;
                default -> MoltenBomb.RADIUS_RANK_1;
            };
            LivingEntity best = null;
            int bestHits = 5; // has to hit more than this
            for (LivingEntity centre : foes) {
                if (WaveUtils.dist(le, centre) > MoltenBomb.RANGE + 4)
                    continue;
                int hits = 0;
                for (LivingEntity other : foes)
                    if (WaveUtils.dist(centre, other) <= radius)
                        hits += 1;
                if (hits > bestHits) {
                    best = centre;
                    bestHits = hits;
                }
            }
            if (best != null) {
                cast(level, hero, bomb, best.getOnPos());
                return;
            }
        }
        ScorchingGaze gaze = hero.getHeroAbility(ScorchingGaze.class);
        if (ready(hero, gaze)) {
            LivingEntity target = nearestHero(le, foes, ScorchingGaze.RANGE + 5);
            // nobody has a hero on the field: burn the toughest unit instead
            if (target == null && foes.stream().noneMatch(f -> f instanceof HeroUnit))
                target = toughest(le, foes, ScorchingGaze.RANGE, 0);
            if (target != null)
                cast(level, hero, gaze, target);
        }
    }

    // ------------------------------------------------------------------ Golem Smith

    private static final double PLANK_SPOT = 2;
    private static final int THROW_RANGE = 12;

    private static void golemSmith(ServerLevel level, GolemSmithUnit smith, Memory memory,
                                   List<LivingEntity> enemies, List<LivingEntity> foes) {
        // the colossus comes first; he saves up his mana for it as soon as he can build another
        BuildCobbleColossus colossus = ((HeroUnit) smith).getHeroAbility(BuildCobbleColossus.class);
        boolean wantsColossus = offCooldown(smith, colossus) && !CobbleColossusUnit.isAlive(false, WaveDirector.ENEMY) &&
                !CobbleColossusBuilding.isOwned(false, WaveDirector.ENEMY);
        if (wantsColossus && ready(smith, colossus)) {
            BlockPos spot = Run.flatSpot(level, smith.getOnPos(), 5, 14, 3, 10);
            if (spot != null) {
                Unit.fullResetBehaviours(smith);
                BuildingPlacement placed = BuildingServerEvents.placeBuilding(Buildings.COBBLE_COLOSSUS_BUILDING,
                        spot.offset(-2, 1, -1), Rotation.NONE, WaveDirector.ENEMY, new int[]{smith.getId()}, false, false, true, true);
                if (placed != null) {
                    placed.selfBuilding = true; // gets finished even if he can't
                    memory.wasCasting = true;
                    return;
                }
            }
            wantsColossus = false; // nowhere to put it here
        }

        HandyHero repair = ((HeroUnit) smith).getHeroAbility(HandyHero.class);
        if (repair != null && repair.isAutocasting(smith))
            repair.setAutocast(false, smith); // that would cost ore, which waves don't have
        if (ready(smith, repair)) {
            LivingEntity broken = null;
            for (LivingEntity golem : enemies)
                if (repair.canHeal(golem) && WaveUtils.dist(smith, golem) <= HandyHero.RANGE + 10 &&
                        WaveUtils.healthPercent(golem) < (wantsColossus ? 0.35f : 0.7f) &&
                        (broken == null || missing(golem) > missing(broken)))
                    broken = golem;
            if (broken != null) {
                cast(level, smith, repair, broken);
                return;
            }
        }

        ConstructSidekick plank = ((HeroUnit) smith).getHeroAbility(ConstructSidekick.class);
        if (!wantsColossus && ready(smith, plank) &&
                PlankGolemUnit.getSummonedCount(false, WaveDirector.ENEMY) < ConstructSidekick.getMaxSummonedForRank(plank.getRank(smith))) {
            double angle = random.nextDouble() * Math.PI * 2;
            cast(level, smith, plank, WaveUtils.ground(level, smith.getX() + Math.cos(angle) * PLANK_SPOT, smith.getZ() + Math.sin(angle) * PLANK_SPOT));
            return;
        }

        // rocks turn into cobblestone golems where they land
        PocketGolems rock = ((HeroUnit) smith).getHeroAbility(PocketGolems.class);
        if (rock != null && rock.getRank(smith) > 0 && rock.getCharges(smith) > 0 && rock.getManaCost(smith) <= smith.getMana() &&
                memory.ticksSinceThrow >= 40) {
            LivingEntity target = WaveDirector.nearest(smith, foes, THROW_RANGE);
            BuildingPlacement building = nearestPlayerBuilding(smith);
            if (target != null) {
                memory.ticksSinceThrow = 0;
                cast(level, smith, rock, target);
                return;
            }
            if (building != null && Math.sqrt(building.centrePos.distSqr(smith.getOnPos())) <= THROW_RANGE + 4) {
                memory.ticksSinceThrow = 0;
                cast(level, smith, rock, building.getClosestGroundPos(smith.getOnPos(), 1));
                return;
            }
        }
        stayBehind(level, smith, smith, memory, army(smith, enemies), foes, 5);
    }

    private static float missing(LivingEntity le) { return le.getMaxHealth() * (1 - WaveUtils.healthPercent(le)); }

    // ------------------------------------------------------------------ Witherborn

    private static final float HEAVY_HEALTH = 100;
    private static final float CASTIGATION_HEALTH = 0.65f;

    private static void witherborn(ServerLevel level, WitherbornUnit hero, List<LivingEntity> foes) {
        // his passive makes spells cost health, so it's only on while he has enough of it
        Castigation castigation = ((HeroUnit) hero).getHeroAbility(Castigation.class);
        boolean healthy = WaveUtils.healthPercent(hero) >= CASTIGATION_HEALTH;
        if (castigation != null && castigation.getRank(hero) > 0 && hero.isCastigationEnabled() != healthy)
            hero.toggleCastigation();

        WitheringMark mark = ((HeroUnit) hero).getHeroAbility(WitheringMark.class);
        if (ready(hero, mark)) {
            List<LivingEntity> unmarked = foes.stream().filter(f -> !f.hasEffect(MobEffectRegistrar.WITHERING_MARK.get())).toList();
            LivingEntity target = nearestHero(hero, unmarked, WitheringMark.RANGE + 4);
            if (target == null)
                target = WaveDirector.nearest(hero, unmarked.stream()
                        .filter(f -> isMilitary(f) && !(f instanceof RangedAttackerUnit)).toList(), WitheringMark.RANGE + 4);
            if (target != null) {
                cast(level, hero, mark, target);
                return;
            }
        }
        EssenceDrain drain = ((HeroUnit) hero).getHeroAbility(EssenceDrain.class);
        // enough mana to keep draining for a while
        if (ready(hero, drain) && hero.getMana() >= EssenceDrain.MANA_COST_PER_SECOND * 4) {
            LivingEntity target = toughest(hero, foes.stream()
                    .filter(f -> !(f instanceof HeroUnit) && (f.getMaxHealth() >= HEAVY_HEALTH || f instanceof HoglinUnit)).toList(),
                    EssenceDrain.RANGE + 4, 0);
            if (target != null)
                cast(level, hero, drain, target);
        }
    }

    // ------------------------------------------------------------------ positioning

    // Keeps a hero a few blocks behind its army. Returns false once it has no army left, and then it fights normally.
    private static boolean stayBehind(ServerLevel level, HeroUnit hero, LivingEntity le, Memory memory,
                                      List<LivingEntity> army, List<LivingEntity> foes, double gap) {
        int id = le.getId();
        if (army.isEmpty()) {
            // portal waves can briefly have nobody out: only charge once the portals are gone too
            if (!SurvivalServerEvents.portals.isEmpty())
                return true;
            if (backliners.remove(id))
                resumeAttack(hero);
            return false;
        }
        backliners.add(id);
        if (hasTarget(le))
            ((Unit) hero).getTargetGoal().setTarget(null);

        double cx = 0, cz = 0;
        List<LivingEntity> closest = new ArrayList<>(army);
        closest.sort(Comparator.comparingDouble(a -> WaveUtils.dist(le, a)));
        closest = closest.subList(0, Math.min(8, closest.size()));
        for (LivingEntity ally : closest) {
            cx += ally.getX();
            cz += ally.getZ();
        }
        cx /= closest.size();
        cz /= closest.size();

        // "behind" is away from the closest player unit, or the closest player building
        double fx, fz;
        LivingEntity foe = WaveDirector.nearest(le, foes, 40);
        BuildingPlacement building = nearestPlayerBuilding(le);
        if (foe != null) {
            fx = foe.getX();
            fz = foe.getZ();
        } else if (building != null) {
            fx = building.centrePos.getX();
            fz = building.centrePos.getZ();
        } else {
            return true;
        }
        double dx = cx - fx, dz = cz - fz;
        double length = Math.max(0.1, Math.sqrt(dx * dx + dz * dz));
        BlockPos spot = WaveUtils.ground(level, cx + dx / length * gap, cz + dz / length * gap);
        orderMove(hero, le, memory, spot, 5);
        return true;
    }

    private static BlockPos awayFrom(ServerLevel level, LivingEntity le, LivingEntity threat, double distance) {
        double dx = le.getX() - threat.getX(), dz = le.getZ() - threat.getZ();
        double length = Math.max(0.1, Math.sqrt(dx * dx + dz * dz));
        return WaveUtils.ground(level, le.getX() + dx / length * distance, le.getZ() + dz / length * distance);
    }

    private static void orderMove(HeroUnit hero, LivingEntity le, Memory memory, BlockPos spot, double tolerance) {
        double tol = tolerance * tolerance;
        if (le.getOnPos().distSqr(spot) < tol)
            return;
        if (memory.lastOrder != null && memory.lastOrder.distSqr(spot) < tol && memory.ticksSinceOrder < 60)
            return;
        memory.lastOrder = spot;
        memory.ticksSinceOrder = 0;
        move((Unit) hero, spot);
    }

    private static void move(Unit unit, BlockPos spot) {
        UnitServerEvents.addActionItem(unit.getOwnerName(), UnitAction.MOVE, -1,
                new int[]{((LivingEntity) unit).getId()}, spot, new BlockPos(0, 0, 0));
    }

    private static void resumeAttack(HeroUnit hero) {
        for (WaveEnemy enemy : new ArrayList<>(SurvivalServerEvents.getCurrentEnemies())) {
            if (enemy.unit == hero) {
                enemy.startingCommand();
                return;
            }
        }
    }

    // ------------------------------------------------------------------ helpers

    private static void cast(ServerLevel level, HeroUnit hero, HeroAbility ability, BlockPos target) {
        Unit.fullResetBehaviours((Unit) hero);
        ability.use(level, (Unit) hero, target);
        remember(hero, ability);
    }

    private static void cast(ServerLevel level, HeroUnit hero, HeroAbility ability, LivingEntity target) {
        Unit.fullResetBehaviours((Unit) hero);
        ability.use(level, (Unit) hero, target);
        remember(hero, ability);
    }

    private static void remember(HeroUnit hero, HeroAbility ability) {
        Memory memory = memories.get(((LivingEntity) hero).getId());
        memory.wasCasting = true;
        memory.pending = ability;
        memory.pendingTicks = ability instanceof PocketGolems ? 70 : ability.usesCharges() ? 40 : 80;
    }

    private static boolean isCasting(HeroUnit hero) {
        if (((Unit) hero).isChanneling())
            return true;
        if (hero instanceof WretchedWraithUnit wraith && (wraith.isBlizzardInProgress() || wraith.isFrostBlinkInProgress()))
            return true;
        if (hero instanceof GolemSmithUnit smith && smith.isBuildingGolem())
            return true;
        for (HeroAbility ability : hero.getHeroAbilities())
            if (ability.isCasting((Unit) hero))
                return true;
        return false;
    }

    private static boolean offCooldown(HeroUnit hero, HeroAbility ability) {
        return ability != null && ability.getRank(hero) > 0 && ability.isOffCooldown((Unit) hero);
    }

    private static boolean ready(HeroUnit hero, HeroAbility ability) {
        return offCooldown(hero, ability) && ability.getManaCost((Unit) hero) <= hero.getMana();
    }

    private static boolean isMilitary(LivingEntity le) {
        return le instanceof AttackerUnit && !(le instanceof WorkerUnit);
    }

    private static boolean hasTarget(LivingEntity le) {
        return ((Unit) le).getTargetGoal() != null && ((Unit) le).getTargetGoal().getTarget() != null;
    }

    private static List<LivingEntity> army(LivingEntity hero, List<LivingEntity> enemies) {
        return enemies.stream().filter(e -> !(e instanceof HeroUnit) && WaveUtils.dist(hero, e) <= 80).toList();
    }

    private static LivingEntity nearestHero(LivingEntity from, List<LivingEntity> foes, double range) {
        return WaveDirector.nearest(from, foes.stream().filter(f -> f instanceof HeroUnit).toList(), range);
    }

    private static LivingEntity toughest(LivingEntity from, List<LivingEntity> foes, double range, float minHealth) {
        LivingEntity best = null;
        for (LivingEntity foe : foes)
            if (WaveUtils.dist(from, foe) <= range && foe.getMaxHealth() >= minHealth &&
                    (best == null || foe.getMaxHealth() > best.getMaxHealth()))
                best = foe;
        return best;
    }

    private static BuildingPlacement nearestPlayerBuilding(LivingEntity from) {
        BuildingPlacement best = null;
        double bestDist = Double.MAX_VALUE;
        for (BuildingPlacement b : BuildingServerEvents.getBuildings()) {
            if (b.ownerName.isBlank() || WaveDirector.ENEMY.equals(b.ownerName) || b.getBuilding().invulnerable)
                continue;
            double d = b.centrePos.distSqr(from.getOnPos());
            if (d < bestDist) {
                best = b;
                bestDist = d;
            }
        }
        return best;
    }

    private static void rememberDistances(LivingEntity le, List<LivingEntity> foes, Memory memory) {
        memory.foeDistances.clear();
        for (LivingEntity foe : foes) {
            double d = WaveUtils.dist(le, foe);
            if (d < 16)
                memory.foeDistances.put(foe.getId(), d);
        }
    }
}
