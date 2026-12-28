package com.solegendary.reignofnether.hud.panels;

import com.solegendary.reignofnether.hud.playerdisplay.PlayerDisplayClientEvents;
import com.solegendary.reignofnether.ReignOfNether;
import com.solegendary.reignofnether.ability.HeroAbility;
import com.solegendary.reignofnether.building.BuildingPlaceButton;
import com.solegendary.reignofnether.building.production.StartProductionButton;
import com.solegendary.reignofnether.commands.rtsapi.RonIds;
import com.solegendary.reignofnether.restrictions.RestrictionsClient;
import com.solegendary.reignofnether.hud.buttons.AbilityButton;
import com.solegendary.reignofnether.hud.buttons.AbstractUnitItemButton;
import com.solegendary.reignofnether.hud.buttons.Button;
import com.solegendary.reignofnether.keybinds.Keybindings;
import com.solegendary.reignofnether.resources.ResourceCost;
import com.solegendary.reignofnether.resources.Resources;
import com.solegendary.reignofnether.resources.ResourcesClientEvents;
import com.solegendary.reignofnether.ui.Text;
import com.solegendary.reignofnether.ui.Icon;
import com.solegendary.reignofnether.ui.Theme;
import com.solegendary.reignofnether.ui.Theme.CellState;
import com.solegendary.reignofnether.ui.Tooltip;
import com.solegendary.reignofnether.unit.interfaces.HeroUnit;
import com.solegendary.reignofnether.util.MiscUtil;
import com.solegendary.reignofnether.util.MyRenderer;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.resources.ResourceLocation;

import javax.annotation.Nullable;

/**
 * Draws a legacy {@link Button} as a cell of the new HUD: state colours, cost chip, cooldown, hotkey chip
 * and rank pips. The Button stays the data model (action, hotkey, tooltip); only the drawing lives here.
 */
public final class ButtonCell {

    private ButtonCell() { }

    public static final ResourceLocation ICON_FOOD = rl("textures/icons/items/wheat.png");
    public static final ResourceLocation ICON_WOOD = rl("textures/icons/items/wood.png");
    public static final ResourceLocation ICON_ORE = rl("textures/icons/items/iron_ore.png");
    public static final ResourceLocation ICON_EMERALD = rl("textures/icons/items/emerald.png");
    public static final ResourceLocation ICON_MANA = rl("textures/icons/items/lapis.png");
    public static final ResourceLocation ICON_CLOCK = rl("textures/icons/items/clock.png");
    private static final ResourceLocation BARRIER = ResourceLocation.withDefaultNamespace("textures/item/barrier.png");

    private static ResourceLocation rl(String path) {
        return ResourceLocation.fromNamespaceAndPath(ReignOfNether.MOD_ID, path);
    }

    /** What the player is missing to afford something: resource icon, amount and full cost, or null if affordable. */
    public record Shortfall(ResourceLocation icon, int amount, int cost) { }

    @Nullable
    public static Shortfall shortfall(@Nullable ResourceCost cost) {
        Resources own = ResourcesClientEvents.getOwnResources();
        if (cost == null || own == null)
            return null;
        if (own.food < cost.food) return new Shortfall(ICON_FOOD, cost.food - own.food, cost.food);
        if (own.wood < cost.wood) return new Shortfall(ICON_WOOD, cost.wood - own.wood, cost.wood);
        if (own.ore < cost.ore) return new Shortfall(ICON_ORE, cost.ore - own.ore, cost.ore);
        if (own.emerald < cost.emerald) return new Shortfall(ICON_EMERALD, cost.emerald - own.emerald, cost.emerald);
        return null;
    }

    public static CellState stateOf(Button b) {
        if (!b.isEnabled.get())
            return CellState.LOCKED;
        if (b instanceof AbilityButton ab && ab.getCooldownTicks() > 0)
            return CellState.COOLDOWN;
        if (b.cost != null && shortfall(b.cost.get()) != null)
            return CellState.POOR;
        if (b instanceof AbilityButton ab && ab.ability instanceof HeroAbility ha && ab.getUnit() instanceof HeroUnit hero
                && ha.getManaCost(hero) > 0 && hero.getMana() < ha.getManaCost(hero))
            return CellState.POOR;
        if (b.isSelected.get())
            return CellState.ACTIVE;
        return CellState.READY;
    }

    public static void render(GuiGraphics g, Button b, int x, int y, int size, @Nullable String key, boolean hovered) {
        b.refresh();
        CellState state = stateOf(b);
        Theme.cell(g, x, y, size, size, state, hovered);
        // pressed in for a moment after a click or its hotkey: light from below, a darker face, the icon 1 lower
        boolean pressed = System.currentTimeMillis() - b.pressedMs < 120;
        if (pressed) {
            g.fill(x, y, x + size, y + size, 0x26000000);
            g.fill(x, y, x + size, y + 1, 0x80000000);
            g.fill(x, y, x + 1, y + size, 0x80000000);
            g.fill(x, y + size - 1, x + size, y + size, 0x26FFFFFF);
            g.fill(x + size - 1, y, x + size, y + size, 0x26FFFFFF);
        }

        // the map art is wide with empty rows above and below, so it needs more room to match the others
        boolean map = b == PlayerDisplayClientEvents.diplomacyButton || b == PlayerDisplayClientEvents.observerButton;
        boolean full = isFullArt(b);
        // menu icons (textures/gui/icons) fill their texture, so they get the same 3 unit margin as the minimap's own tools
        boolean menuIcon = b.iconResource != null && b.iconResource.getPath().startsWith("textures/gui/icons/");
        int icon = full ? size : menuIcon ? size - 6 : Math.max(8, Math.round(size * (map ? 0.7f : b instanceof AbstractUnitItemButton ? 0.64f
                : b instanceof AbilityButton ? 0.72f : 0.56f)));
        int ix = x + (size - icon) / 2;
        int iy = y + (size - icon) / 2 + (pressed && !full ? 1 : 0);
        drawIcon(g, b, ix, iy, icon);
        if (full) { // the art covers the cell, so its hover, selection and press go on top
            if (hovered && state != CellState.LOCKED)
                g.fill(x, y, x + size, y + size, Theme.HOVER);
            if (state == CellState.ACTIVE)
                Theme.ring(g, x, y, size, size, 1, Theme.ORANGE);
            if (pressed)
                g.fill(x, y, x + size, y + size, 0x40000000);
        }

        if (state == CellState.LOCKED) {
            g.fill(x, y, x + size, y + size, 0x99000000);
            Theme.lock(g, x + (size - 9) / 2, y + (size - 9) / 2, 9, Theme.DESC);
        } else if (state == CellState.POOR) {
            g.fill(x, y, x + size, y + size, 0x55251619);
        }
        if (isRestricted(b)) {
            g.fill(x, y, x + size, y + size, 0x99000000);
            MyRenderer.renderIcon(g, BARRIER, ix, iy, icon);
        }

        if (state == CellState.COOLDOWN && b instanceof AbilityButton ab) {
            float max = ab.ability.cooldownMax;
            float left = ab.getCooldownTicks();
            int shade = Math.round(size * Math.min(1f, left / Math.max(1f, max)));
            g.fill(x, y, x + size, y + shade, 0xD1080710);
            g.fill(x, y + shade, x + size, y + size, 0x1F080710);
            String secs = String.valueOf((int) Math.ceil(left / 20f));
            Text.bigCentered(g, secs, x + size / 2, y + (size - 9) / 2, Theme.GOLD, Text.px(20));
        } else if (b.greyPercent > 0 && !(b instanceof AbilityButton)) {
            // production progress and similar: the cleared part grows from the top
            int clear = Math.round(b.greyPercent * size);
            g.fill(x, y + clear, x + size, y + size, 0x99000000);
        }

        if (b.isFlashing.get())
            g.fill(x, y, x + size, y + size, (int) (0x60 * MiscUtil.getOscillatingFloat(0, 1)) << 24 | 0xFFFFFF);

        boolean passive = b instanceof AbilityButton ab && ab.isPassive;
        if (key != null && size >= 18 && !passive)
            Theme.keyCap(g, key, x + 1, y + 1, state == CellState.ACTIVE ? Theme.GOLD
                    : state == CellState.EMPTY ? Theme.FAINT : Theme.MUTED);
        drawKind(g, b, x, y, size, passive, state);

        drawManaChip(g, b, x, y, size, state);
        if (b.cost != null && Keybindings.altMod.isDown())
            drawCostChips(g, b.cost.get(), x, y, size);
        drawCharges(g, b, x, y, size);
        drawRankPips(g, b, x, y, size);

        if (b.bottomLeftText != null) {
            String t = b.bottomLeftText.get();
            if (t != null && !t.isEmpty())
                Text.smallShadowed(g, t, x + 2, y + size - 9, b.bottomLeftTextColor | 0xFF000000);
        }
    }

    // denied by the map with /rtsapi restrict: the server refuses it, so show that up front
    private static boolean isRestricted(Button b) {
        if (b instanceof StartProductionButton sp)
            return RestrictionsClient.isDenied(RonIds.of(sp.production));
        return b instanceof BuildingPlaceButton bp && RestrictionsClient.isDenied(RonIds.of(bp.building));
    }

    // hero spells and the icons/abilities art were drawn to fill the whole button, edge to edge
    private static boolean isFullArt(Button b) {
        return b.heroAbilityIcon || b instanceof AbilityButton ab && ab.ability instanceof HeroAbility
                || b.iconResource != null && b.iconResource.getPath().startsWith("textures/icons/abilities/");
    }

    public static void renderEmpty(GuiGraphics g, int x, int y, int size, @Nullable String key) {
        Theme.cell(g, x, y, size, size, CellState.EMPTY, false);
        if (key != null && size >= 18)
            Theme.keyCap(g, key, x + 1, y + 1, Theme.FAINT);
    }

    public static void drawIcon(GuiGraphics g, Button b, int x, int y, int size) {
        if (!b.playerNameForHeadIcon.isBlank()) {
            MyRenderer.renderPlayerHead(g, b.playerNameForHeadIcon, x, y, size, b.bgIconResource);
            return;
        }
        if (b.bgIconResource != null)
            MyRenderer.renderIcon(g, b.bgIconResource, x, y, size);
        if (b.iconResource != null && b.iconResource.getPath().startsWith("textures/gui/icons/")) {
            // tinted like the rest of the HUD's text
            Icon.drawTexture(g, b.iconResource, x, y, size, Theme.BODY);
        } else if (b.iconResource != null)
            MyRenderer.renderIcon(g, b.iconResource, x, y, size);
        if (b.iconItem != null)
            MyRenderer.renderItem(g, b.iconItem, x - 1, y - 1, size / 16f);
    }

    /** Always shown, unlike a resource cost: that can have several types, so it needs Alt held or the tooltip. */
    private static void drawManaChip(GuiGraphics g, Button b, int x, int y, int size, CellState state) {
        if (state == CellState.COOLDOWN || size < 24 || !(b instanceof AbilityButton ab) || !(ab.ability instanceof HeroAbility ha))
            return;
        int cost = ab.getUnit() instanceof HeroUnit hero ? ha.getManaCost(hero) : ha.getManaCost();
        if (cost <= 0)
            return;
        int colour = state == CellState.POOR ? Theme.ERROR : Theme.MANA_TEXT;
        drawChip(g, ICON_MANA, cost, colour, x + size - 1, y + size - 8);
    }

    /** Every resource of a cost, stacked up from the bottom right corner; red where the player is short. */
    private static void drawCostChips(GuiGraphics g, @Nullable ResourceCost cost, int x, int y, int size) {
        if (cost == null)
            return;
        Resources own = ResourcesClientEvents.getOwnResources();
        int[] values = { cost.emerald, cost.ore, cost.wood, cost.food };
        int[] held = own == null ? new int[4] : new int[] { own.emerald, own.ore, own.wood, own.food };
        ResourceLocation[] icons = { ICON_EMERALD, ICON_ORE, ICON_WOOD, ICON_FOOD };
        int cy = y + size - 8;
        for (int i = 0; i < values.length; i++) {
            if (values[i] <= 0)
                continue;
            drawChip(g, icons[i], values[i], own != null && held[i] < values[i] ? Theme.ERROR : Theme.BODY, x + size - 1, cy);
            cy -= 7;
        }
    }

    private static void drawChip(GuiGraphics g, ResourceLocation icon, int amount, int colour, int right, int cy) {
        String text = compact(amount);
        int cx = right - Text.smallWidth(text) - 8;
        g.fill(cx, cy, right, cy + 7, 0xCC0B0A0F);
        MyRenderer.renderIcon(g, icon, cx + 1, cy + 1, 5);
        Text.small(g, text, cx + 7, cy - 1, colour);
    }

    /**
     * Active abilities: a 1-unit orange frame, solid in the top-left corner and fading out towards the bottom
     * right, in 2-unit steps so it stays sharp. While armed (picked and waiting for a target, or toggled on)
     * the whole frame blinks gold.
     */
    private static void abilityFrame(GuiGraphics g, int x, int y, int size, boolean armed) {
        if (armed) {
            boolean on = (System.currentTimeMillis() / 400) % 2 == 0;
            Theme.ring(g, x, y, size, size, 1, on ? Theme.GOLD : Theme.withAlpha(Theme.ORANGE, 0.35f));
            return;
        }
        float span = size * 2 * 0.8f; // fully faded 80% of the way to the opposite corner
        for (int i = 0; i < size; i += 2) {
            int len = Math.min(2, size - i);
            int top = Theme.withAlpha(Theme.ORANGE, Math.max(0, 1 - i / span));
            int side = Theme.withAlpha(Theme.ORANGE, Math.max(0, 1 - (i + size) / span));
            g.fill(x + i, y, x + i + len, y + 1, top);                   // top edge
            g.fill(x, y + i, x + 1, y + i + len, top);                   // left edge
            g.fill(x + i, y + size - 1, x + i + len, y + size, side);    // bottom edge
            g.fill(x + size - 1, y + i, x + size, y + i + len, side);    // right edge
        }
    }

    public static boolean canAutocast(Button b) {
        return b instanceof AbilityButton ab && ab.ability != null && ab.ability.autocastEnableAction != null && b.onRightClick != null;
    }

    /**
     * What kind of button it is, at a glance: corner ticks for autocast (gold and pulsing while on),
     * a dim flat ring for passives (no key: there is nothing to press), an up arrow for research.
     */
    private static void drawKind(GuiGraphics g, Button b, int x, int y, int size, boolean passive, CellState state) {
        if (b instanceof AbilityButton ab && ab.ability != null && !passive && state != CellState.LOCKED)
            abilityFrame(g, x, y, size, state == CellState.ACTIVE);
        if (b instanceof AbilityButton ab && ab.ability != null && ab.ability.autocastEnableAction != null) {
            boolean on = ab.isAutocasting();
            int c = on ? Theme.GOLD : Theme.MUTED;
            if (on)
                Theme.ring(g, x, y, size, size, 1, (int) (0x80 + 0x7F * MiscUtil.getOscillatingFloat(0, 1)) << 24 | (Theme.GOLD & 0xFFFFFF));
            int t = 4, r = x + size - 1, btm = y + size - 1;
            g.fill(x, y, x + t, y + 1, c); g.fill(x, y, x + 1, y + t, c);
            g.fill(r - t + 1, y, r + 1, y + 1, c); g.fill(r, y, r + 1, y + t, c);
            g.fill(x, btm, x + t, btm + 1, c); g.fill(x, btm - t + 1, x + 1, btm + 1, c);
            g.fill(r - t + 1, btm, r + 1, btm + 1, c); g.fill(r, btm - t + 1, r + 1, btm + 1, c);
        } else if (passive) {
            Theme.ring(g, x + 1, y + 1, size - 2, size - 2, 1, Theme.FAINT);
        }
        if (b instanceof StartProductionButton sp && sp.production.getClass().getPackageName().contains(".research")) {
            // a small up arrow in the top right corner
            int ax = x + size - 7, ay = y + 2;
            g.fill(ax + 2, ay, ax + 3, ay + 1, Theme.BUFF);
            g.fill(ax + 1, ay + 1, ax + 4, ay + 2, Theme.BUFF);
            g.fill(ax, ay + 2, ax + 5, ay + 3, Theme.BUFF);
            g.fill(ax + 2, ay + 3, ax + 3, ay + 5, Theme.BUFF);
        }
    }

    private static void drawCharges(GuiGraphics g, Button b, int x, int y, int size) {
        if (!(b instanceof AbilityButton ab))
            return;
        int charges = ab.getCharges();
        if (charges < 0)
            return;
        int colour = charges >= ab.ability.maxCharges ? Theme.OK : charges <= 0 ? Theme.ERROR : charges == 1 ? Theme.YELLOW : Theme.TEXT;
        String s = String.valueOf(charges);
        Text.smallShadowed(g, s, x + size - Text.smallWidth(s) - 2, y, colour);
    }

    private static void drawRankPips(GuiGraphics g, Button b, int x, int y, int size) {
        if (!(b instanceof AbilityButton ab) || !(ab.ability instanceof HeroAbility ha) || !(ab.getUnit() instanceof HeroUnit hero))
            return;
        int rank = ha.getRank(hero);
        for (int i = 0; i < ha.maxRank; i++) {
            int px = x + 2 + i * 4;
            g.fill(px, y + size - 4, px + 3, y + size - 1, i < rank ? Theme.ORANGE : Theme.FAINT);
        }
    }

    public static String compact(int amount) {
        return amount >= 1000 ? (amount / 100) / 10f + "k" : String.valueOf(amount);
    }

    /** Tooltip for a command card cell: the button's own lines plus a state line and the hotkey. */
    public static Tooltip tooltipFor(Button b, @Nullable String key) {
        Tooltip t = Tooltip.fromLines(b.tooltipLines);
        if (t == null)
            t = Tooltip.of(b.name);
        if (isRestricted(b))
            t.status(I18n.get("hud.reignofnether.restricted"), Theme.ERROR);
        switch (stateOf(b)) {
            case LOCKED -> t.status(I18n.get("hud.reignofnether.cell.locked"), Theme.ERROR);
            case COOLDOWN -> {
                if (b instanceof AbilityButton ab)
                    t.status(I18n.get("hud.reignofnether.cell.ready_in", (int) Math.ceil(ab.getCooldownTicks() / 20f)), Theme.MUTED);
            }
            case POOR -> {
                Shortfall s = b.cost != null ? shortfall(b.cost.get()) : null;
                if (s != null)
                    t.status(I18n.get("hud.reignofnether.cell.need_more", s.amount(), resourceName(s.icon())), Theme.ERROR);
                else
                    t.status(I18n.get("hud.buttons.reignofnether.not_enough_mana"), Theme.ERROR);
            }
            default -> { }
        }
        if (key != null && !key.isEmpty()) {
            if (canAutocast(b))
                t.status(I18n.get("hud.reignofnether.autocast_hint", key), Theme.MUTED);
            t.key(key);
        }
        return t;
    }

    private static String resourceName(ResourceLocation icon) {
        String key = icon == ICON_FOOD ? "food" : icon == ICON_WOOD ? "wood" : icon == ICON_ORE ? "ore" : "emerald";
        return I18n.get("resources.reignofnether." + key).toLowerCase();
    }
}
