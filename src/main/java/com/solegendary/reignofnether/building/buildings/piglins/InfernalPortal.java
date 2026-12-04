package com.solegendary.reignofnether.building.buildings.piglins;

import static com.solegendary.reignofnether.building.BuildingUtils.getAbsoluteBlockData;

import com.solegendary.reignofnether.api.ReignOfNetherRegistries;
import com.solegendary.reignofnether.building.BuildingClientEvents;
import com.solegendary.reignofnether.building.BuildingPlaceButton;
import com.solegendary.reignofnether.building.BuildingPlacement;
import com.solegendary.reignofnether.building.Buildings;
import com.solegendary.reignofnether.building.NetherZone;
import com.solegendary.reignofnether.building.addon.NetherConvertingAddon;
import com.solegendary.reignofnether.building.buildings.placements.PortalPlacement;
import com.solegendary.reignofnether.building.production.ProductionBuilding;
import com.solegendary.reignofnether.building.production.ProductionItems;
import com.solegendary.reignofnether.gamerules.GameruleClient;
import com.solegendary.reignofnether.keybinds.Keybinding;
import com.solegendary.reignofnether.keybinds.Keybindings;
import com.solegendary.reignofnether.research.ResearchClient;
import com.solegendary.reignofnether.resources.ResourceCost;
import com.solegendary.reignofnether.resources.ResourceCosts;
import com.solegendary.reignofnether.sandbox.SandboxClientEvents;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;

import java.util.List;

public class InfernalPortal extends ProductionBuilding implements NetherConvertingAddon {

    public final static String buildingName = "Infernal Portal";
    public final static String structureName = "infernal_portal";
    public final static ResourceCost cost = ResourceCosts.INFERNAL_PORTAL;

    public InfernalPortal() {
        super(structureName, cost, false);
        this.name = buildingName;
        this.portraitBlock = Blocks.CRYING_OBSIDIAN;
        this.icon = ResourceLocation.fromNamespaceAndPath("minecraft", "textures/block/crying_obsidian.png");

        this.startingBlockTypes.add(Blocks.NETHER_BRICKS);

        this.buildTimeModifier = 1.2f;
        this.maxHealth = 240d;

        this.productions.add(ProductionItems.PIGLIN_MERCHANT, Keybindings.abilitySlot1);
        this.productions.add(ProductionItems.PIGLIN_MERCHANT_REVIVE, Keybindings.abilitySlot1);
        this.productions.add(ProductionItems.WILDFIRE, Keybindings.abilitySlot2);
        this.productions.add(ProductionItems.WILDFIRE_REVIVE, Keybindings.abilitySlot2);
        this.productions.add(ProductionItems.WITHERBORN, Keybindings.abilitySlot3); // gated behind the betaFeatures gamerule
        this.productions.add(ProductionItems.WITHERBORN_REVIVE, Keybindings.abilitySlot3);

        setActiveAddon(NetherConvertingAddon.class, this, true);
    }


    @Override
    public PortalPlacement createBuildingPlacement(Level level, BlockPos pos, Rotation rotation, String ownerName) {
        PortalPlacement pp = new PortalPlacement(this, level, pos, rotation, ownerName, getAbsoluteBlockData(getRelativeBlockData(level), level, pos, rotation), false);
        pp.allowProdWhileBuilding = true;
        return pp;
    }

    public BuildingPlaceButton getBuildButton(Keybinding hotkey) {
        ResourceLocation key = ReignOfNetherRegistries.BUILDING.getKey(this);
        String name = key != null ? Component.translatable("buildings." + getFaction().getName() + "." + key.getNamespace() + "." + key.getPath()).getString() : buildingName;
        return new BuildingPlaceButton(
                name,
                ResourceLocation.fromNamespaceAndPath("minecraft", "textures/block/crying_obsidian.png"),
                hotkey,
                () -> BuildingClientEvents.getBuildingToPlace() == Buildings.INFERNAL_PORTAL,
                () -> !SandboxClientEvents.isSandboxPlayer() && GameruleClient.allowedHeroes <= 0,
                () -> BuildingClientEvents.hasFinishedBuilding(Buildings.CENTRAL_PORTAL) ||
                        ResearchClient.hasCheat("modifythephasevariance"),
                List.of(
                        Component.translatable("buildings.reignofnether.infernal_portal").withStyle(Style.EMPTY.withBold(true)).getVisualOrderText(),
                        ResourceCosts.getFormattedCost(cost),
                        FormattedCharSequence.EMPTY,
                        Component.translatable("buildings.reignofnether.infernal_portal.tooltip1").getVisualOrderText(),
                        Component.translatable("buildings.reignofnether.infernal_portal.tooltip2").getVisualOrderText()
                ),
                this
        );
    }

    @Override
    public void onBuilt(BuildingPlacement buildingPlacement) {
        super.onBuilt(buildingPlacement);
        setNetherZone(buildingPlacement, new NetherZone(buildingPlacement.centrePos.offset(0, -2, 0), getMaxNetherRange(buildingPlacement), getStartingNetherRange(buildingPlacement)), true);
    }

    @Override
    public double getMaxNetherRange(BuildingPlacement placement) {
        return 20;
    }

    @Override
    public double getStartingNetherRange(BuildingPlacement placement) {
        return 3;
    }

    @Override
    public BlockPos getIndoorSpawnPoint(ServerLevel level, BuildingPlacement placement) {
        return super.getIndoorSpawnPoint(level, placement).below().below();
    }
}