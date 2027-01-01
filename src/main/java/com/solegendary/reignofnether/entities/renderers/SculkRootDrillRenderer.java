package com.solegendary.reignofnether.entities.renderers;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.solegendary.reignofnether.ReignOfNether;
import com.solegendary.reignofnether.entities.SculkRootDrill;
import com.solegendary.reignofnether.unit.modelling.models.SculkRootDrillModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import org.jetbrains.annotations.NotNull;

@OnlyIn(Dist.CLIENT)
public class SculkRootDrillRenderer extends EntityRenderer<SculkRootDrill> {

    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(ReignOfNether.MOD_ID, "textures/entities/sculk_root_drill.png");

    private final SculkRootDrillModel<SculkRootDrill> model;

    public SculkRootDrillRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.model = new SculkRootDrillModel<>(context.bakeLayer(SculkRootDrillModel.LAYER_LOCATION));
    }

    @Override
    public void render(@NotNull SculkRootDrill entity, float entityYaw, float partialTicks, @NotNull PoseStack poseStack, @NotNull MultiBufferSource buffer, int packedLight) {
        poseStack.pushPose();

        // same transform LivingEntityRenderer applies so the Blockbench model (y down, feet at y=24) sits on the entity's feet
        poseStack.scale(-1.0F, -1.0F, 1.0F);
        poseStack.translate(0.0F, -1.501F, 0.0F);

        VertexConsumer vertexConsumer = buffer.getBuffer(model.renderType(TEXTURE));
        model.renderToBuffer(poseStack, vertexConsumer, packedLight, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);

        poseStack.popPose();
        super.render(entity, entityYaw, partialTicks, poseStack, buffer, packedLight);
    }

    @Override
    public @NotNull ResourceLocation getTextureLocation(@NotNull SculkRootDrill entity) {
        return TEXTURE;
    }
}
