package com.solegendary.reignofnether.hud.buttons;

import com.solegendary.reignofnether.sandbox.SandboxClientEvents;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;

import java.util.ArrayList;
import java.util.List;

import static com.solegendary.reignofnether.util.MiscUtil.fcs;

// unit spawn button that can be right-clicked to change the rank of the unit it spawns
public class RankedUnitSpawnButton extends UnitSpawnButton {

    private final Component unitName;
    private final List<FormattedCharSequence> bodyLines;

    public RankedUnitSpawnButton(String name, ResourceLocation iconRl, Component unitName, List<FormattedCharSequence> bodyLines) {
        super(name, iconRl, null);
        this.unitName = unitName;
        this.bodyLines = bodyLines;
        this.onRightClick = () -> SandboxClientEvents.cycleSpawnRank(name);
    }

    @Override
    public void renderTooltip(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        List<FormattedCharSequence> lines = new ArrayList<>();
        lines.add(Component.literal(I18n.get("sandbox.reignofnether.rank_title", unitName.getString(), SandboxClientEvents.getSpawnRank(name)))
                .withStyle(Style.EMPTY.withBold(true)).getVisualOrderText());
        lines.add(FormattedCharSequence.EMPTY);
        lines.addAll(bodyLines);
        lines.add(FormattedCharSequence.EMPTY);
        lines.add(fcs(I18n.get("sandbox.reignofnether.rank_tooltip")));
        this.tooltipLines = lines;
        super.renderTooltip(guiGraphics, mouseX, mouseY);
    }
}
