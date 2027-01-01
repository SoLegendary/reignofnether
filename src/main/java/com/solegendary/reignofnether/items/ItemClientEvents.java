package com.solegendary.reignofnether.items;

import com.solegendary.reignofnether.alliance.AlliancesClient;
import com.solegendary.reignofnether.building.BuildingClientEvents;
import com.solegendary.reignofnether.building.BuildingPlacement;
import com.solegendary.reignofnether.building.buildings.placements.ItemShopPlacement;
import com.solegendary.reignofnether.cursor.CursorClientEvents;
import com.solegendary.reignofnether.entities.VisionEnderEye;
import com.solegendary.reignofnether.fogofwar.FogOfWarClientEvents;
import com.solegendary.reignofnether.guiscreen.TopdownGui;
import com.solegendary.reignofnether.hud.HudClientEvents;
import com.solegendary.reignofnether.hud.RectZone;
import com.solegendary.reignofnether.hud.buttons.AbstractUnitItemButton;
import com.solegendary.reignofnether.hud.buttons.Button;
import com.solegendary.reignofnether.hud.buttons.UnitItemInventoryButton;
import com.solegendary.reignofnether.items.unititems.EmptyUnitItem;
import com.solegendary.reignofnether.time.TimeClientEvents;
import com.solegendary.reignofnether.keybinds.Keybinding;
import com.solegendary.reignofnether.keybinds.Keybindings;
import com.solegendary.reignofnether.orthoview.OrthoviewClientEvents;
import com.solegendary.reignofnether.resources.ResourceSource;
import com.solegendary.reignofnether.resources.ResourceSources;
import com.solegendary.reignofnether.resources.Resources;
import com.solegendary.reignofnether.sandbox.SandboxClientEvents;
import com.solegendary.reignofnether.unit.Checkpoint;
import com.solegendary.reignofnether.unit.Relationship;
import com.solegendary.reignofnether.unit.UnitClientEvents;
import com.solegendary.reignofnether.unit.interfaces.HeroUnit;
import com.solegendary.reignofnether.unit.interfaces.Unit;
import com.solegendary.reignofnether.util.MyRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.*;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.lwjgl.glfw.GLFW;

import java.util.*;

import static com.solegendary.reignofnether.util.MiscUtil.fcs;

public class ItemClientEvents {

    public static final boolean ENABLED = UnitItem.ENABLED;

    private static final Minecraft MC = Minecraft.getInstance();

    // UnitItem that the player right-clicked or is left-click dragging
    // Used for: dropping, giving to another unit, selling and rearranging inventory
    public static UnitItem actionableUnitItem = null;
    public static UnitItem actionableUnitItemDrag = null;
    public static int actionableInvIndex = 0;
    public static UUID actionableInvUUID = null;
    public static boolean leftClickUseItem = true;

    private static int mouseX = 0;
    private static int mouseY = 0;
    private static int mouseLeftDownX = 0;
    private static int mouseLeftDownY = 0;

    // last positions of hudSelectedEntity and cursor for use by UnitItem as RangeIndicator
    private static BlockPos lastOnPos = new BlockPos(0,0,0);
    private static BlockPos lastCursorPos = new BlockPos(0,0,0);

    public static final ArrayList<Button> renderedButtons = new ArrayList<>();
    public static UnitItem hoveredInvItem = null;

    // items moused over
    private static final ArrayList<ItemEntity> preselectedItems = new ArrayList<>();
    private static final ArrayList<ItemEntity> renderedItems = new ArrayList<>();

    // eye of ender moused over, shows its time remaining
    private static VisionEnderEye preselectedEnderEye = null;

    public static ItemShopPlacement openItemShop = null;

    public static void setPreselectedEnderEye(VisionEnderEye eye) {
        preselectedEnderEye = eye;
        if (eye != null)
            eye.markHovered();
    }

    public static void addPreselectedItem(ItemEntity itemEntity) {
        if (!FogOfWarClientEvents.isInBrightChunk(itemEntity))
            return;
        preselectedItems.add(itemEntity);
    }
    public static void clearPreselectedItems() {
        preselectedItems.clear();
    }
    public static ArrayList<ItemEntity> getPreselectedItems() {
        return preselectedItems;
    }

    public static void addRenderedItem(ItemEntity itemEntity) {
        if (!FogOfWarClientEvents.isInBrightChunk(itemEntity))
            return;
        renderedItems.add(itemEntity);
    }
    public static void clearRenderedItems() {
        renderedItems.clear();
    }

    public static boolean hasDragActionItem() {
        return actionableUnitItemDrag != null && (mouseX != mouseLeftDownX || mouseY != mouseLeftDownY) && !hasLeftClickAction();
    }

    public static boolean shouldRenderUnitInventory(LivingEntity le) {
        return ENABLED &&
                le instanceof UnitInventory inv &&
                le instanceof Unit unit &&
                Resources.getTotalResourcesFromItems(unit.getItems()).getTotalValue() <= 0 &&
                (!inv.isEmpty() || (le instanceof HeroUnit && unit.getItemGoal() != null && MC.player != null &&
                        AlliancesClient.isAlliedOrOwned(unit.getOwnerName(), MC.player.getName().getString())));
    }

    public static void syncInventory(int unitId, List<ItemStack> items) {
        if (MC.level != null && MC.level.getEntity(unitId) instanceof UnitInventory inv)
            for (int i = 0; i < items.size() && i < inv.getAllItems().size(); i++)
                inv.set(i, items.get(i));
    }

    public static void setShopServedUnit(int unitId, BlockPos shopPos) {
        Unit actionableUnit = null;
        for (LivingEntity le : UnitClientEvents.getAllUnits()) {
            if (le.getId() == unitId && le instanceof Unit unit) {
                actionableUnit = unit;
                break;
            }
        }
        if (actionableUnit != null) {
            for (BuildingPlacement bpl : BuildingClientEvents.getBuildings()) {
                if (bpl.originPos.equals(shopPos) && bpl instanceof ItemShopPlacement itemShopBpl) {
                    itemShopBpl.setServedUnit(actionableUnit);
                    if (itemShopBpl.getServedUnit() == actionableUnit && HudClientEvents.hudSelectedEntity == actionableUnit) {
                        ItemClientEvents.openItemShop = itemShopBpl;
                    }
                    break;
                }
            }
        }
    }

    public static void setStockedShopItems(BlockPos buildingPos, ArrayList<StockedShopItem> stockedItems) {
        for (BuildingPlacement bpl : BuildingClientEvents.getBuildings()) {
            if (bpl.originPos.equals(buildingPos) && bpl instanceof ItemShopPlacement itemShopPlacement) {
                itemShopPlacement.setStockedItems(stockedItems);
                break;
            }
        }
    }

    private static final int BUTTON_WIDTH = 22;
    public static final int INV_WIDTH = BUTTON_WIDTH * 2;
    public static final int INV_HEIGHT = BUTTON_WIDTH * 3;
    public static final List<Keybinding> hotkeys = List.of(
            Keybindings.item1,
            Keybindings.item2,
            Keybindings.item3,
            Keybindings.item4,
            Keybindings.item5,
            Keybindings.item6
    );

    public static RectZone renderUnitInventory(GuiGraphics guiGraphics, int x, int y, int mouseX, int mouseY, UnitInventory inv) {
        ItemClientEvents.renderedButtons.clear();
        ItemClientEvents.hoveredInvItem = null;
        for (int i = 0; i < inv.getAllItems().size(); i++) {
            Keybinding hotkey = i < hotkeys.size() ? hotkeys.get(i) : null;
            ItemStack itemStack = inv.getAllItems().get(i);
            UnitItem unitItem = ItemUtil.getUnitItem(itemStack);
            if (unitItem instanceof EmptyUnitItem emptyItem) {
                ItemClientEvents.renderedButtons.add(emptyItem.getEmptySlotButton(i, hasDragActionItem(), (Unit) inv));
            } else if (unitItem != null) {
                ItemClientEvents.renderedButtons.add(unitItem.getInventoryButton(i, itemStack, (Unit) inv, hotkey));
            }
        }
        int i = 0;
        for (Button button : ItemClientEvents.renderedButtons) {
            int xi = i % 2 == 0 ? x : x + BUTTON_WIDTH;
            int yi = y + ((i / 2) * BUTTON_WIDTH);
            button.render(guiGraphics, xi, yi, mouseX, mouseY);
            i += 1;
        }

        for (Button button : ItemClientEvents.renderedButtons) {
            if (button.isMouseOver(mouseX, mouseY)) {
                button.renderTooltip(guiGraphics, mouseX, mouseY);
                if (button instanceof UnitItemInventoryButton uiInvButton) {
                    if (hoveredInvItem == null) {
                        hoveredInvItem = uiInvButton.unitItem;
                        hoveredInvItem.updateHighlightBps(MC.level);
                    }
                }
            }
        }
        return RectZone.getZoneByLW(x, y, INV_WIDTH, INV_HEIGHT);
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent evt) {
        if (evt.phase != TickEvent.Phase.END)
            return;
        if (HudClientEvents.hudSelectedEntity != null && actionableUnitItem != null &&
                (actionableUnitItem.showRadiusCircle ||
                 actionableUnitItem.showRangeCircle ||
                 actionableUnitItem.showRangeLine ||
                 actionableUnitItem.showRadiusAtCursor) &&
                (actionableUnitItem.range > 0 || actionableUnitItem.radius > 0)) {
            LivingEntity le = HudClientEvents.hudSelectedEntity;
            if (!lastOnPos.equals(le.getOnPos()) || !lastCursorPos.equals(CursorClientEvents.getPreselectedBlockPos())) {
                actionableUnitItem.updateHighlightBps(MC.level);
            }
            lastOnPos = le.getOnPos();
            lastCursorPos = CursorClientEvents.getPreselectedBlockPos();
        }
    }

    @SubscribeEvent
    public static void onLeftMouseRelease(ScreenEvent.MouseButtonReleased.Post evt) {
        if (!shouldRenderUnitInventory(HudClientEvents.hudSelectedEntity) || MC.player == null || evt.getButton() != GLFW.GLFW_MOUSE_BUTTON_1)
            return;

        for (Button button : renderedButtons)
            button.checkClickedReleased((int) evt.getMouseX(), (int) evt.getMouseY(), true);

        if (hasDragActionItem() &&
            HudClientEvents.hudSelectedEntity instanceof UnitInventory inv &&
            HudClientEvents.hudSelectedEntity instanceof Unit unit
        ) {
            Button mousedOverButton = getMousedOverButton();
            Button hudMousedOverButton = HudClientEvents.getMousedOverButton();
            if (mousedOverButton instanceof UnitItemInventoryButton uiButton && actionableInvIndex != uiButton.invIndex) {
                inv.swapSlots(actionableInvIndex, uiButton.invIndex);
                ItemServerboundPacket.swap(((Entity) inv).getId(), actionableInvIndex, uiButton.invIndex);
            } else if (hudMousedOverButton != null &&
                    hudMousedOverButton.entity != HudClientEvents.hudSelectedEntity &&
                    hudMousedOverButton.entity instanceof UnitInventory inv1) {
                Relationship rlu = UnitClientEvents.getPlayerToEntityRelationship(hudMousedOverButton.entity);
                if (rlu == Relationship.FRIENDLY || rlu == Relationship.OWNED || SandboxClientEvents.isSandboxPlayer()) {
                    // Give via group button
                    unit.getCheckpoints().clear();
                    unit.getCheckpoints().add(new Checkpoint(hudMousedOverButton.entity, true));
                    ItemServerboundPacket.give(((Entity) inv).getId(), actionableInvUUID, hudMousedOverButton.entity.getId());
                }
            } else if (!HudClientEvents.isMouseOverAnyButtonOrHud()) {
                BuildingPlacement bpl = BuildingClientEvents.getPreselectedBuilding();
                Relationship rl = bpl != null ? BuildingClientEvents.getPlayerToBuildingRelationship(bpl) : null;

                if (!UnitClientEvents.getPreselectedUnits().isEmpty()) {
                    LivingEntity le = UnitClientEvents.getPreselectedUnits().get(0);
                    Relationship rlu = UnitClientEvents.getPlayerToEntityRelationship(le);
                    if (le instanceof UnitInventory inv1 &&
                        le != HudClientEvents.hudSelectedEntity &&
                        (rlu == Relationship.FRIENDLY || rlu == Relationship.OWNED)) {
                        // Give via direct entity
                        unit.getCheckpoints().clear();
                        unit.getCheckpoints().add(new Checkpoint(le, true));
                        ItemServerboundPacket.give(((Entity) inv).getId(), actionableInvUUID, le.getId());
                    }
                } else if (bpl instanceof ItemShopPlacement itemShopPlacement && !itemShopPlacement.getStockedItems().isEmpty() &&
                        (rl == Relationship.FRIENDLY || rl == Relationship.OWNED || SandboxClientEvents.isSandboxPlayer()) &&
                        actionableUnitItemDrag != null && actionableUnitItemDrag.sellValue > 0) {
                    // sell at market
                    unit.getCheckpoints().clear();
                    unit.getCheckpoints().add(new Checkpoint(new BlockPos(bpl.centrePos.getX(), bpl.minCorner.getY(), bpl.centrePos.getZ()), true));
                    ItemServerboundPacket.sell(((Entity) inv).getId(), actionableInvUUID, bpl.originPos);
                } else {
                    BlockPos bp = CursorClientEvents.getPreselectedBlockPos();
                    // drop on ground
                    unit.getCheckpoints().clear();
                    unit.getCheckpoints().add(new Checkpoint(bp, true));
                    ItemServerboundPacket.drop(((Entity) inv).getId(), actionableInvUUID, bp);
                }
            }
            resetActions();
            CursorClientEvents.setLeftClickAction(null);
        }
        actionableUnitItemDrag = null;
    }

    public static boolean hasLeftClickAction() {
        return leftClickUseItem && actionableUnitItem != null && actionableInvUUID != null;
    }

    // for some reason some bound vanilla keys like Q and E don't trigger KeyPressed but still trigger keyReleased
    @SubscribeEvent
    public static void onKeyRelease(ScreenEvent.KeyReleased.KeyReleased.Post evt) {
        if (!shouldRenderUnitInventory(HudClientEvents.hudSelectedEntity))
            return;
        for (Button button : renderedButtons)
            button.checkPressed(evt.getKeyCode());
    }

    @SubscribeEvent
    public static void onMousePress(ScreenEvent.MouseButtonPressed.Post evt) {
        if (!shouldRenderUnitInventory(HudClientEvents.hudSelectedEntity) || !(MC.screen instanceof TopdownGui) || MC.player == null)
            return;

        for (Button button : renderedButtons) {
            if (evt.getButton() == GLFW.GLFW_MOUSE_BUTTON_1) {
                button.checkClicked((int) evt.getMouseX(), (int) evt.getMouseY(), true);
            } else if (evt.getButton() == GLFW.GLFW_MOUSE_BUTTON_2) {
                button.checkClicked((int) evt.getMouseX(), (int) evt.getMouseY(), false);
            }
        }
        if (evt.getButton() == GLFW.GLFW_MOUSE_BUTTON_1) {
            mouseLeftDownX = (int) evt.getMouseX();
            mouseLeftDownY = (int) evt.getMouseY();

            if (hasLeftClickAction() &&
                HudClientEvents.hudSelectedEntity instanceof UnitInventory inv) {
                Unit unit = (Unit) inv;
                if (actionableUnitItem.onUseGround != null) {
                    BlockPos pos = CursorClientEvents.getPreselectedBlockPos();
                    unit.getCheckpoints().clear();
                    unit.getCheckpoints().add(new Checkpoint(pos, true));
                    ItemServerboundPacket.useOnBlock(((Entity) inv).getId(), actionableInvUUID, pos);
                } else if (actionableUnitItem.onUseBuilding != null &&
                    BuildingClientEvents.getPreselectedBuilding() != null) {
                    BuildingPlacement bpl = BuildingClientEvents.getPreselectedBuilding();
                    unit.getCheckpoints().clear();
                    unit.getCheckpoints().add(new Checkpoint(new BlockPos(bpl.centrePos.getX(), bpl.minCorner.getY(), bpl.centrePos.getZ()), true));
                    ItemServerboundPacket.useOnBuilding(((Entity) inv).getId(), actionableInvUUID, bpl.originPos);
                } else if (actionableUnitItem.onUseEntity != null &&
                    !UnitClientEvents.getPreselectedUnits().isEmpty()) {
                    LivingEntity le = UnitClientEvents.getPreselectedUnits().get(0);
                    unit.getCheckpoints().clear();
                    unit.getCheckpoints().add(new Checkpoint(le, true));
                    ItemServerboundPacket.useOnEntity(((Entity) inv).getId(), actionableInvUUID, le.getId());
                }
                resetActions();
                CursorClientEvents.setLeftClickAction(null);
            }
        } else if (evt.getButton() == GLFW.GLFW_MOUSE_BUTTON_2) {
            resetActions();
            CursorClientEvents.setLeftClickAction(null);
        }
    }

    public static void resetActions() {
        actionableUnitItem = null;
        actionableUnitItemDrag = null;
        actionableInvUUID = null;
        actionableInvIndex = 0;
        leftClickUseItem = false;
    }

    private static Button getMousedOverButton() {
        for (Button button : renderedButtons)
            if (button.isMouseOver(mouseX, mouseY))
                return button;
        return null;
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent evt) {
        if (!ENABLED) return;

        if (evt.getStage() != RenderLevelStageEvent.Stage.AFTER_CUTOUT_BLOCKS)
            return;

        if (MC.level != null && OrthoviewClientEvents.isEnabled()) {
            for (ItemEntity itemEntity : renderedItems) { // faint always-shown outline for visibility
                if (ItemUtil.isUnitItem(itemEntity)) {
                    MyRenderer.drawBoxBottom(
                            evt.getPoseStack(),
                            itemEntity.getBoundingBox().inflate(0.25, 0, 0.25),
                            1, 1, 1,
                            0.25f
                    );
                }
            }
            if (HudClientEvents.isMouseOverAnyButtonOrHud()) return;

            for (ItemEntity itemEntity : preselectedItems) {
                ResourceSource res = ResourceSources.getFromItem(itemEntity.getItem().getItem());
                boolean isResourceItem = res != null && res.resourceValue > 0;
                if (ItemUtil.isUnitItem(itemEntity) || isResourceItem || ItemUtil.isEdibleFoodOrDrink(itemEntity.getItem().getItem())) {
                    MyRenderer.drawBoxBottom(
                            evt.getPoseStack(),
                            itemEntity.getBoundingBox().inflate(0.25, 0, 0.25),
                            1, 1, 1,
                            CursorClientEvents.isRightClickDown() ? 1.0f : 0.25f
                    );
                }
            }
        }
    }

    @SubscribeEvent
    public static void onDrawScreen(ScreenEvent.Render.Post evt) {
        mouseX = evt.getMouseX();
        mouseY = evt.getMouseY();
        // clear to avoid hiding ghost renders if the player happens to mouse back over this exact pixel
        if (mouseX != mouseLeftDownX || mouseY != mouseLeftDownY) {
            mouseLeftDownX = 0;
            mouseLeftDownY = 0;
        }

        if (OrthoviewClientEvents.isEnabled() && MC.screen instanceof TopdownGui) {
            for (ItemEntity itemEntity : preselectedItems) {
                UnitItem unitItem = ItemUtil.getUnitItem(itemEntity.getItem());
                if (unitItem != null && unitItem.enableTooltip) {
                    MyRenderer.renderItemEntityTooltip(evt.getGuiGraphics(), unitItem, itemEntity.getItem(), evt.getMouseX(), evt.getMouseY());
                    break;
                }
            }
            if (preselectedEnderEye != null && preselectedEnderEye.isAlive() && !HudClientEvents.isMouseOverAnyButtonOrHud()) {
                long secondsLeft = Math.max(0, preselectedEnderEye.getExpiryTick() - TimeClientEvents.getClientTime()) / 20;
                MyRenderer.renderTooltip(evt.getGuiGraphics(), List.of(
                        fcs(preselectedEnderEye.getItem().getHoverName().getString(), true),
                        fcs(I18n.get("item.reignofnether.ender_eye.time_left",
                                String.format("%d:%02d", secondsLeft / 60, secondsLeft % 60)))
                ), evt.getMouseX(), evt.getMouseY());
            }
            if (ENABLED && hasDragActionItem() && HudClientEvents.hudSelectedEntity instanceof Unit unit) {
                actionableUnitItemDrag.getInventoryButton(0, new ItemStack(actionableUnitItemDrag.item), unit, null)
                        .renderGhost(evt.getGuiGraphics(), evt.getMouseX(), evt.getMouseY());
            }
        }
    }

    private static final int WRAP_WIDTH = 200;
    private static final Style HINT_STYLE = Style.EMPTY.withColor(TextColor.fromRgb(0x888780));
    private static final Style COST_STYLE = Style.EMPTY.withColor(TextColor.fromRgb(0x945a35));

    @SubscribeEvent
    public static void onItemTooltip(ItemTooltipEvent evt) {
        ItemStack stack = evt.getItemStack();
        UnitItem unitItem = ItemUtil.getUnitItem(stack);
        if (unitItem == null)
            return;

        // line 0 is the vanilla item name, so everything we add goes after it
        List<Component> tooltips = new ArrayList<>();

        if (!Screen.hasShiftDown()) {
            evt.getToolTip().add(Component.translatable("item.reignofnether.hud.expand_hint").withStyle(HINT_STYLE));
            return;
        }

        if (evt.getToolTip().size() > 1) {
            Component type = Component.literal( evt.getToolTip().get(0).getString() + " (" + unitItem.type.getLabel() + ")");
            evt.getToolTip().set(0, type);
        }

        // description, wrapped manually since vanilla tooltips don't wrap at a fixed width
        String desc = unitItem.getDescription();
        if (!desc.isBlank()) {
            for (FormattedText part : Minecraft.getInstance().font.getSplitter()
                    .splitLines(desc, WRAP_WIDTH, AbstractUnitItemButton.DESC_STYLE))
                tooltips.add(Component.literal(part.getString())
                        .withStyle(AbstractUnitItemButton.DESC_STYLE));
        }

        // dot points (enchantments omitted: vanilla already shows them)
        List<String> points = new ArrayList<>(AbstractUnitItemButton.getAttributeDescs(unitItem));
        points.addAll(unitItem.getPointDescriptions());
        for (String point : points)
            tooltips.add(MyRenderer.styledWithIcons(point.replace(" ", "   "), AbstractUnitItemButton.POINTS_STYLE));
        // ^ assumes this returns a Component; if it returns FormattedText, convert it

        // footer stats as plain text, since the icon textures can't go in a text tooltip
        List<Component> stats = new ArrayList<>();
        if (unitItem.manaCost > 0)
            stats.add(Component.translatable("item.reignofnether.hud.mana", unitItem.manaCost)
                    .withStyle(AbstractUnitItemButton.MANA_STYLE));
        if (unitItem.cooldownTicksMax > 0)
            stats.add(Component.translatable("item.reignofnether.hud.cooldown", (unitItem.cooldownTicksMax / 20))
                    .withStyle(AbstractUnitItemButton.COOLDOWN_STYLE));
        if (unitItem.range > 0)
            stats.add(Component.translatable("item.reignofnether.hud.range", (int) unitItem.range)
                    .withStyle(AbstractUnitItemButton.RANGE_STYLE));
        if (!stats.isEmpty()) {
            MutableComponent line = Component.empty();
            for (int i = 0; i < stats.size(); i++) {
                if (i > 0) line.append("   ");
                line.append(stats.get(i));
            }
            tooltips.add(line);
        }

        List<Component> buysell = new ArrayList<>();

        int buyCost = stack.getOrCreateTag().contains("buyCost") ? stack.getOrCreateTag().getInt("buyCost") : unitItem.buyCost;
        if (buyCost > 0)
            buysell.add(Component.translatable("item.reignofnether.hud.buy", unitItem.buyCost)
                    .withStyle(COST_STYLE));

        int sellValue = stack.getOrCreateTag().contains("sellValue") ? stack.getOrCreateTag().getInt("sellValue") : unitItem.sellValue;
        if (sellValue > 0)
            buysell.add(Component.translatable("item.reignofnether.hud.sell", unitItem.sellValue)
                    .withStyle(COST_STYLE));

        if (!buysell.isEmpty()) {
            MutableComponent line = Component.empty();
            for (int i = 0; i < buysell.size(); i++) {
                if (i > 0) line.append("   ");
                line.append(buysell.get(i));
            }
            tooltips.add(line);
        }

        evt.getToolTip().addAll(tooltips);
    }
}
