package com.solegendary.reignofnether.ability.heroAbilities.golemsmith;

import com.solegendary.reignofnether.ReignOfNether;
import com.solegendary.reignofnether.ability.HeroAbility;
import com.solegendary.reignofnether.hud.buttons.AbilityButton;
import com.solegendary.reignofnether.hud.buttons.Button;
import com.solegendary.reignofnether.keybinds.Keybinding;
import com.solegendary.reignofnether.resources.ResourceCost;
import com.solegendary.reignofnether.unit.UnitAction;
import com.solegendary.reignofnether.unit.interfaces.HeroUnit;
import com.solegendary.reignofnether.unit.interfaces.Unit;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;

import java.util.List;

import static com.solegendary.reignofnether.util.MiscUtil.fcs;
import static com.solegendary.reignofnether.util.MiscUtil.fcsIcons;

// autocast (on by default): while there are charges and mana the Golem Smith throws a rock that turns into a
// cobble golem instead of its regular hammer attack; see GolemSmithUnit.performUnitRangedAttack
public class PocketGolems extends HeroAbility {

    // indexed by rank - 1
    private static final int[] CHARGES_BY_RANK = { 3, 4, 5 };
    private static final int[] RECHARGE_SECONDS_BY_RANK = { 25, 20, 15 };
    private static final int[] ATTACK_DAMAGE_BY_RANK = { 2, 3, 4 }; // of the cobble golem
    private static final int[] HEALTH_BY_RANK = { 30, 40, 50 }; // of the cobble golem

    public static final int MANA_COST = 10;
    public static final int GOLEM_LIFETIME_TICKS = 30 * ResourceCost.TICKS_PER_SECOND;

    public PocketGolems() {
        super(3, MANA_COST, UnitAction.POCKET_GOLEMS, RECHARGE_SECONDS_BY_RANK[0] * ResourceCost.TICKS_PER_SECOND, 0, 0, false);
        maxCharges = CHARGES_BY_RANK[0];
        this.autocastEnableAction = UnitAction.POCKET_GOLEMS_AUTOCAST_ENABLE;
        this.autocastDisableAction = UnitAction.POCKET_GOLEMS_AUTOCAST_DISABLE;
        this.setDefaultAutocast(true);
    }

    private static int rankIndex(int rank) {
        return Math.max(0, Math.min(rank, ATTACK_DAMAGE_BY_RANK.length) - 1);
    }

    public static int getChargesForRank(int rank) { return CHARGES_BY_RANK[rankIndex(rank)]; }
    public static int getRechargeSecondsForRank(int rank) { return RECHARGE_SECONDS_BY_RANK[rankIndex(rank)]; }
    public static int getAttackDamageForRank(int rank) { return ATTACK_DAMAGE_BY_RANK[rankIndex(rank)]; }
    public static int getHealthForRank(int rank) { return HEALTH_BY_RANK[rankIndex(rank)]; }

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
        int rank = getRank(hero);
        if (rank >= 1) {
            maxCharges = getChargesForRank(rank);
            cooldownMax = getRechargeSecondsForRank(rank) * ResourceCost.TICKS_PER_SECOND;
        }
    }

    @Override
    public AbilityButton getButton(Keybinding hotkey, Unit unit) {
        if (!(unit instanceof HeroUnit hero)) return null;
        AbilityButton button = new AbilityButton("Pocket Golems",
                ResourceLocation.fromNamespaceAndPath(ReignOfNether.MOD_ID, "textures/mobheads/cobble_golem.png"),
                hotkey,
                () -> isAutocasting(hero),
                () -> getRank(hero) == 0,
                () -> true,
                () -> toggleAutocast(hero),
                null,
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
                "Pocket Golems",
                ResourceLocation.fromNamespaceAndPath(ReignOfNether.MOD_ID, "textures/mobheads/cobble_golem.png"),
                hero
        );
    }

    @Override
    public List<FormattedCharSequence> getTooltipLines(HeroUnit hero) {
        return List.of(
                fcs(I18n.get("abilities.reignofnether.pocket_golems") + " " + rankString(hero), true),
                fcsIcons(I18n.get("abilities.reignofnether.pocket_golems.stats", (int) cooldownMax / 20, getManaCost())),
                fcs(""),
                fcs(I18n.get("abilities.reignofnether.pocket_golems.tooltip1")),
                fcs(I18n.get("abilities.reignofnether.pocket_golems.tooltip2")),
                fcs(I18n.get("abilities.reignofnether.pocket_golems.tooltip3")),
                fcs(""),
                fcs(I18n.get("abilities.reignofnether.charges", maxCharges)),
                fcs(I18n.get("abilities.reignofnether.autocast"))
        );
    }

    @Override
    public List<FormattedCharSequence> getRankUpTooltipLines(HeroUnit hero) {
        return List.of(
                fcs(I18n.get("abilities.reignofnether.pocket_golems"), true),
                fcs(I18n.get("abilities.reignofnether.level_req", getLevelRequirement(hero)), getLevelReqStyle(hero)),
                fcs(""),
                fcs(I18n.get("abilities.reignofnether.pocket_golems.tooltip1")),
                fcs(I18n.get("abilities.reignofnether.pocket_golems.tooltip2")),
                fcs(I18n.get("abilities.reignofnether.pocket_golems.tooltip3")),
                fcs(""),
                fcs(I18n.get("abilities.reignofnether.autocast")),
                fcs(""),
                rankLine(1, hero),
                rankLine(2, hero),
                rankLine(3, hero)
        );
    }

    private FormattedCharSequence rankLine(int rank, HeroUnit hero) {
        return fcs(I18n.get("abilities.reignofnether.pocket_golems.rank" + rank,
                getAttackDamageForRank(rank), getHealthForRank(rank), getChargesForRank(rank)),
                getRank(hero) == rank - 1);
    }
}
