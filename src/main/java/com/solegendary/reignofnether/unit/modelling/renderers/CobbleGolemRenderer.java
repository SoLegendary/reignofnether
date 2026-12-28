package com.solegendary.reignofnether.unit.modelling.renderers;

import com.solegendary.reignofnether.unit.modelling.models.CobbleGolemModel;
import com.solegendary.reignofnether.unit.units.villagers.CobbleGolemUnit;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import org.jetbrains.annotations.NotNull;

@OnlyIn(Dist.CLIENT)
public class CobbleGolemRenderer extends MobRenderer<CobbleGolemUnit, CobbleGolemModel<CobbleGolemUnit>> {

    private static final ResourceLocation TEXTURE_RANK1 = ResourceLocation.fromNamespaceAndPath("reignofnether", "textures/entities/cobble_golem_unit_rank1.png");
    private static final ResourceLocation TEXTURE_RANK2 = ResourceLocation.fromNamespaceAndPath("reignofnether", "textures/entities/cobble_golem_unit_rank2.png");
    private static final ResourceLocation TEXTURE_RANK3 = ResourceLocation.fromNamespaceAndPath("reignofnether", "textures/entities/cobble_golem_unit_rank3.png");

    public CobbleGolemRenderer(EntityRendererProvider.Context context) {
        super(context, new CobbleGolemModel<>(context.bakeLayer(CobbleGolemModel.LAYER_LOCATION)), 0.5F);
    }

    @Override
    public @NotNull ResourceLocation getTextureLocation(@NotNull CobbleGolemUnit entity) {
        return switch (entity.getRank()) {
            case 2 -> TEXTURE_RANK2;
            case 3 -> TEXTURE_RANK3;
            default -> TEXTURE_RANK1;
        };
    }
}
