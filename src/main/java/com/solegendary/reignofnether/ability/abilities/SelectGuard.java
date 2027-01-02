package com.solegendary.reignofnether.ability.abilities;

import com.solegendary.reignofnether.ability.Ability;
import com.solegendary.reignofnether.building.BuildingPlacement;
import com.solegendary.reignofnether.building.GuardedTowerAddon;
import com.solegendary.reignofnether.hud.buttons.AbilityButton;
import com.solegendary.reignofnether.keybinds.Keybinding;
import com.solegendary.reignofnether.keybinds.Keybindings;
import com.solegendary.reignofnether.unit.UnitAction;
import com.solegendary.reignofnether.unit.UnitClientEvents;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;

import java.util.List;

import static com.solegendary.reignofnether.util.MiscUtil.fcs;

// selects the tower guard of a building; purely clientside as selection isn't synced to the server
public class SelectGuard extends Ability {

    public SelectGuard() {
        super(UnitAction.SELECT_GUARD, 0, 0, 0, false);
    }

    @Override
    public AbilityButton getButton(Keybinding hotkey, BuildingPlacement placement) {
        return new AbilityButton("Select Guard",
            ResourceLocation.fromNamespaceAndPath("minecraft", "textures/item/iron_helmet.png"),
            Keybindings.selectGuard,
            () -> false,
            () -> false,
            () -> GuardedTowerAddon.getGuard(placement) != null,
            () -> {
                LivingEntity guard = GuardedTowerAddon.getGuard(placement);
                if (guard != null) {
                    UnitClientEvents.clearSelectedUnits();
                    UnitClientEvents.addSelectedUnit(guard);
                }
            },
            null,
            List.of(fcs(I18n.get("abilities.reignofnether.select_guard"))),
            this,
            placement
        );
    }
}
