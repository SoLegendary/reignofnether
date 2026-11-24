package com.solegendary.reignofnether.unit;

import com.solegendary.reignofnether.ability.heroAbilities.witherborn.WitheringMark;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;

import java.util.UUID;

// gained by units attacking a withering marked unit; the amplifier is the mark's rank (0-2) and scales the modifiers
public class WitheringFrenzyEffect extends MyMobEffect {

    public static final UUID ATTACKS_PER_SECOND_UUID = UUID.fromString("f630e2d2-ceb1-40e4-9181-b58c0e0c46a8");
    public static final UUID LIFESTEAL_UUID = UUID.fromString("91ea9f19-6589-4bd6-aed3-7f0168de943d");

    public WitheringFrenzyEffect() {
        super(MobEffectCategory.BENEFICIAL, 0x33FF33); // green particles
    }

    @Override
    public double getAttributeModifierValue(int amplifier, AttributeModifier modifier) {
        if (modifier.getId().equals(ATTACKS_PER_SECOND_UUID))
            return WitheringMark.getAttackSpeedBonusPercent(amplifier) / 100d;
        if (modifier.getId().equals(LIFESTEAL_UUID))
            return WitheringMark.getLifestealPercent(amplifier) / 100d;
        return super.getAttributeModifierValue(amplifier, modifier);
    }
}
