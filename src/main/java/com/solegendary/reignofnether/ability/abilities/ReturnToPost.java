package com.solegendary.reignofnether.ability.abilities;

import com.solegendary.reignofnether.ability.Ability;
import com.solegendary.reignofnether.hud.buttons.AbilityButton;
import com.solegendary.reignofnether.keybinds.Keybinding;
import com.solegendary.reignofnether.unit.UnitAction;
import com.solegendary.reignofnether.unit.UnitClientEvents;
import com.solegendary.reignofnether.unit.interfaces.Unit;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;

import java.util.List;

import static com.solegendary.reignofnether.util.MiscUtil.fcs;

// tower guards automatically seek out and garrison the tower they were spawned from
public class ReturnToPost extends Ability {

    public ReturnToPost() {
        super(UnitAction.RETURN_TO_POST, 0, 0, 0, false);
    }

    @Override
    public AbilityButton getButton(Keybinding hotkey, Unit unit) {
        return new AbilityButton("Return to Post",
            ResourceLocation.fromNamespaceAndPath("minecraft", "textures/block/ladder.png"),
            hotkey,
            () -> false,
            () -> !unit.isTowerGuard() || unit.isGarrisoned(),
            () -> true,
            () -> UnitClientEvents.sendUnitCommand(UnitAction.RETURN_TO_POST),
            null,
            List.of(fcs(I18n.get("abilities.reignofnether.return_to_post"))),
            this,
            unit
        );
    }

    @Override
    public void use(Level level, Unit unitUsing, BlockPos targetBp) {
        if (unitUsing.isTowerGuard() && unitUsing.canGarrison())
            unitUsing.getGarrisonGoal().setBuildingTarget(unitUsing.getTowerGuardHome());
    }
}
