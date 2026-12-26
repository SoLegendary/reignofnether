package com.solegendary.reignofnether.items;

import com.google.common.collect.ImmutableMap;
import com.mojang.datafixers.util.Pair;
import com.solegendary.reignofnether.ReignOfNether;
import com.solegendary.reignofnether.blocks.RangeIndicator;
import com.solegendary.reignofnether.building.BuildingPlacement;
import com.solegendary.reignofnether.faction.Faction;
import com.solegendary.reignofnether.hud.buttons.UnitItemInventoryButton;
import com.solegendary.reignofnether.keybinds.Keybinding;
import com.solegendary.reignofnether.unit.interfaces.Unit;
import net.minecraft.ChatFormatting;
import net.minecraft.ResourceLocationException;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.enchantment.Enchantment;
import org.openjdk.nashorn.internal.ir.annotations.Immutable;

import java.util.*;
import java.util.function.BiPredicate;
import java.util.function.Predicate;

// items that can be held and used by RTS units, especially heroes
// they are still registered as actual Minecraft items
// being a vanilla MC item or a RoN custom item does not determine whether you are a UnitItem, eg.
//    - vanilla golden apple ✔
//    - vanilla dirt block ❌
//    - vanilla fire aspect trident ✔
//    - RoN mana potion ✔
//    - Ron RTS Start Block ❌

// construct via UnitItemBuilder, eg. UnitItemBuilder.of(Items.IRON_SWORD).sellValue(25).build()

public abstract class UnitItem implements RangeIndicator {

    public static final boolean ENABLED = true;

    public static final String RON$COOLDOWN_KEY = "reignofnether:CooldownEndTick";

    protected final Item item;
    public final int defaultStackCount;
    public final String descId;
    public ResourceLocation iconRl;
    public final UnitItemType type;
    public Rarity rarity;
    public final int sellValue;
    public final int buyCost;
    public final LocalizedText desc;
    protected final List<LocalizedText> pointDescs;
    public final Keybinding hotkey;
    public boolean enableTooltip;
    protected final List<Pair<Enchantment, Integer>> enchantments;
    public final HashMap<Attribute, AttributeModifier> attributes;
    public BiPredicate<Unit, BlockPos> onUseGround;
    public BiPredicate<Unit, LivingEntity> onUseEntity;
    public BiPredicate<Unit, BuildingPlacement> onUseBuilding;
    public Predicate<Unit> onUse;
    public boolean toggleActiveOnUse;
    public final boolean consumeOnUse;
    public int manaCost;
    public int cooldownTicksMax;
    public boolean sharedCooldown;
    public int channelTicks;
    public float range;
    public float radius;
    public boolean showRangeCircle;
    public boolean showRangeLine;
    public boolean showRadiusCircle;
    public boolean showRadiusAtCursor;
    public boolean suppressDefaultError;
    public boolean doCastAnimation;
    public boolean resetBehaviours;
    public boolean forceAutocast;
    public boolean canRandomDrop;
    public boolean randomDropRequiresFogOfWar;
    public boolean nonHeroUseable;
    public int maxStackSize; // only affects units; players can stack any items

    // default values only, can be overwritten with calls to .buyCost() and .sellValue()
    public static final Map<Rarity, Integer> RARITY_VALUES = ImmutableMap.of(
            Rarity.COMMON, 300,
            Rarity.UNCOMMON, 400,
            Rarity.RARE, 500,
            Rarity.EPIC, 600,
            UnitItemRarity.LEGENDARY, 750,
            UnitItemRarity.MYTHIC, 1000
    );

    private Set<BlockPos> highlightBps = new HashSet<>();

    @Override public Set<BlockPos> getHighlightBps() { return highlightBps; }
    @Override public void setHighlightBps(Set<BlockPos> bps) { highlightBps = bps; }

    protected UnitItem(UnitItemBuilder builder) {
        this.item = builder.item;
        this.defaultStackCount = builder.defaultStackCount;
        if (builder.descId == null || builder.descId.isBlank()) {
            throw new IllegalArgumentException("UnitItemBuilder descId is null or blank!");
        }
        this.descId = builder.descId;
        if (builder.iconRl == null) {
            try {
                this.iconRl = ResourceLocation.fromNamespaceAndPath(ReignOfNether.MOD_ID, "textures/item/" + descId + ".png");
            } catch (ResourceLocationException exception) {
                this.iconRl = null;
            }
        } else {
            this.iconRl = builder.iconRl;
        }
        this.type = builder.type;
        this.sellValue = builder.sellValue;
        this.buyCost = builder.buyCost;
        this.rarity = builder.rarity;
        this.desc = builder.desc != null
                ? builder.desc
                : new LocalizedText("item.reignofnether." + descId + ".desc");
        this.hotkey = builder.hotkey;
        this.enchantments = List.copyOf(builder.enchantments);
        this.pointDescs = List.copyOf(builder.pointDescs);
        this.enableTooltip = builder.enableTooltip;
        this.attributes = builder.attributes;
        this.onUseGround = builder.onUseGround;
        this.onUseEntity = builder.onUseEntity;
        this.onUseBuilding = builder.onUseBuilding;
        this.onUse = builder.onUse;
        this.toggleActiveOnUse = builder.toggleActiveOnUse;
        this.consumeOnUse = type == UnitItemType.CONSUMABLE || builder.consumeOnUse;
        this.manaCost = builder.manaCost;
        this.cooldownTicksMax = builder.cooldownTicksMax;
        this.sharedCooldown = builder.sharedCooldown;
        this.channelTicks = builder.channelTicks;
        this.range = builder.range;
        this.radius = builder.radius;
        this.showRangeCircle = builder.showRangeCircle;
        this.showRangeLine = builder.showRangeLine;
        this.showRadiusCircle = builder.showRadiusCircle;
        this.showRadiusAtCursor = builder.showRadiusAtCursor;
        this.suppressDefaultError = builder.suppressDefaultError;
        this.doCastAnimation = builder.doCastAnimation;
        this.resetBehaviours = builder.resetBehaviours;
        this.forceAutocast = builder.forceAutocast;
        this.canRandomDrop = builder.canRandomDrop;
        this.randomDropRequiresFogOfWar = builder.randomDropRequiresFogOfWar;
        this.maxStackSize = builder.maxStackSize;
        this.nonHeroUseable = builder.nonHeroUseable;
    }

    public Item getItem() {
        return item;
    }

    public ItemStack getNewItemStack() {
        ItemStack itemStack = new ItemStack(item);
        for (Pair<Enchantment, Integer> pair : enchantments) {
            itemStack.enchant(pair.getFirst(), pair.getSecond());
        }
        itemStack.getOrCreateTag().putUUID("uuid", UUID.randomUUID());
        itemStack.setCount(defaultStackCount);
        return itemStack;
    }

    public UnitItemInventoryButton getInventoryButton(int index, ItemStack itemStack, Unit unit, Keybinding hotkey) {
        return new UnitItemInventoryButton(index, this, itemStack, unit, hotkey);
    }

    public Component getName() {
        return new ItemStack(item).getHoverName();
    }

    public String getDescription() {
        return desc.resolve();
    }

    /** One string per bullet in the tooltip's passive stat list. */
    public List<String> getPointDescriptions() {
        if (!pointDescs.isEmpty()) {
            List<String> lines = new ArrayList<>();
            for (LocalizedText text : pointDescs) {
                String line = text.resolve();
                if (!line.isBlank())
                    lines.add(line);
            }
            return lines;
        }
        return autoDiscoverPointDescs();
    }

    private List<String> autoDiscoverPointDescs() {
        List<String> lines = new ArrayList<>();
        for (int i = 1; i <= 20; i++) {
            String key = "item.reignofnether." + descId + ".point" + i;
            String resolved = Component.translatable(key).getString();
            if (resolved.equals(key))
                break;
            lines.add(resolved);
        }
        return lines;
    }

    // tooltip rendered when mousing over a ground item entity
    public List<FormattedCharSequence> getEntityTooltip(ItemStack itemStack) {
        return List.of();
    }
}