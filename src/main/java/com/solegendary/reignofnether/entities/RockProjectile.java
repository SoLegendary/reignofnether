package com.solegendary.reignofnether.entities;

import com.solegendary.reignofnether.ability.heroAbilities.golemsmith.PocketGolems;
import com.solegendary.reignofnether.registrars.EntityRegistrar;
import com.solegendary.reignofnether.unit.Relationship;
import com.solegendary.reignofnether.unit.UnitServerEvents;
import com.solegendary.reignofnether.unit.interfaces.AttackerUnit;
import com.solegendary.reignofnether.unit.interfaces.Unit;
import com.solegendary.reignofnether.unit.units.villagers.CobbleGolemUnit;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.SoundType;

// lobbed by the Golem Smith's Pocket Golems: hurts an enemy it hits (with a standard knockback) and turns into
// a CobbleGolemUnit wherever it lands, whether that's on an entity or a block
public class RockProjectile extends ThrowableProjectile {

    private static final double DRAG = 0.99d; // ThrowableProjectile multiplies its velocity by this every tick
    private static final double TICKS_PER_BLOCK = 3.5d; // more hang time per block of distance = a higher, lazier lob
    private static final int MIN_FLIGHT_TICKS = 20;
    private static final int MAX_FLIGHT_TICKS = 70;
    private static final float KNOCKBACK_STRENGTH = 0.5f; // matches UnitServerEvents.EXPLOSIVE_HIT_KNOCKBACK

    private int rank = 1;
    private String golemOwnerName = "";

    public RockProjectile(EntityType<? extends ThrowableProjectile> pEntityType, Level pLevel) {
        super(pEntityType, pLevel);
    }

    public RockProjectile(Level pLevel, LivingEntity pShooter) {
        super(EntityRegistrar.ROCK_PROJECTILE.get(), pShooter, pLevel);
    }

    public void setGolemRank(int rank) { this.rank = rank; }
    public void setGolemOwnerName(String ownerName) { this.golemOwnerName = ownerName; }

    // sets the launch velocity so that the rock arcs up and comes down on targetPos (ignoring anything that moves it)
    public void lobTowards(Vec3 targetPos) {
        Vec3 delta = targetPos.subtract(position());
        double horizDist = Math.sqrt(delta.x * delta.x + delta.z * delta.z);
        int ticks = Mth.clamp((int) Math.round(horizDist * TICKS_PER_BLOCK), MIN_FLIGHT_TICKS, MAX_FLIGHT_TICKS);

        // per tick: position += velocity, then velocity = velocity * DRAG, then vertical velocity -= gravity
        double horizFactor = 0; // distance travelled per unit of horizontal launch speed
        double dragPow = 1;
        double yFromGravity = 0; // vertical displacement from gravity alone (no launch speed)
        double vyGravity = 0;
        for (int i = 0; i < ticks; i++) {
            horizFactor += dragPow;
            dragPow *= DRAG;
            yFromGravity += vyGravity;
            vyGravity = vyGravity * DRAG - getGravity();
        }
        double horizSpeed = horizDist / horizFactor;
        double vy = (delta.y - yFromGravity) / horizFactor;
        Vec3 horizDir = horizDist > 1.0E-6 ? new Vec3(delta.x / horizDist, 0, delta.z / horizDist) : Vec3.ZERO;
        setDeltaMovement(horizDir.x * horizSpeed, vy, horizDir.z * horizSpeed);
    }

    @Override
    protected boolean canHitEntity(Entity pTarget) {
        if (!super.canHitEntity(pTarget) || !(pTarget instanceof LivingEntity))
            return false;
        // relationships are only tracked serverside, and only the server acts on hits
        if (level().isClientSide())
            return true;
        if (getOwner() instanceof Unit ownerUnit) {
            if (((Mob) ownerUnit).getTarget() == pTarget)
                return true;
            return UnitServerEvents.getUnitToEntityRelationship(ownerUnit, pTarget) != Relationship.FRIENDLY;
        }
        return true;
    }

    @Override
    protected void onHitEntity(EntityHitResult pResult) {
        if (level().isClientSide())
            return;
        Entity hit = pResult.getEntity();
        if (getOwner() instanceof AttackerUnit aUnit && getOwner() instanceof LivingEntity owner)
            hit.hurt(damageSources().mobProjectile(this, owner), aUnit.getUnitAttackDamage());
        if (hit instanceof LivingEntity livingHit) {
            // knock back along the rock's own direction of travel rather than the shooter's facing, since a
            // high lob can be travelling a very different way to wherever the shooter was aiming from
            Vec3 dir = getDeltaMovement().multiply(-1, 0, -1);
            if (dir.lengthSqr() > 1.0E-6)
                livingHit.knockback(KNOCKBACK_STRENGTH, dir.x, dir.z);
        }
        spawnGolemAndDiscard(BlockPos.containing(position()));
    }

    @Override
    protected void onHitBlock(BlockHitResult pResult) {
        if (level().isClientSide())
            return;
        spawnGolemAndDiscard(pResult.getBlockPos().relative(pResult.getDirection()));
    }

    private void spawnGolemAndDiscard(BlockPos pos) {
        ServerLevel serverLevel = (ServerLevel) level();
        serverLevel.levelEvent(LevelEvent.PARTICLES_DESTROY_BLOCK, pos, Block.getId(Blocks.COBBLESTONE.defaultBlockState()));
        SoundType cobbleSoundType = Blocks.COBBLESTONE.defaultBlockState().getSoundType();
        serverLevel.playSound(null, pos, cobbleSoundType.getBreakSound(), SoundSource.BLOCKS,
                cobbleSoundType.getVolume() * 3.0F, cobbleSoundType.getPitch());

        Entity entity = EntityRegistrar.COBBLE_GOLEM_UNIT.get().spawn(serverLevel,
                (CompoundTag) null, null, pos, MobSpawnType.SPAWNER, true, false);
        if (entity instanceof CobbleGolemUnit golem) {
            golem.setOwnerName(golemOwnerName);
            golem.setSummoned(true);
            golem.applyRank(rank, PocketGolems.getAttackDamageForRank(rank), PocketGolems.getHealthForRank(rank));
            golem.setupEquipmentAndUpgradesServer();
        }
        discard();
    }

    @Override
    protected void defineSynchedData() { }
}
