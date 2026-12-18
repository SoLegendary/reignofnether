package com.solegendary.reignofnether.entities.renderers;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.solegendary.reignofnether.ReignOfNether;
import com.solegendary.reignofnether.entities.RockProjectile;
import com.solegendary.reignofnether.unit.modelling.models.RockProjectileModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

// renders the rock slowly tumbling about its own centre in flight
@OnlyIn(Dist.CLIENT)
public class RockProjectileRenderer extends EntityRenderer<RockProjectile> {

    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(ReignOfNether.MOD_ID, "textures/entities/rock_projectile.png");
    private static final float SPIN_DEGREES_PER_TICK = 10.0F;

    private final RockProjectileModel<RockProjectile> model;

    public RockProjectileRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.model = new RockProjectileModel<>(context.bakeLayer(RockProjectileModel.LAYER_LOCATION));
    }

    @Override
    public void render(RockProjectile entity, float entityYaw, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        poseStack.pushPose();

        float age = entity.tickCount + partialTicks;
        // the model is centred on its own origin, so move that to the middle of the hitbox before spinning
        poseStack.translate(0, entity.getBbHeight() / 2, 0);
        poseStack.mulPose(Axis.XP.rotationDegrees(age * SPIN_DEGREES_PER_TICK));
        poseStack.mulPose(Axis.ZP.rotationDegrees(age * SPIN_DEGREES_PER_TICK * 0.6F));

        VertexConsumer vertexConsumer = buffer.getBuffer(model.renderType(TEXTURE));
        model.renderToBuffer(poseStack, vertexConsumer, packedLight, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);

        poseStack.popPose();
        super.render(entity, entityYaw, partialTicks, poseStack, buffer, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(RockProjectile entity) {
        return TEXTURE;
    }
}
