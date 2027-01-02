package com.solegendary.reignofnether.building;

import com.solegendary.reignofnether.building.addon.GarrisonableBuildingAddon;
import com.solegendary.reignofnether.resources.ResourceCost;
import com.solegendary.reignofnether.unit.UnitClientEvents;
import com.solegendary.reignofnether.unit.UnitServerEvents;
import com.solegendary.reignofnether.unit.interfaces.Unit;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;

import javax.annotation.Nullable;
import java.util.List;

// A garrisonable tower that comes with a single guard unit bound to it (see TowerGuardUtil for the guard's side):
// - the guard spawns garrisoned inside the tower when it is built
// - if the guard is ever missing (eg. it died), a respawn timer starts and a new guard spawns in the tower when it ends
// - the guard dies when the tower is destroyed
// All of this is based on the live state of the guard, so nothing needs to be saved with the tower
public interface GuardedTowerAddon extends GarrisonableBuildingAddon {

    int RESPAWN_TICKS = 60 * ResourceCost.TICKS_PER_SECOND;
    int NO_RESPAWN = -1; // BuildingPlacement.guardRespawnTicks while the tower's guard is alive
    int CHECK_TICKS = 20; // how often serverside we look for the guard

    EntityType<? extends Mob> getGuardEntityType();

    // the tower's guard (if it's alive and loaded), on whichever side the placement is
    @Nullable
    static LivingEntity getGuard(BuildingPlacement placement) {
        List<LivingEntity> units = placement.getLevel().isClientSide() ? UnitClientEvents.getAllUnits() : UnitServerEvents.getAllUnits();
        for (LivingEntity le : units)
            if (le instanceof Unit unit && le.isAlive() && unit.isTowerGuard() &&
                unit.getTowerGuardHome().equals(placement.originPos))
                return le;
        return null;
    }

    // serverside: spawns the guard inside the tower if it doesn't have one, returns true if successful
    default boolean spawnGuard(ServerLevel level, BuildingPlacement placement) {
        BlockPos entry = getEntryPosition(placement);
        if (entry == null || getGuard(placement) != null)
            return false;

        Mob mob = getGuardEntityType().create(level);
        if (!(mob instanceof Unit unit))
            return false;

        mob.moveTo(entry.getX() + 0.5f, entry.getY() + 0.5f, entry.getZ() + 0.5f, 0, 0);
        unit.setOwnerName(placement.ownerName);
        unit.setScenarioRoleIndex(placement.scenarioRoleIndex);
        unit.setTowerGuardHome(placement.originPos); // must be set before joining the level so the guard gets its helmet
        level.addFreshEntity(mob);
        setRespawnTicks(placement, NO_RESPAWN);
        return true;
    }

    // serverside: the tower has been destroyed
    default void killGuard(BuildingPlacement placement) {
        LivingEntity guard = getGuard(placement);
        if (guard != null)
            guard.kill();
    }

    // serverside: called every tick from BuildingPlacement
    default void tickGuard(BuildingPlacement placement, ServerLevel level) {
        if (!placement.isBuilt)
            return;
        boolean isCheckTick = level.getGameTime() % CHECK_TICKS == 0;

        if (isCheckTick) {
            if (getGuard(placement) != null)
                setRespawnTicks(placement, NO_RESPAWN);
            else if (placement.guardRespawnTicks == NO_RESPAWN)
                setRespawnTicks(placement, RESPAWN_TICKS);
        }
        if (placement.guardRespawnTicks > 0) {
            placement.guardRespawnTicks -= 1;
        } else if (placement.guardRespawnTicks == 0 && isCheckTick) {
            // wait for space in the tower if it's full
            if (!isFull(placement))
                spawnGuard(level, placement);
        }
    }

    // serverside: also syncs the new value to clients
    default void setRespawnTicks(BuildingPlacement placement, int ticks) {
        if (placement.guardRespawnTicks == ticks)
            return;
        placement.guardRespawnTicks = ticks;
        BuildingClientboundPacket.syncGuardRespawn(placement.originPos, ticks);
    }
}
