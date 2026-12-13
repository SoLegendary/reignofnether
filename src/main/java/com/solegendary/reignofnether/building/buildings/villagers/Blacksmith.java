package com.solegendary.reignofnether.building.buildings.villagers;

import com.solegendary.reignofnether.ReignOfNether;
import com.solegendary.reignofnether.ability.EquipAbility;
import com.solegendary.reignofnether.ability.abilities.EquipChainmailChestplate;
import com.solegendary.reignofnether.ability.abilities.EquipLeatherChestplate;
import com.solegendary.reignofnether.api.ReignOfNetherRegistries;
import com.solegendary.reignofnether.blocks.BlockClientEvents;
import com.solegendary.reignofnether.building.BuildingBlock;
import com.solegendary.reignofnether.building.BuildingClientEvents;
import com.solegendary.reignofnether.building.BuildingPlaceButton;
import com.solegendary.reignofnether.building.BuildingPlacement;
import com.solegendary.reignofnether.building.BuildingUtils;
import com.solegendary.reignofnether.building.Buildings;
import com.solegendary.reignofnether.building.addon.RangeIndicatorAddon;
import com.solegendary.reignofnether.building.buildings.placements.ProductionPlacement;
import com.solegendary.reignofnether.building.data.DataType;
import com.solegendary.reignofnether.building.production.ProductionBuilding;
import com.solegendary.reignofnether.building.production.ProductionItems;
import com.solegendary.reignofnether.keybinds.Keybinding;
import com.solegendary.reignofnether.keybinds.Keybindings;
import com.solegendary.reignofnether.research.ResearchClient;
import com.solegendary.reignofnether.resources.ResourceCost;
import com.solegendary.reignofnether.resources.ResourceCosts;
import com.solegendary.reignofnether.tutorial.TutorialClientEvents;
import com.solegendary.reignofnether.tutorial.TutorialStage;
import com.solegendary.reignofnether.util.MiscUtil;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;

import org.joml.Vector3d;

import java.util.ArrayList;
import java.util.List;
import static com.solegendary.reignofnether.util.MiscUtil.fcs;

public class Blacksmith extends ProductionBuilding implements RangeIndicatorAddon {
    private static final EquipLeatherChestplate EQUIP_LEATHER_CHESTPLATE_INSTANCE = new EquipLeatherChestplate();
    private static final EquipChainmailChestplate EQUIP_CHAINMAIL_CHESTPLATE = new EquipChainmailChestplate();

    public static final DataType<EquipAbility> AUTO_CAST_EQUIP = DataType.createRegistered(ResourceLocation.fromNamespaceAndPath(ReignOfNether.MOD_ID, "auto_cast_equip"), (tag, server) -> {
        int id = tag.getInt("autocast-id");
        return switch (id) {
            case 1: yield EQUIP_LEATHER_CHESTPLATE_INSTANCE;
            case 2: yield EQUIP_CHAINMAIL_CHESTPLATE;
            default: yield null;
        };
    }, equipAbility -> {
        int id = 0;
        if (equipAbility instanceof EquipLeatherChestplate)
            id = 1;
        if (equipAbility instanceof EquipChainmailChestplate)
            id = 2;
        CompoundTag nbt = new CompoundTag();
        nbt.putInt("autocast-id", id);
        return nbt;
    });


    public final static String buildingName = "Blacksmith";
    public final static String structureName = "blacksmith";
    public final static String upgradedStructureName = "blacksmith_superior";
    public final static ResourceCost cost = ResourceCosts.BLACKSMITH;

    public Blacksmith() {
        super(structureName, cost, false);
        this.name = buildingName;
        this.portraitBlock = Blocks.SMITHING_TABLE;
        this.icon = ResourceLocation.fromNamespaceAndPath("minecraft", "textures/block/smithing_table_front.png");

        this.buildTimeModifier = 0.85f;
        this.maxHealth = 300d;

        this.startingBlockTypes.add(Blocks.OAK_PLANKS);
        this.startingBlockTypes.add(Blocks.COBBLESTONE);

        this.abilities.add(EQUIP_LEATHER_CHESTPLATE_INSTANCE, Keybindings.abilitySlot5);
        this.abilities.add(EQUIP_CHAINMAIL_CHESTPLATE, Keybindings.abilitySlot6);

        this.productions.add(ProductionItems.IRON_GOLEM, Keybindings.abilitySlot1);
        this.productions.add(ProductionItems.RESEARCH_GOLEM_SMITHING, Keybindings.abilitySlot2);
        this.productions.add(ProductionItems.RESEARCH_SUPERIOR_BLACKSMITH, Keybindings.abilitySlot3);
        this.productions.add(ProductionItems.COBBLE_GOLEM, Keybindings.abilitySlot4);
        this.productions.add(ProductionItems.PLANK_GOLEM, Keybindings.abilitySlot7);
        this.productions.add(ProductionItems.COBBLE_COLOSSUS, Keybindings.abilitySlot8);
        this.productions.add(ProductionItems.GOLEM_SMITH, Keybindings.abilitySlot9);
        this.productions.add(ProductionItems.GOLEM_SMITH_REVIVE, Keybindings.abilitySlot9);

        setActiveAddon(RangeIndicatorAddon.class, this, true);
    }


    public BuildingPlaceButton getBuildButton(Keybinding hotkey) {
        ResourceLocation key = ReignOfNetherRegistries.BUILDING.getKey(this);
        String name = key != null ? Component.translatable("buildings." + getFaction().getName() + "." + key.getNamespace() + "." + key.getPath()).getString() : buildingName;
        return new BuildingPlaceButton(
                name,
                ResourceLocation.fromNamespaceAndPath("minecraft", "textures/block/smithing_table_front.png"),
                hotkey,
                () -> BuildingClientEvents.getBuildingToPlace() == Buildings.BLACKSMITH,
                () -> !TutorialClientEvents.isAtOrPastStage(TutorialStage.ATTACK_ENEMY_BASE),
                () -> BuildingClientEvents.hasFinishedBuilding(Buildings.BARRACKS) ||
                        ResearchClient.hasCheat("modifythephasevariance"),
                List.of(
                        Component.translatable("buildings.reignofnether.blacksmith").withStyle(Style.EMPTY.withBold(true)).getVisualOrderText(),
                        ResourceCosts.getFormattedCost(cost),
                        fcs(""),
                        Component.translatable("buildings.reignofnether.blacksmith.tooltip1").getVisualOrderText(),
                        fcs(""),
                        Component.translatable("buildings.reignofnether.blacksmith.tooltip2").getVisualOrderText()
                ),
                this
        );
    }

    @Override
    public int getUpgradeLevel(BuildingPlacement placement) {
        for (BuildingBlock block : placement.getBlocks())
            if (block.getBlockState().getBlock() == Blocks.BLAST_FURNACE) {
                return 1;
            }
        return 0;
    }

    @Override
    public String getUpgradedStructureName(int upgradeLevel) {
        return upgradeLevel > 0 ? upgradedStructureName : structureName;
    }

    @Override
    public int getRange(BuildingPlacement placement) {
        return EquipAbility.RANGE;
    }

    @Override
    public void updateHighlightBps(BuildingPlacement placement) {
        if (!placement.level.isClientSide())
            return;
        getHighlightBps(placement).clear();
        getHighlightBps(placement).addAll(MiscUtil.getRangeIndicatorCircleBlocks(placement.centrePos,
                getRange(placement) - BlockClientEvents.VISIBLE_BORDER_ADJ, placement.level));
    }

    @Override
    public boolean showOnlyWhenSelected(BuildingPlacement placement) {
        return true;
    }

    @Override
    public void onBuilt(BuildingPlacement buildingPlacement) {
        super.onBuilt(buildingPlacement);
        updateHighlightBps(buildingPlacement);
    }

    @Override
    public String getUpgradedName(BuildingPlacement placement) {
        return Component.translatable("buildings.reignofnether.blacksmith.superior").getString();
    }

    @Override
    public void tick(Level tickLevel, BuildingPlacement placement) {
        super.tick(tickLevel, placement);

        EquipAbility autoCastEquip = placement.getDataStorage().getData(AUTO_CAST_EQUIP);
        if (placement.getTickAgeAfterBuilt() > 0 && placement.getTickAgeAfterBuilt() % 15 == 0 && placement.isBuilt && autoCastEquip != null
                && autoCastEquip.isOffCooldown(placement)) {

            List<Mob> mobs = new ArrayList<>();
            for (Mob e : MiscUtil.getEntitiesWithinRange(new Vector3d(
                            placement.centrePos.getX(),
                            placement.centrePos.getY(),
                            placement.centrePos.getZ()
                    ),
                    autoCastEquip.range - 1,
                    Mob.class,
                    tickLevel
            )) {
                if ((autoCastEquip.isCorrectUnit(e) && autoCastEquip.canAfford(placement)
                        && !autoCastEquip.hasItemInSlot(e)
                )) {
                    mobs.add(e);
                }
            }
            if (!mobs.isEmpty()) {
                autoCastEquip.use(tickLevel, placement, mobs.get(0));
            }
        }
        if (tickLevel.isClientSide && placement.getTickAgeAfterBuilt() > 0 && placement.getTickAgeAfterBuilt() % 100 == 0)
            updateHighlightBps(placement);
    }

    @Override
    public BlockPos getDefaultOutdoorSpawnPoint(BlockPos minCorner, ProductionPlacement pp) {
        return pp.originPos.offset(BuildingUtils.altRotatePos(new BlockPos(3, 0, 8), pp.rotation));
    }
}
