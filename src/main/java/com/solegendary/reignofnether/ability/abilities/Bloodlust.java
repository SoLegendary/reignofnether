package com.solegendary.reignofnether.ability.abilities;

import com.solegendary.reignofnether.ReignOfNether;
import com.solegendary.reignofnether.ability.Ability;
import com.solegendary.reignofnether.building.production.ProductionItems;
import com.solegendary.reignofnether.hud.HudClientEvents;
import com.solegendary.reignofnether.hud.buttons.AbilityButton;
import com.solegendary.reignofnether.keybinds.Keybinding;
import com.solegendary.reignofnether.registrars.MobEffectRegistrar;
import com.solegendary.reignofnether.research.ResearchClient;
import com.solegendary.reignofnether.sounds.SoundAction;
import com.solegendary.reignofnether.sounds.SoundClientboundPacket;
import com.solegendary.reignofnether.unit.UnitAction;
import com.solegendary.reignofnether.unit.UnitClientEvents;
import com.solegendary.reignofnether.unit.interfaces.Unit;
import com.solegendary.reignofnether.unit.units.piglins.HoglinUnit;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.List;

import static com.solegendary.reignofnether.util.MiscUtil.fcs;
import static com.solegendary.reignofnether.util.MiscUtil.fcsIcons;

public class Bloodlust extends Ability {

    public static final int HEALTH_COST = 12;
    public static final int HEALTH_COST_HOGLIN = 18;
    public static final int HEALTH_COST_MARAUDER = 24;
    private static final int DURATION_SECONDS = 10;

    private final float healthCost;

    public Bloodlust() {
        this(HEALTH_COST);
    }

    public Bloodlust(float healthCost) {
        super(
                UnitAction.BLOOD_LUST,
                100,
                0,
                0,
                false,
                false
        );
        this.healthCost = healthCost;
    }

    public float getHealthCost() {
        return healthCost;
    }

    private List<FormattedCharSequence> getTooltip(Unit unit) {
        if (unit instanceof HoglinUnit) {
            return List.of(
                    fcs(I18n.get("abilities.reignofnether.bloodlust"), true),
                    fcsIcons("\uE007  " + getHealthCost()),
                    fcs(""),
                    fcs(I18n.get("abilities.reignofnether.bloodlust.tooltip1", getHealthCost())),
                    fcs(I18n.get("abilities.reignofnether.bloodlust.tooltip2", DURATION_SECONDS)),
                    fcs(I18n.get("abilities.reignofnether.bloodlust.tooltip3"))
            );
        } else {
            return List.of(
                    fcs(I18n.get("abilities.reignofnether.bloodlust"), true),
                    fcsIcons("\uE007  " + getHealthCost()),
                    fcs(""),
                    fcs(I18n.get("abilities.reignofnether.bloodlust.tooltip1", getHealthCost())),
                    fcs(I18n.get("abilities.reignofnether.bloodlust.tooltip2", DURATION_SECONDS))
            );
        }
    }

    @Override
    public AbilityButton getButton(Keybinding hotkey, Unit unit) {
        return new AbilityButton(
                "Bloodlust",
                ResourceLocation.fromNamespaceAndPath(ReignOfNether.MOD_ID, "textures/icons/abilities/bloodlust.png"),
                hotkey,
                () -> unit.hasEffectWithDuration(MobEffectRegistrar.BLOODLUST.get()),
                () -> !ResearchClient.hasResearch(ProductionItems.RESEARCH_BLOODLUST),
                () -> !((LivingEntity) unit).isVehicle() && !((LivingEntity) unit).isPassenger(),
                () -> {
                    if (((LivingEntity) unit).getHealth() <= getHealthCost())
                        HudClientEvents.showTemporaryMessage(I18n.get("hud.buttons.reignofnether.not_enough_health"));
                    else
                        UnitClientEvents.sendUnitCommand(UnitAction.BLOOD_LUST);
                },
                null,
                getTooltip(unit),
                this,
                unit
        );
    }
    @Override
    public void use(Level level, Unit unitUsing, BlockPos targetBp) {

        if (((LivingEntity) unitUsing).getHealth() <= getHealthCost())
            return;
        else
            ((LivingEntity) unitUsing).hurt(level.damageSources().magic(), getHealthCost());

        if (!level.isClientSide()) {
            SoundClientboundPacket.playSoundAtPos(SoundAction.BLOODLUST_2, ((LivingEntity) unitUsing).getOnPos().above());
            Unit.addParticlesAroundSelf(unitUsing, ParticleTypes.ANGRY_VILLAGER);
        }
        setToMaxCooldown(unitUsing);
        ((LivingEntity) unitUsing).addEffect(new MobEffectInstance(MobEffectRegistrar.BLOODLUST.get(), DURATION_SECONDS * 20, 0));
        ((LivingEntity) unitUsing).addEffect(new MobEffectInstance(MobEffects.REGENERATION, (int) (getHealthCost() * 20 * 2.5f) + 40, 0));
    }

    @Override
    public boolean shouldResetBehaviours() { return false; }
}
