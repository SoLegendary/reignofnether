package com.solegendary.reignofnether.ability.heroAbilities.golemsmith;

import com.solegendary.reignofnether.ReignOfNether;
import com.solegendary.reignofnether.ability.HeroAbility;
import com.solegendary.reignofnether.building.BuildingClientEvents;
import com.solegendary.reignofnether.building.Buildings;
import com.solegendary.reignofnether.building.buildings.villagers.CobbleColossusBuilding;
import com.solegendary.reignofnether.hud.buttons.AbilityButton;
import com.solegendary.reignofnether.hud.buttons.Button;
import com.solegendary.reignofnether.keybinds.Keybinding;
import com.solegendary.reignofnether.resources.ResourceCost;
import com.solegendary.reignofnether.unit.UnitAction;
import com.solegendary.reignofnether.unit.interfaces.HeroUnit;
import com.solegendary.reignofnether.unit.interfaces.Unit;
import com.solegendary.reignofnether.unit.units.villagers.CobbleColossusUnit;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.Entity;

import java.util.List;

import static com.solegendary.reignofnether.util.MiscUtil.fcs;
import static com.solegendary.reignofnether.util.MiscUtil.fcsIcons;

// ultimate: selects the Cobble Colossus building for the normal click-to-place flow (ghost preview, rotation,
// standard server-side placement validation), exactly like any other building - see CobbleColossusBuilding.
// Mana cost and cooldown are only charged once BuildingServerEvents.placeBuilding actually succeeds for a golem
// smith with this ability ready (see its "Handle special building (Cobble Colossus)" case), not when this
// button is pressed
public class BuildCobbleColossus extends HeroAbility {

    public static final int MANA_COST = 120;
    public static final int CD_MAX_SECONDS = 120;

    public BuildCobbleColossus() {
        super(1, MANA_COST, UnitAction.COBBLE_COLOSSUS, CD_MAX_SECONDS * ResourceCost.TICKS_PER_SECOND, 32, 0, false);
        this.showRangeCircle = false;
    }

    // cooldown is frozen while this owner's colossus is still alive or being built
    @Override
    public boolean isCooldownPaused(Unit unit) {
        boolean isClientSide = ((Entity) unit).level().isClientSide();
        return CobbleColossusUnit.isAlive(isClientSide, unit.getOwnerName()) ||
                CobbleColossusBuilding.isOwned(isClientSide, unit.getOwnerName());
    }

    @Override
    public AbilityButton getButton(Keybinding hotkey, Unit unit) {
        if (!(unit instanceof HeroUnit hero)) return null;
        AbilityButton button = new AbilityButton("Cobble Colossus",
                ResourceLocation.fromNamespaceAndPath(ReignOfNether.MOD_ID, "textures/icons/abilities/cobble_colossus.png"),
                hotkey,
                () -> BuildingClientEvents.getBuildingToPlace() == Buildings.COBBLE_COLOSSUS_BUILDING,
                () -> getRank(hero) == 0,
                () -> true,
                () -> BuildingClientEvents.setBuildingToPlace(Buildings.COBBLE_COLOSSUS_BUILDING),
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
                "Cobble Colossus",
                ResourceLocation.fromNamespaceAndPath(ReignOfNether.MOD_ID, "textures/icons/abilities/cobble_colossus.png"),
                hero
        );
    }

    @Override
    public List<FormattedCharSequence> getTooltipLines(HeroUnit hero) {
        return List.of(
                fcs(I18n.get("abilities.reignofnether.cobble_colossus") + " " + rankString(hero), true),
                fcsIcons(I18n.get("abilities.reignofnether.cobble_colossus.stats", (int) cooldownMax / 20, getManaCost())),
                fcs(""),
                fcs(I18n.get("abilities.reignofnether.cobble_colossus.tooltip1")),
                fcs(I18n.get("abilities.reignofnether.cobble_colossus.tooltip2")),
                fcs(I18n.get("abilities.reignofnether.cobble_colossus.tooltip3")),
                fcs(""),
                fcs(I18n.get("abilities.reignofnether.cobble_colossus.tooltip4"))
        );
    }

    @Override
    public List<FormattedCharSequence> getRankUpTooltipLines(HeroUnit hero) {
        return List.of(
                fcs(I18n.get("abilities.reignofnether.cobble_colossus"), true),
                fcs(I18n.get("abilities.reignofnether.level_req", getLevelRequirement(hero)), getLevelReqStyle(hero)),
                fcs(""),
                fcs(I18n.get("abilities.reignofnether.cobble_colossus.tooltip1")),
                fcs(I18n.get("abilities.reignofnether.cobble_colossus.tooltip2")),
                fcs(I18n.get("abilities.reignofnether.cobble_colossus.tooltip3")),
                fcs(""),
                fcs(I18n.get("abilities.reignofnether.cobble_colossus.tooltip4"))
        );
    }
}
