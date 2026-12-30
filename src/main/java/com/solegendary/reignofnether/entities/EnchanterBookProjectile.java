package com.solegendary.reignofnether.entities;

import com.solegendary.reignofnether.registrars.EntityRegistrar;
import com.solegendary.reignofnether.registrars.ParticleRegistrar;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractHurtingProjectile;
import net.minecraft.world.level.Level;

// thrown by the Enchanter as its basic attack; behaves like the Golem Smith's hammer (damages units and attackable
// buildings) but homes in on its target if given one via setTarget, and has no trail or impact particles
public class EnchanterBookProjectile extends HammerProjectile {

    public EnchanterBookProjectile(EntityType<? extends AbstractHurtingProjectile> pEntityType, Level pLevel) {
        super(pEntityType, pLevel, ParticleRegistrar.NONE.get());
    }

    public EnchanterBookProjectile(Level pLevel, LivingEntity pShooter, double offsetX, double offsetY, double offsetZ) {
        super(EntityRegistrar.ENCHANTER_BOOK_PROJECTILE.get(), pShooter, offsetX, offsetY, offsetZ, pLevel, ParticleRegistrar.NONE.get());
    }
}
