package com.solegendary.reignofnether.registrars;

import com.solegendary.reignofnether.ReignOfNether;
import com.solegendary.reignofnether.items.HeroExperienceBottleItem;
import com.solegendary.reignofnether.items.ThrowableTnt;
import com.solegendary.reignofnether.items.FoilableItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ItemRegistrar {

    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, ReignOfNether.MOD_ID);

    public static final RegistryObject<ForgeSpawnEggItem> ZOMBIE_UNIT_SPAWN_EGG =
            ITEMS.register("zombie_unit_spawn_egg", () -> new ForgeSpawnEggItem(EntityRegistrar.ZOMBIE_UNIT,
                    0x009999, 0x577048, new Item.Properties()));

    public static final RegistryObject<ForgeSpawnEggItem> HUSK_UNIT_SPAWN_EGG =
            ITEMS.register("husk_unit_spawn_egg", () -> new ForgeSpawnEggItem(EntityRegistrar.HUSK_UNIT,
                    0x71695B, 0xB7A276, new Item.Properties()));

    public static final RegistryObject<ForgeSpawnEggItem> DROWNED_UNIT_SPAWN_EGG =
            ITEMS.register("drowned_unit_spawn_egg", () -> new ForgeSpawnEggItem(EntityRegistrar.DROWNED_UNIT,
                    9433559, 7969893, new Item.Properties()));

    public static final RegistryObject<ForgeSpawnEggItem> ZOMBIE_PIGLIN_UNIT_SPAWN_EGG =
            ITEMS.register("zombie_piglin_unit_spawn_egg", () -> new ForgeSpawnEggItem(EntityRegistrar.ZOMBIE_PIGLIN_UNIT,
                    15373203, 5009705, new Item.Properties()));

    public static final RegistryObject<ForgeSpawnEggItem> ZOGLIN_UNIT =
            ITEMS.register("zoglin_unit_spawn_egg", () -> new ForgeSpawnEggItem(EntityRegistrar.ZOGLIN_UNIT,
                    13004373, 15132390, new Item.Properties()));

    public static final RegistryObject<ForgeSpawnEggItem> SKELETON_UNIT_SPAWN_EGG =
            ITEMS.register("skeleton_unit_spawn_egg", () -> new ForgeSpawnEggItem(EntityRegistrar.SKELETON_UNIT,
                    0xa7a7a7, 0x3a3a3a, new Item.Properties()));

    public static final RegistryObject<ForgeSpawnEggItem> STRAY_UNIT_SPAWN_EGG =
            ITEMS.register("stray_unit_spawn_egg", () -> new ForgeSpawnEggItem(EntityRegistrar.STRAY_UNIT,
                    0x5B6F6F, 0xAEB8B8, new Item.Properties()));

    public static final RegistryObject<ForgeSpawnEggItem> BOGGED_UNIT_SPAWN_EGG =
            ITEMS.register("bogged_unit_spawn_egg", () -> new ForgeSpawnEggItem(EntityRegistrar.BOGGED_UNIT,
                    0xa1a387, 0x3e4d12, new Item.Properties()));

    public static final RegistryObject<ForgeSpawnEggItem> SKELETON_VANGUARD_UNIT_SPAWN_EGG =
            ITEMS.register("skeleton_vanguard_unit_spawn_egg", () -> new ForgeSpawnEggItem(EntityRegistrar.SKELETON_VANGUARD_UNIT,
                    0xa7a7a7, 0xc99a2e, new Item.Properties()));

    public static final RegistryObject<ForgeSpawnEggItem> CREEPER_UNIT_SPAWN_EGG =
            ITEMS.register("creeper_unit_spawn_egg", () -> new ForgeSpawnEggItem(EntityRegistrar.CREEPER_UNIT,
                    0x0c990a, 0x000000, new Item.Properties()));

    public static final RegistryObject<ForgeSpawnEggItem> SPIDER_UNIT_SPAWN_EGG =
            ITEMS.register("spider_unit_spawn_egg", () -> new ForgeSpawnEggItem(EntityRegistrar.SPIDER_UNIT,
                    0x322B26, 0x840B0B, new Item.Properties()));

    public static final RegistryObject<ForgeSpawnEggItem> POISON_SPIDER_UNIT_SPAWN_EGG =
            ITEMS.register("poison_spider_unit_spawn_egg", () -> new ForgeSpawnEggItem(EntityRegistrar.POISON_SPIDER_UNIT,
                    0x0B3F4A, 0x840B0B, new Item.Properties()));

    public static final RegistryObject<ForgeSpawnEggItem> WRAITH_UNIT_SPAWN_EGG =
            ITEMS.register("wraith_unit_spawn_egg", () -> new ForgeSpawnEggItem(EntityRegistrar.WRAITH_UNIT,
                    0xc3cdc9, 0x1a1862, new Item.Properties()));

    public static final RegistryObject<ForgeSpawnEggItem> VILLAGER_UNIT_SPAWN_EGG =
            ITEMS.register("villager_unit_spawn_egg", () -> new ForgeSpawnEggItem(EntityRegistrar.VILLAGER_UNIT,
                    0x523632, 0x946F66, new Item.Properties()));

    public static final RegistryObject<ForgeSpawnEggItem> MILITIA_UNIT_SPAWN_EGG =
            ITEMS.register("militia_unit_spawn_egg", () -> new ForgeSpawnEggItem(EntityRegistrar.MILITIA_UNIT,
                    0x523632, 0x946F66, new Item.Properties()));

    public static final RegistryObject<ForgeSpawnEggItem> ZOMBIE_VILLAGER_UNIT_SPAWN_EGG =
            ITEMS.register("zombie_villager_unit_spawn_egg", () -> new ForgeSpawnEggItem(EntityRegistrar.ZOMBIE_VILLAGER_UNIT,
                    0x523632, 0x647E51, new Item.Properties()));

    public static final RegistryObject<ForgeSpawnEggItem> VINDICATOR_UNIT_SPAWN_EGG =
            ITEMS.register("vindicator_unit_spawn_egg", () -> new ForgeSpawnEggItem(EntityRegistrar.VINDICATOR_UNIT,
                    0x8B8F90, 0x1F4952, new Item.Properties()));

    public static final RegistryObject<ForgeSpawnEggItem> PILLAGER_UNIT_SPAWN_EGG =
            ITEMS.register("pillager_unit_spawn_egg", () -> new ForgeSpawnEggItem(EntityRegistrar.PILLAGER_UNIT,
                    0x502C34, 0x757D78, new Item.Properties()));

    public static final RegistryObject<ForgeSpawnEggItem> WINDCALLER_UNIT_SPAWN_EGG =
            ITEMS.register("windcaller_unit_spawn_egg", () -> new ForgeSpawnEggItem(EntityRegistrar.WINDCALLER_UNIT,
                    0x502C34, 0x757D78, new Item.Properties()));

    public static final RegistryObject<ForgeSpawnEggItem> IRON_GOLEM_UNIT_SPAWN_EGG =
            ITEMS.register("iron_golem_unit_spawn_egg", () -> new ForgeSpawnEggItem(EntityRegistrar.IRON_GOLEM_UNIT,
                    0x101010, 0x757D78, new Item.Properties()));

    public static final RegistryObject<ForgeSpawnEggItem> GOLEM_SMITH_UNIT_SPAWN_EGG =
            ITEMS.register("golem_smith_unit_spawn_egg", () -> new ForgeSpawnEggItem(EntityRegistrar.GOLEM_SMITH_UNIT,
                    0x795548, 0xB0B0B0, new Item.Properties()));

    public static final RegistryObject<ForgeSpawnEggItem> COBBLE_GOLEM_UNIT_SPAWN_EGG =
            ITEMS.register("cobble_golem_unit_spawn_egg", () -> new ForgeSpawnEggItem(EntityRegistrar.COBBLE_GOLEM_UNIT,
                    0x7A7A7A, 0x575757, new Item.Properties()));

    public static final RegistryObject<ForgeSpawnEggItem> PLANK_GOLEM_UNIT_SPAWN_EGG =
            ITEMS.register("plank_golem_unit_spawn_egg", () -> new ForgeSpawnEggItem(EntityRegistrar.PLANK_GOLEM_UNIT,
                    0xB58950, 0x6B4423, new Item.Properties()));

    public static final RegistryObject<ForgeSpawnEggItem> COBBLE_COLOSSUS_UNIT_SPAWN_EGG =
            ITEMS.register("cobble_colossus_unit_spawn_egg", () -> new ForgeSpawnEggItem(EntityRegistrar.COBBLE_COLOSSUS_UNIT,
                    0x7A7A7A, 0x3D3D3D, new Item.Properties()));

    public static final RegistryObject<ForgeSpawnEggItem> WITCH_UNIT_SPAWN_EGG =
            ITEMS.register("witch_unit_spawn_egg", () -> new ForgeSpawnEggItem(EntityRegistrar.WITCH_UNIT,
                    0x330000, 0x3A732D, new Item.Properties()));

    public static final RegistryObject<ForgeSpawnEggItem> EVOKER_UNIT_SPAWN_EGG =
            ITEMS.register("evoker_unit_spawn_egg", () -> new ForgeSpawnEggItem(EntityRegistrar.EVOKER_UNIT,
                    0x8D9393, 0x141414, new Item.Properties()));

    public static final RegistryObject<ForgeSpawnEggItem> ENDERMAN_UNIT_SPAWN_EGG =
            ITEMS.register("enderman_unit_spawn_egg", () -> new ForgeSpawnEggItem(EntityRegistrar.ENDERMAN_UNIT,
                    0x1E1E1E, 0x000000, new Item.Properties()));

    public static final RegistryObject<ForgeSpawnEggItem> WARDEN_UNIT_SPAWN_EGG =
            ITEMS.register("warden_unit_spawn_egg", () -> new ForgeSpawnEggItem(EntityRegistrar.WARDEN_UNIT,
                    0x0e4145, 0x2da7b0, new Item.Properties()));

    public static final RegistryObject<ForgeSpawnEggItem> RAVAGER_UNIT_SPAWN_EGG =
            ITEMS.register("ravager_unit_spawn_egg", () -> new ForgeSpawnEggItem(EntityRegistrar.RAVAGER_UNIT,
                    0x6e6d69, 0x413934, new Item.Properties()));

    public static final RegistryObject<ForgeSpawnEggItem> SILVERFISH_UNIT_SPAWN_EGG =
            ITEMS.register("silverfish_unit_spawn_egg", () -> new ForgeSpawnEggItem(EntityRegistrar.SILVERFISH_UNIT,
                    0x666666, 0x222222, new Item.Properties()));

    public static final RegistryObject<ForgeSpawnEggItem> GRUNT_UNIT_SPAWN_EGG =
            ITEMS.register("grunt_unit_spawn_egg", () -> new ForgeSpawnEggItem(EntityRegistrar.GRUNT_UNIT,
                    0x925A3D, 0xC9C685, new Item.Properties()));

    public static final RegistryObject<ForgeSpawnEggItem> BRUTE_UNIT_SPAWN_EGG =
            ITEMS.register("brute_unit_spawn_egg", () -> new ForgeSpawnEggItem(EntityRegistrar.BRUTE_UNIT,
                    0x57290f, 0xC9C685, new Item.Properties()));

    public static final RegistryObject<ForgeSpawnEggItem> HEADHUNTER_UNIT_SPAWN_EGG =
            ITEMS.register("headhunter_unit_spawn_egg", () -> new ForgeSpawnEggItem(EntityRegistrar.HEADHUNTER_UNIT,
                    0x57290f, 0xC9C685, new Item.Properties()));

    public static final RegistryObject<ForgeSpawnEggItem> MARAUDER_UNIT_SPAWN_EGG =
            ITEMS.register("marauder_unit_spawn_egg", () -> new ForgeSpawnEggItem(EntityRegistrar.MARAUDER_UNIT,
                    0x57290f, 0xC9C685, new Item.Properties()));

    public static final RegistryObject<ForgeSpawnEggItem> HOGLIN_UNIT_SPAWN_EGG =
            ITEMS.register("hoglin_unit_spawn_egg", () -> new ForgeSpawnEggItem(EntityRegistrar.HOGLIN_UNIT,
                    13004373, 6251620, new Item.Properties()));

    public static final RegistryObject<ForgeSpawnEggItem> BLAZE_UNIT_SPAWN_EGG =
            ITEMS.register("blaze_unit_spawn_egg", () -> new ForgeSpawnEggItem(EntityRegistrar.BLAZE_UNIT,
                    16167425, 16775294, new Item.Properties()));

    public static final RegistryObject<ForgeSpawnEggItem> WITHER_SKELETON_UNIT_SPAWN_EGG =
            ITEMS.register("wither_skeleton_unit_spawn_egg", () -> new ForgeSpawnEggItem(EntityRegistrar.WITHER_SKELETON_UNIT,
                    1315860, 4672845, new Item.Properties()));

    public static final RegistryObject<ForgeSpawnEggItem> WITHERBORN_UNIT_SPAWN_EGG =
            ITEMS.register("witherborn_unit_spawn_egg", () -> new ForgeSpawnEggItem(EntityRegistrar.WITHERBORN_UNIT,
                    4672845, 0x09493f, new Item.Properties()));

    public static final RegistryObject<ForgeSpawnEggItem> GHAST_UNIT_SPAWN_EGG =
            ITEMS.register("ghast_unit_spawn_egg", () -> new ForgeSpawnEggItem(EntityRegistrar.GHAST_UNIT,
                    16382457, 12369084, new Item.Properties()));

    public static final RegistryObject<ForgeSpawnEggItem> MAGMA_CUBE_UNIT_SPAWN_EGG =
            ITEMS.register("magma_cube_unit_spawn_egg", () -> new ForgeSpawnEggItem(EntityRegistrar.MAGMA_CUBE_UNIT,
                    3080192, 11776768, new Item.Properties()));

    public static final RegistryObject<ForgeSpawnEggItem> SLIME_UNIT_SPAWN_EGG =
            ITEMS.register("slime_unit_spawn_egg", () -> new ForgeSpawnEggItem(EntityRegistrar.SLIME_UNIT,
                    5405768, 5018938, new Item.Properties()));

    public static final RegistryObject<ForgeSpawnEggItem> ROYAL_GUARD_UNIT_SPAWN_EGG =
            ITEMS.register("royal_guard_unit_spawn_egg", () -> new ForgeSpawnEggItem(EntityRegistrar.ROYAL_GUARD_UNIT,
                    0x959b9b, 0x014675, new Item.Properties()));

    public static final RegistryObject<ForgeSpawnEggItem> NECROMANCER_UNIT_SPAWN_EGG =
            ITEMS.register("necromancer_unit_spawn_egg", () -> new ForgeSpawnEggItem(EntityRegistrar.NECROMANCER_UNIT,
                    0x3f243d, 0x0b9cbb, new Item.Properties()));

    public static final RegistryObject<ForgeSpawnEggItem> PIGLIN_MERCHANT_UNIT_SPAWN_EGG =
            ITEMS.register("piglin_merchant_unit_spawn_egg", () -> new ForgeSpawnEggItem(EntityRegistrar.PIGLIN_MERCHANT_UNIT,
                    0x3d1f12, 0x91da2a, new Item.Properties()));

    public static final RegistryObject<ForgeSpawnEggItem> POLAR_BEAR_UNIT_SPAWN_EGG =
            ITEMS.register("polar_bear_unit_spawn_egg", () -> new ForgeSpawnEggItem(EntityRegistrar.POLAR_BEAR_UNIT,
                    0xe3e3e3, 0x6f6f6f, new Item.Properties()));

    public static final RegistryObject<ForgeSpawnEggItem> GRIZZLY_BEAR_UNIT_SPAWN_EGG =
            ITEMS.register("grizzly_bear_unit_spawn_egg", () -> new ForgeSpawnEggItem(EntityRegistrar.GRIZZLY_BEAR_UNIT,
                    0x665442, 0x543423, new Item.Properties()));

    public static final RegistryObject<ForgeSpawnEggItem> PANDA_UNIT_SPAWN_EGG =
            ITEMS.register("panda_unit_spawn_egg", () -> new ForgeSpawnEggItem(EntityRegistrar.PANDA_UNIT,
                    0xd9d9d9, 0x121218, new Item.Properties()));

    public static final RegistryObject<ForgeSpawnEggItem> WOLF_UNIT_SPAWN_EGG =
            ITEMS.register("wolf_unit_spawn_egg", () -> new ForgeSpawnEggItem(EntityRegistrar.WOLF_UNIT,
                    0xc3bfbf, 0x947e6c, new Item.Properties()));

    public static final RegistryObject<ForgeSpawnEggItem> SCOUT_DOG_UNIT_SPAWN_EGG =
            ITEMS.register("scout_dog_unit_spawn_egg", () -> new ForgeSpawnEggItem(EntityRegistrar.SCOUT_DOG_UNIT,
                    0x665232, 0xccbda5, new Item.Properties()));

    public static final RegistryObject<ForgeSpawnEggItem> SCOUT_CAT_UNIT_SPAWN_EGG =
            ITEMS.register("scout_cat_unit_spawn_egg", () -> new ForgeSpawnEggItem(EntityRegistrar.SCOUT_CAT_UNIT,
                    0xcead7b, 0x755a44, new Item.Properties()));

    public static final RegistryObject<ForgeSpawnEggItem> STRIDER_UNIT_SPAWN_EGG =
            ITEMS.register("strider_unit_spawn_egg", () -> new ForgeSpawnEggItem(EntityRegistrar.STRIDER_UNIT,
                    0x8b2f31, 0x353535, new Item.Properties()));

    public static final RegistryObject<ForgeSpawnEggItem> BABY_HOGLIN_UNIT_SPAWN_EGG =
            ITEMS.register("baby_hoglin_unit_spawn_egg", () -> new ForgeSpawnEggItem(EntityRegistrar.BABY_HOGLIN_UNIT,
                    13004373, 6251620, new Item.Properties()));

    public static final RegistryObject<ForgeSpawnEggItem> BAT_UNIT_SPAWN_EGG =
            ITEMS.register("bat_unit_spawn_egg", () -> new ForgeSpawnEggItem(EntityRegistrar.BAT_UNIT,
                    0x473a2d, 0x0c0c0c, new Item.Properties()));

    public static final RegistryObject<ForgeSpawnEggItem> LLAMA_UNIT_SPAWN_EGG =
            ITEMS.register("llama_unit_spawn_egg", () -> new ForgeSpawnEggItem(EntityRegistrar.LLAMA_UNIT,
                    0xa6896c, 0x6e442e, new Item.Properties()));

    public static final RegistryObject<ForgeSpawnEggItem> BEE_UNIT_SPAWN_EGG =
            ITEMS.register("bee_unit_spawn_egg", () -> new ForgeSpawnEggItem(EntityRegistrar.BEE_UNIT,
                    0xdbb544, 0x2a1711, new Item.Properties()));

    public static final RegistryObject<ForgeSpawnEggItem> ENCHANTER_UNIT_SPAWN_EGG =
            ITEMS.register("enchanter_unit_spawn_egg", () -> new ForgeSpawnEggItem(EntityRegistrar.ENCHANTER_UNIT,
                    0x717676, 0x101010, new Item.Properties()));

    public static final RegistryObject<ForgeSpawnEggItem> WRETCHED_WRAITH_UNIT_SPAWN_EGG =
            ITEMS.register("wretched_wraith_unit_spawn_egg", () -> new ForgeSpawnEggItem(EntityRegistrar.WRETCHED_WRAITH_UNIT,
                    0x9ca4a1, 0x15134e, new Item.Properties()));

    // placeholder colours
    public static final RegistryObject<ForgeSpawnEggItem> SCULK_GROVETENDER_UNIT_SPAWN_EGG =
            ITEMS.register("sculk_grovetender_unit_spawn_egg", () -> new ForgeSpawnEggItem(EntityRegistrar.SCULK_GROVETENDER_UNIT,
                    0x0d1b2a, 0x29dfeb, new Item.Properties()));

    public static final RegistryObject<ForgeSpawnEggItem> WILDFIRE_UNIT_SPAWN_EGG =
            ITEMS.register("wildfire_unit_spawn_egg", () -> new ForgeSpawnEggItem(EntityRegistrar.WILDFIRE_UNIT,
                    0xc58e01, 0xccc665, new Item.Properties()));

    public static final RegistryObject<Item> THROWABLE_TNT =
            ITEMS.register("throwable_tnt", () -> new ThrowableTnt(new Item.Properties()));

    public static final RegistryObject<Item> THROWN_HERO_EXPERIENCE_BOTTLE =
            ITEMS.register("thrown_hero_experience_bottle", () -> new HeroExperienceBottleItem(new Item.Properties()));

    public static final RegistryObject<Item> HEART_MEDALLION = ITEMS.register("heart_medallion", () -> new FoilableItem(new Item.Properties()));
    public static final RegistryObject<Item> AZURE_MEDALLION = ITEMS.register("azure_medallion", () -> new FoilableItem(new Item.Properties()));
    public static final RegistryObject<Item> IRON_HIDE_AMULET = ITEMS.register("iron_hide_amulet", () -> new FoilableItem(new Item.Properties()));
    public static final RegistryObject<Item> SOUL_COLLECTOR = ITEMS.register("soul_collector", () -> new FoilableItem(new Item.Properties().rarity(Rarity.UNCOMMON)));
    public static final RegistryObject<Item> BROADSWORD = ITEMS.register("broadsword", () -> new FoilableItem(new Item.Properties()));
    public static final RegistryObject<Item> KATANA = ITEMS.register("katana", () -> new FoilableItem(new Item.Properties().rarity(Rarity.UNCOMMON)));
    public static final RegistryObject<Item> HEARTSTEALER = ITEMS.register("heartstealer", () -> new FoilableItem(new Item.Properties().rarity(Rarity.UNCOMMON)));
    public static final RegistryObject<Item> RITUAL_DAGGER = ITEMS.register("ritual_dagger", () -> new FoilableItem(new Item.Properties().rarity(Rarity.UNCOMMON)));
    public static final RegistryObject<Item> POWERSHAKER = ITEMS.register("powershaker", () -> new FoilableItem(new Item.Properties().rarity(Rarity.UNCOMMON)));
    public static final RegistryObject<Item> GREAT_HAMMER = ITEMS.register("great_hammer", () -> new FoilableItem(new Item.Properties().rarity(Rarity.UNCOMMON)));
    public static final RegistryObject<Item> SPARKLER = ITEMS.register("sparkler", () -> new FoilableItem(new Item.Properties()));
    public static final RegistryObject<Item> LIGHT_FEATHER = ITEMS.register("light_feather", () -> new FoilableItem(new Item.Properties()));
    public static final RegistryObject<Item> BOOTS_OF_SWIFTNESS = ITEMS.register("boots_of_swiftness", () -> new FoilableItem(new Item.Properties()));
    public static final RegistryObject<Item> FROST_WALKER_BOOTS = ITEMS.register("frost_walker_boots", () -> new FoilableItem(new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> MAGMA_WALKER_BOOTS = ITEMS.register("magma_walker_boots", () -> new FoilableItem(new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> SATCHEL_OF_SNACKS = ITEMS.register("satchel_of_snacks", () -> new FoilableItem(new Item.Properties().rarity(Rarity.UNCOMMON)));
    public static final RegistryObject<Item> BEENEST_ARMOUR = ITEMS.register("beenest_armour", () -> new FoilableItem(new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> HEALTH_POTION = ITEMS.register("health_potion", () -> new FoilableItem(new Item.Properties()));
    public static final RegistryObject<Item> MANA_POTION = ITEMS.register("mana_potion", () -> new FoilableItem(new Item.Properties()));
    public static final RegistryObject<Item> GHOST_CLOAK = ITEMS.register("ghost_cloak", () -> new FoilableItem(new Item.Properties().rarity(Rarity.UNCOMMON)));
    public static final RegistryObject<Item> GONG_OF_WEAKENING = ITEMS.register("gong_of_weakening", () -> new FoilableItem(new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> ICE_WAND = ITEMS.register("ice_wand", () -> new FoilableItem(new Item.Properties().rarity(Rarity.UNCOMMON)));
    public static final RegistryObject<Item> STAFF_OF_LIGHTNING = ITEMS.register("staff_of_lightning", () -> new FoilableItem(new Item.Properties().rarity(Rarity.EPIC)));
    public static final RegistryObject<Item> UPDRAFT_TOME = ITEMS.register("updraft_tome", () -> new FoilableItem(new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> TOME_OF_DUPLICATION = ITEMS.register("tome_of_duplication", () -> new FoilableItem(new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> SHADOW_SHIFTER = ITEMS.register("shadow_shifter", () -> new FoilableItem(new Item.Properties().rarity(Rarity.EPIC)));
    public static final RegistryObject<Item> POCKET_PORTAL = ITEMS.register("pocket_portal", () -> new FoilableItem(new Item.Properties()));
    public static final RegistryObject<Item> WAR_HORN = ITEMS.register("war_horn", () -> new FoilableItem(new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> BELL_OF_ARMS = ITEMS.register("bell_of_arms", () -> new FoilableItem(new Item.Properties().rarity(Rarity.EPIC)));
    public static final RegistryObject<Item> TOTEM_OF_REGENERATION = ITEMS.register("totem_of_regeneration", () -> new FoilableItem(new Item.Properties().rarity(Rarity.UNCOMMON)));
    public static final RegistryObject<Item> TOTEM_OF_SHIELDING = ITEMS.register("totem_of_shielding", () -> new FoilableItem(new Item.Properties().rarity(Rarity.UNCOMMON)));
    public static final RegistryObject<Item> TOTEM_OF_PROTECTION = ITEMS.register("totem_of_protection", () -> new FoilableItem(new Item.Properties().rarity(Rarity.UNCOMMON)));
    public static final RegistryObject<Item> TOTEM_OF_CASTING = ITEMS.register("totem_of_casting", () -> new FoilableItem(new Item.Properties().rarity(Rarity.UNCOMMON)));

    public static final RegistryObject<Item> HEROS_ARMOUR = ITEMS.register("heros_armour", () -> new FoilableItem(new Item.Properties().rarity(Rarity.EPIC)));
    public static final RegistryObject<Item> HUNGRY_HORROR_ARMOUR = ITEMS.register("hungry_horror_armour", () -> new FoilableItem(new Item.Properties().rarity(Rarity.EPIC)));
    public static final RegistryObject<Item> GOLDEN_PIGLIN_ARMOUR = ITEMS.register("golden_piglin_armour", () -> new FoilableItem(new Item.Properties().rarity(Rarity.EPIC)));
    public static final RegistryObject<Item> EVOCATION_ROBES = ITEMS.register("evocation_robes", () -> new FoilableItem(new Item.Properties().rarity(Rarity.RARE)));

    public static void init(FMLJavaModLoadingContext context) {
        ITEMS.register(context.getModEventBus());
    }
}
