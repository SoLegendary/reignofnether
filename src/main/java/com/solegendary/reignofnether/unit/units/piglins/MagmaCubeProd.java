package com.solegendary.reignofnether.unit.units.piglins;

import com.solegendary.reignofnether.ReignOfNether;
import com.solegendary.reignofnether.building.BuildingClientEvents;
import com.solegendary.reignofnether.building.Buildings;
import com.solegendary.reignofnether.building.buildings.placements.CustomBuildingPlacement;
import com.solegendary.reignofnether.building.buildings.placements.ProductionPlacement;
import com.solegendary.reignofnether.building.production.ProductionItems;
import com.solegendary.reignofnether.hud.buttons.UnitSpawnButton;
import com.solegendary.reignofnether.registrars.EntityRegistrar;
import com.solegendary.reignofnether.resources.ResourceCost;
import com.solegendary.reignofnether.resources.ResourceCosts;
import com.solegendary.reignofnether.unit.units.monsters.SlimeProd;
import com.solegendary.reignofnether.unit.units.monsters.SlimeUnit;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.EntityType;

import java.util.List;
import java.util.function.Supplier;

import static com.solegendary.reignofnether.util.MiscUtil.fcs;

public class MagmaCubeProd extends SlimeProd {

    public final static String itemName = "Magma Cube";
    public final static ResourceCost cost = ResourceCosts.MAGMA_CUBE;

    public MagmaCubeProd(int size) {
        super(
            cost,
            size,
            ResourceLocation.fromNamespaceAndPath(ReignOfNether.MOD_ID, "textures/mobheads/magma_cube.png"),
            "entity.reignofnether.magma_cube_unit",
            true
        );
    }

    @Override
    public String getItemName() {
        return MagmaCubeProd.itemName;
    }

    @Override
    protected EntityType<? extends SlimeUnit> getEntityType() {
        return EntityRegistrar.MAGMA_CUBE_UNIT.get();
    }

    @Override
    protected MagmaCubeProd getSizeVariant(int size) {
        return ProductionItems.MAGMA_CUBES.get(size - MIN_SIZE);
    }

    @Override
    protected List<FormattedCharSequence> getDescriptionLines() {
        return List.of(
                Component.translatable("entity.reignofnether.magma_cube_unit.tooltip1").getVisualOrderText(),
                Component.translatable("entity.reignofnether.magma_cube_unit.tooltip2").getVisualOrderText(),
                fcs(""),
                Component.translatable("entity.reignofnether.magma_cube_unit.tooltip3").getVisualOrderText()
        );
    }

    @Override
    protected Supplier<Boolean> getIsEnabled(ProductionPlacement prodBuilding) {
        return () -> BuildingClientEvents.hasFinishedBuilding(Buildings.BASALT_SPRINGS) || prodBuilding instanceof CustomBuildingPlacement;
    }

    @Override
    public UnitSpawnButton getPlaceButton() {
        return new UnitSpawnButton(
                itemName,
                ResourceLocation.fromNamespaceAndPath(ReignOfNether.MOD_ID, "textures/mobheads/magma_cube.png"),
                List.of(
                        Component.translatable("entity.reignofnether.magma_cube_unit").withStyle(Style.EMPTY.withBold(true)).getVisualOrderText(),
                        FormattedCharSequence.EMPTY,
                        Component.translatable("entity.reignofnether.magma_cube_unit.tooltip1").getVisualOrderText(),
                        Component.translatable("entity.reignofnether.magma_cube_unit.tooltip2").getVisualOrderText()
                )
        );
    }
}
