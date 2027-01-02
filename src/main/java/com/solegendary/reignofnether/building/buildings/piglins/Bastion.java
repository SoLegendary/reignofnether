package com.solegendary.reignofnether.building.buildings.piglins;

import com.solegendary.reignofnether.ability.abilities.SelectGuard;
import com.solegendary.reignofnether.api.ReignOfNetherRegistries;
import com.solegendary.reignofnether.building.BuildingClientEvents;
import com.solegendary.reignofnether.building.BuildingPlaceButton;
import com.solegendary.reignofnether.building.BuildingPlacement;
import com.solegendary.reignofnether.building.BuildingUtils;
import com.solegendary.reignofnether.building.Buildings;
import com.solegendary.reignofnether.building.GuardedTowerAddon;
import com.solegendary.reignofnether.building.addon.GarrisonableBuildingAddon;
import com.solegendary.reignofnether.building.production.ProductionBuilding;
import com.solegendary.reignofnether.building.production.ProductionItems;
import com.solegendary.reignofnether.keybinds.Keybinding;
import com.solegendary.reignofnether.keybinds.Keybindings;
import com.solegendary.reignofnether.registrars.EntityRegistrar;
import com.solegendary.reignofnether.research.ResearchClient;
import com.solegendary.reignofnether.resources.ResourceCost;
import com.solegendary.reignofnether.resources.ResourceCosts;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;

import java.util.List;
import static com.solegendary.reignofnether.util.MiscUtil.fcs;

public class Bastion extends ProductionBuilding implements GuardedTowerAddon {
    public final static int MAX_OCCUPANTS = 5;

    public final static String buildingName = "Bastion";
    public final static String structureName = "bastion";
    public final static ResourceCost cost = ResourceCosts.BASTION;

    public Bastion() {
        super(structureName, cost, false);
        this.name = buildingName;
        this.portraitBlock = Blocks.CHISELED_POLISHED_BLACKSTONE;
        this.icon = ResourceLocation.fromNamespaceAndPath("minecraft", "textures/block/chiseled_polished_blackstone.png");

        this.canSetRallyPoint = false;

        this.buildTimeModifier = 0.72f;

        this.startingBlockTypes.add(Blocks.POLISHED_BLACKSTONE);
        this.startingBlockTypes.add(Blocks.POLISHED_BLACKSTONE_BRICKS);
        this.startingBlockTypes.add(Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS);

        this.explodeChance = 0.2f;
        this.maxHealth = 320d;

        this.productions.add(ProductionItems.RESEARCH_BRUTE_SHIELDS, Keybindings.abilitySlot1);
        this.productions.add(ProductionItems.RESEARCH_GREEDY_TRIDENTS, Keybindings.abilitySlot2);
        this.productions.add(ProductionItems.RESEARCH_HEAVY_FLAILS, Keybindings.abilitySlot3);

        this.abilities.add(new SelectGuard(), Keybindings.abilitySlot4);

        setActiveAddon(GarrisonableBuildingAddon.class, this, true);
    }

    @Override
    public EntityType<? extends Mob> getGuardEntityType() { return EntityRegistrar.HEADHUNTER_UNIT.get(); }

    @Override
    public void onBuilt(BuildingPlacement placement) {
        super.onBuilt(placement);
        if (placement.getLevel() instanceof ServerLevel serverLevel)
            spawnGuard(serverLevel, placement);
    }


    public BuildingPlaceButton getBuildButton(Keybinding hotkey) {
        ResourceLocation key = ReignOfNetherRegistries.BUILDING.getKey(this);
        String name = key != null ? Component.translatable("buildings." + getFaction().getName() + "." + key.getNamespace() + "." + key.getPath()).getString() : buildingName;
	    return new BuildingPlaceButton(
                name,
                ResourceLocation.fromNamespaceAndPath("minecraft", "textures/block/chiseled_polished_blackstone.png"),
                hotkey,
                () -> BuildingClientEvents.getBuildingToPlace() == Buildings.BASTION,
                () -> false,
                () -> BuildingClientEvents.hasFinishedBuilding(Buildings.PORTAL_BASIC) ||
                        ResearchClient.hasCheat("modifythephasevariance"),
                List.of(
                        Component.translatable("buildings.reignofnether.bastion").withStyle(Style.EMPTY.withBold(true)).getVisualOrderText(),
                        ResourceCosts.getFormattedCost(cost),
                        fcs(""),
                        Component.translatable("buildings.reignofnether.bastion.tooltip1").getVisualOrderText(),
                        Component.translatable("buildings.reignofnether.bastion.tooltip2").getVisualOrderText(),
                        fcs(""),
                        Component.translatable("buildings.reignofnether.bastion.tooltip3", MAX_OCCUPANTS).getVisualOrderText(),
                        fcs(""),
                        Component.translatable("buildings.reignofnether.bastion.tooltip4").getVisualOrderText()
                ),
                this
        );
    }

    // don't use this for abilities as it may not be balanced
    public int getAttackRange() { return 24; }
    // bonus for units attacking garrisoned units
    public int getExternalAttackRangeBonus() { return 10; }

    @Override
    public boolean canDestroyBlock(BlockPos relativeBp, BuildingPlacement placement) {
        return relativeBp.getY() != 10 &&
                relativeBp.getY() != 11;
    }

    @Override
    public BlockPos getEntryPosition(BuildingPlacement placement) {
        return placement.originPos.offset(BuildingUtils.rotatePos(new BlockPos(2,11,2), placement.rotation));
    }

    @Override
    public BlockPos getExitPosition(BuildingPlacement placement) {
        return placement.originPos.offset(BuildingUtils.rotatePos(new BlockPos(2,1,2), placement.rotation));
    }

    @Override
    public int getCapacity() { return MAX_OCCUPANTS; }
}
