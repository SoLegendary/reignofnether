package com.solegendary.reignofnether.guide;

import com.solegendary.reignofnether.hud.buttons.Button;
import com.solegendary.reignofnether.hud.buttons.ButtonBuilder;
import com.solegendary.reignofnether.hud.layout.HudLayout;
import com.solegendary.reignofnether.hud.panels.HudFrame;
import com.solegendary.reignofnether.rtsmap.RTSMapInfoClientEvents;
import com.solegendary.reignofnether.ui.Rect;
import com.solegendary.reignofnether.ui.Text;
import com.solegendary.reignofnether.ui.Theme;
import com.solegendary.reignofnether.util.MiscUtil;
import com.solegendary.reignofnether.util.MyRenderer;
import com.solegendary.reignofnether.util.WorldState;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Draws what map scripts put on the screen (rtsapi ui): cards in the middle, buttons and texts under the objectives. */
public final class ScriptUiClient {

    private ScriptUiClient() { }

    private static final int PAD = 6;
    private static final int CARD_W = 120;
    private static final int CARD_ICON = 32;
    private static final int ROW_W = 160;
    private static final int ROW_ICON = 16;

    // in the order they were added; changing one keeps its place
    private static final Map<String, ScriptUi> shown = WorldState.client(new LinkedHashMap<>());
    private static final Map<String, Button> buttons = WorldState.client(new HashMap<>());

    static void show(ScriptUi e) {
        shown.put(e.id(), e);
    }

    /** An empty id removes everything. */
    static void remove(String id) {
        if (id.isEmpty())
            shown.clear();
        else
            shown.remove(id);
    }

    // named after the id, so rtsapi highlight ... button <id> finds it
    private static Button button(String id) {
        return buttons.computeIfAbsent(id, i -> new ButtonBuilder(i).onLeftClick(() -> click(i)).build());
    }

    private static void click(String id) {
        ScriptUi e = shown.get(id);
        if (e == null)
            return;
        // closed here too: a double click mustn't also pick from the cards the first one opens
        if (e.kind() == ScriptUi.Kind.CARD)
            ScriptUi.closeCards(shown);
        GuideServerboundPacket.uiClicked(id);
    }

    private static List<ScriptUi> cards() {
        return shown.values().stream().filter(e -> e.kind() == ScriptUi.Kind.CARD).toList();
    }

    private static List<FormattedCharSequence> wrap(String text, int width) {
        return text.isEmpty() ? List.of() : Text.wrap(RTSMapInfoClientEvents.mapText(text), width);
    }

    private static boolean hasIcon(ScriptUi e) {
        return !e.icon().equals("minecraft:none");
    }

    private static void icon(HudFrame f, String icon, int x, int y, int size) {
        ResourceLocation id = ResourceLocation.tryParse(icon);
        if (id == null)
            return;
        if (id.getPath().endsWith(".png"))
            MyRenderer.renderIcon(f.g, id, x, y, size);
        else if (ForgeRegistries.ITEMS.containsKey(id))
            MyRenderer.renderItem(f.g, new ItemStack(ForgeRegistries.ITEMS.getValue(id)), x - 1, y - 1, size / 16f);
        else
            MyRenderer.renderIcon(f.g, MiscUtil.mobHeadIcon(id.getPath()), x, y, size);
    }

    /** The choice, above the console; more rows when the screen is too narrow for one. */
    public static void renderCards(HudFrame f) {
        List<ScriptUi> cards = cards();
        if (cards.isEmpty())
            return;
        int inner = CARD_W - PAD * 2;
        List<List<FormattedCharSequence>> titles = new ArrayList<>();
        List<List<FormattedCharSequence>> texts = new ArrayList<>();
        int h = 0; // all as tall as the longest
        for (ScriptUi e : cards) {
            List<FormattedCharSequence> title = wrap(e.title(), inner);
            List<FormattedCharSequence> text = wrap(e.text(), inner);
            titles.add(title);
            texts.add(text);
            h = Math.max(h, PAD * 3 + (hasIcon(e) ? CARD_ICON + PAD : 0) + (title.size() + text.size()) * Text.lineHeight());
        }
        int gap = HudLayout.GAP;
        int perRow = Math.max(1, Math.min(cards.size(), (f.layout.width() - HudLayout.MARGIN * 2 + gap) / (CARD_W + gap)));
        int rows = (cards.size() + perRow - 1) / perRow;
        int top = Math.max(HudLayout.MARGIN, (f.layout.console().y() - rows * (h + gap) + gap) / 2);
        for (int i = 0; i < cards.size(); i++) {
            ScriptUi e = cards.get(i);
            int row = i / perRow;
            int inRow = Math.min(perRow, cards.size() - row * perRow);
            int x = (f.layout.width() - inRow * (CARD_W + gap) + gap) / 2 + i % perRow * (CARD_W + gap);
            int y = top + row * (h + gap);
            Rect r = new Rect(x, y, CARD_W, h);
            boolean hovered = f.hovered(r);
            f.zone(r);
            Theme.popup(f.g, x, y, CARD_W, h, Theme.ORANGE);
            if (hovered) {
                f.g.fill(x, y, x + CARD_W, y + h, Theme.HOVER);
                Theme.outline(f.g, x, y, CARD_W, h, 1, Theme.ORANGE);
            }
            int lineY = y + PAD;
            if (hasIcon(e)) {
                icon(f, e.icon(), x + (CARD_W - CARD_ICON) / 2, lineY, CARD_ICON);
                lineY += CARD_ICON + PAD;
            }
            for (FormattedCharSequence line : titles.get(i)) {
                Text.draw(f.g, line, x + (CARD_W - Text.width(line)) / 2, lineY, Theme.GOLD);
                lineY += Text.lineHeight();
            }
            lineY += PAD;
            for (FormattedCharSequence line : texts.get(i)) {
                Text.draw(f.g, line, x + (CARD_W - Text.width(line)) / 2, lineY, Theme.BODY);
                lineY += Text.lineHeight();
            }
            f.register(button(e.id()), r, null, null);
        }
    }

    /** Buttons and texts, at the right from top down. */
    public static void renderRows(HudFrame f, int top) {
        int x = f.layout.width() - HudLayout.MARGIN - ROW_W;
        int y = top;
        for (ScriptUi e : shown.values()) {
            if (e.kind() == ScriptUi.Kind.CARD)
                continue;
            int textX = x + PAD + (hasIcon(e) ? ROW_ICON + PAD : 0);
            List<FormattedCharSequence> lines = wrap(e.text(), x + ROW_W - PAD - textX);
            int textH = lines.size() * Text.lineHeight();
            int h = Math.max(hasIcon(e) ? ROW_ICON : 0, textH) + PAD * 2;
            Rect r = new Rect(x, y, ROW_W, h);
            boolean isButton = e.kind() == ScriptUi.Kind.BUTTON;
            f.zone(r);
            if (isButton)
                Theme.secondaryButton(f.g, x, y, ROW_W, h, f.hovered(r));
            else
                Theme.panel(f.g, x, y, ROW_W, h, Theme.floating());
            if (hasIcon(e))
                icon(f, e.icon(), x + PAD, y + (h - ROW_ICON) / 2, ROW_ICON);
            for (int i = 0; i < lines.size(); i++)
                Text.draw(f.g, lines.get(i), textX, y + (h - textH) / 2 + 1 + i * Text.lineHeight(), Theme.TEXT);
            if (isButton)
                f.register(button(e.id()), r, null, null);
            y += h + HudLayout.GAP;
        }
    }
}
