package com.solegendary.reignofnether.worldeffect;

import com.solegendary.reignofnether.ability.heroAbilities.necromancer.BloodMoon;
import com.solegendary.reignofnether.alliance.AlliancesClient;
import com.solegendary.reignofnether.orthoview.OrthoviewClientEvents;
import com.solegendary.reignofnether.player.PlayerClientEvents;
import com.solegendary.reignofnether.player.RTSPlayer;
import com.solegendary.reignofnether.registrars.SoundRegistrar;
import com.solegendary.reignofnether.sounds.FadeableMusicInstance;
import com.solegendary.reignofnether.sounds.SoundClientEvents;
import com.solegendary.reignofnether.ui.Theme;
import com.solegendary.reignofnether.ui.Tooltip;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.List;

import static com.solegendary.reignofnether.time.TimeUtils.getTimeStrFromTicks;

// client side state and HUD for ability-driven effects that change the whole world (eg. Blood Moon)
public class WorldEffectClientEvents {

    private static final Minecraft MC = Minecraft.getInstance();

    // red tint around the blood moon target: full strength within 60% of the radius, falling off to nothing at the radius
    private static final WorldTint BLOOD_MOON_TINT = WorldTint.localised(0xff8a8a, 3 * 20, 12, BloodMoon.RADIUS * 2, 0.6f);
    // green tint over the whole world (and the sky), faded in and out over 5s. Not localised so re-meshes are cheap
    private static final WorldTint WORLD_OF_ROT_TINT = WorldTint.global(0x8FE06F, 5 * 20, 10);
    // every active tint is multiplied into block colours, so effects can overlap (see applyWorldTint)
    private static final List<WorldTint> WORLD_TINTS = List.of(BLOOD_MOON_TINT, WORLD_OF_ROT_TINT);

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

    // ticks left of the effect shown on the clock. Blood moon and world of rot can't be active together
    public static int getTicksLeft() {
        return isBloodMoonActive() ? bloodMoonTicksLeft : worldOfRotTicksLeft;
    }

    public static void centreOnBloodMoon() {
        if (isBloodMoonActive() && bloodMoonPos != null)
            OrthoviewClientEvents.centreCameraOnPos(bloodMoonPos);
    }

    // replaces the clock's tooltip while isClockReplaced
    public static Tooltip clockTooltip() {
        String timeLeft = getTimeStrFromTicks(getTicksLeft());
        if (isBloodMoonActive())
            return Tooltip.of(I18n.get("abilities.reignofnether.blood_moon.clock_warning1")).titleColour(Theme.ERROR)
                    .body(I18n.get("abilities.reignofnether.blood_moon.clock_warning2", timeLeft))
                    .body(I18n.get("abilities.reignofnether.blood_moon.clock_warning3"));
        return Tooltip.of(I18n.get("abilities.reignofnether.world_of_rot.clock_warning1")).titleColour(Theme.OK)
                .body(I18n.get("abilities.reignofnether.world_of_rot.clock_warning2", timeLeft) +
                        (worldOfRotMaxed ? " " + I18n.get("abilities.reignofnether.world_of_rot.clock_max") : ""));
    }

    // true while an active world effect takes over the HUD clock (see TopRightPanel)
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
}
