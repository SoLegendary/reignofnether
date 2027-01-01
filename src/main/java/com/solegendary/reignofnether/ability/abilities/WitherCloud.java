package com.solegendary.reignofnether.ability.abilities;

import com.solegendary.reignofnether.ReignOfNether;
import com.solegendary.reignofnether.ability.Ability;
import com.solegendary.reignofnether.building.production.ProductionItems;
import com.solegendary.reignofnether.hud.buttons.AbilityButton;
import com.solegendary.reignofnether.keybinds.Keybinding;
import com.solegendary.reignofnether.research.ResearchClient;
import com.solegendary.reignofnether.resources.ResourceCost;
import com.solegendary.reignofnether.unit.UnitAction;
import com.solegendary.reignofnether.unit.UnitClientEvents;
import com.solegendary.reignofnether.unit.interfaces.Unit;
import com.solegendary.reignofnether.unit.units.piglins.WitherSkeletonUnit;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;

import java.util.List;
import static com.solegendary.reignofnether.util.MiscUtil.fcs;
import static com.solegendary.reignofnether.util.MiscUtil.fcsIcons;

public class WitherCloud extends Ability {

    private static final int CD_MAX_SECONDS = 50;
    private static final int DURATION_SECONDS = 15;

    public WitherCloud() {
        super(
                UnitAction.WITHER_CLOUD,
                CD_MAX_SECONDS * ResourceCost.TICKS_PER_SECOND,
                0,
                0,
                false,
                true
        );
        this.autocastEnableAction = UnitAction.WITHER_CLOUD_AUTOCAST_ENABLE;
        this.autocastDisableAction = UnitAction.WITHER_CLOUD_AUTOCAST_DISABLE;
        this.setDefaultAutocast(false);
    }

    @Override
    public AbilityButton getButton(Keybinding hotkey, Unit unit) {
        if (!(unit instanceof WitherSkeletonUnit witherSkeletonUnit))
            return null;
        return new AbilityButton(
                "Death Cloud",
                ResourceLocation.fromNamespaceAndPath(ReignOfNether.MOD_ID, "textures/icons/abilities/wither_cloud.png"),
                hotkey,
                () -> witherSkeletonUnit.deathCloudTicks > 0 || isAutocasting(unit),
                () -> !ResearchClient.hasResearch(ProductionItems.RESEARCH_WITHER_CLOUDS),
                () -> true,
                () -> UnitClientEvents.sendUnitCommand(UnitAction.WITHER_CLOUD),
                () -> toggleAutocast(unit),
                List.of(
                        fcs(I18n.get("abilities.reignofnether.wither_cloud")),
                        fcsIcons("\uE004  " + CD_MAX_SECONDS + "s"),
                        fcs(""),
                        fcs(I18n.get("abilities.reignofnether.wither_cloud.tooltip1")),
                        fcs(I18n.get("abilities.reignofnether.wither_cloud.tooltip2", DURATION_SECONDS)),
                        fcs(""),
                        fcs(I18n.get("abilities.reignofnether.autocast"))
                ),
                this,
                unit
        );
    }

    @Override
    public void use(Level level, Unit unitUsing, BlockPos targetBp) {
        WitherSkeletonUnit witherSkeletonUnit = (WitherSkeletonUnit) unitUsing;
        witherSkeletonUnit.deathCloudTicks = DURATION_SECONDS * ResourceCost.TICKS_PER_SECOND;
        this.setToMaxCooldown(unitUsing);
    }
}
