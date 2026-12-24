package com.solegendary.reignofnether.unit.goals;

import com.solegendary.reignofnether.building.BuildingPlacement;
import com.solegendary.reignofnether.unit.units.villagers.CobbleColossusUnit;

// The Cobble Colossus' attack on buildings: it keeps track of the target like any other building attacker, but rather than
// breaking blocks directly it does a ground attack (slam) at the edge of the building
public class CobbleColossusAttackBuildingGoal extends MeleeAttackBuildingGoal {
    // how close to the edge position to stand, so that the building ends up well inside the slam area
    private static final float REACH = CobbleColossusUnit.SLAM_START_OFFSET + 1.0f;

    private final CobbleColossusUnit colossus;

    public CobbleColossusAttackBuildingGoal(CobbleColossusUnit colossus) {
        super(colossus);
        this.colossus = colossus;
    }

    // the colossus' attack goal does the walking, so never let this run as a move goal
    @Override
    public boolean canUse() { return false; }

    @Override
    public boolean canContinueToUse() { return false; }

    @Override
    public void start() { }

    @Override
    public void tick() {
        if (buildingTarget == null)
            return;
        if (buildingTarget.getBlocksPlaced() <= 0) {
            stopAttacking();
            return;
        }
        colossus.getAttackGoal().tickGroundAttack(buildingTarget.getClosestGroundPos(colossus.getOnPos(), 1), REACH, buildingTarget);
    }

    public void damageBuilding(BuildingPlacement building) {
        building.damage(colossus.getUnitAttackDamage() * building.getMeleeDamageMult() * colossus.getBuildingDamageMultiplier());
        building.lastAttacker = colossus;
    }
}
