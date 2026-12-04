package com.solegendary.reignofnether.unit.units.piglins;

import com.solegendary.reignofnether.ReignOfNether;
import com.solegendary.reignofnether.building.BuildingClientEvents;
import com.solegendary.reignofnether.building.Buildings;
import com.solegendary.reignofnether.building.buildings.placements.CustomBuildingPlacement;
import com.solegendary.reignofnether.building.buildings.placements.ProductionPlacement;
import com.solegendary.reignofnether.building.production.HeroProductionItem;
import com.solegendary.reignofnether.building.production.IUnitProductionItem;
import com.solegendary.reignofnether.building.production.StartProductionButton;
import com.solegendary.reignofnether.gamerules.GameruleClient;
import com.solegendary.reignofnether.hud.buttons.UnitSpawnButton;
import com.solegendary.reignofnether.keybinds.Keybinding;
import com.solegendary.reignofnether.registrars.EntityRegistrar;
import com.solegendary.reignofnether.registrars.GameRuleRegistrar;
import com.solegendary.reignofnether.resources.ResourceCost;
import com.solegendary.reignofnether.resources.ResourceCosts;
import com.solegendary.reignofnether.unit.interfaces.HeroUnit;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import static com.solegendary.reignofnether.util.MiscUtil.fcs;

public class WitherbornProd extends HeroProductionItem implements IUnitProductionItem {

    public final static String itemName = "Witherborn";
    public final static ResourceCost cost = ResourceCosts.WITHERBORN;

    public WitherbornProd() {
        super(cost, itemName, ResourceLocation.fromNamespaceAndPath(ReignOfNether.MOD_ID, "textures/mobheads/witherborn.png"));
        this.onComplete = (Level level, ProductionPlacement placement) -> {
            if (!level.isClientSide())
                placement.produceUnit((ServerLevel) level, EntityRegistrar.WITHERBORN_UNIT.get(), placement.ownerName, true);
        };
    }

    @Override
    protected EntityType<? extends HeroUnit> getHeroEntityType() {
        return EntityRegistrar.WITHERBORN_UNIT.get();
    }

    // serverside check; the clientside equivalent is hiding the button
    @Override
    @Nullable
    public String getProduceErrorMsg(ProductionPlacement pp) {
        if (!pp.level.isClientSide() && !pp.level.getGameRules().getBoolean(GameRuleRegistrar.BETA_FEATURES))
            return "hud.reignofnether.error.beta_features";
        return super.getProduceErrorMsg(pp);
    }

    public UnitSpawnButton getPlaceButton() {
        return new UnitSpawnButton(
                itemName,
                iconRl,
                List.of(
                        Component.translatable("entity.reignofnether.witherborn_unit")
                            .append(Component.literal(" ("))
                            .append(Component.translatable("hud.units.reignofnether.hero"))
                            .append(Component.literal(")"))
                            .withStyle(Style.EMPTY.withBold(true))
                            .getVisualOrderText(),
                        FormattedCharSequence.EMPTY,
                        Component.translatable("entity.reignofnether.witherborn_unit.tooltip1").getVisualOrderText(),
                        Component.translatable("entity.reignofnether.witherborn_unit.tooltip2").getVisualOrderText()
                )
        );
    }

    public StartProductionButton getStartButton(ProductionPlacement prodBuilding, Keybinding hotkey) {
        ArrayList<FormattedCharSequence> tooltips = new ArrayList<>(List.of(
                Component.translatable("entity.reignofnether.witherborn_unit").append(Component.literal(" (")).append(Component.translatable("hud.units.reignofnether.hero")).append(Component.literal(")")).withStyle(Style.EMPTY.withBold(true)).getVisualOrderText(),
                ResourceCosts.getFormattedCost(cost),
                ResourceCosts.getFormattedPopAndTime(cost),
                fcs(""),
                Component.translatable("entity.reignofnether.witherborn_unit.tooltip1").getVisualOrderText(),
                Component.translatable("entity.reignofnether.witherborn_unit.tooltip2").getVisualOrderText()
        ));
        tooltips.addAll(getAdditionalHeroTooltips());

        StartProductionButton button = super.getStartButton(prodBuilding, hotkey, tooltips);

        // on top of the usual hero rules: hidden unless betaFeatures is on, and requires a Wither Shrine
        Supplier<Boolean> heroHidden = button.isHidden;
        Supplier<Boolean> heroEnabled = button.isEnabled;
        button.isHidden = () -> !GameruleClient.betaFeatures || heroHidden.get();
        button.isEnabled = () -> heroEnabled.get() &&
                (BuildingClientEvents.hasFinishedBuilding(Buildings.WITHER_SHRINE) || prodBuilding instanceof CustomBuildingPlacement);
        return button;
    }
}
