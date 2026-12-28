package com.solegendary.reignofnether.orthoview;

import com.solegendary.reignofnether.minimap.StrategicMapClientEvents;
import com.solegendary.reignofnether.player.PlayerRole;
import com.solegendary.reignofnether.player.PlayerRolesClient;
import com.solegendary.reignofnether.chat.SystemMessage;
import com.solegendary.reignofnether.chat.ChatLines;
import com.solegendary.reignofnether.chat.ChatPanel;
import com.solegendary.reignofnether.hud.layout.HudGeometry;
import com.solegendary.reignofnether.player.PlayerClientEvents;
import com.solegendary.reignofnether.soldier.SoldierHudClientEvents;
import com.solegendary.reignofnether.ui.HudScale;
import com.solegendary.reignofnether.ui.Text;
import com.solegendary.reignofnether.ui.Theme;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ChatScreen;
import com.solegendary.reignofnether.ReignOfNether;
import com.solegendary.reignofnether.building.BuildingClientEvents;
import com.solegendary.reignofnether.building.custombuilding.CustomBuildingClientEvents;
import com.solegendary.reignofnether.building.BuildingPlacement;
import com.solegendary.reignofnether.building.addon.RangeIndicatorAddon;
import com.solegendary.reignofnether.config.ReignOfNetherClientConfigs;
import com.solegendary.reignofnether.fogofwar.FogOfWarClientEvents;
import com.solegendary.reignofnether.guide.CinematicClient;
import com.solegendary.reignofnether.guiscreen.TopdownGui;
import com.solegendary.reignofnether.guiscreen.TopdownGuiServerboundPacket;
import com.solegendary.reignofnether.hud.buttons.Button;
import com.solegendary.reignofnether.hud.HudClientEvents;
import com.solegendary.reignofnether.hud.TextInputClientEvents;
import com.solegendary.reignofnether.sandbox.SandboxPanel;
import com.solegendary.reignofnether.keybinds.Keybinding;
import com.solegendary.reignofnether.keybinds.Keybindings;
import com.solegendary.reignofnether.minimap.MinimapClientEvents;
import com.solegendary.reignofnether.player.PlayerServerboundPacket;
import com.solegendary.reignofnether.startpos.StartPosClientEvents;
import com.solegendary.reignofnether.startpos.StartPosServerboundPacket;
import com.solegendary.reignofnether.ui.Icon;
import com.solegendary.reignofnether.unit.UnitClientEvents;
import com.solegendary.reignofnether.faction.Factions;
import com.solegendary.reignofnether.util.MiscUtil;
import com.solegendary.reignofnether.util.MyMath;
import com.solegendary.reignofnether.util.WorldState;
import net.minecraft.client.CameraType;
import net.minecraft.client.CloudStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.client.tutorial.TutorialSteps;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.util.Mth;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.*;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.joml.Matrix4f;
import org.joml.Vector3d;
import org.lwjgl.BufferUtils;
import org.lwjgl.glfw.GLFW;

import java.nio.DoubleBuffer;
import java.util.HashMap;
import java.util.List;

import static com.solegendary.reignofnether.util.MiscUtil.fcs;
import static net.minecraft.util.Mth.sign;

/**
 * Handler that implements and manages hotkeys for the orthographic camera.
 *
 * @author SoLegendary, adapted from Mineshot by Nico Bergemann <barracuda415 at yahoo.de>
 */
public class OrthoviewClientEvents {

    static {
        WorldState.onClientReset(OrthoviewClientEvents::unlockCam);
    }

    public static final int CHAT_Y_OFFSET = -55; // shift chat up by this much when in RTS cam to make room for the

    public enum LeafHideMethod {
        NONE, AROUND_UNITS_AND_CURSOR, // requires threaded video option
        ALL
    }

    public static boolean shouldHideLeaves() {
        return hideLeavesMethod != LeafHideMethod.NONE;
    }

    public static LeafHideMethod hideLeavesMethod = LeafHideMethod.NONE;
    public static int enabledCount = 0;
    public static boolean enabled = false;
    private static boolean snapYOnJoin = false;
    private static boolean cameraMovingByMouse = false; // excludes edgepanning

    private static final Minecraft MC = Minecraft.getInstance();
    private static final float ZOOM_STEP_KEY = 5;
    private static final float ZOOM_STEP_SCROLL = 1;
    private static final float ZOOM_MIN = 10;
    private static final float ZOOM_MAX = 90;
    private static final float CAMROTY_MAX = -20;
    private static final float CAMROTY_MIN = -90;
    private static final float CAMROT_MOUSE_SENSITIVITY = 0.12f;

    private static final float ZOOM_DEFAULT = 30;
    private static final float CAMROTX_DEFAULT = 135;
    private static final float CAMROTY_DEFAULT = -45;

    private static final int FORCE_PAN_TICKS_DEFAULT = 20;
    private static int forcePanTicksLeft = 0;
    private static int forcePanTicksMax = FORCE_PAN_TICKS_DEFAULT;
    private static float forcePanTargetX = 0;
    private static float forcePanTargetZ = 0;
    private static float forcePanOriginalX = 0;
    private static float forcePanOriginalZ = 0;
    private static float forcePanOriginalZoom = 0;
    private static float forceZoom = 0;

    private static final int FORCE_ROT_FRAMES_MAX = 20;
    private static int forceRotFramesLeft = 0;
    private static float forceRotTargetX = 0;
    private static float forceRotOriginalX = 0;

    private static int cameraLockTicksLeft = 0;
    private static boolean cameraLocked = false;

    private static float zoom = 30; // * 2 = number of blocks in height (higher == zoomed out)
    private static float camRotX = 135; // left/right - should start northeast (towards -Z,+X)
    private static float camRotY = -45; // up/down
    private static float camRotAdjX = 0;
    private static float camRotAdjY = 0;
    private static float mouseRightDownX = 0;
    private static float mouseRightDownY = 0;
    private static float mouseLeftDownX = 0;
    private static float mouseLeftDownY = 0;
    public static final float MAX_PAN_SENSITIVITY = 3.0f;

    // by default orthoview players stay at BASE_Y, but can be raised to as high as MAX_Y if they are clipping terrain
    public static double orthoviewPlayerBaseY = 100;
    public static double orthoviewPlayerMaxY = 160;
    private static double minOrthoviewY = 0;

    private static final List<Keybinding> CAMERA_KEYBINDS = List.of(
            Keybindings.getFnum(4),
            Keybindings.getFnum(5),
            Keybindings.getFnum(6),
            Keybindings.getFnum(7)
    );
    private static final HashMap<Keybinding, Vec3> cameraHotkeys = new HashMap<>();

    public static void setMinOrthoviewY(double value) {
        minOrthoviewY = value;
        if (MC.level != null && MC.player != null && MC.player.getY() < value + 15 && MC.gameMode != null &&
            (MC.gameMode.getPlayerMode() == GameType.CREATIVE ||
            MC.gameMode.getPlayerMode() == GameType.SPECTATOR) && isEnabled()) {
            MC.player.move(MoverType.SELF, new Vec3(0, minOrthoviewY - MC.player.getY() + 15, 0));
        }
    }

    private static float getEdgeCamPanSensitivity() {
        return (float) (Math.sqrt(getZoom()) / (Math.sqrt(ZOOM_MAX))) * getPanSensitivityMult();
    }
    public static float getPanSensitivityMult() {
        return (float) ReignOfNetherClientConfigs.CAMERA_SENSITIVITY.get() / 10f;
    }
    public static void adjustPanSensitivityMult(boolean increase) {
        if (increase && Math.round(getPanSensitivityMult() * 10) < (MAX_PAN_SENSITIVITY * 10))
            ReignOfNetherClientConfigs.CAMERA_SENSITIVITY.set(ReignOfNetherClientConfigs.CAMERA_SENSITIVITY.get() + 1);
        else if (!increase && Math.round(getPanSensitivityMult() * 10) > 1)
            ReignOfNetherClientConfigs.CAMERA_SENSITIVITY.set(ReignOfNetherClientConfigs.CAMERA_SENSITIVITY.get() - 1);
    }

    public static void updateOrthoviewY() {
        if (MC.player != null && MC.level != null) {
            BlockPos playerPos = MC.player.blockPosition();
            int radius = 10; // Defines the area around the player to sample heights
            int sumHeights = 0;
            int count = 0;

            // Iterate through a square area around the player
            for (int x = -radius; x <= radius; x++) {
                for (int z = -radius; z <= radius; z++) {
                    int blockX = playerPos.getX() + x;
                    int blockZ = playerPos.getZ() + z;
                    int height = MC.level.getHeight(Heightmap.Types.MOTION_BLOCKING, blockX, blockZ);
                    sumHeights += height;
                    count++;
                }
            }
            // Calculate the average height
            int avgHeight = count > 0 ? sumHeights / count : playerPos.getY();

            // Update ORTHOVIEW values based on the average height
            orthoviewPlayerBaseY = Math.max(avgHeight + 30, minOrthoviewY);
            orthoviewPlayerMaxY = avgHeight + 100;
        }
    }

    public static boolean isEnabled() {
        return enabled;
    }

    public static boolean isCameraMovingByMouse() {
        return cameraMovingByMouse;
    }

    public static float getZoom() {
        float top = StrategicMapClientEvents.blend();
        return top <= 0 ? zoom : Mth.lerp(top, zoom, topDownZoom());
    }

    private static float screenAspect() {
        return MC.getWindow().getWidth() / (float) Math.max(1, MC.getWindow().getHeight());
    }

    // the screen stays inside the circle of drawn chunks and inside the world border, so no edge is ever empty
    private static float topDownZoom() {
        float aspect = screenAspect();
        float radius = (MC.options.getEffectiveRenderDistance() - 1) * 16;
        float fit = radius * 2 / Mth.sqrt(1 + aspect * aspect);
        if (MC.level != null) {
            WorldBorder border = MC.level.getWorldBorder();
            float cos = Math.abs(Mth.cos(getCamRotX() * Mth.DEG_TO_RAD));
            float sin = Math.abs(Mth.sin(getCamRotX() * Mth.DEG_TO_RAD));
            // how far the turned screen reaches along each axis of the border
            fit = Math.min(fit, (float) Math.min((border.getMaxZ() - border.getMinZ()) / (cos + aspect * sin),
                    (border.getMaxX() - border.getMinX()) / (aspect * cos + sin)));
        }
        return Mth.clamp(fit, ZOOM_DEFAULT, 400);
    }

    public static float getCamRotX() {
        return -camRotX - camRotAdjX;
    }

    public static float getCamRotY() {
        return Mth.lerp(StrategicMapClientEvents.blend(), -camRotY - camRotAdjY, 90);
    }

    // a replay following a player's recorded camera (zoom and getCamRotX())
    public static void setCam(float zoomValue, float rotX) {
        zoom = Mth.clamp(zoomValue, ZOOM_MIN, ZOOM_MAX);
        camRotX = -rotX - camRotAdjX;
    }

    public static boolean isCameraLocked() {
        return cameraLockTicksLeft > 0 || cameraLocked || CinematicClient.isLocked();
    }

    public static void lockCam() {
        cameraLocked = true;
    }

    public static void unlockCam() {
        cameraLocked = false;
    }

    private static void reset() {
        zoom = ZOOM_DEFAULT;
        camRotX = CAMROTX_DEFAULT;
        camRotY = CAMROTY_DEFAULT;
    }

    public static void rotateCam(float x, float y) {
        if (isCameraLocked()) {
            return;
        }
        camRotX += x;
        if (camRotX >= 360) {
            camRotX -= 360;
        }
        if (camRotX <= -360) {
            camRotX += 360;
        }

        /*
        camRotY += y;
        if (camRotY > CAMROTY_MAX)
            camRotY = CAMROTY_MAX;
        if (camRotY < CAMROTY_MIN)
            camRotY = CAMROTY_MIN;
         */
    }

    public static void zoomCam(float zoomAdj) {
        if (isCameraLocked()) {
            return;
        }
        // past the furthest zoom the camera turns to look straight down
        if (StrategicMapClientEvents.isOpen()) {
            if (zoomAdj < 0)
                StrategicMapClientEvents.close();
            return;
        }
        if (zoomAdj > 0 && zoom >= ZOOM_MAX) {
            StrategicMapClientEvents.scrollPast();
            return;
        }
        StrategicMapClientEvents.cancelScroll();
        zoom += zoomAdj;
        if (zoom < ZOOM_MIN) {
            zoom = ZOOM_MIN;
        }
        if (zoom > ZOOM_MAX) {
            zoom = ZOOM_MAX;
        }
    }

    public static void panCam(float x, float y, float z) { // pan camera relative to rotation
        if (MC.player != null) {
            Vec2 XZRotated = MyMath.rotateCoords(x, z, getCamRotX());
            MC.player.move(MoverType.SELF, new Vec3(XZRotated.x, y, XZRotated.y));
            clampPlayerToWorldBorder();
        }
    }

    // spectator skips vanilla border collision, so snap back inside on every move
    private static void clampPlayerToWorldBorder() {
        if (MC.player == null || MC.level == null) return;
        WorldBorder border = MC.level.getWorldBorder();
        double margin = 1.0D;
        double minX = border.getMinX() + margin;
        double maxX = border.getMaxX() - margin;
        double minZ = border.getMinZ() + margin;
        double maxZ = border.getMaxZ() - margin;
        if (maxX <= minX || maxZ <= minZ) return;
        double x = MC.player.getX();
        double z = MC.player.getZ();
        double cx = Mth.clamp(x, minX, maxX);
        double cz = Mth.clamp(z, minZ, maxZ);
        if (cx != x || cz != z)
            MC.player.setPos(cx, MC.player.getY(), cz);
    }

    public static void forceMoveCam(int x, int z, int cameraLockTicks) {
        forceMoveCam(x, z, cameraLockTicks, FORCE_PAN_TICKS_DEFAULT, (int) ZOOM_DEFAULT);
    }

    // lock the camera and move it towards a location, remain locked for cameraLockTicks
    public static void forceMoveCam(int x, int z, int cameraLockTicks, int forcePanTicks, int zoomLevel) {
        enableForScript();
        if (MC.player != null && OrthoviewClientEvents.isEnabled()) {
            forcePanTicksLeft = forcePanTicks;
            forcePanTicksMax = forcePanTicksLeft;
            forcePanTargetX = x;
            forcePanTargetZ = z;
            cameraLockTicksLeft = forcePanTicks + cameraLockTicks;
            forcePanOriginalX = MC.player.getOnPos().getX();
            forcePanOriginalZ = MC.player.getOnPos().getZ();
            forceZoom = zoomLevel == 0 ? zoom : zoomLevel;
            forcePanOriginalZoom = zoom;
        }
    }

    public static void forceMoveCam(String playerName, Vec3i pos, int cameraLockTicks, int forcePanTicks, int zoomLevel) {
        if (MC.player != null && MC.player.getName().getString().equals(playerName)) {
            forceMoveCam(pos.getX(), pos.getZ(), cameraLockTicks, forcePanTicks, zoomLevel);
        }
    }

    public static void forceMoveCam(Vec3i pos, int cameraLockTicks) {
        forceMoveCam(pos.getX(), pos.getZ(), cameraLockTicks);
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent evt) {
        if (evt.phase != TickEvent.Phase.END) {
            return;
        }

        long windowHandle = MC.getWindow().getWindow();
        int cursorMode;

        try {
            cursorMode = GLFW.glfwGetInputMode(windowHandle, GLFW.GLFW_CURSOR);
        } catch (NullPointerException | IllegalStateException e) {
            cursorMode = GLFW.GLFW_CURSOR_NORMAL;
        }
        
        boolean grabbed = cursorMode == GLFW.GLFW_CURSOR_DISABLED;
        if (MC.screen == null && !grabbed && MC.isWindowActive()) {
            MC.mouseHandler.releaseMouse();
            MC.mouseHandler.grabMouse();
        }

        if (isEnabled() && MC.gameMode != null && (
            MC.gameMode.getPlayerMode() == GameType.ADVENTURE || MC.gameMode.getPlayerMode() == GameType.SURVIVAL
                || PlayerRolesClient.myRole() == PlayerRole.SOLDIER
        )) {
            toggleEnable();
        }

        if (cameraLockTicksLeft > 0) {
            cameraLockTicksLeft -= 1;
        }

        if (!OrthoviewClientEvents.isEnabled() || MC.player == null || MC.level == null) {
            forcePanTicksLeft = 0;
            return;
        }

        // on join, wait for the chunks under the camera then teleport to the right height once,
        // instead of the per-tick correction sliding there (it reads unloaded chunks as a drop)
        if (snapYOnJoin) {
            BlockPos bp = MC.player.blockPosition();
            if (!MC.level.hasChunksAt(bp.getX() - 10, bp.getZ() - 10, bp.getX() + 10, bp.getZ() + 10))
                return;
            snapYOnJoin = false;
            updateOrthoviewY();
            PlayerServerboundPacket.teleportPlayer(MC.player.getX(), orthoviewPlayerBaseY, MC.player.getZ());
            return;
        }

        if (MiscUtil.isGroundBlock(MC.level, MC.player.blockPosition().offset(0, -5, 0))
            && MC.player.getOnPos().getY() <= orthoviewPlayerMaxY) {
            panCam(0, 1f, 0);
        }
        if (!MiscUtil.isGroundBlock(MC.level, MC.player.blockPosition().offset(0, -6, 0))
            && MC.player.getOnPos().getY() >= orthoviewPlayerBaseY) {
            panCam(0, -1f, 0);
        }

        if (forcePanTicksLeft > 0) {
            float xDiff = (forcePanTargetX - forcePanOriginalX) / forcePanTicksMax;
            float zDiff = (forcePanTargetZ - forcePanOriginalZ) / forcePanTicksMax;
            float zoomDiff = (forceZoom - forcePanOriginalZoom) / forcePanTicksMax;
            zoom += zoomDiff;
            MC.player.move(MoverType.SELF, new Vec3(xDiff, 0, zDiff));
            clampPlayerToWorldBorder();
            forcePanTicksLeft -= 1;
        }
        updateOrthoviewY();
    }

    @SubscribeEvent
    public static void onClientLogin(ClientPlayerNetworkEvent.LoggingIn evt) {
        snapYOnJoin = true;
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent evt) throws NoSuchFieldException {
        if (evt.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS ||
            !OrthoviewClientEvents.isEnabled()) {
            return;
        }
        if (forceRotFramesLeft > 0) {
            float xDiff = (forceRotTargetX - forceRotOriginalX) / FORCE_ROT_FRAMES_MAX;
            rotateCam(-xDiff, 0);
            forceRotFramesLeft -= 1;
            if (forceRotFramesLeft <= 0) {
                camRotX = -forceRotTargetX;
                rotateCam(0,0);
            }
        }
    }

    public static void toggleEnable() {
        if (MC.level == null || MC.player == null) {
            return;
        }

        for (BuildingPlacement building : BuildingClientEvents.getBuildings()) {
            RangeIndicatorAddon ria;
            if ((ria = building.getBuilding().getActiveAddon(RangeIndicatorAddon.class)) != null)
                ria.updateHighlightBps(building);
        }

        enabled = !enabled;
        FaceCulling.setRtsView(enabled);

        if (enabled) {
            MC.options.tutorialStep = TutorialSteps.NONE;
            MC.getTutorial().stop();
            enabledCount += 1;
            PlayerServerboundPacket.enableOrthoview();
            MinimapClientEvents.setMapCentre(MC.player.getX(), MC.player.getZ());
            PlayerServerboundPacket.teleportPlayer(MC.player.getX(), orthoviewPlayerBaseY, MC.player.getZ());
            TopdownGuiServerboundPacket.openTopdownGui(MC.player.getId());
            MC.options.cloudStatus().set(CloudStatus.OFF);
            MC.options.hideGui = false; // for some reason, when gui is hidden, shape rendering goes whack
            MC.options.setCameraType(CameraType.FIRST_PERSON);
            switchToEasyIfPeaceful();
        } else {
            PlayerServerboundPacket.disableOrthoview();
            TopdownGuiServerboundPacket.closeTopdownGui(MC.player.getId());
            if (StartPosClientEvents.hasReservedPos()) {
                StartPosClientEvents.selectedFaction = Factions.NONE;
                StartPosServerboundPacket.unreservePos(StartPosClientEvents.getPos().pos);
            }
        }
    }

    public static void tryToSetCamera(String playerName, boolean value) {
        if (MC.player != null && MC.player.getName().getString().equals(playerName) && value != enabled) {
            tryToToggleEnable();
        }
    }

    public static void centreCameraOnPosForPlayer(String playerName, BlockPos bp) {
        if (MC.player != null && MC.player.getName().getString().equals(playerName))
            centreCameraOnPos(new Vec3(bp.getX(), bp.getY(), bp.getZ()));
    }

    public static void centreCameraOnPos(BlockPos bp) {
        centreCameraOnPos(new Vec3(bp.getX(), bp.getY(), bp.getZ()));
    }

    // moves the camera to the position such that x,z is at the centre of the screen
    public static void centreCameraOnPos(Vec3 pos) {
        if (MC.player == null) {
            return;
        }
        MinimapClientEvents.setMapCentre(pos.x, pos.z);
        Vec2 xz = cameraXZFor(pos);
        PlayerServerboundPacket.teleportPlayer((double) xz.x, MC.player.getY(), (double) xz.y);
    }

    // where the camera (the player) goes for pos to be at the centre of the screen
    private static Vec2 cameraXZFor(Vec3 pos) {
        // at 0deg by default camera is facing +Z and we want to move it backwards from this
        Vec2 XZRotated = MyMath.rotateCoords(0, -20, OrthoviewClientEvents.getCamRotX());
        float offset = (float) (Math.sqrt(getZoom()) / (Math.sqrt(ZOOM_MAX)));
        int yDiff = (int) (MC.player.getY() - pos.y) - 40;
        Vec2 XZRotatedOffset = MyMath.rotateCoords(0, -(offset * 35) - yDiff, -camRotX - camRotAdjX);
        return new Vec2((float) (pos.x + XZRotated.x + XZRotatedOffset.x), (float) (pos.z + XZRotated.y + XZRotatedOffset.y));
    }

    /** One step of keeping pos at the centre of the screen, eased so a moving target is followed smoothly. */
    public static void followPos(Vec3 pos) {
        if (MC.player == null || !isEnabled())
            return;
        Vec2 xz = cameraXZFor(pos);
        MC.player.setPos(Mth.lerp(0.25, MC.player.getX(), xz.x), MC.player.getY(), Mth.lerp(0.25, MC.player.getZ(), xz.y));
        clampPlayerToWorldBorder();
    }

    @SubscribeEvent
    public static void onRenderArm(RenderArmEvent evt) {
        if (isEnabled()) {
            evt.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onRenderHand(RenderHandEvent evt) {
        if (isEnabled()) {
            evt.setCanceled(true);
        }
    }

    @SubscribeEvent
    // can't use ScreenEvent.KeyboardKeyPressedEvent as that only happens when a screen is up
    public static void onInput(InputEvent.Key evt) {
        // Prevent repeated key actions
        if (evt.getAction() == GLFW.GLFW_PRESS) {
            if (evt.getKey() == Keybindings.getFnum(12).getKey()) {
                tryToToggleEnable();
            } else if (evt.getKey() == Keybindings.reset.getKey()) {
                reset();
            } else if (enabled && Keybindings.altMod.isDown() && !TextInputClientEvents.isAnyInputFocused()
                    && (evt.getKey() == Keybindings.rotCW.getKey() || evt.getKey() == Keybindings.rotCCW.getKey())) {
                fixedRotateCam(evt.getKey() == Keybindings.rotCW.getKey()); // Alt + arrow, like the minimap's rotate buttons
            }
            int i = 1;
            for (Keybinding keybind : CAMERA_KEYBINDS) {
                if (enabled && MC.player != null && evt.getKey() == keybind.getKey()) {
                    if (Keybindings.shiftMod.isDown()) {
                        cameraHotkeys.put(keybind, MC.player.position());
                        BlockPos bp = MC.player.blockPosition();
                        String bpStr = "(" + bp.getX() + ", " + + bp.getY() + ", " + + bp.getZ() + ")";
                        HudClientEvents.showTempMessageI18n(I18n.get("hud.reignofnether.camera_hotkey_set", i, bpStr));
                    } else if (cameraHotkeys.containsKey(keybind)) {
                        Vec3 vec3 = cameraHotkeys.get(keybind);
                        PlayerServerboundPacket.teleportPlayer(vec3.x, vec3.y, vec3.z);
                    }
                }
                i += 1;
            }
        }
    }

    // rotates the camera to fixed points at -135, -45, 45 and 135 degrees
    public static void fixedRotateCam(boolean clockwise) {
        if (forceRotFramesLeft <= 0) {
            camRotAdjX = 0;
            int roundedRotX = (Math.round(getCamRotX() / 90.0f) * 90) + 45;

            if (roundedRotX > getCamRotX() && clockwise)
                forceRotTargetX = roundedRotX;
            else if (roundedRotX < getCamRotX() && !clockwise)
                forceRotTargetX = roundedRotX - 90;
            else if (clockwise)
                forceRotTargetX = roundedRotX;
            else
                forceRotTargetX = roundedRotX - 90;

            if (forceRotTargetX == getCamRotX() && clockwise)
                forceRotTargetX += 90;
            else if (forceRotTargetX == getCamRotX())
                forceRotTargetX -= 90;

            forceRotOriginalX = getCamRotX();
            forceRotFramesLeft = FORCE_ROT_FRAMES_MAX;
        }
    }

    // a map script moving the camera or starting a cutscene needs the RTS view: on a first join it can start before the
    // view is on, and the lock would then keep F12 from turning it on until the cutscene ends
    public static void enableForScript() {
        if (!enabled && MC.player != null && MC.gameMode != null && PlayerRolesClient.myRole() != PlayerRole.SOLDIER
                && (MC.gameMode.getPlayerMode() == GameType.SPECTATOR || MC.gameMode.getPlayerMode() == GameType.CREATIVE))
            toggleEnable();
    }

    public static void tryToToggleEnable() {
        // a lock holds the camera still, it doesn't keep a commander out of the RTS view
        if ((!OrthoviewClientEvents.isCameraLocked() || !enabled) && MC.gameMode != null) {
            if (MC.player != null && (
                    MC.gameMode.getPlayerMode() == GameType.ADVENTURE
                            || MC.gameMode.getPlayerMode() == GameType.SURVIVAL
                            || (!enabled && PlayerRolesClient.myRole() == PlayerRole.SOLDIER)
            )) {
                MC.player.sendSystemMessage(SystemMessage.error(Component.literal(I18n.get("hud.orthoview.reignofnether.ortho_error"))));
            } else {
                toggleEnable();
            }
        }
    }

    public static Button getLeavesHidingButton() {
        return new Button("Hide Leaves Method",
                14,
                switch(hideLeavesMethod) {
                    case NONE -> Icon.LEAF.texture;
                    case AROUND_UNITS_AND_CURSOR -> Icon.LEAF.texture;
                    case ALL -> Icon.EYE.texture;
                },
                null,
                () -> hideLeavesMethod != LeafHideMethod.NONE,
                () -> !MinimapClientEvents.isLargeMap(),
                () -> true,
                () -> {
                    FogOfWarClientEvents.resetFogChunks();
                    UnitClientEvents.windowUpdateTicks = 0;
                    if (hideLeavesMethod == LeafHideMethod.NONE) {
                        hideLeavesMethod = LeafHideMethod.AROUND_UNITS_AND_CURSOR;
                    } else if (hideLeavesMethod == LeafHideMethod.AROUND_UNITS_AND_CURSOR) {
                        hideLeavesMethod = LeafHideMethod.ALL;
                    } else if (hideLeavesMethod == LeafHideMethod.ALL) {
                        hideLeavesMethod = LeafHideMethod.NONE;
                    }
                    ReignOfNetherClientConfigs.HIDE_LEAVES.set(hideLeavesMethod);
                },
                null,
                List.of(
                        fcs(I18n.get("hud.orthoview.reignofnether.hiding_leaves_around"), hideLeavesMethod == LeafHideMethod.AROUND_UNITS_AND_CURSOR),
                        fcs(I18n.get("hud.orthoview.reignofnether.hiding_leaves_all"), hideLeavesMethod == LeafHideMethod.ALL),
                        fcs(I18n.get("hud.orthoview.reignofnether.disabled_hiding_leaves"), hideLeavesMethod == LeafHideMethod.NONE)
                )
        );
    }

    // Method to switch difficulty to Easy if it is currently set to Peaceful
    private static void switchToEasyIfPeaceful() {
        Minecraft minecraft = Minecraft.getInstance();

        // Ensure this only runs in single-player mode
        if (minecraft.getSingleplayerServer() != null) {
            Difficulty currentDifficulty = minecraft.level.getDifficulty();

            // If the current difficulty is Peaceful, switch to Easy
            if (currentDifficulty == Difficulty.PEACEFUL) {
                minecraft.getSingleplayerServer().setDifficulty(Difficulty.EASY, true);
                HudClientEvents.showTemporaryMessage(
                    "RTS units cannot spawn in Peaceful. Your difficulty has been set to Easy.");
            }
        }
    }

    @SubscribeEvent
    public static void onMouseScroll(ScreenEvent.MouseScrolled.Pre evt) {
        if (!enabled || isCameraLocked()) {
            return;
        }
        // placing a bridge or scrolling the building editor or sandbox sheet uses the wheel too: Alt zooms during those
        boolean wheelTaken = BuildingClientEvents.getBuildingToPlace() != null || CustomBuildingClientEvents.getCustomBuildingToEdit() != null
                || SandboxPanel.takesWheel();
        if (evt.getScreen() instanceof TopdownGui && (Keybindings.altMod.isDown() || !wheelTaken)) {
            zoomCam((float) sign(evt.getScrollDelta()) * -ZOOM_STEP_SCROLL);
        }
    }

    @SubscribeEvent
    public static void onDrawScreen(ScreenEvent.Render.Post evt) {
        if (!enabled || !(evt.getScreen() instanceof TopdownGui)) {
            return;
        }

        // GLFW coords seem to be 2x vanilla coords, but use only them for consistency
        // since we need to use glfwSetCursorPos
        long glfwWindow = MC.getWindow().getWindow();
        int glfwWinWidth = MC.getWindow().getScreenWidth();
        int glfwWinHeight = MC.getWindow().getScreenHeight();

        DoubleBuffer glfwCursorX = BufferUtils.createDoubleBuffer(1);
        DoubleBuffer glfwCursorY = BufferUtils.createDoubleBuffer(1);
        GLFW.glfwGetCursorPos(glfwWindow, glfwCursorX, glfwCursorY);
        double cursorX = glfwCursorX.get();
        double cursorY = glfwCursorY.get();

        // panCam when cursor is at edge of screen
        // remember that mouse (0,0) is top left of screen
        if (!Keybindings.altMod.isDown() && MC.isWindowActive() && !isCameraLocked()) {
            if (cursorX <= 0) {
                panCam(getEdgeCamPanSensitivity(), 0, 0);
            } else if (cursorX >= glfwWinWidth) {
                panCam(-getEdgeCamPanSensitivity(), 0, 0);
            }
            if (cursorY <= 0) {
                panCam(0, 0, getEdgeCamPanSensitivity());
            } else if (cursorY >= glfwWinHeight) {
                panCam(0, 0, -getEdgeCamPanSensitivity());
            }
        }
        // lock mouse inside window
        if (cursorX >= glfwWinWidth) {
            GLFW.glfwSetCursorPos(glfwWindow, glfwWinWidth, cursorY);
        }
        if (cursorY >= glfwWinHeight) {
            GLFW.glfwSetCursorPos(glfwWindow, cursorX, glfwWinHeight);
        }
        if (cursorX <= 0) {
            GLFW.glfwSetCursorPos(glfwWindow, 0, cursorY);
        }
        if (cursorY <= 0) {
            GLFW.glfwSetCursorPos(glfwWindow, cursorX, 0);
        }

        // zoom in/out with keys
        if (Keybindings.zoomIn.isDown()) {
            zoomCam(-ZOOM_STEP_KEY);
        }
        if (Keybindings.zoomOut.isDown()) {
            zoomCam(ZOOM_STEP_KEY);
        }

        float panKeyStep = 1.5f * (getZoom() / ZOOM_MAX);

        if (!isCameraLocked() && !Keybindings.altMod.isDown() && !TextInputClientEvents.isAnyInputFocused()) {
            // pan camera with keys
            if (Keybindings.panPlusX.isDown()) {
                panCam(getEdgeCamPanSensitivity(), 0, 0);
            } else if (Keybindings.panMinusX.isDown()) {
                panCam(-getEdgeCamPanSensitivity(), 0, 0);
            }
            if (Keybindings.panPlusZ.isDown()) {
                panCam(0, 0, getEdgeCamPanSensitivity());
            } else if (Keybindings.panMinusZ.isDown()) {
                panCam(0, 0, -getEdgeCamPanSensitivity());
            }
        }
    }

    // every frame, not just while the RTS screen draws: between a menu closing and the RTS screen reopening there's
    // no screen, the mouse is grabbed, and vanilla mouse look would turn the camera
    @SubscribeEvent
    public static void onRenderTick(TickEvent.RenderTickEvent evt) {
        Player player = MC.player;
        if (evt.phase != TickEvent.Phase.START || !enabled || player == null)
            return;
        // note that we treat x and y rot as horizontal and vertical, but MC treats it the other way around...
        player.setXRot(getCamRotY());
        player.setYRot(getCamRotX());
        player.xRotO = player.getXRot();
        player.yRotO = player.getYRot();
    }

    // prevents stuff like fire and water effects being shown on your HUD
    @SubscribeEvent
    public static void onRenderBlockOverlay(RenderBlockScreenEffectEvent evt) {
        if (enabled) {
            evt.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onMouseClick(ScreenEvent.MouseButtonPressed.Post evt) {
        if (!enabled || isCameraLocked()) {
            return;
        }

        if (evt.getButton() == GLFW.GLFW_MOUSE_BUTTON_1) {
            mouseLeftDownX = (float) evt.getMouseX();
            mouseLeftDownY = (float) evt.getMouseY();
        } else if (evt.getButton() == GLFW.GLFW_MOUSE_BUTTON_2) {
            mouseRightDownX = (float) evt.getMouseX();
            mouseRightDownY = (float) evt.getMouseY();
        }
    }

    @SubscribeEvent
    public static void onMouseRelease(ScreenEvent.MouseButtonReleased.Pre evt) {
        if (!enabled || isCameraLocked()) {
            return;
        }

        // stop treating the rotation as adjustments and add them to the base amount
        if (evt.getButton() == GLFW.GLFW_MOUSE_BUTTON_1) {
            cameraMovingByMouse = false;
        }
        if (evt.getButton() == GLFW.GLFW_MOUSE_BUTTON_2) {
            cameraMovingByMouse = false;
            rotateCam(camRotAdjX, camRotAdjY);
            camRotAdjX = 0;
            camRotAdjY = 0;
        }
    }

    @SubscribeEvent
    public static void onMouseDrag(ScreenEvent.MouseDragged.Pre evt) {
        if (!enabled || isCameraLocked()) {
            return;
        }

        if ((evt.getMouseButton() == GLFW.GLFW_MOUSE_BUTTON_1 && Keybindings.altMod.isDown())
            || evt.getMouseButton() == GLFW.GLFW_MOUSE_BUTTON_3) {
            cameraMovingByMouse = true;

            // Normalize drag delta by frame time to prevent drift when Vsync is off
            float frameTimeNormalizer = Math.min(MC.getDeltaFrameTime(), 5.0f);
            if (frameTimeNormalizer <= 0) frameTimeNormalizer = 1.0f;
            float normalizedX = (float) evt.getDragX() / frameTimeNormalizer;
            float normalizedZ = (float) evt.getDragY() / frameTimeNormalizer;

            float moveX = normalizedX * 0.20f * (getZoom() / ZOOM_MAX) * getPanSensitivityMult() * frameTimeNormalizer;
            float moveZ = normalizedZ * 0.20f * (getZoom() / ZOOM_MAX) * getPanSensitivityMult() * frameTimeNormalizer;
            panCam(moveX, 0, moveZ);
        } else if (evt.getMouseButton() == GLFW.GLFW_MOUSE_BUTTON_2 && Keybindings.altMod.isDown()) {
            cameraMovingByMouse = true;
            camRotAdjX = (float) (evt.getMouseX() - mouseRightDownX) * CAMROT_MOUSE_SENSITIVITY;
            //camRotAdjY = (float) -(evt.getMouseY() - mouseRightDownY) * CAMROT_MOUSE_SENSITIVITY;

            /*
            if (camRotY + camRotAdjY > CAMROTY_MAX)
                camRotAdjY = CAMROTY_MAX - camRotY;
            if (camRotY + camRotAdjY < CAMROTY_MIN)
                camRotAdjY = CAMROTY_MIN - camRotY;
             */
        }
    }

    // don't let orthoview players see other orthoview players or themselves
    @SubscribeEvent
    public static void onPlayerRender(RenderPlayerEvent.Pre evt) {
        if (enabled && (evt.getEntity().isSpectator() || evt.getEntity().isCreative())) {
            evt.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onFovModifier(ViewportEvent.ComputeFov evt) {
        if (enabled) {
            evt.setFOV(180);
        }
    }

    /** A spectator in first person, outside the RTS view: gets the RTS chat and a hint to press F12. */
    public static boolean spectatingOutside() {
        return !enabled && MC.player != null && MC.player.isSpectator() && !MC.options.hideGui
                && PlayerRolesClient.myRole() != PlayerRole.SOLDIER;
    }

    @SubscribeEvent
    public static void onScreenOpening(ScreenEvent.Opening evt) {
        if (spectatingOutside() && evt.getNewScreen() instanceof ChatScreen && !MC.options.keyCommand.isDown())
            evt.setNewScreen(new ChatPanel());
    }

    @SubscribeEvent
    public static void onRenderGui(RenderGuiEvent.Post evt) {
        if (!spectatingOutside())
            return;
        GuiGraphics g = evt.getGuiGraphics();
        HudScale scale = HudGeometry.scale();
        g.pose().pushPose();
        g.pose().scale(scale.poseScale(), scale.poseScale(), 1);
        String key = Keybindings.getFnum(12).getCurrentLabel();
        String hint = PlayerClientEvents.rtsLocked && !PlayerClientEvents.isRTSPlayer()
                ? I18n.get("hud.reignofnether.join_rts_locked", key) : I18n.get("hud.reignofnether.join_rts", key);
        int w = Theme.font().width(hint) + 20;
        Theme.popup(g, (scale.width() - w) / 2, 10, w, 20, Theme.ORANGE);
        Text.draw(g, hint, (scale.width() - w) / 2 + 10, 16, Theme.TEXT);
        if (!(MC.screen instanceof ChatPanel))
            ChatLines.renderRecent(g, 10, SoldierHudClientEvents.chatBottom(scale.height()), 300);
        g.pose().popPose();
    }

    /*
    @SubscribeEvent
    public static void onRenderOverLay(RenderGuiOverlayEvent.Pre evt) {
        MiscUtil.drawDebugStrings(evt.getGuiGraphics(), MC.font, new String[] {
                "rotX: " + getCamRotX()
        });
    }
     */

    // OrthoViewMixin uses this to generate a customisation orthographic view to replace the usual view
    // shamelessly copied from ImmersivePortals 1.16
    private static float lastProjectedZoom = 0;
    private static int lastProjectedWidth = 0;
    private static int lastProjectedHeight = 0;

    public static Matrix4f getOrthographicProjection() {
        int width = MC.getWindow().getScreenWidth();
        int height = MC.getWindow().getScreenHeight();

        float near = -3000;
        float far = 3000;

        float zoomFinal = getZoom();

        // vanilla only re-picks which chunks are in view when the camera moves or turns, so a wider view from
        // zooming out would keep the narrower one's chunks until the camera next moved
        if (zoomFinal != lastProjectedZoom || width != lastProjectedWidth || height != lastProjectedHeight) {
            lastProjectedZoom = zoomFinal;
            lastProjectedWidth = width;
            lastProjectedHeight = height;
            MC.levelRenderer.needsUpdate();
        }

        float wView = (zoomFinal / height) * width;
        float left = -wView / 2;
        float rgt = wView / 2;

        float top = zoomFinal / 2;
        float bot = -zoomFinal / 2;

        Matrix4f m1 = new Matrix4f(2.0f / (rgt - left), 0, 0,
                -(rgt + left) / (rgt - left), 0,
                2.0f / (top - bot), 0,
                -(top + bot) / (top - bot), 0, 0, -2.0f / (far - near), -(far + near) / (far - near), 0, 0, 0, 1);

        return m1;
    }
}
