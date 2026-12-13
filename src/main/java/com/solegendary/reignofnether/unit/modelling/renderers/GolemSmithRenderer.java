package com.solegendary.reignofnether.unit.modelling.renderers;

import com.mojang.blaze3d.vertex.PoseStack;
import com.solegendary.reignofnether.unit.modelling.models.GolemSmithModel;
import com.solegendary.reignofnether.unit.units.monsters.WretchedWraithUnit;
import com.solegendary.reignofnether.unit.units.villagers.GolemSmithUnit;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import org.jetbrains.annotations.NotNull;

@OnlyIn(Dist.CLIENT)
public class GolemSmithRenderer extends MobRenderer<GolemSmithUnit, GolemSmithModel<GolemSmithUnit>> {

    public static final float SCALE_MULT = 1.20f;

    private static final ResourceLocation TEXTURE_LOCATION = ResourceLocation.fromNamespaceAndPath("reignofnether", "textures/entities/golem_smith_unit.png");

    public GolemSmithRenderer(EntityRendererProvider.Context context) {
        super(context, new GolemSmithModel<>(context.bakeLayer(GolemSmithModel.LAYER_LOCATION)), 0.5F);
    }

    @Override
    protected void scale(@NotNull GolemSmithUnit pLivingEntity, PoseStack pMatrixStack, float pPartialTickTime) {
        pMatrixStack.scale(SCALE_MULT, SCALE_MULT, SCALE_MULT);
    }

    @Override
    public @NotNull ResourceLocation getTextureLocation(@NotNull GolemSmithUnit entity) {
        return TEXTURE_LOCATION;
    }
}
