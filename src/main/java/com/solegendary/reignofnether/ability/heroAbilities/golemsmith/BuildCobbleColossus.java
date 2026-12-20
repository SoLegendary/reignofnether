package com.solegendary.reignofnether.ability.heroAbilities.golemsmith;

import com.solegendary.reignofnether.ReignOfNether;
import com.solegendary.reignofnether.ability.AbilityClientboundPacket;
import com.solegendary.reignofnether.ability.HeroAbility;
import com.solegendary.reignofnether.building.BuildingServerEvents;
import com.solegendary.reignofnether.building.Buildings;
import com.solegendary.reignofnether.building.BuildingPlacement;
import com.solegendary.reignofnether.building.buildings.placements.CobbleColossusPlacement;
import com.solegendary.reignofnether.cursor.CursorClientEvents;
import com.solegendary.reignofnether.hud.buttons.AbilityButton;
import com.solegendary.reignofnether.hud.buttons.Button;
import com.solegendary.reignofnether.keybinds.Keybinding;
import com.solegendary.reignofnether.resources.ResourceCost;
import com.solegendary.reignofnether.unit.UnitAction;
import com.solegendary.reignofnether.unit.interfaces.HeroUnit;
import com.solegendary.reignofnether.unit.interfaces.Unit;
import com.solegendary.reignofnether.unit.units.villagers.CobbleColossusUnit;
import com.solegendary.reignofnether.unit.units.villagers.GolemSmithUnit;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Rotation;

import java.util.List;

import static com.solegendary.reignofnether.util.MiscUtil.fcs;
import static com.solegendary.reignofnether.util.MiscUtil.fcsIcons;

// ultimate: places a Cobble Colossus building (see CobbleColossusBuilding) at the targeted ground position for
// the Golem Smith to build; cost and cooldown incurred on placement
public class BuildCobbleColossus extends HeroAbility {

    public static final int MANA_COST = 120;
    public static final int CD_MAX_SECONDS = 120;

    public BuildCobbleColossus() {
        super(1, MANA_COST, UnitAction.COBBLE_COLOSSUS, CD_MAX_SECONDS * ResourceCost.TICKS_PER_SECOND, 32, 0, false);
        this.showRangeCircle = false;
    }

    // cooldown is frozen while this owner's colossus is still alive
    @Override
    public boolean isCooldownPaused(Unit unit) {
        return CobbleColossusUnit.isAlive(((Entity) unit).level().isClientSide(), unit.getOwnerName());
    }

    @Override
    public AbilityButton getButton(Keybinding hotkey, Unit unit) {
        if (!(unit instanceof HeroUnit hero)) return null;
        AbilityButton button = new AbilityButton("Cobble Colossus",
                ResourceLocation.fromNamespaceAndPath(ReignOfNether.MOD_ID, "textures/mobheads/cobble_colossus.png"),
                hotkey,
                () -> CursorClientEvents.getLeftClickAction() == UnitAction.COBBLE_COLOSSUS,
                () -> getRank(hero) == 0,
                () -> true,
                () -> CursorClientEvents.setLeftClickAction(UnitAction.COBBLE_COLOSSUS),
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
                ResourceLocation.fromNamespaceAndPath(ReignOfNether.MOD_ID, "textures/mobheads/cobble_colossus.png"),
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
                fcs(""),
                fcs(I18n.get("abilities.reignofnether.cobble_colossus.tooltip3"))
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
                fcs(""),
                fcs(I18n.get("abilities.reignofnether.cobble_colossus.tooltip3"))
        );
    }

    @Override
    public void use(Level level, Unit unitUsing, BlockPos targetBp) {
        if (level.isClientSide() || !(unitUsing instanceof GolemSmithUnit golemSmith) || getRank(golemSmith) < 1)
            return;

        BuildingPlacement placed = BuildingServerEvents.placeBuilding(
                Buildings.COBBLE_COLOSSUS_BUILDING,
                targetBp,
                Rotation.NONE,
                golemSmith.getOwnerName(),
                new int[0],
                false,
                false,
                false,
                false
        );
        if (!(placed instanceof CobbleColossusPlacement colossusPlacement))
            return;

        colossusPlacement.casterUnitId = golemSmith.getId();
        golemSmith.getBuildRepairGoal().setBuildingTarget(colossusPlacement);

        golemSmith.setMana(golemSmith.getMana() - getManaCost(golemSmith));
        this.setToMaxCooldown(golemSmith);
        AbilityClientboundPacket.sendSetCooldownPacket(golemSmith.getId(), this.action, this.cooldownMax);
    }
}
