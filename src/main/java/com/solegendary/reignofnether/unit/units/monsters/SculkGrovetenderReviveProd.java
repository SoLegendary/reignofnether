package com.solegendary.reignofnether.unit.units.monsters;

import com.solegendary.reignofnether.ReignOfNether;
import com.solegendary.reignofnether.building.production.ReviveHeroProductionItem;
import com.solegendary.reignofnether.registrars.EntityRegistrar;
import com.solegendary.reignofnether.unit.interfaces.HeroUnit;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;

public class SculkGrovetenderReviveProd extends ReviveHeroProductionItem {

    public SculkGrovetenderReviveProd() {
        // MISSING ASSET: textures/mobheads/sculk_grovetender.png (the production/portrait icon) has not been provided
        super(
            "Revive Sculk Grovetender",
            ResourceLocation.fromNamespaceAndPath(ReignOfNether.MOD_ID, "textures/mobheads/sculk_grovetender.png"),
            "entity.reignofnether.sculk_grovetender_unit.revive"
        );
    }

    @Override
    protected EntityType<? extends HeroUnit> getHeroEntityType() {
        return EntityRegistrar.SCULK_GROVETENDER_UNIT.get();
    }
}
