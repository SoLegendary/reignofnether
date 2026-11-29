package com.solegendary.reignofnether.worldeffect;

import com.solegendary.reignofnether.ReignOfNether;
import com.solegendary.reignofnether.ability.heroAbilities.necromancer.BloodMoon;
import com.solegendary.reignofnether.guiscreen.TopdownGui;
import com.solegendary.reignofnether.hud.HudClientEvents;
import com.solegendary.reignofnether.hud.buttons.Button;
import com.solegendary.reignofnether.matchstart.MatchStartScreen;
import com.solegendary.reignofnether.orthoview.OrthoviewClientEvents;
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
import net.minecraftforge.client.event.ScreenEvent;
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
    private static final WorldTint BLOOD_MOON_TINT = WorldTint.localised(0xff8a8a, 3 * 20, 12, BloodMoon.RADIUS, 0.6f);
    // every active tint is multiplied into block colours, so effects can overlap (see applyWorldTint)
    private static final List<WorldTint> WORLD_TINTS = List.of(BLOOD_MOON_TINT);

    private static Button bloodMoonButton = getBloodMoonButton();
    private static int bloodMoonTicksLeft = 0;
    private static BlockPos bloodMoonPos = null;

    public static void resetBloodMoon() {
        bloodMoonTicksLeft = 0;
        bloodMoonPos = null;
        BLOOD_MOON_TINT.reset();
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
    }

    // Multiplies a block's colour by every active world tint.
    // Called from the off-thread chunk mesher by the same hooks as the fog tint, independent of fog of war.
    public static int applyWorldTint(int color, BlockPos pos) {
        for (WorldTint tint : WORLD_TINTS)
            color = tint.apply(color, pos);
        return color;
    }

    // replaces the clock icon (see TimeClientEvents) while active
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
    }

    @SubscribeEvent
    public static void onMousePress(ScreenEvent.MouseButtonPressed.Post evt) {
        if (evt.getButton() == GLFW.GLFW_MOUSE_BUTTON_1)
            bloodMoonButton.checkClicked((int) evt.getMouseX(), (int) evt.getMouseY(), true);
        else if (evt.getButton() == GLFW.GLFW_MOUSE_BUTTON_2)
            bloodMoonButton.checkClicked((int) evt.getMouseX(), (int) evt.getMouseY(), false);
    }
}
