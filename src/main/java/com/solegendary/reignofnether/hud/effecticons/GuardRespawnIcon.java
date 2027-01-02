package com.solegendary.reignofnether.hud.effecticons;

import com.solegendary.reignofnether.building.BuildingPlacement;
import com.solegendary.reignofnether.hud.buttons.Button;
import com.solegendary.reignofnether.resources.ResourceCost;
import com.solegendary.reignofnether.util.MyRenderer;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.resources.ResourceLocation;

import java.util.List;

import static com.solegendary.reignofnether.util.MiscUtil.fcs;

// shown on a building's portrait while its dead guard is waiting to respawn
public class GuardRespawnIcon extends Button {

    public static final int ICON_SIZE = 8;
    private final BuildingPlacement placement;

    public GuardRespawnIcon(BuildingPlacement placement) {
        super("Passive Icon", ICON_SIZE, ResourceLocation.fromNamespaceAndPath("minecraft", "textures/item/iron_helmet.png"),
                null, () -> false, () -> false, () -> true, null, null, List.of());
        this.placement = placement;
        this.innerIconSizeModifier = -1;
    }

    @Override
    public void renderTooltip(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        int secondsLeft = (int) Math.ceil(Math.max(0, placement.guardRespawnTicks) / (double) ResourceCost.TICKS_PER_SECOND);
        this.tooltipLines = List.of(
                fcs(I18n.get("hud.reignofnether.guard_respawn"), true),
                fcs(I18n.get("hud.reignofnether.guard_respawn.desc", secondsLeft))
        );
        MyRenderer.renderTooltip(guiGraphics, this.tooltipLines, mouseX, mouseY);
    }
}
