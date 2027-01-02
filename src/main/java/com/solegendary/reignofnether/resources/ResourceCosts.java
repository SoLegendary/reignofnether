package com.solegendary.reignofnether.resources;

import com.solegendary.reignofnether.ReignOfNether;
import com.solegendary.reignofnether.config.ReignOfNetherCommonConfigs;
import net.minecraft.util.FormattedCharSequence;

import static com.solegendary.reignofnether.util.MiscUtil.fcsIcons;

// defined here because we need to be able to access in both
// static (for ProductionItems) and nonstatic (for getCurrentPopulation) contexts
// and we can't declare static getters in the Unit interface
public class ResourceCosts {
    private static final String ID = ReignOfNether.MOD_ID;

    public static final ResourceCost ZOMBIE_VILLAGER = new ResourceCost(ID, "ZOMBIE_VILLAGER");
    public static final ResourceCost BAT = new ResourceCost(ID, "BAT");
    public static final ResourceCost CREEPER = new ResourceCost(ID, "CREEPER");
    public static final ResourceCost ZOMBIE = new ResourceCost(ID, "ZOMBIE");
    public static final ResourceCost SKELETON = new ResourceCost(ID, "SKELETON");
    public static final ResourceCost STRAY = new ResourceCost(ID, "STRAY");
    public static final ResourceCost BOGGED = new ResourceCost(ID, "BOGGED");
    public static final ResourceCost SKELETON_VANGUARD = new ResourceCost(ID, "SKELETON_VANGUARD");
    public static final ResourceCost HUSK = new ResourceCost(ID, "HUSK");
    public static final ResourceCost DROWNED = new ResourceCost(ID, "DROWNED");
    public static final ResourceCost SPIDER = new ResourceCost(ID, "SPIDER");
    public static final ResourceCost POISON_SPIDER = new ResourceCost(ID, "POISON_SPIDER");
    public static final ResourceCost WRAITH = new ResourceCost(ID, "WRAITH");
    public static final ResourceCost SLIME = new ResourceCost(ID, "SLIME");
    public static final ResourceCost WARDEN = new ResourceCost(ID, "WARDEN");
    public static final ResourceCost ZOMBIE_PIGLIN = new ResourceCost(ID, "ZOMBIE_PIGLIN");
    public static final ResourceCost ZOGLIN = new ResourceCost(ID, "ZOGLIN");
    public static final ResourceCost VILLAGER = new ResourceCost(ID, "VILLAGER");
    public static final ResourceCost SCOUT_DOG = new ResourceCost(ID, "SCOUT_DOG");
    public static final ResourceCost SCOUT_CAT = new ResourceCost(ID, "SCOUT_CAT");
    public static final ResourceCost MILITIA = new ResourceCost(ID, "MILITIA");
    public static final ResourceCost IRON_GOLEM = new ResourceCost(ID, "IRON_GOLEM");
    public static final ResourceCost GOLEM_SMITH = new ResourceCost(ID, "GOLEM_SMITH");
    public static final ResourceCost COBBLE_GOLEM = new ResourceCost(ID, "COBBLE_GOLEM");
    public static final ResourceCost PLANK_GOLEM = new ResourceCost(ID, "PLANK_GOLEM");
    public static final ResourceCost COBBLE_COLOSSUS = new ResourceCost(ID, "COBBLE_COLOSSUS");
    public static final ResourceCost PILLAGER = new ResourceCost(ID, "PILLAGER");
    public static final ResourceCost WINDCALLER = new ResourceCost(ID, "WINDCALLER");
    public static final ResourceCost VINDICATOR = new ResourceCost(ID, "VINDICATOR");
    public static final ResourceCost WITCH = new ResourceCost(ID, "WITCH");
    public static final ResourceCost EVOKER = new ResourceCost(ID, "EVOKER");
    public static final ResourceCost RAVAGER = new ResourceCost(ID, "RAVAGER");
    public static final ResourceCost GRUNT = new ResourceCost(ID, "GRUNT");
    public static final ResourceCost STRIDER = new ResourceCost(ID, "STRIDER");
    public static final ResourceCost BABY_HOGLIN = new ResourceCost(ID, "BABY_HOGLIN");
    public static final ResourceCost BRUTE = new ResourceCost(ID, "BRUTE");
    public static final ResourceCost HEADHUNTER = new ResourceCost(ID, "HEADHUNTER");
    public static final ResourceCost MARAUDER = new ResourceCost(ID, "MARAUDER");
    public static final ResourceCost HOGLIN = new ResourceCost(ID, "HOGLIN");
    public static final ResourceCost BLAZE = new ResourceCost(ID, "BLAZE");
    public static final ResourceCost WITHER_SKELETON = new ResourceCost(ID, "WITHER_SKELETON");
    public static final ResourceCost WITHERBORN = new ResourceCost(ID, "WITHERBORN");
    public static final ResourceCost GHAST = new ResourceCost(ID, "GHAST");
    public static final ResourceCost MAGMA_CUBE = new ResourceCost(ID, "MAGMA_CUBE");

    public static final ResourceCost NECROMANCER = new ResourceCost(ID, "NECROMANCER");
    public static final ResourceCost ROYAL_GUARD = new ResourceCost(ID, "ROYAL_GUARD");
    public static final ResourceCost PIGLIN_MERCHANT = new ResourceCost(ID, "PIGLIN_MERCHANT");
    public static final ResourceCost WRETCHED_WRAITH = new ResourceCost(ID, "WRETCHED_WRAITH");
    public static final ResourceCost SCULK_GROVETENDER = new ResourceCost(ID, "SCULK_GROVETENDER");
    public static final ResourceCost ENCHANTER = new ResourceCost(ID, "ENCHANTER");
    public static final ResourceCost WILDFIRE = new ResourceCost(ID, "WILDFIRE");
    public static final ResourceCost HERO_BASE_REVIVE_COST = new ResourceCost(ID, "HERO_BASE_REVIVE_COST");
    public static final ResourceCost HERO_EXTRA_REVIVE_COST_PER_LEVEL = new ResourceCost(ID, "HERO_REVIVE_COST_PER_LEVEL");

    public static final ResourceCost ENDERMAN = new ResourceCost(ID, "ENDERMAN");
    public static final ResourceCost POLAR_BEAR = new ResourceCost(ID, "POLAR_BEAR");
    public static final ResourceCost GRIZZLY_BEAR = new ResourceCost(ID, "GRIZZLY_BEAR");
    public static final ResourceCost PANDA = new ResourceCost(ID, "PANDA");
    public static final ResourceCost WOLF = new ResourceCost(ID, "WOLF");
    public static final ResourceCost LLAMA = new ResourceCost(ID, "LLAMA");
    public static final ResourceCost BEE = new ResourceCost(ID, "BEE");
    public static final ResourceCost KILLER_RABBIT = new ResourceCost(ID, "KILLER_RABBIT");
    public static final ResourceCost SILVERFISH = new ResourceCost(ID, "SILVERFISH");

    //BUILDINGS
    public static final ResourceCost BEACON = new ResourceCost(ID, "BEACON");

    public static final ResourceCost STOCKPILE = new ResourceCost(ID, "STOCKPILE");
    public static final ResourceCost OAK_BRIDGE = new ResourceCost(ID, "OAK_BRIDGE");
    public static final ResourceCost SPRUCE_BRIDGE = new ResourceCost(ID, "SPRUCE_BRIDGE");
    public static final ResourceCost BLACKSTONE_BRIDGE = new ResourceCost(ID, "BLACKSTONE_BRIDGE");
    //Monster
    public static final ResourceCost MAUSOLEUM = new ResourceCost(ID, "MAUSOLEUM");
    public static final ResourceCost HAUNTED_HOUSE = new ResourceCost(ID, "HAUNTED_HOUSE");
    public static final ResourceCost PUMPKIN_FARM = new ResourceCost(ID, "PUMPKIN_FARM");
    public static final ResourceCost SCULK_CATALYST = new ResourceCost(ID, "SKULK_CATALYST");
    public static final ResourceCost GRAVEYARD = new ResourceCost(ID, "GRAVEYARD");
    public static final ResourceCost SPIDER_LAIR = new ResourceCost(ID, "SPIDER_LAIR");
    public static final ResourceCost DUNGEON = new ResourceCost(ID, "DUNGEON");
    public static final ResourceCost LABORATORY = new ResourceCost(ID, "LABORATORY");
    public static final ResourceCost DARK_WATCHTOWER = new ResourceCost(ID, "DARK_WATCHTOWER");
    public static final ResourceCost SLIME_PIT = new ResourceCost(ID, "SLIME_PIT");
    public static final ResourceCost STRONGHOLD = new ResourceCost(ID, "STRONGHOLD");
    public static final ResourceCost ALTAR_OF_DARKNESS = new ResourceCost(ID, "ALTAR_OF_DARKNESS");
    public static final ResourceCost MONSTER_MARKET = new ResourceCost(ID, "MONSTER_MARKET");
    //VillagersFaction
    public static final ResourceCost TOWN_CENTRE = new ResourceCost(ID, "TOWN_CENTRE");
    public static final ResourceCost VILLAGER_HOUSE = new ResourceCost(ID, "VILLAGER_HOUSE");
    public static final ResourceCost WHEAT_FARM = new ResourceCost(ID, "WHEAT_FARM");
    public static final ResourceCost BARRACKS = new ResourceCost(ID, "BARRACKS");
    public static final ResourceCost BLACKSMITH = new ResourceCost(ID, "BLACKSMITH");
    public static final ResourceCost WITCH_HUT = new ResourceCost(ID, "WITCH_HUT");
    public static final ResourceCost ARCANE_TOWER = new ResourceCost(ID, "ARCANE_TOWER");
    public static final ResourceCost LIBRARY = new ResourceCost(ID, "LIBRARY");
    public static final ResourceCost WATCHTOWER = new ResourceCost(ID, "WATCHTOWER");
    public static final ResourceCost CASTLE = new ResourceCost(ID, "CASTLE");
    public static final ResourceCost IRON_GOLEM_BUILDING = new ResourceCost(ID, "IRON_GOLEM_BUILDING");
    public static final ResourceCost COBBLE_COLOSSUS_BUILDING = new ResourceCost(ID, "COBBLE_COLOSSUS_BUILDING");
    public static final ResourceCost SHRINE_OF_PROSPERITY = new ResourceCost(ID, "SHRINE_OF_PROSPERITY");
    public static final ResourceCost VILLAGER_MARKET = new ResourceCost(ID, "VILLAGER_MARKET");
    //Piglins
    public static final ResourceCost CENTRAL_PORTAL = new ResourceCost(ID, "CENTRAL_PORTAL");
    public static final ResourceCost BASIC_PORTAL = new ResourceCost(ID, "BASIC_PORTAL");
    public static final ResourceCost CIVILIAN_PORTAL = new ResourceCost(ID, "CIVILIAN_PORTAL");
    public static final ResourceCost POCKET_PORTAL = new ResourceCost(ID, "POCKET_PORTAL");
    public static final ResourceCost NETHERWART_FARM = new ResourceCost(ID, "NETHERWART_FARM");
    public static final ResourceCost BASTION = new ResourceCost(ID, "BASTION");
    public static final ResourceCost HOGLIN_STABLES = new ResourceCost(ID, "HOGLIN_STABLES");
    public static final ResourceCost FLAME_SANCTUARY = new ResourceCost(ID, "FLAME_SANCTUARY");
    public static final ResourceCost BLAZING_WATCHTOWER = new ResourceCost(ID, "BLAZING_WATCHTOWER");
    public static final ResourceCost BASALT_SPRINGS = new ResourceCost(ID, "BASALT_SPRINGS");
    public static final ResourceCost WITHER_SHRINE = new ResourceCost(ID, "WITHER_SHRINE");
    public static final ResourceCost FORTRESS = new ResourceCost(ID, "FORTRESS");
    public static final ResourceCost INFERNAL_PORTAL = new ResourceCost(ID, "INFERNAL_PORTAL");
    public static final ResourceCost PIGLIN_MARKET = new ResourceCost(ID, "PIGLIN_MARKET");

    // RESEARCH

    public static final ResourceCost RESEARCH_SUPERIOR_BLACKSMITH = new ResourceCost(ID, "RESEARCH_SUPERIOR_BLACKSMITH");
    public static final ResourceCost RESEARCH_GOLEM_SMITHING = new ResourceCost(ID, "RESEARCH_GOLEM_SMITHING");
    public static final ResourceCost RESEARCH_MILITIA_BOWS = new ResourceCost(ID, "RESEARCH_MILITIA_BOWS");
    public static final ResourceCost RESEARCH_LAB_LIGHTNING_ROD = new ResourceCost(ID, "RESEARCH_LAB_LIGHTNING_ROD");
    public static final ResourceCost RESEARCH_RESOURCE_CAPACITY = new ResourceCost(ID, "RESEARCH_RESOURCE_CAPACITY");
    public static final ResourceCost RESEARCH_ITEM_BACKPACKS = new ResourceCost(ID, "RESEARCH_ITEM_BACKPACK");
    public static final ResourceCost RESEARCH_SPIDER_JOCKEYS = new ResourceCost(ID, "RESEARCH_SPIDER_JOCKEYS");
    public static final ResourceCost RESEARCH_SPIDER_WEBS = new ResourceCost(ID, "RESEARCH_SPIDER_WEBS");
    public static final ResourceCost RESEARCH_POISON_SPIDERS = new ResourceCost(ID, "RESEARCH_POISON_SPIDERS");
    public static final ResourceCost RESEARCH_HUSKS = new ResourceCost(ID, "RESEARCH_HUSKS");
    public static final ResourceCost RESEARCH_DROWNED = new ResourceCost(ID, "RESEARCH_DROWNED");
    public static final ResourceCost RESEARCH_STRAYS = new ResourceCost(ID, "RESEARCH_STRAYS");
    public static final ResourceCost RESEARCH_BOGGED = new ResourceCost(ID, "RESEARCH_BOGGED");
    public static final ResourceCost RESEARCH_OVERFLOWING_GRAVEYARD = new ResourceCost(ID, "RESEARCH_OVERFLOWING_GRAVEYARD");
    public static final ResourceCost RESEARCH_MASS_BURIALS = new ResourceCost(ID, "RESEARCH_MASS_BURIALS");
    public static final ResourceCost RESEARCH_POSSESSION = new ResourceCost(ID, "RESEARCH_POSSESSION");
    public static final ResourceCost RESEARCH_SLIME_CONVERSION = new ResourceCost(ID, "RESEARCH_SLIME_CONVERSION");
    public static final ResourceCost RESEARCH_LINGERING_POTIONS = new ResourceCost(ID, "RESEARCH_LINGERING_POTIONS");
    public static final ResourceCost RESEARCH_HEALING_POTIONS = new ResourceCost(ID, "RESEARCH_HEALING_POTIONS");
    public static final ResourceCost RESEARCH_WATER_POTIONS = new ResourceCost(ID, "RESEARCH_WATER_POTIONS");
    public static final ResourceCost RESEARCH_EVOKER_VEXES = new ResourceCost(ID, "RESEARCH_EVOKER_VEXES");
    public static final ResourceCost RESEARCH_CASTLE_FLAG = new ResourceCost(ID, "RESEARCH_CASTLE_FLAG");
    public static final ResourceCost RESEARCH_GRAND_LIBRARY = new ResourceCost(ID, "RESEARCH_GRAND_LIBRARY");
    public static final ResourceCost RESEARCH_SILVERFISH = new ResourceCost(ID, "RESEARCH_SILVERFISH");
    public static final ResourceCost RESEARCH_SCULK_AMPLIFIERS = new ResourceCost(ID, "RESEARCH_SCULK_AMPLIFIERS");
    public static final ResourceCost RESEARCH_RAVAGER_ARTILLERY = new ResourceCost(ID, "RESEARCH_RAVAGER_ARTILLERY");
    public static final ResourceCost RESEARCH_BRUTE_SHIELDS = new ResourceCost(ID, "RESEARCH_BRUTE_SHIELDS");
    public static final ResourceCost RESEARCH_HOGLIN_CAVALRY = new ResourceCost(ID, "RESEARCH_HOGLIN_CAVALRY");
    public static final ResourceCost RESEARCH_HEAVY_TRIDENTS = new ResourceCost(ID, "RESEARCH_HEAVY_TRIDENTS");
    public static final ResourceCost RESEARCH_GREEDY_TRIDENTS = new ResourceCost(ID, "RESEARCH_GREEDY_TRIDENTS");
    public static final ResourceCost RESEARCH_HEAVY_FLAILS = new ResourceCost(ID, "RESEARCH_HEAVY_FLAILS");
    public static final ResourceCost RESEARCH_BLAZE_FIRE_WALL = new ResourceCost(ID, "RESEARCH_BLAZE_FIRE_WALL");
    public static final ResourceCost RESEARCH_FIRE_RESISTANCE = new ResourceCost(ID, "RESEARCH_FIRE_RESISTANCE");
    public static final ResourceCost RESEARCH_WITHER_CLOUDS = new ResourceCost(ID, "RESEARCH_WITHER_CLOUDS");
    public static final ResourceCost RESEARCH_BLOODLUST = new ResourceCost(ID, "RESEARCH_BLOODLUST");
    public static final ResourceCost RESEARCH_ADVANCED_PORTALS = new ResourceCost(ID, "RESEARCH_ADVANCED_PORTALS");
    public static final ResourceCost RESEARCH_CIVILIAN_PORTAL = new ResourceCost(ID, "RESEARCH_CIVILIAN_PORTAL");
    public static final ResourceCost RESEARCH_MILITARY_PORTAL = new ResourceCost(ID, "RESEARCH_MILITARY_PORTAL");
    public static final ResourceCost RESEARCH_TRANSPORT_PORTAL = new ResourceCost(ID, "RESEARCH_TRANSPORT_PORTAL");
    public static final ResourceCost RESEARCH_CUBE_MAGMA = new ResourceCost(ID, "RESEARCH_CUBE_MAGMA");
    public static final ResourceCost RESEARCH_SOUL_FIREBALLS = new ResourceCost(ID, "RESEARCH_SOUL_FIREBALLS");
    public static final ResourceCost RESEARCH_SEARING_SKIES = new ResourceCost(ID, "RESEARCH_SEARING_SKIES");
    public static final ResourceCost RESEARCH_BEACON_LEVEL1 = new ResourceCost(ID, "RESEARCH_BEACON_LEVEL1");
    public static final ResourceCost RESEARCH_BEACON_LEVEL2 = new ResourceCost(ID, "RESEARCH_BEACON_LEVEL2");
    public static final ResourceCost RESEARCH_BEACON_LEVEL3 = new ResourceCost(ID, "RESEARCH_BEACON_LEVEL3");
    public static final ResourceCost RESEARCH_BEACON_LEVEL4 = new ResourceCost(ID, "RESEARCH_BEACON_LEVEL4");
    public static final ResourceCost RESEARCH_BEACON_LEVEL5 = new ResourceCost(ID, "RESEARCH_BEACON_LEVEL5");
    public static final ResourceCost RESEARCH_UPGRADE_MARKET = new ResourceCost(ID, "RESEARCH_UPGRADE_MARKET");

    // ABILITIES

    public static final ResourceCost ENCHANT_MAIMING = new ResourceCost(ID, "ENCHANT_MAIMING");
    public static final ResourceCost ENCHANT_QUICK_CHARGE = new ResourceCost(ID, "ENCHANT_QUICK_CHARGE");
    public static final ResourceCost ENCHANT_SHARPNESS = new ResourceCost(ID, "ENCHANT_SHARPNESS");
    public static final ResourceCost ENCHANT_MULTISHOT = new ResourceCost(ID, "ENCHANT_MULTISHOT");
    public static final ResourceCost ENCHANT_VIGOR = new ResourceCost(ID, "ENCHANT_VIGOR");
    public static final ResourceCost ENCHANT_GUST = new ResourceCost(ID, "ENCHANT_GUST");
    public static final ResourceCost EQUIP_LEATHER_ARMOR = new ResourceCost(ID, "EQUIP_LEATHER_ARMOR");
    public static final ResourceCost EQUIP_CHAINMAIL_ARMOR = new ResourceCost(ID, "EQUIP_CHAINMAIL_ARMOR");

    // Research (previously unused, now configurable)
    public static final ResourceCost RESEARCH_VINDICATOR_AXES = new ResourceCost(ID, "RESEARCH_VINDICATOR_AXES");
    public static final ResourceCost RESEARCH_PILLAGER_CROSSBOWS = new ResourceCost(ID, "RESEARCH_PILLAGER_CROSSBOWS");

    public static FormattedCharSequence getFormattedCost(ResourceCost resCost) {
        String str = "";
        if (resCost.food > 0)
            str += "\uE000  " + resCost.food + "     ";
        if (resCost.wood > 0)
            str += "\uE001  " + resCost.wood + "     ";
        if (resCost.ore > 0)
            str += "\uE002  " + resCost.ore + "     ";
        if (resCost.emerald > 0)
            str += "\uE010  " + resCost.emerald + "     ";

        if (str.isEmpty())
            str += "\uE000  0     ";
        str = str.trim();
        return fcsIcons(str);
    }
    public static FormattedCharSequence getFormattedPopAndTime(ResourceCost resCost) {
        return fcsIcons("\uE003  " + resCost.population + "     \uE004  " + resCost.ticks/ResourceCost.TICKS_PER_SECOND + "s");
    }
    public static FormattedCharSequence getFormattedPop(ResourceCost resCost) {
        return fcsIcons("\uE003  " + resCost.population);
    }
    public static FormattedCharSequence getFormattedTime(ResourceCost resCost) {
        return fcsIcons("\uE004  " + resCost.ticks/ResourceCost.TICKS_PER_SECOND + "s");
    }

    public static final int REPLANT_WOOD_COST = 1;
    public static final int REDUCED_REPLANT_WOOD_COST = 0;
    public static final int DEFAULT_MAX_POPULATION = 200;
    /*
        Unit costs are defined here during CommonSetup
        Do not read values and initialize from config earlier, else will result in IllegalStateException !!!
     */
    public static void deferredLoadResourceCosts() {

        // ******************* UNITS ******************* //
        // Monsters
        CREEPER.bakeValues(ReignOfNetherCommonConfigs.UnitCosts.CREEPER);
        ZOMBIE.bakeValues(ReignOfNetherCommonConfigs.UnitCosts.ZOMBIE);
        ZOMBIE_VILLAGER.bakeValues(ReignOfNetherCommonConfigs.UnitCosts.ZOMBIE_VILLAGER);
        BAT.bakeValues(ReignOfNetherCommonConfigs.UnitCosts.BAT);
        SKELETON.bakeValues(ReignOfNetherCommonConfigs.UnitCosts.SKELETON);
        STRAY.bakeValues(ReignOfNetherCommonConfigs.UnitCosts.STRAY);
        BOGGED.bakeValues(ReignOfNetherCommonConfigs.UnitCosts.BOGGED);
        SKELETON_VANGUARD.bakeValues(ReignOfNetherCommonConfigs.UnitCosts.SKELETON_VANGUARD);
        HUSK.bakeValues(ReignOfNetherCommonConfigs.UnitCosts.HUSK);
        DROWNED.bakeValues(ReignOfNetherCommonConfigs.UnitCosts.DROWNED);
        SPIDER.bakeValues(ReignOfNetherCommonConfigs.UnitCosts.SPIDER);
        POISON_SPIDER.bakeValues(ReignOfNetherCommonConfigs.UnitCosts.POISON_SPIDER);
        WRAITH.bakeValues(ReignOfNetherCommonConfigs.UnitCosts.WRAITH);
        SLIME.bakeValues(ReignOfNetherCommonConfigs.UnitCosts.SLIME);
        WARDEN.bakeValues(ReignOfNetherCommonConfigs.UnitCosts.WARDEN);
        NECROMANCER.bakeValues(ReignOfNetherCommonConfigs.UnitCosts.NECROMANCER);
        WRETCHED_WRAITH.bakeValues(ReignOfNetherCommonConfigs.UnitCosts.WRETCHED_WRAITH);
        SCULK_GROVETENDER.bakeValues(ReignOfNetherCommonConfigs.UnitCosts.SCULK_GROVETENDER);
        ZOMBIE_PIGLIN.bakeValues(ReignOfNetherCommonConfigs.UnitCosts.ZOMBIE_PIGLIN);
        ZOGLIN.bakeValues(ReignOfNetherCommonConfigs.UnitCosts.ZOGLIN);
        // VillagersFaction
        VILLAGER.bakeValues(ReignOfNetherCommonConfigs.UnitCosts.VILLAGER);
        SCOUT_DOG.bakeValues(ReignOfNetherCommonConfigs.UnitCosts.SCOUT_DOG);
        SCOUT_CAT.bakeValues(ReignOfNetherCommonConfigs.UnitCosts.SCOUT_CAT);
        MILITIA.bakeValues(ReignOfNetherCommonConfigs.UnitCosts.MILITIA);
        PLANK_GOLEM.bakeValues(ReignOfNetherCommonConfigs.UnitCosts.PLANK_GOLEM);
        COBBLE_GOLEM.bakeValues(ReignOfNetherCommonConfigs.UnitCosts.COBBLE_GOLEM);
        COBBLE_COLOSSUS.bakeValues(ReignOfNetherCommonConfigs.UnitCosts.COBBLE_COLOSSUS);
        IRON_GOLEM.bakeValues(ReignOfNetherCommonConfigs.UnitCosts.IRON_GOLEM);
        PILLAGER.bakeValues(ReignOfNetherCommonConfigs.UnitCosts.PILLAGER);
        WINDCALLER.bakeValues(ReignOfNetherCommonConfigs.UnitCosts.WINDCALLER);
        VINDICATOR.bakeValues(ReignOfNetherCommonConfigs.UnitCosts.VINDICATOR);
        WITCH.bakeValues(ReignOfNetherCommonConfigs.UnitCosts.WITCH);
        EVOKER.bakeValues(ReignOfNetherCommonConfigs.UnitCosts.EVOKER);
        RAVAGER.bakeValues(ReignOfNetherCommonConfigs.UnitCosts.RAVAGER);
        ROYAL_GUARD.bakeValues(ReignOfNetherCommonConfigs.UnitCosts.ROYAL_GUARD);
        ENCHANTER.bakeValues(ReignOfNetherCommonConfigs.UnitCosts.ENCHANTER);
        GOLEM_SMITH.bakeValues(ReignOfNetherCommonConfigs.UnitCosts.GOLEM_SMITH);
        // Piglins
        GRUNT.bakeValues(ReignOfNetherCommonConfigs.UnitCosts.GRUNT);
        STRIDER.bakeValues(ReignOfNetherCommonConfigs.UnitCosts.STRIDER);
        BABY_HOGLIN.bakeValues(ReignOfNetherCommonConfigs.UnitCosts.BABY_HOGLIN);
        BRUTE.bakeValues(ReignOfNetherCommonConfigs.UnitCosts.BRUTE);
        HEADHUNTER.bakeValues(ReignOfNetherCommonConfigs.UnitCosts.HEADHUNTER);
        MARAUDER.bakeValues(ReignOfNetherCommonConfigs.UnitCosts.MARAUDER);
        HOGLIN.bakeValues(ReignOfNetherCommonConfigs.UnitCosts.HOGLIN);
        BLAZE.bakeValues(ReignOfNetherCommonConfigs.UnitCosts.BLAZE);
        WITHER_SKELETON.bakeValues(ReignOfNetherCommonConfigs.UnitCosts.WITHER_SKELETON);
        WITHERBORN.bakeValues(ReignOfNetherCommonConfigs.UnitCosts.WITHERBORN);
        GHAST.bakeValues(ReignOfNetherCommonConfigs.UnitCosts.GHAST);
        MAGMA_CUBE.bakeValues(ReignOfNetherCommonConfigs.UnitCosts.MAGMA_CUBE);
        PIGLIN_MERCHANT.bakeValues(ReignOfNetherCommonConfigs.UnitCosts.PIGLIN_MERCHANT);
        WILDFIRE.bakeValues(ReignOfNetherCommonConfigs.UnitCosts.WILDFIRE);

        ENDERMAN.bakeValues(ReignOfNetherCommonConfigs.UnitCosts.ENDERMAN);
        POLAR_BEAR.bakeValues(ReignOfNetherCommonConfigs.UnitCosts.POLAR_BEAR);
        GRIZZLY_BEAR.bakeValues(ReignOfNetherCommonConfigs.UnitCosts.GRIZZLY_BEAR);
        PANDA.bakeValues(ReignOfNetherCommonConfigs.UnitCosts.PANDA);
        WOLF.bakeValues(ReignOfNetherCommonConfigs.UnitCosts.WOLF);
        LLAMA.bakeValues(ReignOfNetherCommonConfigs.UnitCosts.LLAMA);
        BEE.bakeValues(ReignOfNetherCommonConfigs.UnitCosts.BEE);
        KILLER_RABBIT.bakeValues(ReignOfNetherCommonConfigs.UnitCosts.KILLER_RABBIT);
        SILVERFISH.bakeValues(ReignOfNetherCommonConfigs.UnitCosts.SILVERFISH);

        HERO_BASE_REVIVE_COST.bakeValues(ReignOfNetherCommonConfigs.UnitCosts.HERO_BASE_REVIVE_COST);
        HERO_EXTRA_REVIVE_COST_PER_LEVEL.bakeValues(ReignOfNetherCommonConfigs.UnitCosts.HERO_EXTRA_REVIVE_COST_PER_LEVEL);

        // ******************* BUILDINGS ******************* //
        BEACON.bakeValues(ReignOfNetherCommonConfigs.BuildingCosts.BEACON);

        STOCKPILE.bakeValues(ReignOfNetherCommonConfigs.BuildingCosts.STOCKPILE);
        OAK_BRIDGE.bakeValues(ReignOfNetherCommonConfigs.BuildingCosts.OAK_BRIDGE);
        SPRUCE_BRIDGE.bakeValues(ReignOfNetherCommonConfigs.BuildingCosts.SPRUCE_BRIDGE);
        BLACKSTONE_BRIDGE.bakeValues(ReignOfNetherCommonConfigs.BuildingCosts.BLACKSTONE_BRIDGE);
        // Monsters
        MAUSOLEUM.bakeValues(ReignOfNetherCommonConfigs.BuildingCosts.MAUSOLEUM);
        HAUNTED_HOUSE.bakeValues(ReignOfNetherCommonConfigs.BuildingCosts.HAUNTED_HOUSE);
        PUMPKIN_FARM.bakeValues(ReignOfNetherCommonConfigs.BuildingCosts.PUMPKIN_FARM);
        SCULK_CATALYST.bakeValues(ReignOfNetherCommonConfigs.BuildingCosts.SCULK_CATALYST);
        GRAVEYARD.bakeValues(ReignOfNetherCommonConfigs.BuildingCosts.GRAVEYARD);
        SPIDER_LAIR.bakeValues(ReignOfNetherCommonConfigs.BuildingCosts.SPIDER_LAIR);
        DUNGEON.bakeValues(ReignOfNetherCommonConfigs.BuildingCosts.DUNGEON);
        LABORATORY.bakeValues(ReignOfNetherCommonConfigs.BuildingCosts.LABORATORY);
        DARK_WATCHTOWER.bakeValues(ReignOfNetherCommonConfigs.BuildingCosts.DARK_WATCHTOWER);
        SLIME_PIT.bakeValues(ReignOfNetherCommonConfigs.BuildingCosts.SLIME_PIT);
        STRONGHOLD.bakeValues(ReignOfNetherCommonConfigs.BuildingCosts.STRONGHOLD);
        ALTAR_OF_DARKNESS.bakeValues(ReignOfNetherCommonConfigs.BuildingCosts.ALTAR_OF_DARKNESS);
        MONSTER_MARKET.bakeValues(ReignOfNetherCommonConfigs.BuildingCosts.MONSTER_MARKET);
        // VillagersFaction
        TOWN_CENTRE.bakeValues(ReignOfNetherCommonConfigs.BuildingCosts.TOWN_CENTRE);
        VILLAGER_HOUSE.bakeValues(ReignOfNetherCommonConfigs.BuildingCosts.VILLAGER_HOUSE);
        WHEAT_FARM.bakeValues(ReignOfNetherCommonConfigs.BuildingCosts.WHEAT_FARM);
        BARRACKS.bakeValues(ReignOfNetherCommonConfigs.BuildingCosts.BARRACKS);
        BLACKSMITH.bakeValues(ReignOfNetherCommonConfigs.BuildingCosts.BLACKSMITH);
        WITCH_HUT.bakeValues(ReignOfNetherCommonConfigs.BuildingCosts.WITCH_HUT);
        ARCANE_TOWER.bakeValues(ReignOfNetherCommonConfigs.BuildingCosts.ARCANE_TOWER);
        LIBRARY.bakeValues(ReignOfNetherCommonConfigs.BuildingCosts.LIBRARY);
        WATCHTOWER.bakeValues(ReignOfNetherCommonConfigs.BuildingCosts.WATCHTOWER);
        CASTLE.bakeValues(ReignOfNetherCommonConfigs.BuildingCosts.CASTLE);
        IRON_GOLEM_BUILDING.bakeValues(ReignOfNetherCommonConfigs.BuildingCosts.IRON_GOLEM_BUILDING);
        COBBLE_COLOSSUS_BUILDING.bakeValues(ReignOfNetherCommonConfigs.BuildingCosts.COBBLE_COLOSSUS_BUILDING);
        SHRINE_OF_PROSPERITY.bakeValues(ReignOfNetherCommonConfigs.BuildingCosts.SHRINE_OF_PROSPERITY);
        VILLAGER_MARKET.bakeValues(ReignOfNetherCommonConfigs.BuildingCosts.VILLAGER_MARKET);
        // Piglins
        CENTRAL_PORTAL.bakeValues(ReignOfNetherCommonConfigs.BuildingCosts.CENTRAL_PORTAL);
        BASIC_PORTAL.bakeValues(ReignOfNetherCommonConfigs.BuildingCosts.BASIC_PORTAL);
        CIVILIAN_PORTAL.bakeValues(ReignOfNetherCommonConfigs.BuildingCosts.CIVILIAN_PORTAL);
        POCKET_PORTAL.bakeValues(ReignOfNetherCommonConfigs.BuildingCosts.POCKET_PORTAL);
        NETHERWART_FARM.bakeValues(ReignOfNetherCommonConfigs.BuildingCosts.NETHERWART_FARM);
        BASTION.bakeValues(ReignOfNetherCommonConfigs.BuildingCosts.BASTION);
        HOGLIN_STABLES.bakeValues(ReignOfNetherCommonConfigs.BuildingCosts.HOGLIN_STABLES);
        FLAME_SANCTUARY.bakeValues(ReignOfNetherCommonConfigs.BuildingCosts.FLAME_SANCTUARY);
        BLAZING_WATCHTOWER.bakeValues(ReignOfNetherCommonConfigs.BuildingCosts.BLAZING_WATCHTOWER);
        WITHER_SHRINE.bakeValues(ReignOfNetherCommonConfigs.BuildingCosts.WITHER_SHRINE);
        BASALT_SPRINGS.bakeValues(ReignOfNetherCommonConfigs.BuildingCosts.BASALT_SPRINGS);
        FORTRESS.bakeValues(ReignOfNetherCommonConfigs.BuildingCosts.FORTRESS);
        INFERNAL_PORTAL.bakeValues(ReignOfNetherCommonConfigs.BuildingCosts.INFERNAL_PORTAL);
        PIGLIN_MARKET.bakeValues(ReignOfNetherCommonConfigs.BuildingCosts.PIGLIN_MARKET);
        // ******************* RESEARCH ******************* //
        RESEARCH_GOLEM_SMITHING.bakeValues(ReignOfNetherCommonConfigs.ResearchCosts.RESEARCH_GOLEM_SMITHING);
        RESEARCH_SUPERIOR_BLACKSMITH.bakeValues(ReignOfNetherCommonConfigs.ResearchCosts.RESEARCH_SUPERIOR_BLACKSMITH);
        RESEARCH_MILITIA_BOWS.bakeValues(ReignOfNetherCommonConfigs.ResearchCosts.RESEARCH_MILITIA_BOWS);
        RESEARCH_LAB_LIGHTNING_ROD.bakeValues(ReignOfNetherCommonConfigs.ResearchCosts.RESEARCH_LAB_LIGHTNING_ROD);
        RESEARCH_RESOURCE_CAPACITY.bakeValues(ReignOfNetherCommonConfigs.ResearchCosts.RESEARCH_RESOURCE_CAPACITY);
        RESEARCH_ITEM_BACKPACKS.bakeValues(ReignOfNetherCommonConfigs.ResearchCosts.RESEARCH_ITEM_BACKPACK);
        RESEARCH_SPIDER_JOCKEYS.bakeValues(ReignOfNetherCommonConfigs.ResearchCosts.RESEARCH_SPIDER_JOCKEYS);
        RESEARCH_SPIDER_WEBS.bakeValues(ReignOfNetherCommonConfigs.ResearchCosts.RESEARCH_SPIDER_WEBS);
        RESEARCH_POISON_SPIDERS.bakeValues(ReignOfNetherCommonConfigs.ResearchCosts.RESEARCH_POISON_SPIDERS);
        RESEARCH_HUSKS.bakeValues(ReignOfNetherCommonConfigs.ResearchCosts.RESEARCH_HUSKS);
        RESEARCH_DROWNED.bakeValues(ReignOfNetherCommonConfigs.ResearchCosts.RESEARCH_DROWNED);
        RESEARCH_STRAYS.bakeValues(ReignOfNetherCommonConfigs.ResearchCosts.RESEARCH_STRAYS);
        RESEARCH_BOGGED.bakeValues(ReignOfNetherCommonConfigs.ResearchCosts.RESEARCH_BOGGED);
        RESEARCH_OVERFLOWING_GRAVEYARD.bakeValues(ReignOfNetherCommonConfigs.ResearchCosts.RESEARCH_OVERFLOWING_GRAVEYARD);
        RESEARCH_MASS_BURIALS.bakeValues(ReignOfNetherCommonConfigs.ResearchCosts.RESEARCH_MASS_BURIALS);
        RESEARCH_POSSESSION.bakeValues(ReignOfNetherCommonConfigs.ResearchCosts.RESEARCH_POSSESSION);
        RESEARCH_SLIME_CONVERSION.bakeValues(ReignOfNetherCommonConfigs.ResearchCosts.RESEARCH_SLIME_CONVERSION);
        RESEARCH_LINGERING_POTIONS.bakeValues(ReignOfNetherCommonConfigs.ResearchCosts.RESEARCH_LINGERING_POTIONS);
        RESEARCH_WATER_POTIONS.bakeValues(ReignOfNetherCommonConfigs.ResearchCosts.RESEARCH_WATER_POTIONS);
        RESEARCH_HEALING_POTIONS.bakeValues(ReignOfNetherCommonConfigs.ResearchCosts.RESEARCH_HEALING_POTIONS);
        RESEARCH_EVOKER_VEXES.bakeValues(ReignOfNetherCommonConfigs.ResearchCosts.RESEARCH_EVOKER_VEXES);
        RESEARCH_CASTLE_FLAG.bakeValues(ReignOfNetherCommonConfigs.ResearchCosts.RESEARCH_CASTLE_FLAG);
        RESEARCH_GRAND_LIBRARY.bakeValues(ReignOfNetherCommonConfigs.ResearchCosts.RESEARCH_GRAND_LIBRARY);
        RESEARCH_SILVERFISH.bakeValues(ReignOfNetherCommonConfigs.ResearchCosts.RESEARCH_SILVERFISH);
        RESEARCH_SCULK_AMPLIFIERS.bakeValues(ReignOfNetherCommonConfigs.ResearchCosts.RESEARCH_SCULK_AMPLIFIERS);
        RESEARCH_RAVAGER_ARTILLERY.bakeValues(ReignOfNetherCommonConfigs.ResearchCosts.RESEARCH_RAVAGER_ARTILLERY);
        RESEARCH_BRUTE_SHIELDS.bakeValues(ReignOfNetherCommonConfigs.ResearchCosts.RESEARCH_BRUTE_SHIELDS);
        RESEARCH_HOGLIN_CAVALRY.bakeValues(ReignOfNetherCommonConfigs.ResearchCosts.RESEARCH_HOGLIN_CAVALRY);
        RESEARCH_HEAVY_TRIDENTS.bakeValues(ReignOfNetherCommonConfigs.ResearchCosts.RESEARCH_HEAVY_TRIDENTS);
        RESEARCH_GREEDY_TRIDENTS.bakeValues(ReignOfNetherCommonConfigs.ResearchCosts.RESEARCH_GREEDY_TRIDENTS);
        RESEARCH_HEAVY_FLAILS.bakeValues(ReignOfNetherCommonConfigs.ResearchCosts.RESEARCH_HEAVY_FLAILS);
        RESEARCH_BLAZE_FIRE_WALL.bakeValues(ReignOfNetherCommonConfigs.ResearchCosts.RESEARCH_BLAZE_FIRE_WALL);
        RESEARCH_FIRE_RESISTANCE.bakeValues(ReignOfNetherCommonConfigs.ResearchCosts.RESEARCH_FIRE_RESISTANCE);
        RESEARCH_WITHER_CLOUDS.bakeValues(ReignOfNetherCommonConfigs.ResearchCosts.RESEARCH_WITHER_CLOUDS);
        RESEARCH_BLOODLUST.bakeValues(ReignOfNetherCommonConfigs.ResearchCosts.RESEARCH_BLOODLUST);
        RESEARCH_ADVANCED_PORTALS.bakeValues(ReignOfNetherCommonConfigs.ResearchCosts.RESEARCH_ADVANCED_PORTALS);
        RESEARCH_CIVILIAN_PORTAL.bakeValues(ReignOfNetherCommonConfigs.ResearchCosts.RESEARCH_CIVILIAN_PORTAL);
        RESEARCH_MILITARY_PORTAL.bakeValues(ReignOfNetherCommonConfigs.ResearchCosts.RESEARCH_MILITARY_PORTAL);
        RESEARCH_TRANSPORT_PORTAL.bakeValues(ReignOfNetherCommonConfigs.ResearchCosts.RESEARCH_TRANSPORT_PORTAL);
        RESEARCH_CUBE_MAGMA.bakeValues(ReignOfNetherCommonConfigs.ResearchCosts.RESEARCH_CUBE_MAGMA);
        RESEARCH_SOUL_FIREBALLS.bakeValues(ReignOfNetherCommonConfigs.ResearchCosts.RESEARCH_SOUL_FIREBALLS);
        RESEARCH_SEARING_SKIES.bakeValues(ReignOfNetherCommonConfigs.ResearchCosts.RESEARCH_SEARING_SKIES);
        RESEARCH_BEACON_LEVEL1.bakeValues(ReignOfNetherCommonConfigs.ResearchCosts.RESEARCH_BEACON_LEVEL1);
        RESEARCH_BEACON_LEVEL2.bakeValues(ReignOfNetherCommonConfigs.ResearchCosts.RESEARCH_BEACON_LEVEL2);
        RESEARCH_BEACON_LEVEL3.bakeValues(ReignOfNetherCommonConfigs.ResearchCosts.RESEARCH_BEACON_LEVEL3);
        RESEARCH_BEACON_LEVEL4.bakeValues(ReignOfNetherCommonConfigs.ResearchCosts.RESEARCH_BEACON_LEVEL4);
        RESEARCH_BEACON_LEVEL5.bakeValues(ReignOfNetherCommonConfigs.ResearchCosts.RESEARCH_BEACON_LEVEL5);
        RESEARCH_UPGRADE_MARKET.bakeValues(ReignOfNetherCommonConfigs.ResearchCosts.RESEARCH_UPGRADE_MARKET);
        RESEARCH_VINDICATOR_AXES.bakeValues(ReignOfNetherCommonConfigs.ResearchCosts.RESEARCH_VINDICATOR_AXES);
        RESEARCH_PILLAGER_CROSSBOWS.bakeValues(ReignOfNetherCommonConfigs.ResearchCosts.RESEARCH_PILLAGER_CROSSBOWS);
        // ******************* ABILITIES ******************* //
        ENCHANT_MAIMING.bakeValues(ReignOfNetherCommonConfigs.AbilityCosts.ENCHANT_MAIMING);
        ENCHANT_QUICK_CHARGE.bakeValues(ReignOfNetherCommonConfigs.AbilityCosts.ENCHANT_QUICK_CHARGE);
        ENCHANT_SHARPNESS.bakeValues(ReignOfNetherCommonConfigs.AbilityCosts.ENCHANT_SHARPNESS);
        ENCHANT_MULTISHOT.bakeValues(ReignOfNetherCommonConfigs.AbilityCosts.ENCHANT_MULTISHOT);
        ENCHANT_VIGOR.bakeValues(ReignOfNetherCommonConfigs.AbilityCosts.ENCHANT_VIGOR);
        ENCHANT_GUST.bakeValues(ReignOfNetherCommonConfigs.AbilityCosts.ENCHANT_GUST);
        EQUIP_LEATHER_ARMOR.bakeValues(ReignOfNetherCommonConfigs.AbilityCosts.EQUIP_LEATHER_ARMOR);
        EQUIP_CHAINMAIL_ARMOR.bakeValues(ReignOfNetherCommonConfigs.AbilityCosts.EQUIP_CHAINMAIL_ARMOR);
    }
}
