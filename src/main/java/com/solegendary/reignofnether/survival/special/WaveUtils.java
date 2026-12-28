package com.solegendary.reignofnether.survival.special;

import com.solegendary.reignofnether.ReignOfNether;
import com.solegendary.reignofnether.util.MiscUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.registries.ForgeRegistries;

// small helpers shared by the special wave code
final class WaveUtils {
    private WaveUtils() { }

    // ------------------------------------------------------------------ entities

    static boolean alive(Entity e) { return e.isAlive() && !e.isRemoved(); }
    static double dist(Entity a, Entity b) { return Math.sqrt(a.distanceToSqr(b)); }
    static float healthPercent(LivingEntity e) { return e.getHealth() / Math.max(1f, e.getMaxHealth()); }

    static boolean tag(Entity e, String key) { return e.getPersistentData().getBoolean(key); }
    static void setTag(Entity e, String key) { e.getPersistentData().putBoolean(key, true); }
    static int tagInt(Entity e, String key) { return e.getPersistentData().getInt(key); }
    static void setTagInt(Entity e, String key, int value) { e.getPersistentData().putInt(key, value); }
    static String tagString(Entity e, String key) { return e.getPersistentData().getString(key); }
    static void setTagString(Entity e, String key, String value) { e.getPersistentData().putString(key, value); }

    static void equip(LivingEntity e, EquipmentSlot slot, ItemStack stack) { e.setItemSlot(slot, stack); }
    static void equip(LivingEntity e, EquipmentSlot slot, Item item) { e.setItemSlot(slot, new ItemStack(item)); }

    static void effect(LivingEntity e, MobEffect effect, int ticks, int amplifier) {
        e.addEffect(new MobEffectInstance(effect, ticks, amplifier, true, false));
    }

    static void setBase(LivingEntity e, Attribute attribute, double value) {
        AttributeInstance ai = e.getAttribute(attribute);
        if (ai != null)
            ai.setBaseValue(value);
    }

    static void addBase(LivingEntity e, Attribute attribute, double amount) {
        AttributeInstance ai = e.getAttribute(attribute);
        if (ai != null)
            ai.setBaseValue(ai.getBaseValue() + amount);
    }

    static void scaleBase(LivingEntity e, Attribute attribute, double multiplier) {
        AttributeInstance ai = e.getAttribute(attribute);
        if (ai != null)
            ai.setBaseValue(ai.getBaseValue() * multiplier);
    }

    static void addMaxHealth(LivingEntity e, double amount) {
        AttributeInstance ai = e.getAttribute(Attributes.MAX_HEALTH);
        if (ai != null) {
            ai.setBaseValue(Math.max(5, ai.getBaseValue() + amount));
            e.setHealth(e.getMaxHealth());
        }
    }

    // ------------------------------------------------------------------ items

    // black banner with a golden piglin snout
    static ItemStack snoutBanner() {
        ItemStack stack = new ItemStack(block("black_banner").getBlock().asItem());
        CompoundTag pattern = new CompoundTag();
        pattern.putString("Pattern", "pig");
        pattern.putInt("Color", 4);
        ListTag patterns = new ListTag();
        patterns.add(pattern);
        CompoundTag data = new CompoundTag();
        data.put("Patterns", patterns);
        stack.getOrCreateTag().put("BlockEntityTag", data);
        return stack;
    }

    static ItemStack unbreakable(Item item) {
        ItemStack stack = new ItemStack(item);
        stack.getOrCreateTag().putBoolean("Unbreakable", true);
        return stack;
    }

    // ------------------------------------------------------------------ world

    static boolean overworld(Level level) { return level.dimension() == Level.OVERWORLD; }

    // highest walkable block of a column
    static BlockPos ground(Level level, double x, double z) {
        int ix = (int) Math.floor(x);
        int iz = (int) Math.floor(z);
        int y = level.getChunkAt(new BlockPos(ix, 0, iz)).getHeight(Heightmap.Types.WORLD_SURFACE, ix, iz);
        // getHighestGroundBlock returns the block below the ground block
        return MiscUtil.getHighestGroundBlock(level, new BlockPos(ix, y, iz)).offset(0, 1, 0);
    }

    static boolean biomeIs(Level level, int x, int z, String rtsBiome) {
        return level.getBiome(new BlockPos(x, 70, z)).is(ResourceLocation.fromNamespaceAndPath(ReignOfNether.MOD_ID, rtsBiome));
    }

    static void snowflakes(ServerLevel level, double x, double y, double z, int count, double spread) {
        level.sendParticles(ParticleTypes.SNOWFLAKE, x, y, z, count, spread, 3, spread, 0.02);
    }

    // ------------------------------------------------------------------ blocks

    static BlockState block(String name) {
        return ForgeRegistries.BLOCKS.getValue(ResourceLocation.fromNamespaceAndPath("minecraft", name)).defaultBlockState();
    }

    static String blockName(BlockState bs) { return ForgeRegistries.BLOCKS.getKey(bs.getBlock()).getPath(); }

    // doesn't update the blocks around it
    static void setBlock(Level level, BlockPos bp, BlockState bs) { level.setBlock(bp, bs, Block.UPDATE_CLIENTS); }

    // the same shape and direction in another material
    static BlockState reskin(BlockState bs, String name) { return block(name).getBlock().withPropertiesOf(bs); }

    // joins fences up with their neighbours
    static void connect(Level level, BlockPos bp) {
        setBlock(level, bp, Block.updateFromNeighbourShapes(level.getBlockState(bp), level, bp));
    }
}
