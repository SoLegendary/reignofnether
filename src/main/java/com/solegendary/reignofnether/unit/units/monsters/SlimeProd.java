package com.solegendary.reignofnether.unit.units.monsters;

import com.solegendary.reignofnether.ReignOfNether;
import com.solegendary.reignofnether.building.BuildingProductionServerboundPacket;
import com.solegendary.reignofnether.building.buildings.placements.CustomBuildingPlacement;
import com.solegendary.reignofnether.building.buildings.placements.ProductionPlacement;
import com.solegendary.reignofnether.building.production.IUnitProductionItem;
import com.solegendary.reignofnether.building.production.ProductionItem;
import com.solegendary.reignofnether.building.production.ProductionItems;
import com.solegendary.reignofnether.building.production.StartProductionButton;
import com.solegendary.reignofnether.building.production.StopProductionButton;
import com.solegendary.reignofnether.hud.buttons.UnitSpawnButton;
import com.solegendary.reignofnether.keybinds.Keybinding;
import com.solegendary.reignofnether.registrars.EntityRegistrar;
import com.solegendary.reignofnether.resources.ResourceCost;
import com.solegendary.reignofnether.resources.ResourceCosts;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import static com.solegendary.reignofnether.util.MiscUtil.fcs;

// also the base for MagmaCubeProd, as slimes and magma cubes can both be produced at any size from MIN_SIZE to MAX_SIZE
// one item is registered per size so that the size is carried by the item name in the production packets
// only the MIN_SIZE item has a start button, which produces whichever size the player has selected by right-clicking it
// each size above MIN_SIZE costs another multiple of the base cost, equivalent to consuming another cube
public class SlimeProd extends ProductionItem implements IUnitProductionItem {

    public final static String itemName = "Slime";
    public final static ResourceCost cost = ResourceCosts.SLIME;

    public static final int MIN_SIZE = SlimeUnit.STARTING_SIZE;
    public static final int MAX_SIZE = SlimeUnit.MAX_SIZE;
    private static final String SIZE_KEY = "entity.reignofnether.slime_unit.size";

    // the size currently selected for each type of cube, shared across all buildings that produce it
    private static final Map<Class<? extends SlimeProd>, Integer> selectedSizes = new HashMap<>();

    public final int size;
    private final ResourceLocation iconRl;
    private final String unitKey;

    public SlimeProd(int size) {
        this(
            cost,
            size,
            ResourceLocation.fromNamespaceAndPath(ReignOfNether.MOD_ID, "textures/mobheads/slime.png"),
            "entity.reignofnether.slime_unit",
            false
        );
    }

    protected SlimeProd(ResourceCost baseCost, int size, ResourceLocation iconRl, String unitKey, boolean spawnIndoors) {
        super(baseCost);
        this.size = size;
        this.iconRl = iconRl;
        this.unitKey = unitKey;
        this.onComplete = (Level level, ProductionPlacement placement) -> {
            if (!level.isClientSide()) {
                Entity entity = placement.produceUnit((ServerLevel) level, getEntityType(), placement.ownerName, spawnIndoors);
                if (entity instanceof SlimeUnit cube)
                    cube.setSize(size, true);
            }
        };
    }

    public String getItemName() {
        return SlimeProd.itemName;
    }

    // can't make this a member as we can't refer to other registered objects at init time
    protected EntityType<? extends SlimeUnit> getEntityType() {
        return EntityRegistrar.SLIME_UNIT.get();
    }

    protected SlimeProd getSizeVariant(int size) {
        return ProductionItems.SLIMES.get(size - MIN_SIZE);
    }

    protected List<FormattedCharSequence> getDescriptionLines() {
        return List.of(
                Component.translatable("entity.reignofnether.slime_unit.tooltip1").getVisualOrderText(),
                Component.translatable("entity.reignofnether.slime_unit.tooltip2").getVisualOrderText(),
                fcs(""),
                Component.translatable("entity.reignofnether.slime_unit.tooltip4").getVisualOrderText()
        );
    }

    protected Supplier<Boolean> getIsEnabled(ProductionPlacement prodBuilding) {
        return () -> true;
    }

    @Override
    public ResourceCost getCost(boolean isClientSide, String ownerName) {
        int sizeMult = size - MIN_SIZE + 1;
        return ResourceCost.Unit(
                defaultCost.food * sizeMult,
                defaultCost.wood * sizeMult,
                defaultCost.ore * sizeMult,
                defaultCost.ticks / ResourceCost.TICKS_PER_SECOND * sizeMult,
                Math.min(defaultCost.population + size - MIN_SIZE, SlimeUnit.MAX_POP_COST)
        );
    }

    // building placements must also allow every other size to be started
    @Override
    public List<ProductionItem> getLinkedItems() {
        List<ProductionItem> variants = new ArrayList<>();
        for (int i = MIN_SIZE; i <= MAX_SIZE; i++)
            if (i != size)
                variants.add(getSizeVariant(i));
        return variants;
    }

    public int getSelectedSize() {
        return selectedSizes.getOrDefault(getClass(), MIN_SIZE);
    }

    private void cycleSelectedSize() {
        selectedSizes.put(getClass(), getSelectedSize() >= MAX_SIZE ? MIN_SIZE : getSelectedSize() + 1);
    }

    // custom buildings use the MIN_SIZE item as is, so can't choose a size
    private static boolean canSelectSize(ProductionPlacement prodBuilding) {
        return !(prodBuilding instanceof CustomBuildingPlacement);
    }

    private List<FormattedCharSequence> getTooltipLines(SlimeProd variant, boolean canSelectSize) {
        ResourceCost variantCost = variant.getCost(true, "");
        Component title = Component.translatable(unitKey);
        if (canSelectSize)
            title = title.copy().append(" ").append(Component.translatable(SIZE_KEY, variant.size));

        List<FormattedCharSequence> lines = new ArrayList<>(List.of(
                title.copy().withStyle(Style.EMPTY.withBold(true)).getVisualOrderText(),
                ResourceCosts.getFormattedCost(variantCost),
                ResourceCosts.getFormattedPopAndTime(variantCost),
                fcs("")
        ));
        lines.addAll(getDescriptionLines());
        if (canSelectSize) {
            lines.add(fcs(""));
            lines.add(Component.translatable("units.reignofnether.cube_production.change_size").getVisualOrderText());
        }
        return lines;
    }

    public UnitSpawnButton getPlaceButton() {
        return new UnitSpawnButton(
                itemName,
                ResourceLocation.fromNamespaceAndPath(ReignOfNether.MOD_ID, "textures/mobheads/slime.png"),
                List.of(
                        Component.translatable("entity.reignofnether.slime_unit").withStyle(Style.EMPTY.withBold(true)).getVisualOrderText(),
                        FormattedCharSequence.EMPTY,
                        Component.translatable("entity.reignofnether.slime_unit.tooltip1").getVisualOrderText(),
                        Component.translatable("entity.reignofnether.slime_unit.tooltip2").getVisualOrderText(),
                        FormattedCharSequence.EMPTY,
                        Component.translatable("entity.reignofnether.slime_unit.tooltip4").getVisualOrderText()
                )
        );
    }

    public StartProductionButton getStartButton(ProductionPlacement prodBuilding, Keybinding hotkey) {
        if (size != MIN_SIZE)
            return null;

        boolean canSelectSize = canSelectSize(prodBuilding);
        StartProductionButton button = new StartProductionButton(
                getItemName(),
                iconRl,
                hotkey,
                () -> false,
                getIsEnabled(prodBuilding),
                getTooltipLines(this, canSelectSize),
                this
        ) {
            // the selected size is shared between buildings, so keep the tooltip up to date with it
            @Override
            public void renderTooltip(GuiGraphics guiGraphics, int mouseX, int mouseY) {
                if (canSelectSize)
                    tooltipLines = getTooltipLines(getSizeVariant(getSelectedSize()), true);
                super.renderTooltip(guiGraphics, mouseX, mouseY);
            }
        };
        if (canSelectSize) {
            button.onLeftClick = () -> BuildingProductionServerboundPacket.startProduction(getSizeVariant(getSelectedSize()));
            button.onRightClick = this::cycleSelectedSize;
            button.bottomLeftText = () -> String.valueOf(getSelectedSize());
        }
        return button;
    }

    public StopProductionButton getCancelButton(ProductionPlacement prodBuilding, boolean first) {
        boolean showSize = canSelectSize(prodBuilding);
        StopProductionButton button = new StopProductionButton(
                showSize ? getItemName() + " " + I18n.get(SIZE_KEY, size) : getItemName(),
                iconRl,
                prodBuilding,
                this,
                first
        );
        if (showSize)
            button.bottomLeftText = () -> String.valueOf(size);
        return button;
    }
}
