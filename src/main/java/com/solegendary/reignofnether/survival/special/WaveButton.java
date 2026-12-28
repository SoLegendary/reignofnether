package com.solegendary.reignofnether.survival.special;

import com.solegendary.reignofnether.hud.buttons.Button;
import com.solegendary.reignofnether.hud.buttons.StartButtons;
import com.solegendary.reignofnether.keybinds.Keybinding;
import com.solegendary.reignofnether.player.PlayerClientEvents;
import com.solegendary.reignofnether.util.MiscUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraftforge.client.event.ScreenEvent;

import java.util.ArrayList;
import java.util.List;

// client only: the button that calls the next wave early, left of the one that shows what the next wave is
public class WaveButton {

    private static long lastClick = 0;

    public static void draw(ScreenEvent.Render.Post evt, ArrayList<Button> renderedButtons) {
        if (!PlayerClientEvents.isRTSPlayer())
            return;
        List<FormattedCharSequence> tooltip = new ArrayList<>();
        tooltip.add(MiscUtil.fcs(text("next_button"), true));
        tooltip.add(MiscUtil.fcs(text("next_button.desc")));
        List<String> modifiers = Run.activeKeys();
        if (!modifiers.isEmpty()) {
            tooltip.add(MiscUtil.fcs(""));
            tooltip.add(MiscUtil.fcs(I18n.get(Run.KEY + "active"), true));
            for (String key : modifiers)
                tooltip.add(MiscUtil.fcs("- " + I18n.get(key)));
        }
        Button button = new Button("Call Next Wave",
                StartButtons.ICON_SIZE,
                ResourceLocation.fromNamespaceAndPath("minecraft", "textures/item/goat_horn.png"),
                (Keybinding) null,
                () -> false,
                () -> false,
                () -> System.currentTimeMillis() - lastClick > 10000,
                () -> {
                    lastClick = System.currentTimeMillis();
                    Minecraft.getInstance().player.connection.sendCommand("rts-next-wave");
                },
                null,
                tooltip);
        button.tooltipOffsetY = 15;
        button.render(evt.getGuiGraphics(), evt.getScreen().width - StartButtons.ICON_SIZE * 4,
                StartButtons.ICON_SIZE / 2, evt.getMouseX(), evt.getMouseY());
        renderedButtons.add(button);

        if (!RunClient.canTravel())
            return;
        Button travel = new Button("Next World",
                StartButtons.ICON_SIZE,
                ResourceLocation.fromNamespaceAndPath("minecraft", "textures/item/ender_pearl.png"),
                (Keybinding) null,
                () -> false,
                () -> false,
                () -> true,
                RunClient::askToTravel,
                null,
                List.of(MiscUtil.fcs(I18n.get(Run.KEY + "go"), true),
                        MiscUtil.fcs(I18n.get(Run.KEY + "go.desc"))));
        travel.tooltipOffsetY = 15;
        travel.render(evt.getGuiGraphics(), evt.getScreen().width - StartButtons.ICON_SIZE * 6,
                StartButtons.ICON_SIZE / 2, evt.getMouseX(), evt.getMouseY());
        renderedButtons.add(travel);
    }

    private static String text(String key) {
        return I18n.get("survival.reignofnether.special." + key);
    }
}
