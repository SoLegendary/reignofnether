package com.solegendary.reignofnether.entities;

import com.solegendary.reignofnether.items.UnitItems;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.ItemSupplier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;
import org.jetbrains.annotations.NotNull;

// Based on the vanilla EyeOfEnder, but flies to its target and hangs there for a fixed time granting vision to its owner
// Fog of war vision is applied in FogOfWarServerEvents.updatePlayerBrightChunks
public class VisionEnderEye extends Entity implements ItemSupplier {

    private static final double ARRIVE_DISTANCE = 0.05;
    private static final double MIN_SPEED = 0.25;
    private static final double MAX_SPEED = 1.0;
    private static final double SPEED_PER_DISTANCE = 0.1;
    private static final float BOB_AMPLITUDE = 0.3f;
    private static final float BOB_PERIOD_TICKS = 40;
    private static final double PARTICLE_SPREAD = 0.9;

    // game time at which the eye disappears, synced so the client can show the time remaining
    private static final EntityDataAccessor<Long> DATA_EXPIRY_TICK =
            SynchedEntityData.defineId(VisionEnderEye.class, EntityDataSerializers.LONG);

    private String ownerName = "";
    private Vec3 hoverPos = Vec3.ZERO;
    private boolean arrived = false;
    private int lastHoveredTick = -100;

    public VisionEnderEye(EntityType<? extends VisionEnderEye> entityType, Level level) {
        super(entityType, level);
        this.noPhysics = true;
        this.setNoGravity(true);
        this.setInvulnerable(true);
    }

    // clientside only: the eye only glows while the cursor is over it
    public void markHovered() { lastHoveredTick = tickCount; }

    @Override
    public boolean isCurrentlyGlowing() {
        return level().isClientSide() && tickCount - lastHoveredTick <= 1;
    }

    public void launch(String ownerName, Vec3 from, Vec3 hoverPos) {
        this.ownerName = ownerName;
        this.hoverPos = hoverPos;
        this.setPos(from);
        this.setExpiryTick(level().getGameTime() + UnitItems.ENDER_EYE_TICK_LIFETIME);
    }

    public String getOwnerName() { return ownerName; }

    public long getExpiryTick() { return this.entityData.get(DATA_EXPIRY_TICK); }
    private void setExpiryTick(long tick) { this.entityData.set(DATA_EXPIRY_TICK, tick); }

    @Override
    public ItemStack getItem() {
        return new ItemStack(Items.ENDER_EYE);
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_EXPIRY_TICK, 0L);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            // same particles as the vanilla eye of ender, spread out to suit its larger size
            level().addParticle(ParticleTypes.PORTAL,
                    getX() + random.nextDouble() * PARTICLE_SPREAD - PARTICLE_SPREAD / 2,
                    getY() + random.nextDouble() * PARTICLE_SPREAD - PARTICLE_SPREAD / 2,
                    getZ() + random.nextDouble() * PARTICLE_SPREAD - PARTICLE_SPREAD / 2,
                    random.nextGaussian() * 0.2, random.nextGaussian() * 0.2, random.nextGaussian() * 0.2);
            return;
        }

        if (level().getGameTime() >= getExpiryTick()) {
            discard();
            return;
        }

        // bobs up and down around the hover position, both in flight and once arrived
        Vec3 bobPos = hoverPos.add(0, BOB_AMPLITUDE * Mth.sin(tickCount * Mth.TWO_PI / BOB_PERIOD_TICKS), 0);
        if (arrived) {
            setPos(bobPos);
            return;
        }

        Vec3 toBobPos = bobPos.subtract(position());
        double dist = toBobPos.length();
        if (dist <= ARRIVE_DISTANCE) {
            setPos(bobPos);
            arrived = true;
        } else {
            double speed = Math.min(dist, Mth.clamp(dist * SPEED_PER_DISTANCE, MIN_SPEED, MAX_SPEED));
            setPos(position().add(toBobPos.scale(speed / dist)));
        }
    }

    @Override
    public boolean hurt(@NotNull DamageSource source, float amount) {
        return false;
    }

    @Override
    public boolean isPickable() { return false; }

    @Override
    public boolean isAttackable() { return false; }

    @Override
    public boolean isPushedByFluid() { return false; }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return true;
    }

    @Override
    protected void addAdditionalSaveData(@NotNull CompoundTag tag) {
        tag.putString("ownerName", ownerName);
        tag.putDouble("hoverX", hoverPos.x);
        tag.putDouble("hoverY", hoverPos.y);
        tag.putDouble("hoverZ", hoverPos.z);
        tag.putLong("ticksLeft", Math.max(0, getExpiryTick() - level().getGameTime()));
    }

    @Override
    protected void readAdditionalSaveData(@NotNull CompoundTag tag) {
        ownerName = tag.getString("ownerName");
        hoverPos = new Vec3(tag.getDouble("hoverX"), tag.getDouble("hoverY"), tag.getDouble("hoverZ"));
        setExpiryTick(level().getGameTime() + tag.getLong("ticksLeft"));
    }

    @Override
    public @NotNull Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
