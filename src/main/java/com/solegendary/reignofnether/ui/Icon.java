package com.solegendary.reignofnether.ui;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.solegendary.reignofnether.ReignOfNether;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;

import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import org.joml.Matrix4f;

import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

/**
 * 1-bit Pixel Icons by Nikoichu (CC0), 16x16 with a white fill and black outline; the fill takes the tint colour.
 * Draws keep each texel a whole number of screen pixels and centre the visible art, not the texture.
 */
public enum Icon {
    CHECK, CLOSE, PLUS, MINUS, LOCK, UNLOCK, SETTINGS("settings-cog"), MESSAGE, USERS, EYE, SHUFFLE, DICE,
    ZOOM_IN("zoom-in"), ZOOM_OUT("zoom-out"), UNDO, REDO, LIST("bulletlist"), MAP, BOOK_OPEN("book-open"), GLOBE,
    PAW, LEAF, SLIDERS, EXPAND, SHRINK, SATELLITE;

    public final ResourceLocation texture;

    Icon() {
        this(null);
    }

    Icon(String file) {
        String name = file != null ? file : name().toLowerCase();
        this.texture = ResourceLocation.fromNamespaceAndPath(ReignOfNether.MOD_ID, "textures/gui/icons/" + name + ".png");
    }

    public void draw(GuiGraphics g, int x, int y, int size, int colour) {
        drawTexture(g, texture, x, y, size, colour);
    }

    /** Any square icon texture drawn tinted (white keeps its own colours), centred on the size x size box. */
    public static void drawTexture(GuiGraphics g, ResourceLocation texture, int x, int y, int size, int colour) {
        drawCentred(g, texture, x + size / 2f, y + size / 2f, size, colour);
    }

    /**
     * Drawn about size x size with the middle of its visible art on (cx, cy): many icons sit against one edge of their
     * texture, so centring the texture leaves them off. Each texel covers a whole number of screen pixels (the biggest that
     * fits, at least one) and the corner snaps to a screen pixel, so the art stays crisp at any GUI scale.
     */
    public static void drawCentred(GuiGraphics g, ResourceLocation texture, float cx, float cy, int size, int colour) {
        Matrix4f m = g.pose().last().pose();
        float gs = (float) Minecraft.getInstance().getWindow().getGuiScale();
        float px = gs * m.m00(); // screen pixels per GUI unit here, counting any scale already on the pose
        float[] art = artCentre(texture); // art middle x, y and the texture's width, in texels
        int t = (int) art[2];
        // the biggest whole-pixel scale that fits the box, allowing a few screen pixels over so it doesn't drop a size too soon
        int n = Math.max(1, (int) ((size * px + 4) / t));
        float d = n * t / px; // drawn size in GUI units
        float ox = (Math.round(((cx - art[0] * d / t) * m.m00() + m.m30()) * gs) / gs - m.m30()) / m.m00();
        float oy = (Math.round(((cy - art[1] * d / t) * m.m11() + m.m31()) * gs) / gs - m.m31()) / m.m11();
        RenderSystem.enableBlend();
        RenderSystem.setShaderColor(((colour >> 16) & 0xFF) / 255f, ((colour >> 8) & 0xFF) / 255f, (colour & 0xFF) / 255f,
                ((colour >>> 24) & 0xFF) / 255f);
        g.pose().pushPose();
        g.pose().translate(ox, oy, 0);
        g.pose().scale(d / t, d / t, 1);
        g.blit(texture, 0, 0, 0, 0, t, t, t, t);
        g.pose().popPose();
        RenderSystem.setShaderColor(1, 1, 1, 1);
    }

    private static final Map<ResourceLocation, float[]> ART_CENTRES = new HashMap<>();

    /** Middle of the texture's opaque pixels and the texture's width, in texels; a 16 wide middle if it can't be read. */
    private static float[] artCentre(ResourceLocation texture) {
        return ART_CENTRES.computeIfAbsent(texture, rl -> {
            try (InputStream in = Minecraft.getInstance().getResourceManager().open(rl); NativeImage img = NativeImage.read(in)) {
                int x0 = img.getWidth(), y0 = img.getHeight(), x1 = -1, y1 = -1;
                for (int y = 0; y < img.getHeight(); y++)
                    for (int x = 0; x < img.getWidth(); x++)
                        if ((img.getPixelRGBA(x, y) >>> 24) > 0) {
                            x0 = Math.min(x0, x); y0 = Math.min(y0, y); x1 = Math.max(x1, x); y1 = Math.max(y1, y);
                        }
                int w = img.getWidth();
                return x1 < 0 ? new float[]{w / 2f, w / 2f, w} : new float[]{(x0 + x1 + 1) / 2f, (y0 + y1 + 1) / 2f, w};
            } catch (IOException e) {
                return new float[]{8, 8, 16};
            }
        });
    }

    /** Centred in a box. */
    public void drawIn(GuiGraphics g, int x, int y, int w, int h, int colour) {
        drawIn(g, x, y, w, h, colour, Integer.MAX_VALUE);
    }

    /** Centred in a box, no bigger than maxSize. */
    public void drawIn(GuiGraphics g, int x, int y, int w, int h, int colour, int maxSize) {
        drawCentred(g, texture, x + w / 2f, y + h / 2f, Math.min(maxSize, Math.min(w, h)), colour);
    }
}
