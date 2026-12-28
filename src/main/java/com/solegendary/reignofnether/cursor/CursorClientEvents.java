package com.solegendary.reignofnether.cursor;

import com.mojang.blaze3d.systems.RenderSystem;
import com.solegendary.reignofnether.ability.Ability;
import com.solegendary.reignofnether.minimap.StrategicMapClientEvents;
import com.solegendary.reignofnether.alliance.SharingClient;
import com.mojang.blaze3d.systems.RenderSystem;
import com.solegendary.reignofnether.building.BuildingClientEvents;
import com.solegendary.reignofnether.building.BuildingPlacement;
import com.solegendary.reignofnether.building.BuildingUtils;
import com.solegendary.reignofnether.blocks.RangeIndicator;
import com.solegendary.reignofnether.building.addon.RangeIndicatorAddon;
import com.solegendary.reignofnether.guiscreen.TopdownGui;
import com.solegendary.reignofnether.hud.HudClientEvents;
import com.solegendary.reignofnether.items.ItemClientEvents;
import com.solegendary.reignofnether.keybinds.Keybindings;
import com.solegendary.reignofnether.minimap.MinimapClientEvents;
import com.solegendary.reignofnether.orthoview.OrthoviewClientEvents;
import com.solegendary.reignofnether.resources.ResourceName;
import com.solegendary.reignofnether.resources.ResourceSource;
import com.solegendary.reignofnether.resources.ResourceSources;
import com.solegendary.reignofnether.sandbox.SandboxAction;
import com.solegendary.reignofnether.unit.NonUnitClientEvents;
import com.solegendary.reignofnether.unit.Relationship;
import com.solegendary.reignofnether.unit.UnitAction;
import com.solegendary.reignofnether.unit.UnitClientEvents;
import com.solegendary.reignofnether.unit.interfaces.AttackerUnit;
import com.solegendary.reignofnether.unit.interfaces.HeroUnit;
import com.solegendary.reignofnether.unit.interfaces.Unit;
import com.solegendary.reignofnether.unit.interfaces.WorkerUnit;
import com.solegendary.reignofnether.util.MiscUtil;
import com.solegendary.reignofnether.util.MyMath;
import com.solegendary.reignofnether.util.MyRenderer;
import com.solegendary.reignofnether.ui.Theme;
import com.solegendary.reignofnether.util.WorldState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.*;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.event.RenderHighlightEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.joml.Vector3d;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import static com.solegendary.reignofnether.util.MiscUtil.fcs;
import static net.minecraft.util.Mth.floor;
import static net.minecraft.world.level.BlockGetter.traverseBlocks;

/**
 * Handler that implements and manages screen-to-world translations of the cursor and block/entity selection
 */
public class CursorClientEvents {

    static {
        WorldState.onClientReset(() -> {
            setLeftClickAction(null);
            setLeftClickSandboxAction(null);
        });
    }

    private static final Minecraft MC = Minecraft.getInstance();

    private static boolean leftClickDown = false;
    private static boolean rightClickDown = false;

    // pos of block moused over or inside a box select
    // currently blocks are not fully selectable
    private static BlockPos preselectedBlockPos = new BlockPos(0, 0, 0);
    // pos of cursor exactly on: first non-air block, last frame, near to screen, far from screen
    private static Vector3d cursorWorldPos = new Vector3d(0, 0, 0);
    private static Vector3d cursorWorldPosLast = new Vector3d(0, 0, 0);
    // pos of cursor on screen for box selections
    private static Vec2 cursorLeftClickDownPos = new Vec2(-1, -1);
    private static Vec2 cursorLeftClickDragPos = new Vec2(-1, -1);
    private static Vec2 cursorRightClickDownPos = new Vec2(-1, -1);
    private static Vec2 cursorRightClickDragPos = new Vec2(-1, -1);
    private static BlockPos rightClickStartBp = new BlockPos(0, 0, 0);
    private static final int DRAG_THRESHOLD = 10;
    // action that is performed on the next left click
    private static UnitAction leftClickAction = null;
    private static SandboxAction leftClickSandboxAction = null;

    public static Vector3d getCursorWorldPos() {
        return cursorWorldPos;
    }

    public static BlockPos getPreselectedBlockPos() {
        return preselectedBlockPos;
    }

    public static UnitAction getLeftClickAction() {
        return leftClickAction;
    }

    public static SandboxAction getLeftClickSandboxAction() {
        return leftClickSandboxAction;
    }

    public static boolean isRightClickDown() {
        return rightClickDown;
    }

    public static boolean isRightDragActive() {
        return rightClickDown && cursorRightClickDownPos.distanceToSqr(cursorRightClickDragPos) > (DRAG_THRESHOLD * DRAG_THRESHOLD);
    }

    public static BlockPos getRightClickStartBp() {
        return rightClickStartBp;
    }

    // ability behind leftClickAction, resolved lazily from the selected units/buildings and cached since this is
    // queried per rendered entity per frame. Only valid while leftClickAbilityAction == leftClickAction
    private static Ability leftClickAbility = null;
    private static UnitAction leftClickAbilityAction = null;

    private static void clearLeftClickAbilityCache() {
        leftClickAbility = null;
        leftClickAbilityAction = null;
    }

    // true if the active left click ability targets this entity (eg. enchants), so it should be outlined
    public static boolean isHighlightedByLeftClickAbility(LivingEntity entity) {
        if (leftClickAction == null)
            return false;
        if (leftClickAbilityAction != leftClickAction) {
            leftClickAbilityAction = leftClickAction;
            leftClickAbility = null;
            for (LivingEntity le : UnitClientEvents.getSelectedUnits()) {
                if (le instanceof Unit unit && leftClickAbility == null)
                    for (Ability ability : unit.getAbilities().get())
                        if (ability.action == leftClickAction && ability.canTargetEntities)
                            leftClickAbility = ability;
            }
            for (BuildingPlacement bpl : BuildingClientEvents.getSelectedBuildings()) {
                if (leftClickAbility == null)
                    for (Ability ability : bpl.getAbilities())
                        if (ability.action == leftClickAction && ability.canTargetEntities)
                            leftClickAbility = ability;
            }
        }
        return leftClickAbility != null && leftClickAbility.isHighlightedTarget(entity);
    }

    public static void setLeftClickAction(UnitAction actionName) {
        clearLeftClickAbilityCache();
        if (actionName != null)
            leftClickSandboxAction = null;
        if (actionName != null &&
                List.of(UnitAction.STARTRTS_VILLAGERS,
                        UnitAction.STARTRTS_MONSTERS,
                        UnitAction.STARTRTS_PIGLINS).contains(actionName))
            leftClickAction = actionName;
        else if (UnitClientEvents.getSelectedUnits().size() > 0 ||
                BuildingClientEvents.getSelectedBuildings().size() > 0)
            leftClickAction = actionName;
        else if (actionName == null)
            leftClickAction = null;

        updateHudRangeIndicators();
        if (actionName != null)
            ItemClientEvents.resetActions();
    }

    // refreshes the range indicator of the unit/building shown in the HUD, eg. after the left click action or hovered ability changes
    public static void updateHudRangeIndicators() {
        RangeIndicatorAddon hudSelectedRIA;
        if (HudClientEvents.hudSelectedEntity instanceof RangeIndicator ri) {
            ri.updateHighlightBps(MC.level);
        } else if (HudClientEvents.hudSelectedPlacement != null &&
                (hudSelectedRIA = HudClientEvents.hudSelectedPlacement.getBuilding().getActiveAddon(RangeIndicatorAddon.class)) != null) {
            hudSelectedRIA.updateHighlightBps(HudClientEvents.hudSelectedPlacement);
        }
    }

    public static void setLeftClickSandboxAction(SandboxAction actionName) {
        if (actionName != null) {
            leftClickAction = null;
            clearLeftClickAbilityCache();
        }
        leftClickSandboxAction = actionName;
    }

    private static final ResourceLocation TEXTURE_CURSOR = ResourceLocation.fromNamespaceAndPath("reignofnether", "textures/cursors/customcursor.png");
    private static final ResourceLocation TEXTURE_SWORD = ResourceLocation.fromNamespaceAndPath("reignofnether", "textures/cursors/customcursor_sword.png");
    private static final ResourceLocation TEXTURE_CROSS = ResourceLocation.fromNamespaceAndPath("reignofnether", "textures/cursors/customcursor_cross.png");
    private static final ResourceLocation TEXTURE_MOVE = ResourceLocation.fromNamespaceAndPath("reignofnether", "textures/cursors/customcursor_move.png");
    private static final ResourceLocation TEXTURE_ROTATE = ResourceLocation.fromNamespaceAndPath("reignofnether", "textures/cursors/customcursor_rotate.png");
    private static final ResourceLocation TEXTURE_SHOVEL = ResourceLocation.fromNamespaceAndPath("reignofnether", "textures/cursors/customcursor_shovel.png");

    @SubscribeEvent
    public static void onDrawScreen(ScreenEvent.Render.Post evt) {
        long window = MC.getWindow().getWindow();

        if (!OrthoviewClientEvents.isEnabled() || !(evt.getScreen() instanceof TopdownGui)) {
            if (GLFW.glfwRawMouseMotionSupported()) // raw mouse increases sensitivity massively for some reason
                GLFW.glfwSetInputMode(window, GLFW.GLFW_RAW_MOUSE_MOTION, GLFW.GLFW_TRUE);
            GLFW.glfwSetInputMode(window, GLFW.GLFW_CURSOR, GLFW.GLFW_CURSOR_NORMAL);
            return;
        }
        if (MC.player == null || MC.level == null) return;

        // ************************************
        // Manage cursor icons based on actions
        // ************************************

        // hides default cursor and locks it to the window to allow edge panning
        GLFW.glfwSetInputMode(window, GLFW.GLFW_CURSOR, GLFW.GLFW_CURSOR_DISABLED);
        // raw mouse increases sensitivity massively for some reason
        GLFW.glfwSetInputMode(window, GLFW.GLFW_RAW_MOUSE_MOTION, GLFW.GLFW_FALSE);

        // blitting like this will cause it to be rendered 1 frame behind realtime (this hopefully shouldn't be noticeable...)
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);

        // draw at edge of screen even if mouse is off it
        int cursorDrawX = Math.min(evt.getMouseX(), MC.getWindow().getGuiScaledWidth() - 5);
        int cursorDrawY = Math.min(evt.getMouseY(), MC.getWindow().getGuiScaledHeight() - 5);
        cursorDrawX = Math.max(0, cursorDrawX);
        cursorDrawY = Math.max(0, cursorDrawY);
        ResourceLocation texture;

        // the arrow, sword and shovel point from their top-left corner; the rest are centred on the mouse
        int cursorOffset = -8;
        if (Keybindings.altMod.isDown() && rightClickDown)
            texture = TEXTURE_ROTATE;
        else if (Keybindings.altMod.isDown())
            texture = TEXTURE_MOVE;
        else if (leftClickAction != null && leftClickAction.equals(UnitAction.ATTACK)) {
            texture = TEXTURE_SWORD;
            cursorOffset = 0;
        } else if (leftClickAction != null && leftClickAction.equals(UnitAction.BUILD_REPAIR)) {
            texture = TEXTURE_SHOVEL;
            cursorOffset = 0;
        } else if (leftClickAction != null || leftClickSandboxAction != null || ItemClientEvents.hasLeftClickAction())
            texture = TEXTURE_CROSS;
        else {
            texture = TEXTURE_CURSOR;
            cursorOffset = 0;
        }
        // a fixed 32 screen pixels (2 per texel) whatever the GUI scale, like an OS cursor
        float k = 2f / (float) MC.getWindow().getGuiScale();
        evt.getGuiGraphics().pose().pushPose();
        evt.getGuiGraphics().pose().translate(cursorDrawX + cursorOffset * k, cursorDrawY + cursorOffset * k, 2500);
        evt.getGuiGraphics().pose().scale(k, k, 1);
        evt.getGuiGraphics().blit(texture, 0, 0, 16, 16, 16, 16, 16, 16, 16, 16);
        evt.getGuiGraphics().pose().popPose();

        // ***********************************************
        // Convert cursor on-screen 2d pos to world 3d pos
        // ***********************************************
        cursorWorldPosLast = new Vector3d(
                cursorWorldPos.x,
                cursorWorldPos.y,
                cursorWorldPos.z
        );
        cursorWorldPos = MiscUtil.screenPosToWorldPos(MC, evt.getMouseX(), evt.getMouseY());

        // calc near and far cursorWorldPos to get a cursor line vector
        Vector3d lookVector = MiscUtil.getPlayerLookVector(MC);
        Vector3d cursorWorldPosNear = MyMath.addVector3d(cursorWorldPos, lookVector, -200);
        Vector3d cursorWorldPosFar = MyMath.addVector3d(cursorWorldPos, lookVector, 200);

        // only spend time doing refining calcs for if we actually moved the cursor (or if this is the first time)
        if (cursorWorldPos.x != cursorWorldPosLast.x || cursorWorldPos.y != cursorWorldPosLast.y || cursorWorldPos.z != cursorWorldPosLast.z) {

            Vec3 hitPos = getRefinedCursorWorldPos(cursorWorldPosNear, cursorWorldPosFar);
            cursorWorldPos = new Vector3d(hitPos.x, hitPos.y, hitPos.z);
            preselectedBlockPos = new BlockPos((int) Math.floor(hitPos.x), (int) Math.floor(hitPos.y), (int) Math.floor(hitPos.z));

            boolean usingPosAbove = false;

            // if we clipped a non-solid block (eg. tall grass) search adjacent blocks for a next-best match
            if (!MiscUtil.isSolidBlocking(MC.level, preselectedBlockPos)) {
                preselectedBlockPos = getRefinedBlockPos(preselectedBlockPos, cursorWorldPosNear);
                // disallow selecting a block just below a fluid block
                if (!MC.level.getBlockState(preselectedBlockPos.above()).getFluidState().isEmpty()) {
                    preselectedBlockPos = preselectedBlockPos.above();
                    usingPosAbove = true;
                }
            }

            if (!usingPosAbove &&
                    !BuildingUtils.isPosInsideAnyBuilding(true, preselectedBlockPos) &&
                    BuildingUtils.isPosInsideAnyBuilding(true, preselectedBlockPos.above()) &&
                    ResourceSources.getFromBlockPos(preselectedBlockPos, MC.level) == null)
                preselectedBlockPos = preselectedBlockPos.above();
            else if (ResourceSources.GATHERABLE_PLANTS.contains(MC.level.getBlockState(preselectedBlockPos.above()).getBlock()))
                preselectedBlockPos = preselectedBlockPos.above();
            else if (HudClientEvents.hudSelectedEntity instanceof WorkerUnit && isHarvestableCropAbove(preselectedBlockPos))
                preselectedBlockPos = preselectedBlockPos.above();
        }

        // ****************************************
        // Find entity moused over and/or selected
        // ****************************************
        List<LivingEntity> nearbyEntities = MiscUtil.getEntitiesWithinRange(cursorWorldPos, 30, LivingEntity.class, MC.level);
        nearbyEntities.sort(Comparator.comparing((le) -> {
            int priority = 0;
            if (le instanceof HeroUnit)
                priority += 5;
            if (le instanceof Unit unit) {
                priority += 1;
                priority += unit.getAbilities().get().size();
                priority += unit.getCost().population;
            }
            return -priority;
        }));

        UnitClientEvents.clearPreselectedUnits();

        for (LivingEntity entity : nearbyEntities) {
            // don't let the player select themselves
            if (entity.getId() == MC.player.getId())
                continue;

            // inflate by set amount to improve click accuracy
            AABB entityaabb = entity.getBoundingBox().inflate(0.1);
            if (entity instanceof Unit unit) {
                entityaabb = unit.getInflatedSelectionBox();
            } else if (entity instanceof Chicken) {
                entityaabb = entityaabb.inflate(0.2f, 0, 0.2f);
                entityaabb.setMaxY(entityaabb.maxY + 0.6f);
            }
            if (StrategicMapClientEvents.isOpen())
                entityaabb = entityaabb.inflate(StrategicMapClientEvents.iconReach(), 0, StrategicMapClientEvents.iconReach());

            if (MyMath.rayIntersectsAABBCustom(cursorWorldPosNear, MiscUtil.getPlayerLookVector(MC), entityaabb)) {
                UnitClientEvents.addPreselectedUnit(entity);
                if (UnitClientEvents.getPreselectedUnits().size() > 0)
                    break; // only allow one moused-over unit at a time
            }
        }

        // **********************
        // Find items moused over
        // **********************
        List<ItemEntity> nearbyItems = MiscUtil.getEntitiesWithinRange(cursorWorldPos, OrthoviewClientEvents.getZoom() * 2, ItemEntity.class, MC.level);

        ItemClientEvents.clearPreselectedItems();
        ItemClientEvents.clearRenderedItems();
        for (ItemEntity itemEntity : nearbyItems) {
            ItemClientEvents.addRenderedItem(itemEntity);
            // inflate by set amount to improve click accuracy
            AABB entityaabb = itemEntity.getBoundingBox().inflate(0.25);
            entityaabb.setMaxY(entityaabb.maxY + 0.75d);
            if (MyMath.rayIntersectsAABBCustom(cursorWorldPosNear, MiscUtil.getPlayerLookVector(MC), entityaabb)) {
                ItemClientEvents.addPreselectedItem(itemEntity);
            }
        }

        // *******************************
        // Calculate box-preselected units
        // *******************************
        // weird bug when downPos == dragPos makes random entities get selected by this algorithm
        float dist = cursorLeftClickDownPos.distanceToSqr(cursorLeftClickDragPos);

        if (leftClickDown && dist > 0 && !Keybindings.altMod.isDown()) {

            // can't use AABB here as it's always axis-aligned (ie. no camera-rotation)
            // instead, improvise our own quad
            // https://math.stackexchange.com/questions/1472049/check-if-a-point-is-inside-a-rectangular-shaped-area-3d

            List<LivingEntity> entitiesInRange = MiscUtil.getEntitiesWithinRange(cursorWorldPos, 100, LivingEntity.class, MC.level);

            ArrayList<Vec3> uvwp = MyMath.prepIsPointInsideRect3d(MC,
                    (int) cursorLeftClickDownPos.x, (int) cursorLeftClickDownPos.y, // top left
                    (int) cursorLeftClickDownPos.x, (int) cursorLeftClickDragPos.y, // bottom left
                    (int) cursorLeftClickDragPos.x, (int) cursorLeftClickDragPos.y // bottom right
            );
            for (LivingEntity entity : entitiesInRange) {
                if (MyMath.isPointInsideRect3d(uvwp, entity.getBoundingBox().getCenter()) &&
                        entity.getId() != MC.player.getId() &&
                        !UnitClientEvents.getPreselectedUnits().contains(entity))
                    UnitClientEvents.addPreselectedUnit(entity);
            }
        }
    }


    public static boolean isBoxSelecting() {
        return cursorLeftClickDownPos.x >= 0 &&
                cursorLeftClickDownPos.y >= 0 &&
                cursorLeftClickDragPos.x >= 0 &&
                cursorLeftClickDragPos.y >= 0;
    }

    // draw box selection rectangle, once per frame (the overlay event fires once per overlay, stacking the fill)
    @SubscribeEvent
    public static void renderOverlay(net.minecraftforge.client.event.RenderGuiEvent.Post evt) {

        if (leftClickDown && !Keybindings.altMod.isDown()) {
            // a faint green fill with a thin, half-transparent green border, in HUD units
            var scale = com.solegendary.reignofnether.hud.layout.HudGeometry.scale();
            int x0 = scale.toUnits(Math.min(cursorLeftClickDownPos.x, cursorLeftClickDragPos.x));
            int y0 = scale.toUnits(Math.min(cursorLeftClickDownPos.y, cursorLeftClickDragPos.y));
            int x1 = scale.toUnits(Math.max(cursorLeftClickDownPos.x, cursorLeftClickDragPos.x));
            int y1 = scale.toUnits(Math.max(cursorLeftClickDownPos.y, cursorLeftClickDragPos.y));
            if (x1 - x0 <= 4 && y1 - y0 <= 4)
                return;
            GuiGraphics g = evt.getGuiGraphics();
            float k = scale.poseScale();
            g.pose().pushPose();
            g.pose().scale(k, k, 1);
            g.fill(x0, y0, x1, y1, 0x1A41E868);
            Theme.ring(g, x0, y0, x1 - x0, y1 - y0, 1, 0x8041E868);
            g.pose().popPose();
        }
    }

    @SubscribeEvent
    public static void onMouseClick(ScreenEvent.MouseButtonPressed.Post evt) {

        if (!OrthoviewClientEvents.isEnabled() ||
                MinimapClientEvents.isPointInsideMinimap(evt.getMouseX(), evt.getMouseY()) ||
                HudClientEvents.isMouseOverAnyButtonOrHud())
            return;

        // select a moused over entity by left clicking it
        if (evt.getButton() == GLFW.GLFW_MOUSE_BUTTON_1) {
            cursorLeftClickDownPos = new Vec2(floor(evt.getMouseX()), floor(evt.getMouseY()));
            cursorLeftClickDragPos = new Vec2(floor(evt.getMouseX()), floor(evt.getMouseY()));
            leftClickDown = true;
        }
        if (evt.getButton() == GLFW.GLFW_MOUSE_BUTTON_2) {
            cursorRightClickDownPos = new Vec2(floor(evt.getMouseX()), floor(evt.getMouseY()));
            cursorRightClickDragPos = new Vec2(floor(evt.getMouseX()), floor(evt.getMouseY()));
            rightClickStartBp = getPreselectedBlockPos();
            rightClickDown = true;
        }
    }

    @SubscribeEvent
    public static void onMouseDrag(ScreenEvent.MouseDragged.Pre evt) {
        if (!OrthoviewClientEvents.isEnabled())
            return;

        if (cursorLeftClickDownPos.x >= 0 || cursorLeftClickDownPos.y >= 0)
            cursorLeftClickDragPos = new Vec2(floor(evt.getMouseX()), floor(evt.getMouseY()));

        if (rightClickDown)
            cursorRightClickDragPos = new Vec2(floor(evt.getMouseX()), floor(evt.getMouseY()));
    }

    @SubscribeEvent
    public static void onMouseRelease(ScreenEvent.MouseButtonReleased.Post evt) {
        if (!OrthoviewClientEvents.isEnabled()) return;

        // select a moused over entity by left clicking it
        if (evt.getButton() == GLFW.GLFW_MOUSE_BUTTON_1) {
            leftClickDown = false;

            // enact box selection, excluding non-unit mobs
            // for single-click selection, see UnitClientEvents
            // except if attack-moving or no owned units are preselected (to prevent deselection)
            ArrayList<LivingEntity> preselectedUnit = UnitClientEvents.getPreselectedUnits();
            if (preselectedUnit.size() > 0 && !cursorLeftClickDownPos.equals(cursorLeftClickDragPos)) {

                // only act if there is at least 1 owned entity so we don't deselect things by box selecting only non-owned entities
                int ownedEntities = 0;
                for (LivingEntity unit : preselectedUnit)
                    if (UnitClientEvents.getPlayerToEntityRelationship(unit) == Relationship.OWNED ||
                            NonUnitClientEvents.canControlAllMobs() ||
                            SharingClient.canControl(unit))
                        ownedEntities += 1;

                if (ownedEntities > 0) {
                    ArrayList<LivingEntity> unitsToAdd = new ArrayList<>();
                    for (LivingEntity unit : preselectedUnit)
                        if (UnitClientEvents.getPlayerToEntityRelationship(unit) == Relationship.OWNED ||
                                NonUnitClientEvents.canControlAllMobs() ||
                                SharingClient.canControl(unit))
                            unitsToAdd.add(unit);

                    if (Keybindings.shiftMod.isDown()) {
                        List<Integer> selectedIds = new ArrayList<>();
                        for (LivingEntity livingEntity : UnitClientEvents.getSelectedUnits()) {
                            Integer id = livingEntity.getId();
                            selectedIds.add(id);
                        }
                        unitsToAdd.removeIf(e -> selectedIds.contains(e.getId()));
                    } else {
                        UnitClientEvents.clearSelectedUnits();
                    }

                    for (LivingEntity unit : unitsToAdd)
                        UnitClientEvents.addSelectedUnit(unit);
                    HudClientEvents.setLowestCdHudEntity();
                }

            }
            cursorLeftClickDownPos = new Vec2(-1, -1);
            cursorLeftClickDragPos = new Vec2(-1, -1);
        }
        if (evt.getButton() == GLFW.GLFW_MOUSE_BUTTON_2) {
            rightClickDown = false;
            cursorRightClickDownPos = new Vec2(-1, -1);
            cursorRightClickDragPos = new Vec2(-1, -1);
        }
    }

    // prevent moused over blocks being outlined in the usual way (ie. by raytracing from player to block)
    @SubscribeEvent
    public static void onHighlightBlockEvent(RenderHighlightEvent.Block evt) {
        if (MC.level != null && OrthoviewClientEvents.isEnabled())
            evt.setCanceled(true);
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent evt) {
        if (evt.getStage() != RenderLevelStageEvent.Stage.AFTER_CUTOUT_BLOCKS ||
                HudClientEvents.isMouseOverAnyButtonOrHud())
            return;
        if (MC.level != null && OrthoviewClientEvents.isEnabled()) {

            BuildingPlacement preSelBuilding = BuildingClientEvents.getPreselectedBuilding();
            // don't draw block outline if we've selected a builder unit and are mousing over a building (unless leftClick action is MOVE)
            boolean buildingTargetedByWorker = (HudClientEvents.hudSelectedEntity instanceof WorkerUnit &&
                    preSelBuilding != null &&
                    CursorClientEvents.getLeftClickAction() != UnitAction.MOVE &&
                    (BuildingClientEvents.getPlayerToBuildingRelationship(preSelBuilding) == Relationship.OWNED ||
                            CursorClientEvents.getLeftClickAction() == UnitAction.BUILD_REPAIR));
            // same for attacker
            boolean buildingTargetedByAttacker = (HudClientEvents.hudSelectedEntity instanceof AttackerUnit &&
                    preSelBuilding != null &&
                    CursorClientEvents.getLeftClickAction() != UnitAction.MOVE &&
                    (BuildingClientEvents.getPlayerToBuildingRelationship(preSelBuilding) != Relationship.OWNED ||
                            CursorClientEvents.getLeftClickAction() == UnitAction.ATTACK));

            // do we own any of the selected buildings or entities?
            // will be false if there are none selected in the first place
            boolean ownAnySelected = false;
            ArrayList<BuildingPlacement> selBuildings = BuildingClientEvents.getSelectedBuildings();
            for (BuildingPlacement building : selBuildings)
                if (building != null && BuildingClientEvents.getPlayerToBuildingRelationship(building) == Relationship.OWNED)
                    ownAnySelected = true;
            for (LivingEntity entity : UnitClientEvents.getSelectedUnits()) {
                if (UnitClientEvents.getPlayerToEntityRelationship(entity) == Relationship.OWNED) {
                    ownAnySelected = true;
                    break;
                }
            }
            boolean isLeftClickActionStartRTS = leftClickAction != null &&
                    List.of(UnitAction.STARTRTS_VILLAGERS,
                            UnitAction.STARTRTS_MONSTERS,
                            UnitAction.STARTRTS_PIGLINS).contains(leftClickAction);

            if ((!OrthoviewClientEvents.isCameraMovingByMouse() &&
                    !leftClickDown && ownAnySelected &&
                    UnitClientEvents.getPreselectedUnits().size() == 0 &&
                    BuildingClientEvents.getPreselectedBuilding() == null &&
                    ItemClientEvents.getPreselectedItems().isEmpty() &&
                    !buildingTargetedByWorker && !buildingTargetedByAttacker) || isLeftClickActionStartRTS || getLeftClickSandboxAction() != null) {

                ResourceLocation rl = MyRenderer.WHITE_TEXTURE;
                var vertexConsumer = MC.renderBuffers().bufferSource().getBuffer(RenderType.entityTranslucent(rl));
                if (MiscUtil.isSnowLayerBlock(MC.level.getBlockState(getPreselectedBlockPos().offset(0, 1, 0)).getBlock())) {
                    AABB aabb = new AABB(preselectedBlockPos);
                    aabb = aabb.setMaxY(aabb.maxY + 0.13f);
                    MyRenderer.drawSolidBox(evt.getPoseStack(), vertexConsumer, aabb, null, 1, 1, 1, rightClickDown ? 0.3f : 0.15f, MyRenderer.WHITE_TEXTURE);
                    aabb = new AABB(preselectedBlockPos).move(0, 0.13, 0);
                    MyRenderer.drawLineBox(evt.getPoseStack(), aabb, 1.0f, 1.0f, 1.0f, rightClickDown ? 1.0f : 0.5f);
                } else {
                    MyRenderer.drawBox(evt.getPoseStack(), vertexConsumer, preselectedBlockPos, 1, 1, 1, rightClickDown ? 0.3f : 0.15f);
                    MyRenderer.drawBlockOutline(evt.getPoseStack(), preselectedBlockPos, rightClickDown ? 1.0f : 0.5f);
                }
            }
        }
    }

    // is bp loose farmland/soul sand (not part of any building) with a fully grown food crop on top of it?
    private static boolean isHarvestableCropAbove(BlockPos bp) {
        if (MC.level == null || BuildingUtils.isPosInsideAnyBuilding(true, bp))
            return false;
        Block block = MC.level.getBlockState(bp).getBlock();
        if (block != Blocks.FARMLAND && block != Blocks.SOUL_SAND)
            return false;
        BlockState bsAbove = MC.level.getBlockState(bp.above());
        ResourceSource crop = ResourceSources.getFromBlockState(bsAbove);
        return crop != null && crop.resourceName == ResourceName.FOOD && crop.resourceValue > 0 && crop.blockStateTest.test(bsAbove);
    }

    // returns the exact spot that the cursorWorldPos ray meets a solid block
    public static Vec3 getRefinedCursorWorldPos(Vector3d cursorWorldPosNear, Vector3d cursorWorldPosFar) {
        Vec3 vectorNear = new Vec3(cursorWorldPosNear.x, cursorWorldPosNear.y, cursorWorldPosNear.z);
        Vec3 vectorFar = new Vec3(cursorWorldPosFar.x, cursorWorldPosFar.y, cursorWorldPosFar.z);

        // clip() returns the point of clip, not the clipped block giving off-by-one errors so move slightly to compensate
        HitResult hitResult = null;
        if (MC.level != null) {
            hitResult = clip(MC.level, new ClipContext(vectorNear, vectorFar, ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, null));
        }

        if (hitResult != null)
            return hitResult.getLocation().add(new Vec3(-0.001, -0.001, -0.001));
        return new Vec3(0, 0, 0);
    }

    // from ClientLevel.clip() but added exception for leaf blocks
    private static BlockHitResult clip(ClientLevel level, ClipContext pContext) {
        return traverseBlocks(pContext.getFrom(), pContext.getTo(), pContext, (clipContext, blockPos) -> {
            BlockState blockstate = level.getBlockState(blockPos);
            FluidState fluidstate = level.getFluidState(blockPos);
            Vec3 vec3 = clipContext.getFrom();
            Vec3 vec31 = clipContext.getTo();
            VoxelShape voxelshape = clipContext.getBlockShape(blockstate, level, blockPos);
            BlockHitResult blockhitresult = level.clipWithInteractionOverride(vec3, vec31, blockPos, voxelshape, blockstate);
            VoxelShape voxelshape1 = clipContext.getFluidShape(fluidstate, level, blockPos);
            BlockHitResult blockhitresult1 = voxelshape1.clip(vec3, vec31, blockPos);
            double d0 = blockhitresult == null ? Double.MAX_VALUE : clipContext.getFrom().distanceToSqr(blockhitresult.getLocation());
            double d1 = blockhitresult1 == null ? Double.MAX_VALUE : clipContext.getFrom().distanceToSqr(blockhitresult1.getLocation());
            BlockHitResult result = d0 <= d1 ? blockhitresult : blockhitresult1;

            if (result != null) {
                BlockState bs = level.getBlockState(result.getBlockPos());
                if (OrthoviewClientEvents.shouldHideLeaves() && level.getBlockState(result.getBlockPos()).getBlock() instanceof LeavesBlock)
                    result = null;
                else if (!MiscUtil.isSolidBlocking(level, result.getBlockPos()) && bs.getFluidState().isEmpty())
                    result = null;
                else if (MiscUtil.isSnowLayerBlock(bs.getBlock()))
                    result = null;
            }
            return result;

        }, (p_151372_) -> {
            Vec3 vec3 = p_151372_.getFrom().subtract(p_151372_.getTo());
            return BlockHitResult.miss(p_151372_.getTo(), Direction.getNearest(vec3.x, vec3.y, vec3.z), new BlockPos((int) p_151372_.getTo().x, (int) p_151372_.getTo().y, (int) p_151372_.getTo().z));
        });
    }

    private static BlockPos getRefinedBlockPos(BlockPos bp, Vector3d cursorWorldPosNear) {
        ArrayList<BlockPos> blocks = new ArrayList<>();

        blocks.add(bp);
        blocks.add(bp.north());
        blocks.add(bp.south());
        blocks.add(bp.east());
        blocks.add(bp.west());
        blocks.add(bp.north().east());
        blocks.add(bp.south().east());
        blocks.add(bp.north().west());
        blocks.add(bp.south().west());

        blocks.add(bp.above());
        blocks.add(bp.above().north());
        blocks.add(bp.above().south());
        blocks.add(bp.above().east());
        blocks.add(bp.above().west());
        blocks.add(bp.above().north().east());
        blocks.add(bp.above().south().east());
        blocks.add(bp.above().north().west());
        blocks.add(bp.above().south().west());

        blocks.add(bp.below());
        blocks.add(bp.below().north());
        blocks.add(bp.below().south());
        blocks.add(bp.below().east());
        blocks.add(bp.below().west());
        blocks.add(bp.below().north().east());
        blocks.add(bp.below().south().east());
        blocks.add(bp.below().north().west());
        blocks.add(bp.below().south().west());

        BlockPos bestBp = bp;
        double smallestDist = 10000;
        Vector3d lookVector = MiscUtil.getPlayerLookVector(MC);

        for (BlockPos block : blocks) {
            double dist = new Vec3(block.getX(), block.getY(), block.getZ())
                    .distanceTo(new Vec3(cursorWorldPosNear.x, cursorWorldPosNear.y, cursorWorldPosNear.z));

            if (MC.level != null) {
                // if we have a worker selected then include resource blocks that would otherwise be ignored like plants
                boolean isBlockSelectableResource = false;
                if (HudClientEvents.hudSelectedEntity instanceof Unit workerUnit)
                    isBlockSelectableResource = ResourceSources.getFromBlockPos(block, MC.level) != null;

                BlockState bs = MC.level.getBlockState(block);
                if ((MiscUtil.isSolidBlocking(MC.level, block) || isBlockSelectableResource) &&
                        (!(bs.getBlock() instanceof LeavesBlock) || !OrthoviewClientEvents.shouldHideLeaves()) &&
                        !(MiscUtil.isSnowLayerBlock(bs.getBlock())) &&
                        MyMath.rayIntersectsAABBCustom(cursorWorldPosNear, lookVector, new AABB(block)) &&
                        dist < smallestDist) {
                    smallestDist = dist;
                    bestBp = block;
                }
            }
        }
        return bestBp;
    }
}


