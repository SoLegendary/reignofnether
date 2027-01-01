package com.solegendary.reignofnether.entities;

import com.solegendary.reignofnether.registrars.EntityRegistrar;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractHurtingProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

// thrown by the Sculk Grovetender at ranged targets instead of summoning a SculkRootDrill; homes in like NecromancerProjectile
public class SculkTurretBarb extends AbstractMagicProjectile {

    public SculkTurretBarb(EntityType<? extends AbstractHurtingProjectile> pEntityType, Level pLevel) {
        super(pEntityType, pLevel, ParticleTypes.SCULK_SOUL);
    }

    public SculkTurretBarb(Level pLevel, LivingEntity pShooter, double offsetX, double offsetY, double offsetZ) {
        super(EntityRegistrar.SCULK_TURRET_BARB.get(), pShooter, offsetX, offsetY, offsetZ, pLevel, ParticleTypes.SCULK_SOUL);
    }

    // point along the direction of travel (xRot is positive upwards for projectiles) so the renderer can orient the barb
    @Override
    public void tick() {
        super.tick();
        Vec3 motion = getDeltaMovement();
        double horizontal = motion.horizontalDistance();
        if (motion.lengthSqr() > 1.0E-6) {
            setYRot((float) (Mth.atan2(motion.x, motion.z) * Mth.RAD_TO_DEG));
            setXRot((float) (Mth.atan2(motion.y, horizontal) * Mth.RAD_TO_DEG));
        }
    }
}
