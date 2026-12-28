package com.solegendary.reignofnether.building.production;

import com.solegendary.reignofnether.ability.heroAbilities.witherborn.WorldOfRot;
import com.solegendary.reignofnether.building.BuildingUtils;
import com.solegendary.reignofnether.building.*;
import com.solegendary.reignofnether.building.buildings.placements.ProductionPlacement;
import com.solegendary.reignofnether.debug.RtsDebugClientEvents;
import com.solegendary.reignofnether.gamerules.GameruleClient;
import com.solegendary.reignofnether.keybinds.Keybinding;
import com.solegendary.reignofnether.player.PlayerServerEvents;
import com.solegendary.reignofnether.player.RTSPlayer;
import com.solegendary.reignofnether.player.RTSPlayerScoresEnum;
import com.solegendary.reignofnether.research.ResearchClient;
import com.solegendary.reignofnether.research.ResearchServerEvents;
import com.solegendary.reignofnether.resources.ResourceCost;
import com.solegendary.reignofnether.resources.Resources;
import com.solegendary.reignofnether.resources.ResourcesServerEvents;
import com.solegendary.reignofnether.survival.special.BeaconTime;
import com.solegendary.reignofnether.unit.UnitClientEvents;
import com.solegendary.reignofnether.unit.UnitServerEvents;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;
import java.util.function.BiConsumer;

// units and/or research tech that a ProductionBuilding can produce
public abstract class ProductionItem {

    public ResourceCost defaultCost;
    public BiConsumer<Level, ProductionPlacement> onComplete;
    public ProdDupeRule dupeRule;

    public ProductionItem(ResourceCost cost, ProdDupeRule dupeRule, BiConsumer<Level, ProductionPlacement> onComplete) {
        this.defaultCost = cost;
        this.dupeRule = dupeRule;
        this.onComplete = onComplete;
    }

    public ProductionItem(ResourceCost cost, ProdDupeRule dupeRule) {
        this.defaultCost = cost;
        this.dupeRule = dupeRule;
    }

    public ProductionItem(ResourceCost cost) {
        this.defaultCost = cost;
        this.dupeRule = ProdDupeRule.ALLOW;
    }

    // is the player allowed to start this production item?
    public boolean canProduce(ProductionPlacement pp) {
        return getProduceErrorMsg(pp) == null;
    }

    @Nullable
    public String getProduceErrorMsg(ProductionPlacement pp) {
        return null;
    }

    // allows for dynamic costs in subclasses
    public ResourceCost getCost(boolean isClientSide, String ownerName) {
        return BeaconTime.cost(defaultCost, isClientSide);
    }

    public abstract String getItemName();

    // other items that are started via this item's button, so any building which offers this item must also accept them
    public List<ProductionItem> getLinkedItems() {
        return List.of();
    }

    public boolean canAfford(ProductionPlacement pp) {
        for (Resources resources : ResourcesServerEvents.resourcesList)
            if (resources.ownerName.equals(pp.ownerName))
                return (resources.food >= getCost(pp.getLevel().isClientSide(), pp.ownerName).food &&
                        resources.wood >= getCost(pp.getLevel().isClientSide(), pp.ownerName).wood &&
                        resources.ore >= getCost(pp.getLevel().isClientSide(), pp.ownerName).ore &&
                        canAffordPopulation(pp));
        return false;
    }

    public boolean canAffordPopulation(ProductionPlacement pp) {
        if (getCost(pp.getLevel().isClientSide(), pp.ownerName).population == 0)
            return true;

        int currentPop = UnitServerEvents.getCurrentPopulation(pp.ownerName);
        int popSupply = BuildingServerEvents.getTotalPopulationSupply(pp.ownerName);

        for (Resources resources : ResourcesServerEvents.resourcesList)
            if (resources.ownerName.equals(pp.ownerName))
                return (currentPop + getCost(pp.getLevel().isClientSide(), pp.ownerName).population) <= popSupply;
        return false;
    }

    // check we didn't dip below pop supply after starting production
    public boolean isBelowPopulationSupply(ProductionPlacement pp) {
        if (getCost(pp.getLevel().isClientSide(), pp.ownerName).population == 0)
            return true;

        int currentPop;
        int popSupply;
        if (pp.getLevel().isClientSide()) {
            currentPop = UnitClientEvents.getCurrentPopulation(pp.ownerName);
            popSupply = BuildingClientEvents.getTotalPopulationSupply(pp.ownerName);
        } else {
            currentPop = UnitServerEvents.getCurrentPopulation(pp.ownerName);
            popSupply = BuildingServerEvents.getTotalPopulationSupply(pp.ownerName);
        }
        return currentPop <= popSupply;
    }

    public boolean isBelowMaxPopulation(ProductionPlacement pp) {
        if (getCost(pp.getLevel().isClientSide(), pp.ownerName).population == 0)
            return true;

        int currentPop = UnitServerEvents.getCurrentPopulation(pp.ownerName);

        for (Resources resources : ResourcesServerEvents.resourcesList) {
            if (resources.ownerName.equals(pp.ownerName)) {
                if (pp.getLevel().isClientSide())
                    return (currentPop + getCost(pp.getLevel().isClientSide(), pp.ownerName).population) <= GameruleClient.maxPopulation;
                else
                    return (currentPop + getCost(pp.getLevel().isClientSide(), pp.ownerName).population) <= UnitServerEvents.maxPopulation;
            }
        }
        return false;
    }

    // some items (eg. research) are enabled only if the item doesn't exist in any existing clientside queue
    public boolean itemIsBeingProduced(String ownerName) {
        return itemIsBeingProduced(true, ownerName);
    }

    public boolean itemIsBeingProduced(boolean isClientSide, String ownerName) {
        List<BuildingPlacement> buildings = BuildingUtils.getBuildingsList(isClientSide);

        for (BuildingPlacement building : buildings)
            if (building.ownerName.equals(ownerName) && building instanceof ProductionPlacement prodBuilding)
                for (ActiveProduction prodItem : prodBuilding.productionQueue)
                    if (prodItem.item == this)
                        return true;
        return false;
    }

    // check if this is being produced at one particular building
    public boolean itemIsBeingProducedAt(ProductionPlacement pp) {
        return itemIsBeingProducedAt(true, pp);
    }

    public boolean itemIsBeingProducedAt(boolean isClientSide, ProductionPlacement pp) {
        List<BuildingPlacement> buildings = BuildingUtils.getBuildingsList(isClientSide);

        for (BuildingPlacement building : buildings)
            if (building == pp)
                for (ActiveProduction prodItem : pp.productionQueue)
                    if (prodItem.item == this)
                        return true;
        return false;
    }

    // Button object to build
    public StartProductionButton getStartButton(ProductionPlacement prodBuilding, Keybinding keybinding) {
        return null;
    }
    // Button object to show in-progress items
    // firstItem means this button will cancel the currently-building item
    public StopProductionButton getCancelButton(ProductionPlacement prodBuilding, boolean first) {
        return null;
    }

    public void recordScore(ProductionPlacement placement) {
        if (!placement.getLevel().isClientSide()) {
            RTSPlayer rtsPlayer = PlayerServerEvents.getRTSPlayer(placement.ownerName);
            if (rtsPlayer != null) {
                rtsPlayer.scores.addToScore(RTSPlayerScoresEnum.TOTAL_UNITS_PRODUCED);
                if (List.of(
                        ProductionItems.VILLAGER,
                        ProductionItems.ZOMBIE_VILLAGER,
                        ProductionItems.GRUNT
                ).contains(this))
                    rtsPlayer.scores.addToScore(RTSPlayerScoresEnum.WORKER_UNITS_PRODUCED);
                else
                    rtsPlayer.scores.addToScore(RTSPlayerScoresEnum.MILITARY_UNITS_PRODUCED);
            }
        }
    }

    // return true if the tick finished
    public boolean tick(ProductionPlacement placement, ActiveProduction active) {
        if (active.ticksLeft > 0 && isBelowPopulationSupply(placement) && placement.isBuilt) {
            if ((placement.getLevel().isClientSide() && ResearchClient.hasCheat("warpten")) ||
                (!placement.getLevel().isClientSide() && ResearchServerEvents.playerHasCheat(placement.ownerName, "warpten"))) {
                if (placement.getLevel().isClientSide())
                    active.ticksLeft -= (RtsDebugClientEvents.getCappedTPS() / 20D) * 10;
                else
                    active.ticksLeft -= 10;
            }
            else {
                // enemies of an active World of Rot produce slower (checked on both sides so the client's progress matches)
                float speedMult = WorldOfRot.isEnemyOfWorldOfRot(placement.getLevel().isClientSide(), placement.ownerName) ?
                        WorldOfRot.BUILDING_PRODUCTION_SPEED_MULT : 1f;
                if (placement.getLevel().isClientSide())
                    active.ticksLeft -= (RtsDebugClientEvents.getCappedTPS() / 20D) * speedMult;
                else
                    active.ticksLeft -= speedMult;
            }

            if (active.ticksLeft < 0)
                active.ticksLeft = 0;
        }
        if (!placement.level.isClientSide() && active.ticksLeft <= 0 && isBelowPopulationSupply(placement) && !active.completed) {
            active.complete(placement);
            return true;
        }
        return false;
    }


}
