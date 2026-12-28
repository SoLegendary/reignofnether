package com.solegendary.reignofnether.ability.heroAbilities.witherborn;

import com.solegendary.reignofnether.ReignOfNether;
import com.solegendary.reignofnether.cursor.CursorClientEvents;
import com.solegendary.reignofnether.hud.buttons.AbilityButton;
import com.solegendary.reignofnether.hud.buttons.Button;
import com.solegendary.reignofnether.keybinds.Keybinding;
import com.solegendary.reignofnether.registrars.MobEffectRegistrar;
import com.solegendary.reignofnether.registrars.ParticleRegistrar;
import com.solegendary.reignofnether.resources.ResourceCost;
import com.solegendary.reignofnether.sounds.SoundAction;
import com.solegendary.reignofnether.sounds.SoundClientboundPacket;
import com.solegendary.reignofnether.unit.Relationship;
import com.solegendary.reignofnether.unit.UnitAction;
import com.solegendary.reignofnether.unit.UnitServerEvents;
import com.solegendary.reignofnether.unit.goals.GenericTargetedSpellGoal;
import com.solegendary.reignofnether.unit.interfaces.HeroUnit;
import com.solegendary.reignofnether.unit.interfaces.Unit;
import com.solegendary.reignofnether.unit.units.piglins.WitherbornUnit;
import com.solegendary.reignofnether.util.MiscUtil;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.List;

import static com.solegendary.reignofnether.util.MiscUtil.fcs;
import static com.solegendary.reignofnether.util.MiscUtil.fcsIcons;

public class WitheringMark extends WitherbornAbility {

    public static final int RANGE = 12;
    public static final int CAST_TICKS = 20;
    public static final int DURATION_SECONDS = 20;
    public static final int DURATION_TICKS = DURATION_SECONDS * ResourceCost.TICKS_PER_SECOND;
    public static final int LIFESTEAL_RANK_1 = 10;
    public static final int LIFESTEAL_RANK_2 = 15;
    public static final int LIFESTEAL_RANK_3 = 25;

    public static final int TRANSFER_RANGE = 8;
    public static final int FRENZY_DURATION_TICKS = 100; // how long the attacker's bonus lasts after their last hit

    public static int getLifestealPercent(int amplifier) {
        return switch (Math.max(0, Math.min(amplifier, 2))) {
            case 0 -> LIFESTEAL_RANK_1;
            case 1 -> LIFESTEAL_RANK_2;
            default -> LIFESTEAL_RANK_3;
        };
    }

    // server side: attackers of a marked unit gain attack speed and lifesteal scaled by the mark's rank
    public static void applyFrenzy(LivingEntity attacker, LivingEntity target) {
        MobEffectInstance mark = target.getEffect(MobEffectRegistrar.WITHERING_MARK.get());
        if (mark != null && attacker != target)
            attacker.addEffect(new MobEffectInstance(MobEffectRegistrar.WITHERING_FRENZY.get(),
                    FRENZY_DURATION_TICKS, mark.getAmplifier(), false, true));
    }

    public static final int FRENZY_SPLASH_PERCENT_RANK_1 = 20;
    public static final int FRENZY_SPLASH_PERCENT_RANK_2 = 30;
    public static final int FRENZY_SPLASH_PERCENT_RANK_3 = 40;
    public static final float FRENZY_SPLASH_RANGE = 4;
    public static final float FRENZY_SPLASH_MAX_DAMAGE = 15;
    public static final int FRENZY_SPLASH_PARTICLES_MAX = 40;

    public static int getSplashPercent(int amplifier) {
        return switch (Math.max(0, Math.min(amplifier, 2))) {
            case 0 -> FRENZY_SPLASH_PERCENT_RANK_1;
            case 1 -> FRENZY_SPLASH_PERCENT_RANK_2;
            default -> FRENZY_SPLASH_PERCENT_RANK_3;
        };
    }

    // server side: a damaged unit with frenzy releases particles and damages its friendly units nearby
    public static void doFrenzySplash(LivingEntity damaged, float damage) {
        if (damaged == null || damaged.level().isClientSide())
            return;

        MobEffectInstance frenzy = damaged.getEffect(MobEffectRegistrar.WITHERING_MARK.get());
        if (frenzy == null || damage <= 0 || !(damaged instanceof Unit damagedUnit))
            return;

        // black particles flying outwards from the unit along a flat plane; with a count of 0 the offset is the direction
        // and speed is a multiplier on it. The witch particle has no gravity and slows by 4% per tick, so it travels roughly 12x its speed
        if (damaged.level() instanceof ServerLevel serverLevel) {
            int particles = Math.min(FRENZY_SPLASH_PARTICLES_MAX, (int) damage + 3);
            for (int i = 0; i < particles; i++) {
                double angle = damaged.getRandom().nextDouble() * Math.PI * 2;
                double speed = FRENZY_SPLASH_RANGE / 15 * (0.5 + damaged.getRandom().nextDouble() * 0.5);
                serverLevel.sendParticles(ParticleRegistrar.BLACK_WITCH.get(), damaged.getX(), damaged.getY() + 0.25f, damaged.getZ(),
                        0, Math.cos(angle), 0, Math.sin(angle), speed);
            }
        }

        int splashPercent = getSplashPercent(frenzy.getAmplifier());
        float splashDamage = damage * splashPercent / 100f;
        for (LivingEntity le : MiscUtil.getEntitiesWithinRange(damaged.position(), FRENZY_SPLASH_RANGE, LivingEntity.class, damaged.level())) {
            // units with frenzy (including the damaged one) are immune, which also stops the splash chaining
            if (le.hasEffect(MobEffectRegistrar.WITHERING_MARK.get()) || !le.isAlive() || !(le instanceof Unit) ||
                    UnitServerEvents.getUnitToEntityRelationship(damagedUnit, le) != Relationship.FRIENDLY)
                continue;
            float maxSplashDamage = Math.min(le.getMaxHealth() * splashPercent / 100f, FRENZY_SPLASH_MAX_DAMAGE);
            le.invulnerableTime = 0;
            le.hurt(damaged.damageSources().magic(), Math.min(splashDamage, maxSplashDamage));
        }
    }

    public WitheringMark() {
        super(3, 50, UnitAction.WITHERING_MARK, 35 * ResourceCost.TICKS_PER_SECOND, RANGE, 0, true);
    }


    @Override
    public boolean isCasting(Unit unit) {
        if (unit instanceof WitherbornUnit witherbornUnit) {
            GenericTargetedSpellGoal goal = witherbornUnit.getCastWitheringMarkGoal();
            if (goal != null)
                return goal.isCasting() || goal.getMoveTarget() != null || goal.getTargetEntity() != null;
        }
        return false;
    }

    @Override
    public AbilityButton getButton(Keybinding hotkey, Unit unit) {
        if (!(unit instanceof HeroUnit hero)) return null;
        AbilityButton button = new AbilityButton("Withering Mark",
                ResourceLocation.fromNamespaceAndPath(ReignOfNether.MOD_ID, "textures/icons/abilities/withering_mark.png"),
                hotkey,
                () -> CursorClientEvents.getLeftClickAction() == UnitAction.WITHERING_MARK,
                () -> getRank(hero) == 0,
                () -> true,
                withHealthCostCheck(unit, () -> CursorClientEvents.setLeftClickAction(UnitAction.WITHERING_MARK)),
                null,
                getTooltipLines(hero),
                this,
                hero
        );
        button.innerIconSizeModifier = 1;
        return button;
    }

    @Override
    public Button getRankUpButton(Keybinding hotkey, HeroUnit hero) {
        return super.getRankUpButtonProtected(
                hotkey,
                "Withering Mark",
                ResourceLocation.fromNamespaceAndPath(ReignOfNether.MOD_ID, "textures/icons/abilities/withering_mark.png"),
                hero
        );
    }

    public List<FormattedCharSequence> getTooltipLines(HeroUnit hero) {
        return withHealthCostLine(List.of(
                fcs(I18n.get("abilities.reignofnether.withering_mark") + " " + rankString(hero), true),
                fcsIcons(I18n.get("abilities.reignofnether.withering_mark.stats", getCooldownSeconds(hero), DURATION_SECONDS, getManaCost(hero))),
                fcs(""),
                fcs(I18n.get("abilities.reignofnether.withering_mark.tooltip1")),
                fcs(I18n.get("abilities.reignofnether.withering_mark.tooltip2", getLifestealPercent(getRank(hero) - 1), getSplashPercent(getRank(hero) - 1), DURATION_SECONDS)),
                fcs(I18n.get("abilities.reignofnether.withering_mark.tooltip3"))
        ), hero);
    }

    public List<FormattedCharSequence> getRankUpTooltipLines(HeroUnit hero) {
        return List.of(
                fcs(I18n.get("abilities.reignofnether.withering_mark"), true),
                fcs(I18n.get("abilities.reignofnether.level_req", getLevelRequirement(hero)), getLevelReqStyle(hero)),
                fcs(""),
                fcs(I18n.get("abilities.reignofnether.withering_mark.tooltip1")),
                fcs(I18n.get("abilities.reignofnether.withering_mark.tooltip2", getLifestealPercent(getRank(hero) - 1), getSplashPercent(getRank(hero) - 1), DURATION_SECONDS)),
                fcs(I18n.get("abilities.reignofnether.withering_mark.tooltip3")),
                fcs(""),
                fcs(I18n.get("abilities.reignofnether.withering_mark.rank1", FRENZY_SPLASH_PERCENT_RANK_1, LIFESTEAL_RANK_1), getRank(hero) == 0),
                fcs(I18n.get("abilities.reignofnether.withering_mark.rank2", FRENZY_SPLASH_PERCENT_RANK_2, LIFESTEAL_RANK_2), getRank(hero) == 1),
                fcs(I18n.get("abilities.reignofnether.withering_mark.rank3", FRENZY_SPLASH_PERCENT_RANK_3, LIFESTEAL_RANK_3), getRank(hero) == 2)
        );
    }

    @Override
    public void use(Level level, Unit unitUsing, LivingEntity targetEntity) {
        if (targetEntity == unitUsing)
            return;
        ((WitherbornUnit) unitUsing).getCastWitheringMarkGoal().setAbility(this);
        ((WitherbornUnit) unitUsing).getCastWitheringMarkGoal().setTarget(targetEntity);
    }
}
