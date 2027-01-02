package com.solegendary.reignofnether.building.buildings.piglins;

import com.solegendary.reignofnether.ability.abilities.SelectGuard;
import com.solegendary.reignofnether.api.ReignOfNetherRegistries;
import com.solegendary.reignofnether.building.Building;
import com.solegendary.reignofnether.building.BuildingClientEvents;
import com.solegendary.reignofnether.building.BuildingPlaceButton;
import com.solegendary.reignofnether.building.BuildingPlacement;
import com.solegendary.reignofnether.building.BuildingUtils;
import com.solegendary.reignofnether.building.Buildings;
import com.solegendary.reignofnether.building.GuardedTowerAddon;
import com.solegendary.reignofnether.building.addon.GarrisonableBuildingAddon;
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

// a tower with a guardian blaze. Garrisoned blazes are accurate and shoot their firewall shots from the base of the tower
public class BlazingWatchtower extends Building implements GuardedTowerAddon {
    public final static int MAX_OCCUPANTS = 4;

    public final static String buildingName = "Blazing Watchtower";
    public final static String structureName = "blazing_watchtower";
    public final static ResourceCost cost = ResourceCosts.BLAZING_WATCHTOWER;

    // the structure has more blocks than a Watchtower (193 vs 180), so build slightly faster to take the same time overall
    private final static float BUILD_TIME_MODIFIER = 180f / 193f;

    // the top two layers (railing and invisible barriers) can't be destroyed
    private final static int FIRST_INDESTRUCTIBLE_Y = 12;

    public BlazingWatchtower() {
        super(structureName, cost, false);
        this.name = buildingName;
        this.portraitBlock = Blocks.RED_NETHER_BRICKS;
        this.icon = ResourceLocation.fromNamespaceAndPath("minecraft", "textures/block/red_nether_bricks.png");

        this.buildTimeModifier = BUILD_TIME_MODIFIER;
        this.maxHealth = 300d;

        this.startingBlockTypes.add(Blocks.NETHER_BRICKS);
        this.startingBlockTypes.add(Blocks.NETHER_BRICK_STAIRS);

        this.abilities.add(new SelectGuard(), Keybindings.abilitySlot1);

        setActiveAddon(GarrisonableBuildingAddon.class, this, true);
    }

    public BuildingPlaceButton getBuildButton(Keybinding hotkey) {
        ResourceLocation key = ReignOfNetherRegistries.BUILDING.getKey(this);
        String name = key != null ? Component.translatable("buildings." + getFaction().getName() + "." + key.getNamespace() + "." + key.getPath()).getString() : buildingName;
        return new BuildingPlaceButton(
            name,
            ResourceLocation.fromNamespaceAndPath("minecraft", "textures/block/red_nether_bricks.png"),
            hotkey,
            () -> BuildingClientEvents.getBuildingToPlace() == Buildings.BLAZING_WATCHTOWER,
            () -> false,
            () -> BuildingClientEvents.hasFinishedBuilding(Buildings.FLAME_SANCTUARY) ||
                    ResearchClient.hasCheat("modifythephasevariance"),
            List.of(
                    Component.translatable("buildings.reignofnether.blazing_watchtower").withStyle(Style.EMPTY.withBold(true)).getVisualOrderText(),
                    ResourceCosts.getFormattedCost(cost),
                    fcs(""),
                    Component.translatable("buildings.reignofnether.blazing_watchtower.tooltip1").getVisualOrderText(),
                    Component.translatable("buildings.reignofnether.blazing_watchtower.tooltip2").getVisualOrderText(),
                    Component.translatable("buildings.reignofnether.blazing_watchtower.tooltip3").getVisualOrderText(),
                    fcs(""),
                    Component.translatable("buildings.reignofnether.blazing_watchtower.tooltip4", MAX_OCCUPANTS).getVisualOrderText(),
                    fcs(""),
                    Component.translatable("buildings.reignofnether.blazing_watchtower.tooltip5").getVisualOrderText()
            ),
            this
        );
    }

    // don't use this for abilities as it may not be balanced
    public int getAttackRange() { return 24; }

    // bonus for units attacking garrisoned units
    public int getExternalAttackRangeBonus() { return 10; }

    // on the platform, above the trapdoor covering the lava
    @Override
    public BlockPos getEntryPosition(BuildingPlacement placement) {
        return placement.originPos.offset(BuildingUtils.rotatePos(new BlockPos(2,13,2), placement.rotation));
    }

    // the tower is fully walled so units leave just outside its north wall
    @Override
    public BlockPos getExitPosition(BuildingPlacement placement) {
        return placement.originPos.offset(BuildingUtils.rotatePos(new BlockPos(2,1,-1), placement.rotation));
    }

    // where firewall shots come from: the centre of the tower's base
    public BlockPos getFirewallShotOrigin(BuildingPlacement placement) {
        return placement.originPos.offset(BuildingUtils.rotatePos(new BlockPos(2,1,2), placement.rotation));
    }

    @Override
    public int getCapacity() { return MAX_OCCUPANTS; }

    @Override
    public EntityType<? extends Mob> getGuardEntityType() { return EntityRegistrar.BLAZE_UNIT.get(); }

    @Override
    public void onBuilt(BuildingPlacement placement) {
        super.onBuilt(placement);
        if (placement.getLevel() instanceof ServerLevel serverLevel)
            spawnGuard(serverLevel, placement);
    }

    public boolean canDestroyBlock(BlockPos relativeBp, BuildingPlacement placement) {
        return relativeBp.getY() < FIRST_INDESTRUCTIBLE_Y;
    }
}
