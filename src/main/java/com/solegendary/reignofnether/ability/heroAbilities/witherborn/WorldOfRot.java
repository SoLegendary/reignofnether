package com.solegendary.reignofnether.ability.heroAbilities.witherborn;

import com.solegendary.reignofnether.ReignOfNether;
import com.solegendary.reignofnether.hud.HudClientEvents;
import com.solegendary.reignofnether.hud.buttons.AbilityButton;
import com.solegendary.reignofnether.hud.buttons.Button;
import com.solegendary.reignofnether.keybinds.Keybinding;
import com.solegendary.reignofnether.resources.ResourceCost;
import com.solegendary.reignofnether.unit.UnitAction;
import com.solegendary.reignofnether.unit.goals.GenericUntargetedSpellGoal;
import com.solegendary.reignofnether.unit.interfaces.HeroUnit;
import com.solegendary.reignofnether.unit.interfaces.Unit;
import com.solegendary.reignofnether.unit.units.piglins.WitherbornUnit;
import com.solegendary.reignofnether.worldeffect.WorldEffectClientEvents;
import com.solegendary.reignofnether.worldeffect.WorldEffectServerEvents;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.List;

import static com.solegendary.reignofnether.unit.UnitClientEvents.sendUnitCommand;
import static com.solegendary.reignofnether.util.MiscUtil.fcs;
import static com.solegendary.reignofnether.util.MiscUtil.fcsIcons;

public class WorldOfRot extends WitherbornAbility {

    public static final int CAST_TICKS = 35;
    public static final int DEBUFF_PERCENT = 20; // enemy unit slow, building damage taken and production slowdown
    public static final int ARMOUR_REDUCTION = 5; // enemy units
    public static final int DURATION_SECONDS = 30;
    public static final int MAX_DURATION_SECONDS = 90;
    public static final int EXTEND_TICKS_PER_POP = 10; // when an enemy with the debuff dies
    public static final float BUILDING_DAMAGE_MULT = 1 + DEBUFF_PERCENT / 100f;
    public static final float BUILDING_PRODUCTION_SPEED_MULT = 1 - DEBUFF_PERCENT / 100f;
    // the debuff is short and refreshed so that new and returning enemies get it and it clears itself if the effect ends
    public static final int DEBUFF_TICKS = 80;
    public static final int DEBUFF_REFRESH_TICKS = 60;
    public static final int PARTICLE_TICKS = 3 * ResourceCost.TICKS_PER_SECOND; // how long the cast burst lasts
    public static final int PARTICLES_PER_TICK = 6;
    public static final double PARTICLE_SPEED = 0.25; // blocks per tick in the facing direction
    public static final double PARTICLE_SPREAD = 0.05; // random sideways velocity

    public WorldOfRot() { // 175 mana, 420 cd
        super(1, 15, UnitAction.WORLD_OF_ROT, 10 * ResourceCost.TICKS_PER_SECOND, 0, 0, false);
    }

    // Castigation is only half as effective for World of Rot
    @Override
    protected float getCastigationEffectiveness() {
        return 0.5f;
    }

    @Override
    public boolean isCasting(Unit unit) {
        if (unit instanceof WitherbornUnit witherbornUnit) {
            GenericUntargetedSpellGoal goal = witherbornUnit.getCastWorldOfRotGoal();
            if (goal != null)
                return goal.isCasting();
        }
        return false;
    }

    @Override
    public AbilityButton getButton(Keybinding hotkey, Unit unit) {
        if (!(unit instanceof HeroUnit hero)) return null;
        AbilityButton button = new AbilityButton("World of Rot",
                ResourceLocation.fromNamespaceAndPath(ReignOfNether.MOD_ID, "textures/icons/abilities/world_of_rot.png"),
                hotkey,
                () -> false,
                () -> getRank(hero) == 0,
                () -> true,
                withHealthCostCheck(unit, () -> {
                    if (!showErrorIfWorldEffectActive(true))
                        sendUnitCommand(UnitAction.WORLD_OF_ROT);
                }),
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
                "World of Rot",
                ResourceLocation.fromNamespaceAndPath(ReignOfNether.MOD_ID, "textures/icons/abilities/world_of_rot.png"),
                hero
        );
    }

    public List<FormattedCharSequence> getTooltipLines(HeroUnit hero) {
        return withHealthCostLine(List.of(
                fcs(I18n.get("abilities.reignofnether.world_of_rot") + " " + rankString(hero), true),
                fcsIcons(I18n.get("abilities.reignofnether.world_of_rot.stats", (int) (cooldownMax / 20), getManaCost(hero))),
                fcs(""),
                fcs(I18n.get("abilities.reignofnether.world_of_rot.tooltip1")),
                fcs(I18n.get("abilities.reignofnether.world_of_rot.tooltip2", DEBUFF_PERCENT, DURATION_SECONDS)),
                fcs(I18n.get("abilities.reignofnether.world_of_rot.tooltip3", MAX_DURATION_SECONDS))
        ), hero);
    }

    public List<FormattedCharSequence> getRankUpTooltipLines(HeroUnit hero) {
        return List.of(
                fcs(I18n.get("abilities.reignofnether.world_of_rot"), true),
                fcs(I18n.get("abilities.reignofnether.level_req", getLevelRequirement(hero)), getLevelReqStyle(hero)),
                fcs(""),
                fcs(I18n.get("abilities.reignofnether.world_of_rot.tooltip1")),
                fcs(I18n.get("abilities.reignofnether.world_of_rot.tooltip2", DEBUFF_PERCENT, DURATION_SECONDS)),
                fcs(I18n.get("abilities.reignofnether.world_of_rot.tooltip3", MAX_DURATION_SECONDS))
        );
    }

    // World of Rot and Blood Moon can't be active at the same time. Clientside, tells the player why.
    private static boolean showErrorIfWorldEffectActive(boolean isClientSide) {
        if (!isClientSide)
            return WorldEffectServerEvents.isWorldOfRotActive() || WorldEffectServerEvents.isBloodMoonActive();

        if (WorldEffectClientEvents.isWorldOfRotActive())
            HudClientEvents.showTemporaryMessage(I18n.get("abilities.reignofnether.world_of_rot.already_active"));
        else if (WorldEffectClientEvents.isBloodMoonActive())
            HudClientEvents.showTemporaryMessage(I18n.get("abilities.reignofnether.world_of_rot.blood_moon_active"));
        else
            return false;
        return true;
    }

    // is this owner an enemy of the player who cast the active World of Rot?
    public static boolean isEnemyOfWorldOfRot(boolean isClientSide, String ownerName) {
        return isClientSide ? WorldEffectClientEvents.isEnemyOfWorldOfRot(ownerName) :
                WorldEffectServerEvents.isEnemyOfWorldOfRot(ownerName);
    }

    private void startCasting(Level level, Unit unitUsing) {
        if (showErrorIfWorldEffectActive(level.isClientSide()))
            return;
        ((WitherbornUnit) unitUsing).getCastWorldOfRotGoal().setAbility(this);
        ((WitherbornUnit) unitUsing).getCastWorldOfRotGoal().startCasting();
    }

    @Override
    public void use(Level level, Unit unitUsing, BlockPos targetBp) {
        startCasting(level, unitUsing);
    }

    @Override
    public void use(Level level, Unit unitUsing, LivingEntity targetEntity) {
        startCasting(level, unitUsing);
    }
}
