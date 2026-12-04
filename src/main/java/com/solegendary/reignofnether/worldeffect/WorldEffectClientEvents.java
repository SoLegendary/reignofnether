package com.solegendary.reignofnether.worldeffect;

import com.solegendary.reignofnether.ReignOfNether;
import com.solegendary.reignofnether.ability.heroAbilities.necromancer.BloodMoon;
import com.solegendary.reignofnether.alliance.AlliancesClient;
import com.solegendary.reignofnether.guiscreen.TopdownGui;
import com.solegendary.reignofnether.hud.HudClientEvents;
import com.solegendary.reignofnether.hud.buttons.Button;
import com.solegendary.reignofnether.matchstart.MatchStartScreen;
import com.solegendary.reignofnether.orthoview.OrthoviewClientEvents;
import com.solegendary.reignofnether.player.PlayerClientEvents;
import com.solegendary.reignofnether.player.RTSPlayer;
import com.solegendary.reignofnether.registrars.SoundRegistrar;
import com.solegendary.reignofnether.sounds.FadeableMusicInstance;
import com.solegendary.reignofnether.sounds.SoundClientEvents;
import com.solegendary.reignofnether.time.TimeClientEvents;
import com.solegendary.reignofnether.tutorial.TutorialClientEvents;
import com.solegendary.reignofnether.tutorial.TutorialStage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.lwjgl.glfw.GLFW;

import java.util.List;

import static com.solegendary.reignofnether.time.TimeUtils.getTimeStrFromTicks;
import static com.solegendary.reignofnether.util.MiscUtil.fcs;

// client side state and HUD for ability-driven effects that change the whole world (eg. Blood Moon)
public class WorldEffectClientEvents {

    private static final Minecraft MC = Minecraft.getInstance();

    // red tint around the blood moon target: full strength within 60% of the radius, falling off to nothing at the radius
    private static final WorldTint BLOOD_MOON_TINT = WorldTint.localised(0xff8a8a, 3 * 20, 12, BloodMoon.RADIUS * 2, 0.6f);
    // green tint over the whole world (and the sky), faded in and out over 5s. Not localised so re-meshes are cheap
    private static final WorldTint WORLD_OF_ROT_TINT = WorldTint.global(0x8FE06F, 5 * 20, 10);
    // every active tint is multiplied into block colours, so effects can overlap (see applyWorldTint)
    private static final List<WorldTint> WORLD_TINTS = List.of(BLOOD_MOON_TINT, WORLD_OF_ROT_TINT);

    private static Button bloodMoonButton = getBloodMoonButton();
    private static int bloodMoonTicksLeft = 0;
    private static BlockPos bloodMoonPos = null;

    private static final int UNKNOWN_PLAYER_ID = Integer.MIN_VALUE;

    private static int worldOfRotTicksLeft = 0;
    private static boolean worldOfRotMaxed = false; // the extension cap has been reached
    private static int worldOfRotOwnerId = UNKNOWN_PLAYER_ID; // RTS player id, as the caster may not be loaded clientside
    private static String worldOfRotOwnerName = ""; // blank until the owner is found in the RTS player list

    public static void resetWorldEffects() {
        bloodMoonTicksLeft = 0;
        bloodMoonPos = null;
        BLOOD_MOON_TINT.reset();

        worldOfRotTicksLeft = 0;
        worldOfRotMaxed = false;
        worldOfRotOwnerId = UNKNOWN_PLAYER_ID;
        worldOfRotOwnerName = "";
        WORLD_OF_ROT_TINT.reset();
    }

    public static boolean isWorldOfRotActive() {
        return worldOfRotTicksLeft > 0;
    }

    // enemies of the caster (anyone not them or their allies) suffer the effects of World of Rot
    public static boolean isEnemyOfWorldOfRot(String ownerName) {
        return isWorldOfRotActive() && !worldOfRotOwnerName.isBlank() &&
                !AlliancesClient.isAlliedOrOwned(worldOfRotOwnerName, ownerName);
    }

    // Applies to everyone regardless of fog or whether the caster is loaded clientside, so it only needs the
    // owner's RTS player id (everyone has the full RTS player list).
    // fresh: just cast, so fade the tint in. Otherwise we're joining midway and it's snapped on.
    public static void setWorldOfRot(int ownerPlayerId, int ticksLeft, boolean fresh, boolean maxed) {
        boolean newWorldOfRot = ticksLeft > 0 && worldOfRotTicksLeft <= 0;
        boolean wasActive = worldOfRotTicksLeft > 0;
        worldOfRotTicksLeft = ticksLeft;
        worldOfRotMaxed = maxed;
        worldOfRotOwnerId = ownerPlayerId;
        resolveWorldOfRotOwnerName();

        if (newWorldOfRot) {
            SoundClientEvents.playFadeableMusicInstance(new FadeableMusicInstance(SoundRegistrar.WORLD_OF_ROT_SONG.get()));
            if (!fresh)
                WORLD_OF_ROT_TINT.snapOn();
        } else if (ticksLeft <= 0 && wasActive) {
            SoundClientEvents.stopFadeableMusicInstance();
            worldOfRotOwnerName = "";
        }
    }

    // retried each tick in case the RTS player list is still syncing, eg. just after joining
    private static void resolveWorldOfRotOwnerName() {
        if (worldOfRotOwnerId == UNKNOWN_PLAYER_ID)
            return;
        synchronized (PlayerClientEvents.rtsPlayers) {
            for (RTSPlayer rtsPlayer : PlayerClientEvents.rtsPlayers) {
                if (rtsPlayer.id == worldOfRotOwnerId) {
                    worldOfRotOwnerName = rtsPlayer.name;
                    return;
                }
            }
        }
    }

    // sky and terrain fog are colours rather than block colours, so they're tinted directly each frame
    public static Vec3 tintSkyColour(Vec3 skyColour) {
        return WORLD_OF_ROT_TINT.tintColour(skyColour);
    }

    @SubscribeEvent
    public static void onComputeFogColor(ViewportEvent.ComputeFogColor evt) {
        Vec3 colour = WORLD_OF_ROT_TINT.tintColour(new Vec3(evt.getRed(), evt.getGreen(), evt.getBlue()));
        evt.setRed((float) colour.x);
        evt.setGreen((float) colour.y);
        evt.setBlue((float) colour.z);
    }

    public static boolean isBloodMoonActive() {
        return bloodMoonTicksLeft > 0;
    }

    private static Button getBloodMoonButton() {
        return new Button("Clock",
                14,
                ResourceLocation.fromNamespaceAndPath(ReignOfNether.MOD_ID, "textures/hud/blood_moon.png"),
                null,
                null,
                () -> false,
                () -> !OrthoviewClientEvents.isEnabled() || !isBloodMoonActive(),
                () -> true,
                null,
                () -> {
                    if (bloodMoonPos != null)
                        OrthoviewClientEvents.centreCameraOnPos(bloodMoonPos);
                },
                List.of(
                        fcs(I18n.get("abilities.reignofnether.blood_moon.clock_warning1"), Style.EMPTY.withColor(0xFF0000)),
                        fcs(I18n.get("abilities.reignofnether.blood_moon.clock_warning2", getTimeStrFromTicks(bloodMoonTicksLeft))),
                        fcs(I18n.get("abilities.reignofnether.blood_moon.clock_warning3"))
                )
        );
    }

    private static Button getWorldOfRotButton() {
        Button button = new Button("Clock",
                16,
                ResourceLocation.fromNamespaceAndPath(ReignOfNether.MOD_ID, "textures/icons/abilities/world_of_rot.png"),
                ResourceLocation.fromNamespaceAndPath(ReignOfNether.MOD_ID, "textures/hud/icon_frame_green.png"), // the blood moon texture has its own border baked in
                null,
                () -> false,
                () -> !OrthoviewClientEvents.isEnabled() || !isWorldOfRotActive(),
                () -> true,
                null,
                null,
                List.of(
                        fcs(I18n.get("abilities.reignofnether.world_of_rot.clock_warning1"), Style.EMPTY.withColor(0x55FF55)),
                        fcs(I18n.get("abilities.reignofnether.world_of_rot.clock_warning2", getTimeStrFromTicks(worldOfRotTicksLeft)) +
                                (worldOfRotMaxed ? " " + I18n.get("abilities.reignofnether.world_of_rot.clock_max") : ""))
                )
        );
        button.innerIconSizeModifier = 1; // draws the icon 2px larger
        return button;
    }

    // true while an active world effect takes over the clock icon (see TimeClientEvents)
    public static boolean isClockReplaced() {
        return isBloodMoonActive() || isWorldOfRotActive();
    }

    public static void setBloodMoonTicks(int tickDuration, BlockPos pos) {
        boolean newBloodMoon = tickDuration > 0 && bloodMoonTicksLeft <= 0;
        bloodMoonTicksLeft = tickDuration;
        bloodMoonPos = pos;
        if (newBloodMoon) {
            SoundClientEvents.playFadeableMusicInstance(new FadeableMusicInstance(SoundRegistrar.BLOOD_MOON_SONG.get()));
        } else if (tickDuration <= 0) {
            SoundClientEvents.stopFadeableMusicInstance();
        }
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent evt) {
        if (evt.phase != TickEvent.Phase.END || MC.level == null)
            return;

        BLOOD_MOON_TINT.tick(isBloodMoonActive(), bloodMoonPos);
        WORLD_OF_ROT_TINT.tick(isWorldOfRotActive(), null);

        if (isWorldOfRotActive() && worldOfRotOwnerName.isBlank())
            resolveWorldOfRotOwnerName();
    }

    // Multiplies a block's colour by every active world tint.
    // Called from the off-thread chunk mesher by the same hooks as the fog tint, independent of fog of war.
    public static int applyWorldTint(int color, BlockPos pos) {
        for (WorldTint tint : WORLD_TINTS)
            color = tint.apply(color, pos);
        return color;
    }

    // replaces the clock icon (see TimeClientEvents) while blood moon or world of rot is active
    @SubscribeEvent
    public static void onDrawScreen(ScreenEvent.Render.Post evt) {
        if (!OrthoviewClientEvents.isEnabled() || MC.isPaused() || !HudClientEvents.enabled
                || !TutorialClientEvents.isAtOrPastStage(TutorialStage.MINIMAP_CLICK) || MC.screen instanceof MatchStartScreen) {
            return;
        }

        TimeClientEvents.updateClockPos();

        bloodMoonButton = getBloodMoonButton();
        if (!bloodMoonButton.isHidden.get() && evt.getScreen() instanceof TopdownGui) {
            int xPos = TimeClientEvents.getClockXPos();
            int yPos = TimeClientEvents.getClockYPos();
            bloodMoonButton.render(evt.getGuiGraphics(), xPos - 3, yPos - 3, evt.getMouseX(), evt.getMouseY());
            if (bloodMoonButton.isMouseOver(evt.getMouseX(), evt.getMouseY()))
                bloodMoonButton.renderTooltip(evt.getGuiGraphics(), evt.getMouseX(), evt.getMouseY());
        }

        Button worldOfRotButton = getWorldOfRotButton();
        if (!worldOfRotButton.isHidden.get() && evt.getScreen() instanceof TopdownGui) {
            int xPos = TimeClientEvents.getClockXPos();
            int yPos = TimeClientEvents.getClockYPos();
            worldOfRotButton.render(evt.getGuiGraphics(), xPos - 3, yPos - 3, evt.getMouseX(), evt.getMouseY());
            if (worldOfRotButton.isMouseOver(evt.getMouseX(), evt.getMouseY()))
                worldOfRotButton.renderTooltip(evt.getGuiGraphics(), evt.getMouseX(), evt.getMouseY());
        }
    }

    @SubscribeEvent
    public static void onMousePress(ScreenEvent.MouseButtonPressed.Post evt) {
        if (evt.getButton() == GLFW.GLFW_MOUSE_BUTTON_1)
            bloodMoonButton.checkClicked((int) evt.getMouseX(), (int) evt.getMouseY(), true);
        else if (evt.getButton() == GLFW.GLFW_MOUSE_BUTTON_2)
            bloodMoonButton.checkClicked((int) evt.getMouseX(), (int) evt.getMouseY(), false);
    }
}
