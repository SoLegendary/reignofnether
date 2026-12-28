package com.solegendary.reignofnether.entities.renderers;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.solegendary.reignofnether.ReignOfNether;
import com.solegendary.reignofnether.entities.HammerProjectile;
import com.solegendary.reignofnether.unit.modelling.models.HammerProjectileModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

// renders the hammer tumbling end over end in flight, independent of its (straight-line, non-homing) travel direction
@OnlyIn(Dist.CLIENT)
public class HammerProjectileRenderer extends EntityRenderer<HammerProjectile> {

    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(ReignOfNether.MOD_ID, "textures/entities/golem_smith_unit.png");
    private static final float SPIN_DEGREES_PER_TICK = 45.0F;

    private final HammerProjectileModel<HammerProjectile> model;

    public HammerProjectileRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.model = new HammerProjectileModel<>(context.bakeLayer(HammerProjectileModel.LAYER_LOCATION));
    }

    @Override
    public void render(HammerProjectile entity, float entityYaw, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        poseStack.pushPose();

        float yaw = Mth.rotLerp(partialTicks, entity.yRotO, entity.getYRot());
        float age = entity.tickCount + partialTicks;

        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - yaw));
        poseStack.mulPose(Axis.XP.rotationDegrees(age * SPIN_DEGREES_PER_TICK));

        VertexConsumer vertexConsumer = buffer.getBuffer(model.renderType(TEXTURE));
        model.renderToBuffer(poseStack, vertexConsumer, packedLight, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);

        poseStack.popPose();
        super.render(entity, entityYaw, partialTicks, poseStack, buffer, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(HammerProjectile entity) {
        return TEXTURE;
    }
}
