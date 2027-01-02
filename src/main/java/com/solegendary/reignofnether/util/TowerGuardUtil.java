package com.solegendary.reignofnether.util;

import com.solegendary.reignofnether.ability.Ability;
import com.solegendary.reignofnether.building.BuildingPlacement;
import com.solegendary.reignofnether.building.BuildingUtils;
import com.solegendary.reignofnether.registrars.MobEffectRegistrar;
import com.solegendary.reignofnether.unit.UnitAction;
import com.solegendary.reignofnether.unit.interfaces.Unit;
import net.minecraft.core.BlockPos;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;

// The unit side of tower guards (see GuardedTower for the tower side). A guard is a unit spawned by a tower and bound to it:
// - Unit.getTowerGuardHome() is the origin pos of their tower (BlockPos.ZERO if the unit isn't a guard)
// - they gain DUTY_BOUND while garrisoned in it and DERELICTION_OF_DUTY while outside of it
// - they die if their tower no longer exists
public class TowerGuardUtil {

    private static final int STATUS_EFFECT_TICKS = 15; // refreshed every 10 ticks by tick()
    private static final int LOAD_GRACE_TICKS = 100; // buildings may not be loaded yet right after a world load

    @Nullable
    public static BuildingPlacement getHomeBuilding(Unit unit) {
        BlockPos home = unit.getTowerGuardHome();
        if (home.equals(BlockPos.ZERO))
            return null;
        for (BuildingPlacement placement : BuildingUtils.getBuildingsList(((Entity) unit).level().isClientSide()))
            if (placement.originPos.equals(home))
                return placement;
        return null;
    }

    // guards outside of their tower can't attack or use abilities
    public static boolean isDerelict(Unit unit) {
        return ((LivingEntity) unit).hasEffect(MobEffectRegistrar.DERELICTION_OF_DUTY.get());
    }

    // abilities can't be used while derelict, except for returning to the tower
    public static boolean isAbilityBlocked(Unit unit, Ability ability) {
        return ability.action != UnitAction.RETURN_TO_POST && isDerelict(unit);
    }

    // serverside only, called every 10 ticks from Unit.tick()
    public static void tick(Unit unit) {
        Mob mob = (Mob) unit;
        if (!unit.isTowerGuard() || !mob.isAlive())
            return;

        BuildingPlacement home = getHomeBuilding(unit);
        if (home == null) {
            if (mob.tickCount > LOAD_GRACE_TICKS)
                mob.kill();
            return;
        }
        if (!unit.getOwnerName().equals(home.ownerName))
            unit.setOwnerName(home.ownerName);

        boolean garrisoned = unit.isGarrisoned();
        mob.removeEffect((garrisoned ? MobEffectRegistrar.DERELICTION_OF_DUTY : MobEffectRegistrar.DUTY_BOUND).get());
        mob.addEffect(new MobEffectInstance(
                (garrisoned ? MobEffectRegistrar.DUTY_BOUND : MobEffectRegistrar.DERELICTION_OF_DUTY).get(),
                STATUS_EFFECT_TICKS, 0, true, false
        ));
    }

    public static void equipHelmet(Unit unit, Item helmet) {
        Mob mob = (Mob) unit;
        if (!unit.isTowerGuard() || mob.getItemBySlot(EquipmentSlot.HEAD).is(helmet))
            return;
        ItemStack stack = new ItemStack(helmet);
        stack.getOrCreateTag().putBoolean("Unbreakable", true);
        mob.setItemSlot(EquipmentSlot.HEAD, stack);
        mob.setDropChance(EquipmentSlot.HEAD, 0);
    }
}
