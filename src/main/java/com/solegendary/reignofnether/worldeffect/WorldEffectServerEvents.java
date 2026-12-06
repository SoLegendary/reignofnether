package com.solegendary.reignofnether.worldeffect;

import com.solegendary.reignofnether.ability.AbilityClientboundPacket;
import com.solegendary.reignofnether.ability.heroAbilities.necromancer.BloodMoon;
import com.solegendary.reignofnether.ability.heroAbilities.witherborn.WorldOfRot;
import com.solegendary.reignofnether.alliance.AlliancesServerEvents;
import com.solegendary.reignofnether.building.BuildingPlacement;
import com.solegendary.reignofnether.building.BuildingServerEvents;
import com.solegendary.reignofnether.player.PlayerServerEvents;
import com.solegendary.reignofnether.player.RTSPlayer;
import com.solegendary.reignofnether.registrars.EntityRegistrar;
import com.solegendary.reignofnether.registrars.MobEffectRegistrar;
import com.solegendary.reignofnether.sounds.SoundAction;
import com.solegendary.reignofnether.sounds.SoundClientboundPacket;
import com.solegendary.reignofnether.unit.UnitAction;
import com.solegendary.reignofnether.unit.UnitServerEvents;
import com.solegendary.reignofnether.unit.interfaces.Unit;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

import static com.solegendary.reignofnether.player.PlayerServerEvents.sendMessageToAllPlayers;

// server side state and ticking for ability-driven effects that change the whole world (eg. Blood Moon)
public class WorldEffectServerEvents {

    private static int bloodMoonTicksLeft = 0;
    private static LivingEntity bloodMoonOwner = null;
    private static BlockPos bloodMoonTarget = null; // area to spawn enemies
    private static boolean zombieOrSkeleton = true;

    // World of Rot is tied to a player rather than a unit or location, so it carries on if its caster dies
    private static int worldOfRotTicksLeft = 0;
    private static int worldOfRotTicksExtended = 0; // total added by extensions so far, capped so the whole effect lasts at most MAX_DURATION_SECONDS
    private static String worldOfRotOwnerName = "";
    // RTS player id sent to clients to find the owner (everyone has the RTS player list, but may not have the caster loaded)
    private static int worldOfRotOwnerId = Integer.MIN_VALUE;

    public static void resetWorldEffects() {
        bloodMoonTicksLeft = 0;
        bloodMoonOwner = null;
        bloodMoonTarget = null;
        worldOfRotTicksLeft = 0;
        worldOfRotTicksExtended = 0;
        worldOfRotOwnerName = "";
        worldOfRotOwnerId = Integer.MIN_VALUE;
    }

    // statics outlive the world: clear them so the next world opened in this game starts clean
    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent evt) {
        resetWorldEffects();
    }

    public static boolean isBloodMoonActive() {
        return bloodMoonTicksLeft > 0;
    }

    public static void startBloodMoon(int tickDuration, Unit owner, BlockPos targetPos) {
        bloodMoonTicksLeft = tickDuration;
        bloodMoonOwner = (LivingEntity) owner;
        bloodMoonTarget = targetPos;
        sendMessageToAllPlayers("abilities.reignofnether.blood_moon.start", 0xFF0000, true, owner.getOwnerName());
        SoundClientboundPacket.playSoundForAllPlayers(SoundAction.RANDOM_CAVE_AMBIENCE);
    }

    public static boolean isWorldOfRotActive() {
        return worldOfRotTicksLeft > 0;
    }

    // enemies of the caster (anyone not them or their allies) suffer the effects of World of Rot
    public static boolean isEnemyOfWorldOfRot(String ownerName) {
        return isWorldOfRotActive() && !AlliancesServerEvents.isAlliedOrOwned(worldOfRotOwnerName, ownerName);
    }

    public static void startWorldOfRot(int tickDuration, Unit owner) {
        worldOfRotTicksLeft = tickDuration;
        worldOfRotTicksExtended = 0;
        worldOfRotOwnerName = owner.getOwnerName();
        RTSPlayer rtsPlayer = PlayerServerEvents.getRTSPlayer(worldOfRotOwnerName);
        worldOfRotOwnerId = rtsPlayer != null ? rtsPlayer.id : Integer.MIN_VALUE;
        sendMessageToAllPlayers("abilities.reignofnether.world_of_rot.start", 0x55FF55, true, worldOfRotOwnerName);
        applyWorldOfRotDebuffs();
        syncWorldOfRot(true);
    }

    // eg. when an enemy with the debuff dies
    public static void extendWorldOfRot(int ticks) {
        if (!isWorldOfRotActive() || ticks <= 0)
            return;
        int addedTicks = Math.min(ticks, getWorldOfRotMaxExtensionTicks() - worldOfRotTicksExtended);
        if (addedTicks <= 0)
            return;
        worldOfRotTicksExtended += addedTicks;
        worldOfRotTicksLeft += addedTicks;
        syncWorldOfRot(false);
    }

    // fresh: just cast. The client fades its tint in for that, but snaps it on if it's only joining midway.
    // pos is used as flags: x = fresh, y = the extension cap has been reached
    private static void syncWorldOfRot(boolean fresh) {
        boolean maxed = worldOfRotTicksExtended >= getWorldOfRotMaxExtensionTicks();
        AbilityClientboundPacket.doAbility(worldOfRotOwnerId, UnitAction.WORLD_OF_ROT_UPDATE, worldOfRotTicksLeft,
                new BlockPos(fresh ? 1 : 0, maxed ? 1 : 0, 0));
    }

    private static int getWorldOfRotMaxExtensionTicks() {
        return (WorldOfRot.MAX_DURATION_SECONDS - WorldOfRot.DURATION_SECONDS) * 20;
    }

    // refreshed regularly rather than applied once, so enemies who spawn or lose it later still get it
    private static void applyWorldOfRotDebuffs() {
        MobEffect debuff = MobEffectRegistrar.WORLD_OF_ROT.get();
        for (LivingEntity le : new ArrayList<>(UnitServerEvents.getAllUnits())) {
            if (!(le instanceof Unit unit) || !isEnemyOfWorldOfRot(unit.getOwnerName()))
                continue;
            le.addEffect(new MobEffectInstance(debuff, 30, 0, true, false));
        }
    }

    private static void endWorldOfRot() {
        MobEffect debuff = MobEffectRegistrar.WORLD_OF_ROT.get();
        for (LivingEntity le : new ArrayList<>(UnitServerEvents.getAllUnits()))
            if (le.hasEffect(debuff))
                le.removeEffect(debuff);

        worldOfRotTicksLeft = 0; // synced before the owner is forgotten
        syncWorldOfRot(false);
        worldOfRotOwnerName = "";
        worldOfRotOwnerId = Integer.MIN_VALUE;
        sendMessageToAllPlayers("abilities.reignofnether.world_of_rot.end", 0xFFFFFF, true);
    }

    // spawns one neutral undead unit (zombie or skeleton at random) in each base owned by bloodMoonTarget
    private static void doRandomBloodMoonSpawn(Level level) {
        if (level.isClientSide() || bloodMoonTarget == null) {
            return;
        }
        Random random = new Random();

        List<BuildingPlacement> list = new ArrayList<>();
        for (BuildingPlacement buildingPlacement : BuildingServerEvents.getBuildings()) {
            if (buildingPlacement.centrePos.distSqr(bloodMoonTarget) < (BloodMoon.RADIUS * BloodMoon.RADIUS) && !buildingPlacement.getBuilding().invulnerable) {
                list.add(buildingPlacement);
            }
        }
        ArrayList<BuildingPlacement> enemyBuildings = new ArrayList<>(list);
        Collections.shuffle(enemyBuildings);

        for (BuildingPlacement building : enemyBuildings) {
            int x = building.centrePos.getX() + random.nextInt(-10, 10);
            int z = building.centrePos.getZ() + random.nextInt(-10, 10);

            BlockPos bp = building.getClosestGroundPos(new BlockPos(x, building.minCorner.getY(), z), 3);

            EntityType<? extends Mob> mobType = zombieOrSkeleton ? EntityRegistrar.ZOMBIE_UNIT.get() : EntityRegistrar.SKELETON_UNIT.get();
            List<Entity> spawnedMobs = UnitServerEvents.spawnMobs(mobType, (ServerLevel) level, bp, 1, BloodMoon.ENEMY_NAME);
            if (!spawnedMobs.isEmpty())
                break;
        }
        zombieOrSkeleton = !zombieOrSkeleton;
    }

    @SubscribeEvent
    public static void onWorldTick(TickEvent.LevelTickEvent evt) {
        if (evt.phase != TickEvent.Phase.END || evt.level.isClientSide() || evt.level.dimension() != Level.OVERWORLD)
            return;

        if (bloodMoonTicksLeft > 0 && bloodMoonOwner != null) {
            bloodMoonTicksLeft -= 1;
            if (bloodMoonTicksLeft <= 0) {
                sendMessageToAllPlayers("abilities.reignofnether.blood_moon.end", 0xFFFFFF, true);
            } else if (bloodMoonTicksLeft % BloodMoon.SPAWN_INTERVAL_TICKS == 0) {
                doRandomBloodMoonSpawn(evt.level);
            }
            if (bloodMoonTicksLeft % 20 == 0) {
                AbilityClientboundPacket.doAbility(bloodMoonOwner.getId(), UnitAction.BLOOD_MOON, bloodMoonTicksLeft, bloodMoonTarget);
            }
        }

        if (worldOfRotTicksLeft > 0) {
            worldOfRotTicksLeft -= 1;
            if (worldOfRotTicksLeft <= 0) {
                endWorldOfRot();
            } else if (worldOfRotTicksLeft % 20 == 0) {
                applyWorldOfRotDebuffs();
                syncWorldOfRot(false); // also brings anyone who has just (re)joined up to date
            }
        }
    }
}
