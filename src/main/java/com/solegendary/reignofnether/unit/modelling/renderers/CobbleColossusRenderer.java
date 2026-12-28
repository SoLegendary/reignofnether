package com.solegendary.reignofnether.unit.modelling.renderers;

import com.solegendary.reignofnether.unit.modelling.models.CobbleColossusModel;
import com.solegendary.reignofnether.unit.units.villagers.CobbleColossusUnit;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import org.jetbrains.annotations.NotNull;

@OnlyIn(Dist.CLIENT)
public class CobbleColossusRenderer extends MobRenderer<CobbleColossusUnit, CobbleColossusModel<CobbleColossusUnit>> {

    private static final ResourceLocation TEXTURE_LOCATION = ResourceLocation.fromNamespaceAndPath("reignofnether", "textures/entities/cobble_colossus_unit.png");

    public CobbleColossusRenderer(EntityRendererProvider.Context context) {
        super(context, new CobbleColossusModel<>(context.bakeLayer(CobbleColossusModel.LAYER_LOCATION)), 0.5F);
    }

    @Override
    public @NotNull ResourceLocation getTextureLocation(@NotNull CobbleColossusUnit entity) {
        return TEXTURE_LOCATION;
    }
}
