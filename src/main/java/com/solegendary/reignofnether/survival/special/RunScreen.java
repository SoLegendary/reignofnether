package com.solegendary.reignofnether.survival.special;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

// client only: pick one of three modifiers, or pick a starting hero
public class RunScreen extends Screen {
    private static final int CARD_H = 124, GAP = 8, TITLE = 0xFFE6C76A, GOOD = 0xFF6CE26C, BAD = 0xFFE05A5A, DIM = 0xFFB0B8C0;

    private static final String GO = "go", STAY = "stay";

    private record Card(String good, String bad, String button, String command) { }
    private final List<Card> cards = new ArrayList<>();
    private final String titleKey;
    private int cardW, left, top;

    private RunScreen(String titleKey) {
        super(Component.translatable(titleKey));
        this.titleKey = titleKey;
    }

    // null if there's nothing to choose
    static RunScreen create(Properties p) {
        String offers = p.getProperty("offers", ""), heroes = p.getProperty("heroes", "");
        if (!offers.isEmpty()) {
            RunScreen screen = new RunScreen(Run.KEY + "pick_modifier");
            int n = 1;
            for (String offer : offers.split(";")) {
                String[] parts = offer.split(",");
                screen.cards.add(new Card(Run.KEY + "good." + parts[0], Run.KEY + "bad." + parts[1], Run.KEY + "choose", "rts-pick " + n++));
            }
            return screen;
        }
        if (!heroes.isEmpty()) {
            RunScreen screen = new RunScreen(Run.KEY + "pick_hero");
            for (String hero : heroes.split(","))
                screen.cards.add(new Card(null, null, "entity.reignofnether." + hero, "rts-hero " + hero));
            return screen;
        }
        return p.getProperty("popup", "").isEmpty() || !RunClient.canTravel() ? null : nextWorld();
    }

    static RunScreen nextWorld() {
        RunScreen screen = new RunScreen(Run.KEY + "go_title");
        screen.cards.add(new Card(null, null, Run.KEY + "go", GO));
        screen.cards.add(new Card(null, null, Run.KEY + "stay", STAY));
        return screen;
    }

    // just a row of buttons
    private boolean heroes() { return cards.get(0).good == null; }

    @Override
    protected void init() {
        cardW = Math.min(130, (this.width - 20) / cards.size() - GAP);
        left = (this.width - cards.size() * (cardW + GAP) + GAP) / 2;
        top = (this.height - CARD_H) / 2;
        for (int i = 0; i < cards.size(); i++) {
            Card card = cards.get(i);
            addRenderableWidget(Button.builder(Component.translatable(card.button), b -> choose(card.command))
                    .bounds(left + i * (cardW + GAP) + 6, heroes() ? top + 20 : top + CARD_H - 26, cardW - 12, 20).build());
        }
    }

    private void choose(String command) {
        Minecraft mc = Minecraft.getInstance();
        if (command.equals(GO)) {
            RunClient.travel();
            return;
        }
        if (command.equals(STAY)) {
            mc.setScreen(null);
            return;
        }
        mc.player.connection.sendCommand(command);
        mc.setScreen(null);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        int height = heroes() ? 48 : CARD_H;
        g.fill(left - 10, top - 28, left + cards.size() * (cardW + GAP) - GAP + 10, top + height + 10, 0xD0101014);
        String title = Component.translatable(titleKey).getString();
        g.drawString(font, title, (this.width - font.width(title)) / 2, top - 18, TITLE, true);
        for (int i = 0; i < cards.size() && !heroes(); i++) {
            Card card = cards.get(i);
            int x = left + i * (cardW + GAP);
            g.fill(x, top, x + cardW, top + CARD_H, 0x40FFFFFF);
            int y = text(g, Run.KEY + "good", x + 6, top + 7, DIM);
            y = text(g, card.good, x + 6, y, GOOD) + 6;
            y = text(g, Run.KEY + "bad", x + 6, y, DIM);
            text(g, card.bad, x + 6, y, BAD);
        }
        super.render(g, mouseX, mouseY, partialTick);
    }

    // wrapped text; returns where the next line goes
    private int text(GuiGraphics g, String key, int x, int y, int colour) {
        for (FormattedCharSequence line : font.split(Component.translatable(key), cardW - 12)) {
            g.drawString(font, line, x, y, colour, true);
            y += 10;
        }
        return y;
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
