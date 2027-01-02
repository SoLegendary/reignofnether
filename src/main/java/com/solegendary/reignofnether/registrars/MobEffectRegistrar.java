package com.solegendary.reignofnether.registrars;

import com.solegendary.reignofnether.ReignOfNether;
import com.solegendary.reignofnether.ability.heroAbilities.witherborn.WorldOfRot;
import com.solegendary.reignofnether.items.UnitItems;
import com.solegendary.reignofnether.unit.MyMobEffect;
import com.solegendary.reignofnether.unit.WitheringFrenzyEffect;
import net.minecraft.world.effect.InstantenousMobEffect;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.UUID;


public class MobEffectRegistrar {

    public static final DeferredRegister<MobEffect> MOB_EFFECTS = DeferredRegister.create(ForgeRegistries.MOB_EFFECTS, ReignOfNether.MOD_ID);

    // Prevents any actions or movement from happening
    public static final RegistryObject<MobEffect> STUN = MOB_EFFECTS.register("stun",  () -> new InstantenousMobEffect(MobEffectCategory.HARMFUL, 0xFFFFFF)
            .addAttributeModifier(Attributes.MOVEMENT_SPEED, "3fd2b186-9aab-4018-88a9-c150d2f6862c", -1.0f, AttributeModifier.Operation.MULTIPLY_TOTAL)
            .addAttributeModifier(Attributes.ATTACK_SPEED, "126163a9-2ae8-4aff-96f2-2b15c9c0fb55", -1.0f, AttributeModifier.Operation.MULTIPLY_TOTAL));

    // Similar to STUN but also prevents the mob from being knocked back or pushed
    public static final RegistryObject<MobEffect> FREEZE = MOB_EFFECTS.register("freeze",  () -> new InstantenousMobEffect(MobEffectCategory.HARMFUL, 0x000000)
            .addAttributeModifier(Attributes.KNOCKBACK_RESISTANCE, "90108d6a-9e8a-4287-b5e5-5e0f1c77a8ef", 1.0f, AttributeModifier.Operation.ADDITION)
            .addAttributeModifier(Attributes.MOVEMENT_SPEED, "aa19485b-837c-4cd5-91f3-440e05d60ba0", -1.0f, AttributeModifier.Operation.MULTIPLY_TOTAL)
            .addAttributeModifier(Attributes.ATTACK_SPEED, "de7be626-0f4e-4954-9c11-ec5539d40dd7", -1.0f, AttributeModifier.Operation.MULTIPLY_TOTAL));

    // Prevents players from issuing any new commands
    // usually used in conjunction with a force-attack command for a taunt effect, or a move command for a fear effect
    public static final RegistryObject<MobEffect> UNCONTROLLABLE = MOB_EFFECTS.register("uncontrollable", () -> new InstantenousMobEffect(MobEffectCategory.HARMFUL, 0xFF0000));

    public static final RegistryObject<MobEffect> ANGRY = MOB_EFFECTS.register("angry", () -> new InstantenousMobEffect(MobEffectCategory.HARMFUL, 0xFF0000));

    public static final RegistryObject<MobEffect> FEARFUL = MOB_EFFECTS.register("scared", () -> new InstantenousMobEffect(MobEffectCategory.HARMFUL, 0x0000FF));

    public static final RegistryObject<MobEffect> PARTIALLY_POSSESSED = MOB_EFFECTS.register("partially_possessed", () -> new MyMobEffect(MobEffectCategory.HARMFUL, 0x1A001A)
            .addAttributeModifier(Attributes.MOVEMENT_SPEED, "34787f7c-2718-415f-b15d-9c22ab6d7e84", -0.20, AttributeModifier.Operation.MULTIPLY_BASE));

    // Causes a mob to turn into a zombie villager, drowned, zombie piglin or zoglin upon death depending on the unit type
    public static final RegistryObject<MobEffect> ZOMBIE_INFECTED = MOB_EFFECTS.register("zombie_infected", () -> new InstantenousMobEffect(MobEffectCategory.HARMFUL, 0x000000));

    public static final RegistryObject<MobEffect> SLIME_INFECTED = MOB_EFFECTS.register("slime_infected", () -> new InstantenousMobEffect(MobEffectCategory.HARMFUL, 0x000000));

    public static final RegistryObject<MobEffect> MINOR_MOVEMENT_SPEED = MOB_EFFECTS.register("minor_speed", () -> new InstantenousMobEffect(MobEffectCategory.BENEFICIAL, 3402751)
            .addAttributeModifier(Attributes.MOVEMENT_SPEED, "e6b9720b-131d-4c17-b029-ab8161e8da97", 0.05, AttributeModifier.Operation.MULTIPLY_BASE));

    public static final RegistryObject<MobEffect> MINOR_MOVEMENT_SLOWDOWN = MOB_EFFECTS.register("minor_slowdown", () -> new InstantenousMobEffect(MobEffectCategory.HARMFUL, 3402751)
            .addAttributeModifier(Attributes.MOVEMENT_SPEED, "eb256076-43e6-470e-a907-434a389da860", -0.05, AttributeModifier.Operation.MULTIPLY_BASE));

    // Increases damage taken by units, and can cause negative armour (does not affect players)
    // The LUCK modifier is just a placeholder
    public static final RegistryObject<MobEffect> DAMAGE_TAKEN_INCREASE = MOB_EFFECTS.register("damage_taken_increase", () -> new InstantenousMobEffect(MobEffectCategory.HARMFUL, 3402751)
            .addAttributeModifier(Attributes.LUCK, "e0772108-0408-4fa3-ad55-f90f5595d610", -0.05, AttributeModifier.Operation.ADDITION));

    // Causes a unit to take 2x fire and magma damage, and spreads it to another friendly mob if it dies
    // Higher amplifiers increase the duration of the passed effect
    public static final RegistryObject<MobEffect> SCORCHING_FIRE = MOB_EFFECTS.register("scorching_fire", () -> new InstantenousMobEffect(MobEffectCategory.HARMFUL, 0xFC6203));
    //.addAttributeModifier(Attributes.MOVEMENT_SPEED, "06d218a6-4328-4df1-8263-5dfc23f0c65c", -0.10, AttributeModifier.Operation.MULTIPLY_BASE));

    // ticks fire damage faster
    public static final RegistryObject<MobEffect> INTENSE_HEAT = MOB_EFFECTS.register("intense_heat", () -> new InstantenousMobEffect(MobEffectCategory.HARMFUL, 0xFC6203));

    // causes fire tick damage to be doubled and renders fire on entities as blue
    // also causes wildfires and blazes to render as soulfire variants
    public static final RegistryObject<MobEffect> SOULS_AFLAME = MOB_EFFECTS.register("souls_aflame", () -> new InstantenousMobEffect(MobEffectCategory.HARMFUL, 0x4287f5));

    public static final RegistryObject<MobEffect> ATTACK_SLOWDOWN = MOB_EFFECTS.register("attack_slowdown", () -> new InstantenousMobEffect(MobEffectCategory.HARMFUL, 3402751)
            .addAttributeModifier(Attributes.ATTACK_SPEED, "95086ec9-c6cc-41b4-a2ce-9b5cf28011e4", -0.05, AttributeModifier.Operation.MULTIPLY_BASE));

    // Used to give workers temporary efficiency effects (faster gathering and build speed)
    public static final RegistryObject<MobEffect> TEMPORARY_EFFICIENCY = MOB_EFFECTS.register("temporary_efficiency", () -> new InstantenousMobEffect(MobEffectCategory.BENEFICIAL, 0x68FF52)
            .addAttributeModifier(Attributes.LUCK, "a417cf34-dc4e-4047-8e14-89eece60c2f8", 0.05, AttributeModifier.Operation.MULTIPLY_BASE));

    public static final RegistryObject<MobEffect> BLOODLUST = MOB_EFFECTS.register("bloodlust", () -> new InstantenousMobEffect(MobEffectCategory.BENEFICIAL, 0xFF0000)
            .addAttributeModifier(Attributes.MOVEMENT_SPEED, "b9da3d7f-da19-4860-9daa-328be5911517", 0.20, AttributeModifier.Operation.MULTIPLY_BASE)
            .addAttributeModifier(Attributes.ATTACK_SPEED, "52f887cb-3048-44fc-b176-98314b5467bd", 0.60, AttributeModifier.Operation.MULTIPLY_TOTAL));

    // Causes a unit to take 1dmg/s per layer of Wraith snow they're standing on and amplifies snow stat losses
    public static final RegistryObject<MobEffect> FROST_DAMAGE = MOB_EFFECTS.register("frost_damage", () -> new InstantenousMobEffect(MobEffectCategory.HARMFUL, 3402751));

    // Doubles the effect of all unit enchantments (does not affect players)
    public static final RegistryObject<MobEffect> ENCHANTMENT_AMPLIFIER = MOB_EFFECTS.register("enchantment_amplifier", () -> new InstantenousMobEffect(MobEffectCategory.BENEFICIAL, 0x000000));

    public static final RegistryObject<MobEffect> DISARM = MOB_EFFECTS.register("disarm", () -> new InstantenousMobEffect(MobEffectCategory.HARMFUL, 3402751)
            .addAttributeModifier(Attributes.ATTACK_SPEED, "a5faf34d-0155-49cf-9c6e-73f16ad41a42", -1.0f, AttributeModifier.Operation.MULTIPLY_TOTAL));

    // for striders to maintain visuals slightly off terrain
    public static final RegistryObject<MobEffect> WARM = MOB_EFFECTS.register("warm", () -> new InstantenousMobEffect(MobEffectCategory.BENEFICIAL, 0xFF0000));

    // cooldown reduction
    public static final RegistryObject<MobEffect> VIGOR = MOB_EFFECTS.register("vigor", () -> new InstantenousMobEffect(MobEffectCategory.BENEFICIAL, 0x0000FF)
            .addAttributeModifier(AttributeRegistrar.FASTER_COOLDOWNS.get(), "c967f9cf-ef58-46be-a775-d69c80c688ed", 0.5f, AttributeModifier.Operation.ADDITION)
            .addAttributeModifier(AttributeRegistrar.MANA_REGEN_PER_SECOND.get(), "e47194b6-8fc3-42c1-99fb-4957cbaa23eb", 1.0, AttributeModifier.Operation.ADDITION));

    // no knockback taken or received, not pushable, 30% evasion
    public static final RegistryObject<MobEffect> PHASING = MOB_EFFECTS.register("phasing", () -> new InstantenousMobEffect(MobEffectCategory.BENEFICIAL, 0x5d105e)
            .addAttributeModifier(AttributeRegistrar.EVASION_CHANCE.get(), "5244c70e-8337-4555-bca5-94cedda427da", UnitItems.GHOST_CLOAK_EVASION_CHANCE, AttributeModifier.Operation.ADDITION)
            .addAttributeModifier(Attributes.KNOCKBACK_RESISTANCE, "709b8a00-a856-4161-b32a-32c4970c1490", 1.0f, AttributeModifier.Operation.ADDITION));

    // temporary night zone
    public static final RegistryObject<MobEffect> NIGHT_WARPING = MOB_EFFECTS.register("night_warping", () -> new InstantenousMobEffect(MobEffectCategory.BENEFICIAL, 0x000000));

    public static final RegistryObject<MobEffect> COLD = MOB_EFFECTS.register("cold", () -> new InstantenousMobEffect(MobEffectCategory.HARMFUL, 3402751)
            .addAttributeModifier(Attributes.MOVEMENT_SPEED, "14dfe523-ff36-4744-9ba3-41937d0b8eb5", -0.1, AttributeModifier.Operation.MULTIPLY_BASE)
            .addAttributeModifier(AttributeRegistrar.ATTACKS_PER_SECOND.get(), "0278ceb0-fc3a-456d-b40a-14be53a1aed6", -0.1, AttributeModifier.Operation.MULTIPLY_BASE)
            .addAttributeModifier(Attributes.ATTACK_SPEED, "0278ceb0-fc3a-456d-b40a-14be53a1aed6", -0.1,AttributeModifier.Operation.MULTIPLY_BASE));

    public static final RegistryObject<MobEffect> INVINCIBLE = MOB_EFFECTS.register("invincible", () -> new InstantenousMobEffect(MobEffectCategory.BENEFICIAL, 5559980)
            .addAttributeModifier(Attributes.ARMOR, "f16f1e7e-3f89-4ac8-b918-621366dc13bc", 100, AttributeModifier.Operation.ADDITION)
            .addAttributeModifier(AttributeRegistrar.MAGIC_DAMAGE_RESIST.get(), "4c9d4fd6-6354-420c-a21b-4b6810f2d07b", 100, AttributeModifier.Operation.ADDITION)
            .addAttributeModifier(Attributes.KNOCKBACK_RESISTANCE, "f89ff503-070c-4a85-9512-44fe0ec3b153", 1, AttributeModifier.Operation.ADDITION));

    public static final RegistryObject<MobEffect> VILLAGER_INSPIRATION = MOB_EFFECTS.register("villager_inspiration", () -> new InstantenousMobEffect(MobEffectCategory.BENEFICIAL, 0x66ffcc));

    // visual only
    public static final RegistryObject<MobEffect> LIMITED_LIFESPAN = MOB_EFFECTS.register("limited_lifespan", () -> new InstantenousMobEffect(MobEffectCategory.NEUTRAL, 0xffffff));

    public static final RegistryObject<MobEffect> LIFESTEAL = MOB_EFFECTS.register("lifesteal", () -> new InstantenousMobEffect(MobEffectCategory.BENEFICIAL, 0x000000)
            .addAttributeModifier(AttributeRegistrar.LIFESTEAL.get(), "c159f105-f0cd-464d-86fe-82213a34dac7", UnitItems.HUNGRY_HORROR_ARMOUR_LIFESTEAL, AttributeModifier.Operation.ADDITION));

    // visual only: draws a withering eye above the marked unit (see WitheringMarkRenderer)
    public static final RegistryObject<MobEffect> WITHERING_MARK = MOB_EFFECTS.register("withering_mark", () -> new InstantenousMobEffect(MobEffectCategory.HARMFUL, 0x1A001A));

    // gained by units attacking a withering marked unit; the real amounts are scaled by rank in WitheringFrenzyEffect
    public static final RegistryObject<MobEffect> WITHERING_FRENZY = MOB_EFFECTS.register("withering_frenzy", () -> new WitheringFrenzyEffect()
            .addAttributeModifier(AttributeRegistrar.LIFESTEAL.get(), WitheringFrenzyEffect.LIFESTEAL_UUID.toString(), 0, AttributeModifier.Operation.ADDITION));

    public static final RegistryObject<MobEffect> PIGLIN_FERVOR = MOB_EFFECTS.register("piglin_fervor", () -> new InstantenousMobEffect(MobEffectCategory.BENEFICIAL, 0x000000)
            .addAttributeModifier(AttributeRegistrar.ATTACK_DAMAGE.get(), "166f078d-89e3-4529-abdc-13b09915002f", UnitItems.GOLDEN_PIGLIN_ATTACK_DAMAGE, AttributeModifier.Operation.MULTIPLY_BASE)
            .addAttributeModifier(AttributeRegistrar.ATTACK_DAMAGE_BONUS_PER_LEVEL.get(), "998d4582-5273-4541-bc89-2e16904dc17c", UnitItems.GOLDEN_PIGLIN_ATTACK_DAMAGE, AttributeModifier.Operation.MULTIPLY_BASE));

    // Units with this effect apply SOULS_AFLAME to the targets of their melee and projectile attacks
    public static final RegistryObject<MobEffect> SOULFIRE_ASPECT = MOB_EFFECTS.register("soulfire_aspect", () -> new InstantenousMobEffect(MobEffectCategory.BENEFICIAL, 0x4287f5));

    public static final UUID ENCHANTED_TETHER_UUID =UUID.fromString("12fd7bff-d0a0-470c-84ea-fc6fe49ce319");
    public static final RegistryObject<MobEffect> ENCHANTED_TETHER = MOB_EFFECTS.register("enchanted_tether", () -> new InstantenousMobEffect(MobEffectCategory.BENEFICIAL, 0x000000)
            .addAttributeModifier(AttributeRegistrar.SCALE.get(), "12fd7bff-d0a0-470c-84ea-fc6fe49ce319", 0.3, AttributeModifier.Operation.ADDITION));

    // given to all enemies of the player who cast an active World of Rot (see WorldEffectServerEvents)
    // armour is clamped at 0 by the vanilla armour attribute
    public static final RegistryObject<MobEffect> WORLD_OF_ROT = MOB_EFFECTS.register("world_of_rot", () -> new InstantenousMobEffect(MobEffectCategory.HARMFUL, 0x4B8B2A)
            .addAttributeModifier(Attributes.MOVEMENT_SPEED, "5b7a9c3e-2f14-4d86-9a1b-7c3e5d8f0a21", -WorldOfRot.DEBUFF_PERCENT / 100d, AttributeModifier.Operation.MULTIPLY_BASE));

    // applied to tower guards while garrisoned in their tower
    public static final RegistryObject<MobEffect> DUTY_BOUND = MOB_EFFECTS.register("duty_bound", () -> new InstantenousMobEffect(MobEffectCategory.BENEFICIAL, 0xC0C0C0)
            .addAttributeModifier(AttributeRegistrar.RANGED_DAMAGE_RESIST.get(), "a94d2e17-6b3c-4f85-8e0a-d17c5f2b9e46", 0.4, AttributeModifier.Operation.ADDITION));

    // applied to tower guards while outside their tower; attack speed is handled in AttackerUnit.getAttackCooldownMultiplier
    public static final RegistryObject<MobEffect> DERELICTION_OF_DUTY = MOB_EFFECTS.register("dereliction_of_duty", () -> new InstantenousMobEffect(MobEffectCategory.HARMFUL, 0x808080)
            .addAttributeModifier(AttributeRegistrar.ATTACK_DAMAGE.get(), "7e05b3c9-21fa-4d68-b1a7-0c9e4f6a3d52", -1.0f, AttributeModifier.Operation.MULTIPLY_TOTAL));

    public static boolean isInterrupt(MobEffect mobEffect) {
        return mobEffect == STUN.get() ||
                mobEffect == FEARFUL.get() ||
                mobEffect == UNCONTROLLABLE.get() ||
                mobEffect == FREEZE.get();
    }

    public static void init(FMLJavaModLoadingContext context) {
        MOB_EFFECTS.register(context.getModEventBus());
    }
}