package com.solegendary.reignofnether.entities.renderers;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.solegendary.reignofnether.ReignOfNether;
import com.solegendary.reignofnether.entities.SculkTurretBarb;
import com.solegendary.reignofnether.unit.modelling.models.SculkTurretBarbModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import org.jetbrains.annotations.NotNull;

// renders the barb pointing along its direction of travel
@OnlyIn(Dist.CLIENT)
public class SculkTurretBarbRenderer extends EntityRenderer<SculkTurretBarb> {

    // MISSING ASSET: textures/entities/sculk_turret_barb.png has not been provided
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(ReignOfNether.MOD_ID, "textures/entities/sculk_turret_barb.png");
    private static final float MODEL_PIVOT_Y = 21.5F / 16.0F; // the model's single root bone pivot, in blocks

    private final SculkTurretBarbModel<SculkTurretBarb> model;

    public SculkTurretBarbRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.model = new SculkTurretBarbModel<>(context.bakeLayer(SculkTurretBarbModel.LAYER_LOCATION));
    }

    @Override
    public void render(@NotNull SculkTurretBarb entity, float entityYaw, float partialTicks, @NotNull PoseStack poseStack, @NotNull MultiBufferSource buffer, int packedLight) {
        poseStack.pushPose();

        float yaw = Mth.rotLerp(partialTicks, entity.yRotO, entity.getYRot());
        float pitch = Mth.lerp(partialTicks, entity.xRotO, entity.getXRot());

        // the model's long axis runs along z with its front at -z, like living entity models
        poseStack.translate(0.0F, entity.getBbHeight() / 2, 0.0F);
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - yaw));
        poseStack.mulPose(Axis.XP.rotationDegrees(pitch));
        poseStack.scale(-1.0F, -1.0F, 1.0F);
        poseStack.translate(0.0F, -MODEL_PIVOT_Y, 0.0F);

        VertexConsumer vertexConsumer = buffer.getBuffer(model.renderType(TEXTURE));
        model.renderToBuffer(poseStack, vertexConsumer, packedLight, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);

        poseStack.popPose();
        super.render(entity, entityYaw, partialTicks, poseStack, buffer, packedLight);
    }

    @Override
    public @NotNull ResourceLocation getTextureLocation(@NotNull SculkTurretBarb entity) {
        return TEXTURE;
    }
}
