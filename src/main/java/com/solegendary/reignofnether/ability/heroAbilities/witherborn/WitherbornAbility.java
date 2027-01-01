package com.solegendary.reignofnether.ability.heroAbilities.witherborn;

import com.solegendary.reignofnether.ability.Ability;
import com.solegendary.reignofnether.ability.HeroAbility;
import com.solegendary.reignofnether.ability.abilities.SetFangsLine;
import com.solegendary.reignofnether.enchantments.VigorEnchantment;
import com.solegendary.reignofnether.hud.HudClientEvents;
import com.solegendary.reignofnether.registrars.ParticleRegistrar;
import com.solegendary.reignofnether.unit.UnitAction;
import com.solegendary.reignofnether.unit.interfaces.Unit;
import com.solegendary.reignofnether.unit.units.piglins.WitherbornUnit;
import com.solegendary.reignofnether.unit.units.villagers.EvokerUnit;
import com.solegendary.reignofnether.util.MiscUtil;
import com.solegendary.reignofnether.util.ParticleUtil;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.LivingEntity;

import java.util.ArrayList;
import java.util.List;

import static com.solegendary.reignofnether.util.MiscUtil.fcsIcons;

// witherborn abilities have part of their mana cost converted into a health cost while Castigation is active
public abstract class WitherbornAbility extends HeroAbility {

    public WitherbornAbility(int maxRank, int manaCost, UnitAction action, int cooldownMax, float range, float radius, boolean canTargetEntities) {
        super(maxRank, manaCost, action, cooldownMax, range, radius, canTargetEntities);
    }

    // multiplier on how much of Castigation's conversion applies to this ability
    protected float getCastigationEffectiveness() {
        return 1f;
    }

    // fraction of the mana cost converted into health for this unit
    protected float getCastigationConversion(Unit unit) {
        return getCastigationConversion(unit, unit instanceof WitherbornUnit witherborn && witherborn.isCastigationEnabled());
    }

    // for abilities that need to remember whether Castigation was active when they started
    protected float getCastigationConversion(Unit unit, boolean castigationActive) {
        if (castigationActive && unit instanceof WitherbornUnit witherborn) {
            Castigation castigation = witherborn.getHeroAbility(Castigation.class);
            if (castigation != null)
                return castigation.getHealthCostPercent(witherborn) * getCastigationEffectiveness();
        }
        return 0;
    }

    // multiplier on this ability's cooldown for this unit
    private float getCastigationCooldownMultiplier(Unit unit) {
        if (unit instanceof WitherbornUnit witherborn && witherborn.isCastigationEnabled()) {
            Castigation castigation = witherborn.getHeroAbility(Castigation.class);
            if (castigation != null)
                return castigation.getCooldownMultiplier(witherborn, getCastigationEffectiveness());
        }
        return 1;
    }

    @Override
    public void setCooldown(float cooldown, Unit unit) {
        super.setCooldown(cooldown * getCastigationCooldownMultiplier(unit), unit);
    }

    // full cooldown in seconds for tooltips, including Castigation's reduction
    public int getCooldownSeconds(Unit unit) {
        return Math.round(cooldownMax * getCastigationCooldownMultiplier(unit) / 20);
    }

    @Override
    public int getManaCost(Unit unit) {
        return Math.round(getManaCost() * (1 - getCastigationConversion(unit)));
    }

    public float getHealthCost(Unit unit) {
        return getManaCost() - getManaCost(unit);
    }

    // serverside only, when the cast completes (alongside the mana cost)
    public void applyHealthCost(WitherbornUnit witherborn) {
        float healthCost = getHealthCost(witherborn);
        if (healthCost > 0) {
            witherborn.hurt(witherborn.level().damageSources().magic(), healthCost);
            ParticleUtil.addParticleExplosion(ParticleRegistrar.GREEN_WITCH.get(), 30, witherborn.level(), witherborn.getEyePosition());
        }
    }

    // clientside; stops the click and warns if the unit can't afford the health cost
    protected Runnable withHealthCostCheck(Unit unit, Runnable onLeftClick) {
        return () -> {
            float healthCost = getHealthCost(unit);
            if (healthCost > 0 && ((LivingEntity) unit).getHealth() <= healthCost)
                HudClientEvents.showTemporaryMessage(I18n.get("hud.buttons.reignofnether.not_enough_health"));
            else
                onLeftClick.run();
        };
    }

    // adds the converted health cost under the stats line (index 1) of a tooltip when there is one
    protected List<FormattedCharSequence> withHealthCostLine(List<FormattedCharSequence> lines, Unit unit) {
        float healthCost = getHealthCost(unit);
        if (healthCost <= 0)
            return lines;
        List<FormattedCharSequence> newLines = new ArrayList<>(lines);
        newLines.add(2, fcsIcons("  " + Math.round(healthCost)));
        return newLines;
    }
}
