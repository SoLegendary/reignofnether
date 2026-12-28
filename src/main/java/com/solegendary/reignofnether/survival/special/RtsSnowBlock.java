package com.solegendary.reignofnether.survival.special;

import com.solegendary.reignofnether.registrars.MobEffectRegistrar;
import com.solegendary.reignofnether.unit.units.monsters.WraithUnit;
import com.solegendary.reignofnether.unit.units.monsters.WretchedWraithUnit;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The wraith snow found in the RTS taiga. Looks like and debuffs like the Wretched Wraith's snow but never melts.
 * WraithSnowLayerBlock can't be used in world generation: each one ticks and force-loads the chunks around it.
 */
public class RtsSnowBlock extends SnowLayerBlock {

    private static final int EFFECT_TICKS = 15;

    public RtsSnowBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    @Override
    public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (level.isClientSide() || entity.tickCount % 5 != 0 || !(entity instanceof LivingEntity living))
            return;
        if (living instanceof WretchedWraithUnit || living instanceof WraithUnit)
            return;
        if (!living.hasEffect(MobEffectRegistrar.COLD.get()) || entity.tickCount % 10 == 0) {
            WaveUtils.effect(living, MobEffectRegistrar.COLD.get(), EFFECT_TICKS, 0);
            WaveUtils.effect(living, MobEffectRegistrar.DAMAGE_TAKEN_INCREASE.get(), EFFECT_TICKS, 1);
        }
    }

    // vanilla snow melts next to light sources, this doesn't
    @Override
    public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) { }
}
