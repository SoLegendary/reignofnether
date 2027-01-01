package com.solegendary.reignofnether.ability.heroAbilities.golemsmith;

import com.solegendary.reignofnether.ReignOfNether;
import com.solegendary.reignofnether.ability.HeroAbility;
import com.solegendary.reignofnether.cursor.CursorClientEvents;
import com.solegendary.reignofnether.hud.buttons.AbilityButton;
import com.solegendary.reignofnether.hud.buttons.Button;
import com.solegendary.reignofnether.keybinds.Keybinding;
import com.solegendary.reignofnether.resources.ResourceCost;
import com.solegendary.reignofnether.unit.UnitAction;
import com.solegendary.reignofnether.unit.UnitServerEvents;
import com.solegendary.reignofnether.unit.goals.SummonGolemFromBlockGoal;
import com.solegendary.reignofnether.unit.interfaces.HeroUnit;
import com.solegendary.reignofnether.unit.interfaces.Unit;
import com.solegendary.reignofnether.unit.units.villagers.GolemSmithUnit;
import com.solegendary.reignofnether.unit.units.villagers.PlankGolemUnit;
import com.solegendary.reignofnether.util.ParticleUtil;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.List;

import static com.solegendary.reignofnether.util.MiscUtil.fcs;
import static com.solegendary.reignofnether.util.MiscUtil.fcsIcons;

public class ConstructSidekick extends HeroAbility {

    public static final int RANGE = 3;
    public static final int WINDUP_TICKS = 40;

    // indexed by rank - 1; the rank of the ability is also the rank (texture) of the golem it summons
    private static final float[] ATTACK_DAMAGE_BY_RANK = { 3, 4, 5 };
    private static final int[] HEALTH_BY_RANK = { 25, 30, 35 };
    private static final int[] MAX_SUMMONED_BY_RANK = { 2, 3, 4 };

    // fraction of the golem smith's item attribute bonuses inherited by summoned plank golems
    public static final float ITEM_BONUS_MULTIPLIER = 0.3f;

    public ConstructSidekick() {
        super(3, 60, UnitAction.CONSTRUCT_SIDEKICK, 25 * ResourceCost.TICKS_PER_SECOND, RANGE, 0, false);
    }

    private static int rankIndex(int rank) {
        return Math.max(0, Math.min(rank, ATTACK_DAMAGE_BY_RANK.length) - 1);
    }

    public static float getAttackDamageForRank(int rank) { return ATTACK_DAMAGE_BY_RANK[rankIndex(rank)]; }
    public static int getHealthForRank(int rank) { return HEALTH_BY_RANK[rankIndex(rank)]; }
    public static int getMaxSummonedForRank(int rank) { return MAX_SUMMONED_BY_RANK[rankIndex(rank)]; }

    // also upgrades all of the owner's existing summoned plank golems to the new rank
    @Override
    public boolean rankUp(HeroUnit hero) {
        if (!super.rankUp(hero))
            return false;
        if (!((LivingEntity) hero).level().isClientSide()) {
            String ownerName = ((Unit) hero).getOwnerName();
            for (LivingEntity entity : UnitServerEvents.getAllUnits()) {
                if (entity instanceof PlankGolemUnit golem && golem.isSummoned() && golem.isAlive() &&
                    golem.getOwnerName().equals(ownerName)) {
                    golem.upgradeToRank(getRank(hero));
                    ParticleUtil.addParticleExplosion(ParticleTypes.POOF, 8, golem.level(), golem.position().add(0, golem.getBbHeight() / 2, 0), 0.05f);
                }
            }
        }
        return true;
    }

    @Override
    public boolean isCasting(Unit unit) {
        if (unit instanceof GolemSmithUnit golemSmith) {
            SummonGolemFromBlockGoal goal = golemSmith.getSummonPlankGolemGoal();
            if (goal != null)
                return goal.isCasting();
        }
        return false;
    }

    @Override
    public AbilityButton getButton(Keybinding hotkey, Unit unit) {
        if (!(unit instanceof HeroUnit hero)) return null;
        AbilityButton button = new AbilityButton("Construct Sidekick",
                ResourceLocation.fromNamespaceAndPath(ReignOfNether.MOD_ID, "textures/icons/abilities/construct_sidekick.png"),
                hotkey,
                () -> CursorClientEvents.getLeftClickAction() == UnitAction.CONSTRUCT_SIDEKICK,
                () -> getRank(hero) == 0,
                () -> PlankGolemUnit.getSummonedCount(true, unit.getOwnerName()) < getMaxSummonedForRank(getRank(hero)),
                () -> CursorClientEvents.setLeftClickAction(UnitAction.CONSTRUCT_SIDEKICK),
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
                "Construct Sidekick",
                ResourceLocation.fromNamespaceAndPath(ReignOfNether.MOD_ID, "textures/icons/abilities/construct_sidekick.png"),
                hero
        );
    }

    @Override
    public List<FormattedCharSequence> getTooltipLines(HeroUnit hero) {
        return List.of(
                fcs(I18n.get("abilities.reignofnether.construct_sidekick") + " " + rankString(hero), true),
                fcsIcons(I18n.get("abilities.reignofnether.construct_sidekick.stats", (int) cooldownMax / 20, getManaCost())),
                fcs(""),
                fcs(I18n.get("abilities.reignofnether.construct_sidekick.tooltip1")),
                fcs(I18n.get("abilities.reignofnether.construct_sidekick.tooltip2", getMaxSummonedForRank(getRank(hero)))),
                fcs(I18n.get("abilities.reignofnether.construct_sidekick.tooltip3", Math.round(ITEM_BONUS_MULTIPLIER * 100)))
        );
    }

    @Override
    public List<FormattedCharSequence> getRankUpTooltipLines(HeroUnit hero) {
        return List.of(
                fcs(I18n.get("abilities.reignofnether.construct_sidekick"), true),
                fcs(I18n.get("abilities.reignofnether.level_req", getLevelRequirement(hero)), getLevelReqStyle(hero)),
                fcs(""),
                fcs(I18n.get("abilities.reignofnether.construct_sidekick.tooltip1")),
                fcs(I18n.get("abilities.reignofnether.construct_sidekick.tooltip2", getMaxSummonedForRank(getRank(hero) + 1))),
                fcs(I18n.get("abilities.reignofnether.construct_sidekick.tooltip3", Math.round(ITEM_BONUS_MULTIPLIER * 100))),
                fcs(""),
                rankLine(1, hero),
                rankLine(2, hero),
                rankLine(3, hero)
        );
    }

    private FormattedCharSequence rankLine(int rank, HeroUnit hero) {
        return fcs(I18n.get("abilities.reignofnether.construct_sidekick.rank" + rank,
                getAttackDamageForRank(rank), getHealthForRank(rank), getMaxSummonedForRank(rank)),
                getRank(hero) == rank - 1);
    }

    // runs on both client and server so both sides enforce the cap
    @Override
    public void use(Level level, Unit unitUsing, BlockPos targetBp) {
        if (!(unitUsing instanceof GolemSmithUnit golemSmith) || getRank(golemSmith) < 1)
            return;
        if (PlankGolemUnit.getSummonedCount(level.isClientSide(), unitUsing.getOwnerName()) >= getMaxSummonedForRank(getRank(golemSmith)))
            return;
        golemSmith.getSummonPlankGolemGoal().setAbility(this);
        golemSmith.getSummonPlankGolemGoal().setTarget(targetBp);
    }
}
