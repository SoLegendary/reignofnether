package com.solegendary.reignofnether.building.buildings.villagers;

import com.solegendary.reignofnether.building.Building;
import com.solegendary.reignofnether.building.BuildingClientEvents;
import com.solegendary.reignofnether.building.BuildingPlaceButton;
import com.solegendary.reignofnether.building.BuildingPlacement;
import com.solegendary.reignofnether.building.BuildingServerEvents;
import com.solegendary.reignofnether.building.BuildingUtils;
import com.solegendary.reignofnether.building.buildings.placements.CobbleColossusPlacement;
import com.solegendary.reignofnether.building.production.ProductionBuilding;
import com.solegendary.reignofnether.keybinds.Keybinding;
import com.solegendary.reignofnether.registrars.EntityRegistrar;
import com.solegendary.reignofnether.resources.ResourceCost;
import com.solegendary.reignofnether.resources.ResourceCosts;
import com.solegendary.reignofnether.unit.interfaces.Unit;
import com.solegendary.reignofnether.unit.units.villagers.CobbleColossusUnit;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;

import java.util.List;

// placeholder structure placed by the Golem Smith's Cobble Colossus ability (see CobbleColossus ability);
// never shown in the normal build menu, so getBuildButton is permanently hidden
public class CobbleColossusBuilding extends ProductionBuilding {

    public final static String buildingName = "Cobble Colossus";
    public final static String structureName = "cobble_colossus";
    public final static ResourceCost cost = ResourceCosts.COBBLE_COLOSSUS_BUILDING;

    public CobbleColossusBuilding() {
        super(structureName, cost, false);
        this.name = buildingName;
        this.portraitBlock = Blocks.COBBLESTONE;
        this.icon = ResourceLocation.fromNamespaceAndPath("minecraft", "textures/block/cobblestone.png");

        this.buildTimeModifier = 2.73f; // ~30s when built by a Golem Smith alone

        this.maxHealth = 200f;

        this.startingBlockTypes.add(Blocks.COBBLESTONE);
    }

    // used by the Cobble Colossus ability to pause its cooldown while one is still being built
    public static boolean isOwned(boolean isClientSide, String ownerName) {
        List<BuildingPlacement> buildings = isClientSide ? BuildingClientEvents.getBuildings() : BuildingServerEvents.getBuildings();
        for (BuildingPlacement placement : buildings) {
            if (placement.getBuilding() instanceof CobbleColossusBuilding && placement.ownerName.equals(ownerName))
                return true;
        }
        return false;
    }

    @Override
    public BuildingPlacement createBuildingPlacement(Level level, BlockPos pos, Rotation rotation, String ownerName) {
        return new CobbleColossusPlacement(this, level, pos, rotation, ownerName, BuildingUtils.getAbsoluteBlockData(this.getRelativeBlockData(level), level, pos, rotation), this.isCapitol);
    }

    @Override
    public BuildingPlaceButton getBuildButton(Keybinding hotkey) {
        // only ever placed via the Cobble Colossus ability, never from the build menu
        return new BuildingPlaceButton(buildingName,
            ResourceLocation.fromNamespaceAndPath("minecraft", "textures/block/cobblestone.png"),
            hotkey,
            () -> false,
            () -> true,
            () -> false,
            List.of(),
            this
        );
    }

    @Override
    public void onBuilt(BuildingPlacement placement) {
        if (!placement.getLevel().isClientSide()) {
            placement.destroy((ServerLevel) placement.getLevel());
            Entity entity = EntityRegistrar.COBBLE_COLOSSUS_UNIT.get().spawn((ServerLevel) placement.getLevel(),
                    (CompoundTag) null,
                    null,
                    placement.centrePos.offset(0, -1, 0),
                    MobSpawnType.SPAWNER,
                    true,
                    false
            );
            if (entity instanceof Unit unit) {
                unit.setOwnerName(placement.ownerName);
            }
            if (entity instanceof CobbleColossusUnit colossus) {
                colossus.setSummoned(true);
            }
        }
    }
}
