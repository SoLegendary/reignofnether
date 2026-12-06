package com.solegendary.reignofnether.unit.modelling.renderers;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.solegendary.reignofnether.unit.modelling.models.WitherbornModel;
import com.solegendary.reignofnether.unit.units.piglins.WitherbornUnit;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BeaconRenderer;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import org.jetbrains.annotations.NotNull;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector4f;

@OnlyIn(Dist.CLIENT)
public class WitherbornRenderer extends MobRenderer<WitherbornUnit, WitherbornModel<WitherbornUnit>> {

    public static final float SCALE_MULT = 0.75f;

    private static final ResourceLocation TEXTURE_LOCATION = ResourceLocation.fromNamespaceAndPath("reignofnether", "textures/entities/witherborn_unit.png");

    // vanilla beacon beam texture (or point this at your own texture)
    private static final ResourceLocation BEAM_TEXTURE = BeaconRenderer.BEAM_LOCATION;

    // green
    private static final float[] BEAM_COLOR = {0.30f, 1.00f, 0.30f};
    private static final float[] GLOW_COLOR = {0.60f, 1.00f, 0.60f};
    private static final float INNER_ALPHA = 0.75f;  // "slightly translucent" core
    private static final float GLOW_ALPHA = 0.25f;  // vanilla glow alpha
    // vanilla uses 0.2 / 0.25; these are thinner, which suits a unit-to-unit beam
    private static final float BEAM_RADIUS = 0.1f;
    private static final float GLOW_RADIUS = 0.15f;

    // motes travelling from the target to the witherborn
    private static final float[] MOTE_COLOR = {0.55f, 1.00f, 0.55f};
    private static final float MOTE_ALPHA = 0.9f;
    private static final float MOTE_SPACING = 0.6f; // blocks between motes
    private static final float MOTE_SPEED = 0.25f; // blocks per tick
    private static final float MOTE_SIZE = 0.04f; // half-width
    private static final float MOTE_LENGTH = 0.1f;
    private static final float MOTE_FADE_DISTANCE = 0.5f;

    public WitherbornRenderer(EntityRendererProvider.Context context) {
        super(context, new WitherbornModel<>(context.bakeLayer(WitherbornModel.LAYER_LOCATION)), 0.5F);
    }

    @Override
    public @NotNull ResourceLocation getTextureLocation(@NotNull WitherbornUnit witherbornUnit) {
        return TEXTURE_LOCATION;
    }

    protected void scale(@NotNull WitherbornUnit pLivingEntity, PoseStack pMatrixStack, float pPartialTickTime) {
        pMatrixStack.scale(SCALE_MULT, SCALE_MULT, SCALE_MULT);
    }

    @Override
    public void render(@NotNull WitherbornUnit witherborn, float yaw, float partialTicks,
                       @NotNull PoseStack poseStack, @NotNull MultiBufferSource buffer, int packedLight) {
        super.render(witherborn, yaw, partialTicks, poseStack, buffer, packedLight);
        if (witherborn.renderEssenceDrainBeam && witherborn.isEssenceDrainBeamVisible()) {
            renderEssenceDrainBeam(witherborn, getEyeWorldPos(witherborn, partialTicks),
                    witherborn.essenceDrainBeamTarget, partialTicks, poseStack, buffer,
                    witherborn.getEssenceDrainBeamAlpha(partialTicks));
        }
    }

    // the model's parts still hold this witherborn's animated pose right after super.render(), so rebuild the
    // same transform LivingEntityRenderer uses to get from the entity's feet to model space and apply the Eye's chain
    private Vec3 getEyeWorldPos(WitherbornUnit witherborn, float partialTicks) {
        float bodyYaw = Mth.rotLerp(partialTicks, witherborn.yBodyRotO, witherborn.yBodyRot);
        PoseStack ps = new PoseStack();
        ps.mulPose(Axis.YP.rotationDegrees(180.0F - bodyYaw));
        ps.scale(-1.0F, -1.0F, 1.0F);
        this.scale(witherborn, ps, partialTicks);
        ps.translate(0.0F, -1.501F, 0.0F);
        this.getModel().translateToEye(ps);

        Vector4f eye = new Vector4f(0, 0, 0, 1).mul(ps.last().pose());
        return witherborn.getPosition(partialTicks).add(eye.x(), eye.y(), eye.z());
    }

    // Without this, the beam disappears when the witherborn's own bounding box leaves the screen
    @Override
    public boolean shouldRender(@NotNull WitherbornUnit witherborn, @NotNull Frustum frustum,
                                double camX, double camY, double camZ) {
        if (witherborn.isEssenceDrainBeamVisible()) return true;
        return super.shouldRender(witherborn, frustum, camX, camY, camZ);
    }

    public static void renderEssenceDrainBeam(WitherbornUnit source, Vec3 originWorld, LivingEntity target, float partialTick,
                                              PoseStack poseStack, MultiBufferSource buffer, float alpha) {
        float time = source.tickCount + partialTick;

        Vec3 entityPos = source.getPosition(partialTick);
        Vec3 targetWorld = target.getPosition(partialTick).add(0, target.getBbHeight() * 0.5, 0);

        Vec3 dir = targetWorld.subtract(originWorld);
        float dx = (float) dir.x, dy = (float) dir.y, dz = (float) dir.z;
        float dist = Mth.sqrt(dx * dx + dy * dy + dz * dz);
        if (dist < 0.0001f) return;

        // poseStack is already at the entity's feet after super.render()
        Vec3 originLocal = originWorld.subtract(entityPos);

        poseStack.pushPose();
        poseStack.translate(originLocal.x, originLocal.y, originLocal.z);

        // Rotate so local +Y points at the target
        float yawRad = (float) Math.atan2(dx, dz);
        float pitchRad = (float) Math.atan2(dy, Math.sqrt(dx * dx + dz * dz));
        poseStack.mulPose(Axis.YP.rotationDegrees(yawRad * Mth.RAD_TO_DEG));
        poseStack.mulPose(Axis.XP.rotationDegrees(-pitchRad * Mth.RAD_TO_DEG + 90));

        // Same UV scrolling maths as vanilla's beacon
        float f = Math.floorMod((long) time, 40L) + (time - (long) time);
        // texture flows toward the witherborn (draining the target)
        float scroll = Mth.frac(f * 0.2F - (float) Mth.floor(f * 0.1F));
        float vBase = -1.0F + scroll;
        float vInner = dist * (0.5F / BEAM_RADIUS) + vBase;
        float vGlow = dist + vBase; // vanilla: height * textureScale (1.0), no radius scaling

        float r = BEAM_COLOR[0], g = BEAM_COLOR[1], b = BEAM_COLOR[2];
        float r2 = GLOW_COLOR[0], g2 = GLOW_COLOR[1], b2 = GLOW_COLOR[2];

        // Inner spinning beam (translucent=true so our alpha is respected)
        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(f * 2.25F - 45.0F));
        renderPart(poseStack, buffer.getBuffer(RenderType.beaconBeam(BEAM_TEXTURE, true)),
                r, g, b, INNER_ALPHA * alpha, 0, dist,
                0.0F, BEAM_RADIUS, BEAM_RADIUS, 0.0F, -BEAM_RADIUS, 0.0F, 0.0F, -BEAM_RADIUS,
                0.0F, 1.0F, vInner, vBase);
        poseStack.popPose();

        // Outer glow
        renderPart(poseStack, buffer.getBuffer(RenderType.beaconBeam(BEAM_TEXTURE, true)),
                r2, g2, b2, GLOW_ALPHA * alpha, 0, dist,
                -GLOW_RADIUS, -GLOW_RADIUS, GLOW_RADIUS, -GLOW_RADIUS,
                -GLOW_RADIUS, GLOW_RADIUS, GLOW_RADIUS, GLOW_RADIUS,
                0.0F, 1.0F, vGlow, vBase);

        renderMotes(poseStack, buffer.getBuffer(RenderType.beaconBeam(BEAM_TEXTURE, true)), time, dist, alpha);

        poseStack.popPose();
    }

    // small motes drifting along the beam from the target (y = dist) to the witherborn (y = 0)
    // positions are a pure function of time so they stay smooth without needing any state
    private static void renderMotes(PoseStack poseStack, VertexConsumer vc, float time, float dist, float alpha) {
        float travelled = time * MOTE_SPEED;
        float offset = travelled % MOTE_SPACING;
        long firstId = (long) Math.floor(travelled / MOTE_SPACING);

        for (int k = 0; k * MOTE_SPACING + offset <= dist; k++) {
            float d = k * MOTE_SPACING + offset; // distance travelled from the target
            long id = firstId - k;

            // fade in near the target and out near the witherborn
            float fade = Math.min(Math.min(d, dist - d) / MOTE_FADE_DISTANCE, 1.0f);
            if (fade <= 0) continue;

            // stable per-mote scatter around the beam axis, with a gentle swirl as it travels
            float angle = id * 2.399f + d * 1.5f;
            float radius = BEAM_RADIUS + 0.05f + 0.07f * Mth.frac(id * 0.618f);
            float cx = Mth.cos(angle) * radius;
            float cz = Mth.sin(angle) * radius;
            float y = dist - d;

            renderPart(poseStack, vc,
                    MOTE_COLOR[0], MOTE_COLOR[1], MOTE_COLOR[2], MOTE_ALPHA * fade * alpha,
                    y - MOTE_LENGTH / 2, y + MOTE_LENGTH / 2,
                    cx - MOTE_SIZE, cz - MOTE_SIZE, cx + MOTE_SIZE, cz - MOTE_SIZE,
                    cx - MOTE_SIZE, cz + MOTE_SIZE, cx + MOTE_SIZE, cz + MOTE_SIZE,
                    0.0F, 1.0F, 0.0F, 1.0F);
        }
    }

    private static void renderPart(PoseStack poseStack, VertexConsumer vc,
                                   float r, float g, float b, float a,
                                   float yMin, float yMax,
                                   float x1, float z1, float x2, float z2,
                                   float x3, float z3, float x4, float z4,
                                   float uMin, float uMax, float vMin, float vMax) {
        PoseStack.Pose pose = poseStack.last();
        Matrix4f m = pose.pose();
        Matrix3f n = pose.normal();
        renderQuad(m, n, vc, r, g, b, a, yMin, yMax, x1, z1, x2, z2, uMin, uMax, vMin, vMax);
        renderQuad(m, n, vc, r, g, b, a, yMin, yMax, x4, z4, x3, z3, uMin, uMax, vMin, vMax);
        renderQuad(m, n, vc, r, g, b, a, yMin, yMax, x2, z2, x4, z4, uMin, uMax, vMin, vMax);
        renderQuad(m, n, vc, r, g, b, a, yMin, yMax, x3, z3, x1, z1, uMin, uMax, vMin, vMax);
    }

    private static void renderQuad(Matrix4f m, Matrix3f n, VertexConsumer vc,
                                   float r, float g, float b, float a,
                                   float yMin, float yMax,
                                   float x1, float z1, float x2, float z2,
                                   float uMin, float uMax, float vMin, float vMax) {
        addVertex(m, n, vc, r, g, b, a, yMax, x1, z1, uMax, vMin);
        addVertex(m, n, vc, r, g, b, a, yMin, x1, z1, uMax, vMax);
        addVertex(m, n, vc, r, g, b, a, yMin, x2, z2, uMin, vMax);
        addVertex(m, n, vc, r, g, b, a, yMax, x2, z2, uMin, vMin);
    }

    private static void addVertex(Matrix4f m, Matrix3f n, VertexConsumer vc,
                                  float r, float g, float b, float a,
                                  float y, float x, float z, float u, float v) {
        vc.vertex(m, x, y, z)
                .color(r, g, b, a)
                .uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(LightTexture.pack(15, 15))
                .normal(n, 0.0F, 1.0F, 0.0F)
                .endVertex();
    }
}
