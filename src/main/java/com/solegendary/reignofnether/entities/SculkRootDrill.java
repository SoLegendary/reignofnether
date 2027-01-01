package com.solegendary.reignofnether.entities;

import com.solegendary.reignofnether.registrars.EntityRegistrar;
import com.solegendary.reignofnether.unit.interfaces.AttackerUnit;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

import javax.annotation.Nullable;

// spawned by the Sculk Grovetender underneath the target of its attack: stays under the target while it winds up,
// then damages it as the owner's ranged attack and lingers briefly before disappearing
// MISSING FEATURE: no emerge/retract animation has been provided for the drill (SculkRootDrillModel is static)
public class SculkRootDrill extends Entity {

    private static final int HIT_TICK = 6;
    private static final int LIFETIME_TICKS = 20;

    @Nullable
    private LivingEntity owner;
    @Nullable
    private LivingEntity target;
    private boolean hasHit = false;

    public SculkRootDrill(EntityType<? extends SculkRootDrill> pEntityType, Level pLevel) {
        super(pEntityType, pLevel);
        this.noPhysics = true;
    }

    public SculkRootDrill(Level pLevel, LivingEntity owner, LivingEntity target) {
        this(EntityRegistrar.SCULK_ROOT_DRILL.get(), pLevel);
        this.owner = owner;
        this.target = target;
        this.setPos(target.position());
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide())
            return;

        if (owner == null || !owner.isAlive()) {
            discard();
            return;
        }
        if (!hasHit) {
            if (target == null || !target.isAlive()) {
                discard();
                return;
            }
            setPos(target.position());
            if (tickCount >= HIT_TICK)
                hit(target);
        }
        if (tickCount >= LIFETIME_TICKS)
            discard();
    }

    private void hit(LivingEntity victim) {
        hasHit = true;
        if (owner instanceof AttackerUnit attackerUnit)
            victim.hurt(damageSources().mobProjectile(this, owner), attackerUnit.getUnitAttackDamage());
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    // only ever exists briefly and its owner/target references aren't saved
    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    protected void defineSynchedData() { }

    @Override
    protected void readAdditionalSaveData(@NotNull CompoundTag pCompound) { }

    @Override
    protected void addAdditionalSaveData(@NotNull CompoundTag pCompound) { }
}
