package com.solegendary.reignofnether.entities.renderers;

import com.solegendary.reignofnether.entities.VisionEnderEye;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.core.BlockPos;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

// ThrownItemRenderer's fullBright only maxes block light, so also max sky light to stay bright in the dark and under fog
@OnlyIn(Dist.CLIENT)
public class VisionEnderEyeRenderer extends ThrownItemRenderer<VisionEnderEye> {

    private static final int MAX_LIGHT = 15;

    public VisionEnderEyeRenderer(EntityRendererProvider.Context context, float scale) {
        super(context, scale, true);
    }

    @Override
    protected int getSkyLightLevel(VisionEnderEye entity, BlockPos pos) {
        return MAX_LIGHT;
    }
}
