package com.solegendary.reignofnether.building.buildings.placements;

import com.solegendary.reignofnether.building.Building;
import com.solegendary.reignofnether.building.BuildingBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Rotation;

import java.util.ArrayList;

// tracks the golem smith that cast the Cobble Colossus ability to place this building, so cancelling it can
// refund that unit's mana/cooldown (see BuildingServerEvents.cancelBuilding)
public class CobbleColossusPlacement extends ProductionPlacement {
    public int casterUnitId = -1;

    public CobbleColossusPlacement(Building building, Level level, BlockPos originPos, Rotation rotation, String ownerName, ArrayList<BuildingBlock> blocks, boolean isCapitol) {
        super(building, level, originPos, rotation, ownerName, blocks, isCapitol);
    }
}
