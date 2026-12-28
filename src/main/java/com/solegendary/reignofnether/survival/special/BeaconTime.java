package com.solegendary.reignofnether.survival.special;

import com.solegendary.reignofnether.resources.ResourceCost;
import com.solegendary.reignofnether.resources.ResourceCosts;
import com.solegendary.reignofnether.survival.SurvivalClientEvents;
import com.solegendary.reignofnether.survival.SurvivalServerEvents;

// upgrading a beacon by one tier takes 60 seconds in wave defense; other modes keep the mod's own time
public class BeaconTime {
    private static final int SECONDS = 60;

    // both sides use this for the queue and its progress
    public static ResourceCost cost(ResourceCost normal, boolean clientSide) {
        return isBeaconTier(normal) && (clientSide ? SurvivalClientEvents.isEnabled : SurvivalServerEvents.isEnabled()) ?
                faster(normal) : normal;
    }

    // for the button's tooltip
    public static ResourceCost shown(ResourceCost normal) { return cost(normal, true); }

    private static boolean isBeaconTier(ResourceCost c) {
        return c != null && (c == ResourceCosts.RESEARCH_BEACON_LEVEL1 || c == ResourceCosts.RESEARCH_BEACON_LEVEL2 ||
                c == ResourceCosts.RESEARCH_BEACON_LEVEL3 || c == ResourceCosts.RESEARCH_BEACON_LEVEL4 || c == ResourceCosts.RESEARCH_BEACON_LEVEL5);
    }

    private static ResourceCost faster(ResourceCost c) { return ResourceCost.Research(c.food, c.wood, c.ore, SECONDS); }
}
