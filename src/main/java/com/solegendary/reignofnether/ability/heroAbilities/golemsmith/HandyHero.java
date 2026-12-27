package com.solegendary.reignofnether.ability.heroAbilities.golemsmith;

import com.solegendary.reignofnether.ReignOfNether;
import com.solegendary.reignofnether.ability.HeroAbility;
import com.solegendary.reignofnether.cursor.CursorClientEvents;
import com.solegendary.reignofnether.hud.HudClientEvents;
import com.solegendary.reignofnether.hud.buttons.AbilityButton;
import com.solegendary.reignofnether.hud.buttons.Button;
import com.solegendary.reignofnether.keybinds.Keybinding;
import com.solegendary.reignofnether.resources.ResourceCost;
import com.solegendary.reignofnether.unit.UnitAction;
import com.solegendary.reignofnether.unit.interfaces.HeroUnit;
import com.solegendary.reignofnether.unit.interfaces.Unit;
import com.solegendary.reignofnether.unit.units.villagers.CobbleColossusUnit;
import com.solegendary.reignofnether.unit.units.villagers.CobbleGolemUnit;
import com.solegendary.reignofnether.unit.units.villagers.GolemSmithUnit;
import com.solegendary.reignofnether.unit.units.villagers.IronGolemUnit;
import com.solegendary.reignofnether.unit.units.villagers.PlankGolemUnit;
import com.solegendary.reignofnether.util.MiscUtil;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.List;

import static com.solegendary.reignofnether.util.MiscUtil.fcs;
import static com.solegendary.reignofnether.util.MiscUtil.fcsIcons;

// targeted ability: instantly heals a friendly golem (including iron golems) that doesn't already have
// absorption, with any overheal granted as absorption instead. Always manually targeted; right-clicking to
// toggle "autocast" (reusing that flag purely as a cost switch, see GolemSmithUnit.healGolem) makes casts cost
// ore instead of mana
public class HandyHero extends HeroAbility {

    public static final int RANGE = 10;

    public static final int CD_RANK_1 = 20;
    public static final int CD_RANK_2 = 15;
    public static final int CD_RANK_3 = 10;

    // indexed by rank - 1
    private static final int[] HEAL_BY_RANK = { 30, 45, 60 };

    public static final int MANA_COST = 50;
    public static final int AUTOCAST_ORE_COST = 75;

    public HandyHero() {
        super(3, MANA_COST, UnitAction.HANDY_HERO, CD_RANK_1 * ResourceCost.TICKS_PER_SECOND, RANGE, 0, true);
        this.autocastEnableAction = UnitAction.HANDY_HERO_AUTOCAST_ENABLE;
        this.autocastDisableAction = UnitAction.HANDY_HERO_AUTOCAST_DISABLE;
    }

    private static int rankIndex(int rank) {
        return Math.max(0, Math.min(rank, HEAL_BY_RANK.length) - 1);
    }

    public static int getHealForRank(int rank) { return HEAL_BY_RANK[rankIndex(rank)]; }

    // 0 while toggled to ore mode; GolemSmithUnit.healGolem charges the ore cost directly in that case
    @Override
    public int getManaCost(Unit unit) {
        return isAutocasting(unit) ? 0 : super.getManaCost(unit);
    }

    public boolean canHeal(LivingEntity entity) {
        return (entity instanceof CobbleGolemUnit || entity instanceof PlankGolemUnit ||
                entity instanceof CobbleColossusUnit || entity instanceof IronGolemUnit) &&
                entity.isAlive() && entity.getAbsorptionAmount() <= 0;
    }

    @Override
    public boolean rankUp(HeroUnit hero) {
        if (super.rankUp(hero)) {
            updateStatsForRank(hero);
            return true;
        }
        return false;
    }

    @Override
    public void updateStatsForRank(HeroUnit hero) {
        if (getRank(hero) == 1) {
            cooldownMax = CD_RANK_1 * ResourceCost.TICKS_PER_SECOND;
        } else if (getRank(hero) == 2) {
            cooldownMax = CD_RANK_2 * ResourceCost.TICKS_PER_SECOND;
        } else if (getRank(hero) == 3) {
            cooldownMax = CD_RANK_3 * ResourceCost.TICKS_PER_SECOND;
        }
    }

    @Override
    public AbilityButton getButton(Keybinding hotkey, Unit unit) {
        if (!(unit instanceof HeroUnit hero)) return null;
        AbilityButton button = new AbilityButton("Handy Hero",
                ResourceLocation.fromNamespaceAndPath(ReignOfNether.MOD_ID, "textures/icons/abilities/handy_hero.png"),
                hotkey,
                () -> CursorClientEvents.getLeftClickAction() == UnitAction.HANDY_HERO || isAutocasting(hero),
                () -> getRank(hero) == 0,
                () -> true,
                () -> CursorClientEvents.setLeftClickAction(UnitAction.HANDY_HERO),
                () -> toggleAutocast(hero),
                getTooltipLines(hero),
                this,
                hero
        );
        button.innerIconSizeModifier = 1;
        return button;
    }

    @Override
    public Button getRankUpButton(Keybinding hotkey, HeroUnit hero) {
        return super.getRankUpButtonProtected(
                hotkey,
                "Handy Hero",
                ResourceLocation.fromNamespaceAndPath(ReignOfNether.MOD_ID, "textures/icons/abilities/handy_hero.png"),
                hero
        );
    }

    // mana cost line, or ore cost line if toggled to ore mode
    private FormattedCharSequence statsLine(HeroUnit hero) {
        int heal = getHealForRank(getRank(hero));
        return fcsIcons(isAutocasting(hero) ?
                I18n.get("abilities.reignofnether.handy_hero.stats_ore", heal, (int) (cooldownMax / 20), AUTOCAST_ORE_COST) :
                I18n.get("abilities.reignofnether.handy_hero.stats", heal, (int) (cooldownMax / 20), getManaCost(hero)));
    }

    @Override
    public List<FormattedCharSequence> getTooltipLines(HeroUnit hero) {
        return List.of(
                fcs(I18n.get("abilities.reignofnether.handy_hero") + " " + rankString(hero), true),
                statsLine(hero),
                fcs(""),
                fcs(I18n.get("abilities.reignofnether.handy_hero.tooltip1")),
                fcs(I18n.get("abilities.reignofnether.handy_hero.tooltip2")),
                fcs(""),
                fcs(I18n.get("abilities.reignofnether.handy_hero.toggle_hint"))
        );
    }

    @Override
    public List<FormattedCharSequence> getRankUpTooltipLines(HeroUnit hero) {
        return List.of(
                fcs(I18n.get("abilities.reignofnether.handy_hero"), true),
                fcs(I18n.get("abilities.reignofnether.level_req", getLevelRequirement(hero)), getLevelReqStyle(hero)),
                fcs(""),
                fcs(I18n.get("abilities.reignofnether.handy_hero.tooltip1")),
                fcs(I18n.get("abilities.reignofnether.handy_hero.tooltip2")),
                fcs(""),
                fcs(I18n.get("abilities.reignofnether.handy_hero.toggle_hint")),
                fcs(""),
                fcs(I18n.get("abilities.reignofnether.handy_hero.rank1", HEAL_BY_RANK[0], CD_RANK_1), getRank(hero) == 0),
                fcs(I18n.get("abilities.reignofnether.handy_hero.rank2", HEAL_BY_RANK[1], CD_RANK_2), getRank(hero) == 1),
                fcs(I18n.get("abilities.reignofnether.handy_hero.rank3", HEAL_BY_RANK[2], CD_RANK_3), getRank(hero) == 2)
        );
    }

    @Override
    public void use(Level level, Unit unitUsing, LivingEntity targetEntity) {
        if (!(unitUsing instanceof GolemSmithUnit golemSmith))
            return;
        if (!canHeal(targetEntity) || !MiscUtil.isAlliedOrOwned(level, golemSmith.getOwnerName(), ((Unit) targetEntity).getOwnerName())) {
            if (level.isClientSide())
                HudClientEvents.showTemporaryMessage(I18n.get("abilities.reignofnether.handy_hero.error1"));
            return;
        }
        golemSmith.getHandyHeroGoal().setAbility(this);
        golemSmith.getHandyHeroGoal().setTarget(targetEntity);
    }
}
