package com.solegendary.reignofnether.entities;

import com.solegendary.reignofnether.alliance.AlliancesServerEvents;
import com.solegendary.reignofnether.building.BuildingPlacement;
import com.solegendary.reignofnether.building.BuildingUtils;
import com.solegendary.reignofnether.registrars.EntityRegistrar;
import com.solegendary.reignofnether.unit.goals.RangedAttackBuildingGoal;
import com.solegendary.reignofnether.unit.interfaces.AttackerUnit;
import com.solegendary.reignofnether.unit.interfaces.Unit;
import com.solegendary.reignofnether.util.ParticleUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.AbstractHurtingProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

// thrown by the Golem Smith (and by the Enchanter, see EnchanterBookProjectile); flies straight (never calls setTarget,
// so AbstractMagicProjectile's homing never kicks in, unlike NecromancerProjectile/WindcallerProjectile) and knocks its target back on impact
public class HammerProjectile extends AbstractMagicProjectile {

    private static final double KNOCKBACK_STRENGTH = 0.6d;

    public HammerProjectile(EntityType<? extends AbstractHurtingProjectile> pEntityType, Level pLevel) {
        this(pEntityType, pLevel, ParticleTypes.CRIT);
    }

    public HammerProjectile(Level pLevel, LivingEntity pShooter, double offsetX, double offsetY, double offsetZ) {
        this(EntityRegistrar.HAMMER_PROJECTILE.get(), pShooter, offsetX, offsetY, offsetZ, pLevel, ParticleTypes.CRIT);
    }

    protected HammerProjectile(EntityType<? extends AbstractHurtingProjectile> pEntityType, Level pLevel, SimpleParticleType particleType) {
        super(pEntityType, pLevel, particleType);
    }

    protected HammerProjectile(EntityType<? extends AbstractHurtingProjectile> pEntityType, LivingEntity pShooter,
                               double offsetX, double offsetY, double offsetZ, Level pLevel, SimpleParticleType particleType) {
        super(pEntityType, pShooter, offsetX, offsetY, offsetZ, pLevel, particleType);
    }

    @Override
    protected void onHitEntity(EntityHitResult pResult) {
        if (!this.level().isClientSide && this.getOwner() instanceof AttackerUnit aUnit) {
            pResult.getEntity().hurt(damageSources().mobProjectile(this, (LivingEntity) this.getOwner()), aUnit.getUnitAttackDamage());

            //Vec3 knockback = getDeltaMovement().multiply(1, 0, 1).normalize().scale(KNOCKBACK_STRENGTH);
            //if (knockback.lengthSqr() > 0)
            //    pResult.getEntity().push(knockback.x, 0.1, knockback.z);

            ParticleUtil.addParticleExplosion(getParticleType(), 10, level(), position());
            discard();
        }
    }

    // only stops on (and damages) blocks belonging to an attackable building; anything else is passed through
    // allied/owned buildings are only damaged if they are the owner's current building target
    @Override
    protected void onHitBlock(BlockHitResult pResult) {
        super.onHitBlock(pResult);
        if (this.level().isClientSide() || !(this.getOwner() instanceof AttackerUnit aUnit))
            return;

        BuildingPlacement building = BuildingUtils.findBuilding(false, pResult.getBlockPos());
        if (building == null || !building.isAttackable())
            return;

        boolean isTargeted = aUnit.getAttackBuildingGoal() instanceof RangedAttackBuildingGoal<?> rabg &&
                rabg.getBuildingTarget() == building;
        if (!isTargeted && this.getOwner() instanceof Unit unit &&
            AlliancesServerEvents.isAlliedOrOwned(unit.getOwnerName(), building.ownerName))
            return;

        building.damage(aUnit.getUnitAttackDamage() * building.getMeleeDamageMult() * aUnit.getBuildingDamageMultiplier());
        if (this.getOwner() instanceof Mob mob)
            building.lastAttacker = mob;

        SoundType soundType = level().getBlockState(pResult.getBlockPos()).getSoundType();
        level().playSound(null, pResult.getBlockPos(), soundType.getBreakSound(), SoundSource.BLOCKS,
                (soundType.getVolume() + 1.0F) / 2.0F, soundType.getPitch() * 0.8F);
        ParticleUtil.addParticleExplosion(getParticleType(), 10, level(), position());
        discard();
    }
}
