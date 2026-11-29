package com.solegendary.reignofnether.worldeffect;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

// A fading colour multiplier applied to block/biome colours by the fog tint hooks (see WorldEffectClientEvents.applyWorldTint).
// Either localised (full strength near a centre, falling off to nothing at its radius) or global (everywhere).
// Chunk meshes bake the tint in, so the fade is stepped and each step re-meshes the sections the tint can reach:
// a few chunks for a localised tint, the whole render distance for a global one.
public class WorldTint {

    private static final Minecraft MC = Minecraft.getInstance();

    private final int rgb;
    private final int fadeTicks;
    private final int steps;
    private final int radius; // 0 = global
    private final float fullFraction; // fraction of radius that is fully tinted

    private int ticks = 0; // 0 to fadeTicks
    // read off-thread by the chunk mesher
    private volatile int level = 0; // ticks quantised to 0 to steps
    @Nullable private volatile BlockPos centre = null; // localised only; kept after the effect ends so it can fade out

    private WorldTint(int rgb, int fadeTicks, int steps, int radius, float fullFraction) {
        this.rgb = rgb;
        this.fadeTicks = fadeTicks;
        this.steps = steps;
        this.radius = radius;
        this.fullFraction = fullFraction;
    }

    public static WorldTint localised(int rgb, int fadeTicks, int steps, int radius, float fullFraction) {
        return new WorldTint(rgb, fadeTicks, steps, radius, fullFraction);
    }

    public static WorldTint global(int rgb, int fadeTicks, int steps) {
        return new WorldTint(rgb, fadeTicks, steps, 0, 1f);
    }

    private boolean isLocalised() {
        return radius > 0;
    }

    // call once per client tick; centrePos is only used by localised tints
    public void tick(boolean active, @Nullable BlockPos centrePos) {
        if (active && centrePos != null)
            centre = centrePos;

        if (active && ticks < fadeTicks)
            ticks += 1;
        else if (!active && ticks > 0)
            ticks -= 1;

        int newLevel = ticks * steps / fadeTicks;
        if (newLevel != level) {
            level = newLevel;
            markSectionsDirty(centre);
        }
        if (ticks == 0)
            centre = null;
    }

    // skip the fade, eg. when joining mid-effect
    public void snapOn() {
        ticks = fadeTicks;
        level = steps;
        markSectionsDirty(centre);
    }

    // 0 to 1; smoother than the stepped block tint so it suits things that aren't baked into meshes (sky, fog)
    public float getStrength() {
        return (float) ticks / fadeTicks;
    }

    // multiplies a non-baked colour (components 0 to 1) by the tint at its current strength
    public Vec3 tintColour(Vec3 colour) {
        float strength = getStrength();
        if (strength <= 0)
            return colour;
        return new Vec3(
                colour.x * lerpChannel(rgb >> 16 & 0xFF, strength) / 255,
                colour.y * lerpChannel(rgb >> 8 & 0xFF, strength) / 255,
                colour.z * lerpChannel(rgb & 0xFF, strength) / 255
        );
    }

    // can run with the level still loaded, so un-tint what is already meshed
    public void reset() {
        boolean wasTinted = level > 0;
        BlockPos oldCentre = centre;
        ticks = 0;
        level = 0;
        centre = null;
        if (wasTinted)
            markSectionsDirty(oldCentre);
    }

    private void markSectionsDirty(@Nullable BlockPos centrePos) {
        if (MC.level == null || MC.levelRenderer == null || MC.player == null)
            return;
        int minSection = MC.level.getMinSection();
        int maxSection = MC.level.getMaxSection();

        int minCx, maxCx, minCz, maxCz;
        if (isLocalised()) {
            if (centrePos == null)
                return;
            int r = radius + 1;
            minCx = (centrePos.getX() - r) >> 4;
            maxCx = (centrePos.getX() + r) >> 4;
            minCz = (centrePos.getZ() - r) >> 4;
            maxCz = (centrePos.getZ() + r) >> 4;
        } else {
            // only sections in view are rebuilt straight away, the rest when they come into view
            int r = MC.options.getEffectiveRenderDistance();
            ChunkPos playerChunk = MC.player.chunkPosition();
            minCx = playerChunk.x - r;
            maxCx = playerChunk.x + r;
            minCz = playerChunk.z - r;
            maxCz = playerChunk.z + r;
        }
        for (int cx = minCx; cx <= maxCx; cx++)
            for (int cz = minCz; cz <= maxCz; cz++)
                for (int y = minSection; y < maxSection; y++)
                    MC.levelRenderer.setSectionDirty(cx, y, cz);
    }

    // Called from the off-thread chunk mesher. Returns the colour unchanged if this tint doesn't reach pos.
    public int apply(int color, @Nullable BlockPos pos) {
        int currentLevel = level;
        if (currentLevel == 0)
            return color;
        float strength = (float) currentLevel / steps;

        if (isLocalised()) {
            BlockPos centrePos = centre;
            if (centrePos == null || pos == null)
                return color;
            double dx = pos.getX() - centrePos.getX();
            double dz = pos.getZ() - centrePos.getZ();
            strength *= Mth.clamp((float) ((radius - Math.sqrt(dx * dx + dz * dz)) / (radius * (1 - fullFraction))), 0f, 1f);
            if (strength <= 0)
                return color;
        }

        int r = (int) ((color >> 16 & 0xFF) * lerpChannel(rgb >> 16 & 0xFF, strength) / 255);
        int g = (int) ((color >> 8 & 0xFF) * lerpChannel(rgb >> 8 & 0xFF, strength) / 255);
        int b = (int) ((color & 0xFF) * lerpChannel(rgb & 0xFF, strength) / 255);
        return (color & 0xFF000000) | (r << 16) | (g << 8) | b;
    }

    // 255 (no change) at strength 0, to the tint channel at strength 1
    private static float lerpChannel(int tintChannel, float strength) {
        return 255 + (tintChannel - 255) * strength;
    }
}
