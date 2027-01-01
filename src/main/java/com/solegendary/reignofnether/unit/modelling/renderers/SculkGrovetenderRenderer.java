package com.solegendary.reignofnether.unit.modelling.renderers;

import com.mojang.blaze3d.vertex.PoseStack;
import com.solegendary.reignofnether.ReignOfNether;
import com.solegendary.reignofnether.unit.modelling.models.SculkGrovetenderModel;
import com.solegendary.reignofnether.unit.units.monsters.SculkGrovetenderUnit;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import org.jetbrains.annotations.NotNull;

@OnlyIn(Dist.CLIENT)
public class SculkGrovetenderRenderer extends MobRenderer<SculkGrovetenderUnit, SculkGrovetenderModel<SculkGrovetenderUnit>> {

    public static final float SCALE_MULT = 1.0f;

    // MISSING ASSET: textures/entities/sculk_grovetender_unit.png (128x128) has not been provided
    private static final ResourceLocation TEXTURE_LOCATION = ResourceLocation.fromNamespaceAndPath(ReignOfNether.MOD_ID, "textures/entities/sculk_grovetender_unit.png");

    public SculkGrovetenderRenderer(EntityRendererProvider.Context context) {
        super(context, new SculkGrovetenderModel<>(context.bakeLayer(SculkGrovetenderModel.LAYER_LOCATION)), 0.5F);
    }

    @Override
    public @NotNull ResourceLocation getTextureLocation(@NotNull SculkGrovetenderUnit sculkGrovetenderUnit) {
        return TEXTURE_LOCATION;
    }

    protected void scale(@NotNull SculkGrovetenderUnit pLivingEntity, PoseStack pMatrixStack, float pPartialTickTime) {
        pMatrixStack.scale(SCALE_MULT, SCALE_MULT, SCALE_MULT);
    }
}
