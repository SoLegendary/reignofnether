package com.solegendary.reignofnether.unit.units.villagers;

import com.solegendary.reignofnether.ReignOfNether;
import com.solegendary.reignofnether.building.buildings.placements.ProductionPlacement;
import com.solegendary.reignofnether.building.production.ReviveHeroProductionItem;
import com.solegendary.reignofnether.building.production.StartProductionButton;
import com.solegendary.reignofnether.gamerules.GameruleClient;
import com.solegendary.reignofnether.keybinds.Keybinding;
import com.solegendary.reignofnether.registrars.EntityRegistrar;
import com.solegendary.reignofnether.registrars.GameRuleRegistrar;
import com.solegendary.reignofnether.unit.interfaces.HeroUnit;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;

import javax.annotation.Nullable;
import java.util.function.Supplier;

public class GolemSmithReviveProd extends ReviveHeroProductionItem {

    public GolemSmithReviveProd() {
        super(
            "Revive Golem Smith",
            ResourceLocation.fromNamespaceAndPath(ReignOfNether.MOD_ID, "textures/mobheads/golem_smith.png"),
            "entity.reignofnether.golem_smith_unit.revive"
        );
    }

    @Override
    protected EntityType<? extends HeroUnit> getHeroEntityType() {
        return EntityRegistrar.GOLEM_SMITH_UNIT.get();
    }

    // serverside check; the clientside equivalent is hiding the button
    @Override
    @Nullable
    public String getProduceErrorMsg(ProductionPlacement pp) {
        if (!pp.level.isClientSide() && !pp.level.getGameRules().getBoolean(GameRuleRegistrar.BETA_FEATURES))
            return "hud.reignofnether.error.beta_features";
        return super.getProduceErrorMsg(pp);
    }

    @Override
    public StartProductionButton getStartButton(ProductionPlacement prodBuilding, Keybinding hotkey) {
        StartProductionButton button = super.getStartButton(prodBuilding, hotkey);
        Supplier<Boolean> reviveHidden = button.isHidden;
        button.isHidden = () -> !GameruleClient.betaFeatures || reviveHidden.get();
        return button;
    }
}
