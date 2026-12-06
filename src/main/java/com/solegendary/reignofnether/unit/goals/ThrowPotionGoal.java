package com.solegendary.reignofnether.unit.goals;

import com.solegendary.reignofnether.ability.Ability;
import com.solegendary.reignofnether.ability.abilities.ThrowWaterPotion;
import com.solegendary.reignofnether.unit.units.villagers.WitchUnit;
import com.solegendary.reignofnether.util.MyMath;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Comparator;

// used for manually targeted potions, and autocasting water potions at fire blocks
// all other autocasting is handled by WitchUnit as an AttackerUnit (the potion is its attack)
public class ThrowPotionGoal extends MoveToTargetBlockGoal {

    private Potion potion = null;
    private LivingEntity targetEntity = null;

    public ThrowPotionGoal(Mob mob) {
        super(mob, false, 0);
    }

    public void setPotion(Potion potion) {
        this.potion = potion;
    }

    // set the target to throw a potion - the witch will move towards this location until we're within range
    // then throw a potion at it
    // if we set an entity target, on every tick we will follow that target
    // if we set a BlockPos as the target, remove any entity target
    public void setTarget(LivingEntity entity) {
        this.targetEntity = entity;
    }
    public void setTarget(BlockPos bpTarget) {
        this.setMoveTarget(bpTarget);
        this.setTarget((LivingEntity) null);
    }

    @Override
    public void tick() {
        if (this.targetEntity != null)
            this.setMoveTarget(this.targetEntity.getOnPos());

        WitchUnit witch = (WitchUnit) this.mob;
        if (moveTarget != null) {
            if (MyMath.distance(
                this.mob.getX(), this.mob.getZ(),
                moveTarget.getX(), moveTarget.getZ()) <= witch.getPotionThrowRange()) {

                this.mob.getLookControl().setLookAt(moveTarget.getX(), moveTarget.getY(), moveTarget.getZ());
                if (moveTarget != null) {
                    witch.throwPotion(new Vec3(moveTarget.getX(), moveTarget.getY(), moveTarget.getZ()), this.potion);

                    if (!this.mob.level().isClientSide())
                        witch.setPotionCooldowns();
                }
                this.stop();
            }
        }

        // autocast water potions at fire blocks while idle or attack moving, as fire blocks can't be attack targets
        if (this.targetEntity == null && moveTarget == null && !mob.level().isClientSide() &&
                witch.tickCount % 20 == 0 && !witch.hasLivingTarget() &&
                (witch.isIdle() || witch.getAttackMoveTarget() != null)) {

            for (Ability potionAbility : witch.getAbilities().get()) {
                if (potionAbility instanceof ThrowWaterPotion throwWaterPotion &&
                        potionAbility.isAutocasting(witch) && potionAbility.isOffCooldown(witch)) {
                    BlockPos fireBp = findNearbyFireBlock();
                    if (fireBp != null) {
                        setPotion(throwWaterPotion.potion);
                        setTarget(fireBp);
                    }
                    break;
                }
            }
        }
    }

    @Nullable
    private BlockPos findNearbyFireBlock() {
        ArrayList<BlockPos> bps = new ArrayList<>();
        for (int x = -10; x < 10; x++)
            for (int y = -4; y < 4; y++)
                for (int z = -10; z < 10; z++) {
                    BlockPos bp = mob.blockPosition().offset(x, y, z);
                    if (mob.level().getBlockState(bp).getBlock() == Blocks.FIRE)
                        bps.add(bp);
                }
        bps.sort(Comparator.comparing(bp -> bp.distSqr(this.mob.blockPosition())));
        if (!bps.isEmpty())
            return bps.get(0);
        else
            return null;
    }

    @Override
    public void stop() {
        this.stopMoving();
        this.setTarget((LivingEntity) null);
        this.setPotion(null);
    }
}
