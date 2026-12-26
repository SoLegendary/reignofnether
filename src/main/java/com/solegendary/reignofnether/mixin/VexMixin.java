package com.solegendary.reignofnether.mixin;

import com.solegendary.reignofnether.unit.units.villagers.EvokerUnit;
import com.solegendary.reignofnether.util.MiscUtil;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Vex;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Random;

// make vexes follow their parent evoker while they have no valid target, and find their own targets within range of
// the evoker if the evoker has none
@Mixin(Vex.class)
public abstract class VexMixin extends Mob {

    @Unique private static final Random reignofnether$random = new Random();

    @Shadow public abstract Mob getOwner();

    protected VexMixin(EntityType<? extends Mob> pEntityType, Level pLevel) {
        super(pEntityType, pLevel);
    }

    @Inject(
            method = "tick",
            at = @At("HEAD")
    )
    public void tick(CallbackInfo ci) {
        if (tickCount % 10 != 0 || !(this.getOwner() instanceof EvokerUnit eu))
            return;

        int range = eu.getVexTargetRange();
        LivingEntity target = this.getTarget();

        if (level() instanceof ServerLevel serverLevel) {
            if (target != null && (!target.isAlive() || eu.distanceTo(target) > range)) {
                this.setTarget(null);
                target = null;
            }
            boolean evokerHasTarget = eu.getTarget() != null && eu.distanceTo(eu.getTarget()) <= range;
            if (target == null && !evokerHasTarget) {
                target = MiscUtil.findClosestAttackableEntity(eu, range, serverLevel);
                if (target != null)
                    this.setTarget(target);
            }
        }

        if (target == null && (eu.getTarget() == null || eu.distanceTo(eu.getTarget()) > range)) {
            double x = eu.getX() + reignofnether$random.nextFloat(-3f, 3f);
            double y = eu.getY() + reignofnether$random.nextFloat(4.5f,7f);
            double z = eu.getZ() + reignofnether$random.nextFloat(-3f, 3f);
            this.moveControl.setWantedPosition(x, y, z, 0.5f);
        }
    }
}
