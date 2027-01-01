package com.solegendary.reignofnether.ability.heroAbilities.enchanter;

import com.solegendary.reignofnether.ability.HeroAbility;
import com.solegendary.reignofnether.hud.HudClientEvents;
import com.solegendary.reignofnether.unit.Relationship;
import com.solegendary.reignofnether.unit.UnitAction;
import com.solegendary.reignofnether.unit.UnitClientEvents;
import com.solegendary.reignofnether.unit.interfaces.HeroUnit;
import com.solegendary.reignofnether.unit.interfaces.Unit;
import com.solegendary.reignofnether.util.MiscUtil;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public abstract class AbstractEnchantment extends HeroAbility {

    public static final int MAX_TARGETS_RANK_1 = 1;
    public static final int MAX_TARGETS_RANK_2 = 2;
    public static final int MAX_TARGETS_RANK_3 = 3;

    public AbstractEnchantment(int maxRank, int manaCost, UnitAction action, int cooldownMax, float range, float radius, boolean canTargetEntities) {
        super(maxRank, manaCost, action, cooldownMax, range, radius, canTargetEntities);
    }

    public List<EntityType<? extends Mob>> getAllowedMobTypes() {
        return List.of();
    }

    public boolean canEnchant(LivingEntity le) {
        return le instanceof Unit;
    }

    public int getMaxTargets(HeroUnit hero) {
        return 1;
    }

    protected int getMaxTargetsForRank(HeroUnit hero) {
        return switch (getRank(hero)) {
            case 2 -> MAX_TARGETS_RANK_2;
            case 3 -> MAX_TARGETS_RANK_3;
            default -> MAX_TARGETS_RANK_1;
        };
    }

    // the primary target plus the valid units owned by the caster around it, up to the rank's max targets
    // units of the same type as the primary are preferred, then nearest to the primary first
    public List<LivingEntity> getTargets(HeroUnit hero, LivingEntity primary) {
        List<LivingEntity> targets = new ArrayList<>();
        targets.add(primary);
        int extraTargets = getMaxTargets(hero) - 1;
        if (extraTargets <= 0)
            return targets;

        targets.addAll(MiscUtil.getEntitiesWithinRange(primary.position(), range / 2, Mob.class, primary.level()).stream()
                .filter(m -> m != primary && m != hero && m instanceof Unit unit &&
                        unit.getOwnerName().equals(hero.getOwnerName()) && canEnchant(m))
                .sorted(Comparator.<Mob, Boolean>comparing(m -> m.getType() != primary.getType())
                        .thenComparingDouble(m -> m.distanceToSqr(primary)))
                .limit(extraTargets)
                .toList());
        return targets;
    }

    // clientside: targets that would be enchanted if the currently hovered unit was clicked, cached as this is
    // queried per rendered entity per frame
    private LivingEntity cachedHoveredTarget = null;
    private long cachedHoveredTargetTick = -1;
    private List<LivingEntity> cachedHoveredTargets = List.of();

    private boolean isValidTarget(LivingEntity target) {
        return UnitClientEvents.getPlayerToEntityRelationship(target) == Relationship.OWNED && canEnchant(target);
    }

    // while hovering a valid target only highlight the units that would be enchanted, otherwise highlight all valid ones
    @Override
    public boolean isHighlightedTarget(LivingEntity target) {
        if (!isValidTarget(target))
            return false;
        if (!(HudClientEvents.hudSelectedEntity instanceof HeroUnit hero) || getMaxTargets(hero) <= 1)
            return true;

        LivingEntity hovered = null;
        for (LivingEntity le : UnitClientEvents.getPreselectedUnits()) {
            if (isValidTarget(le)) {
                hovered = le;
                break;
            }
        }
        if (hovered == null)
            return true;

        long tick = target.level().getGameTime();
        if (hovered != cachedHoveredTarget || tick != cachedHoveredTargetTick) {
            cachedHoveredTarget = hovered;
            cachedHoveredTargetTick = tick;
            cachedHoveredTargets = getTargets(hero, hovered);
        }
        return cachedHoveredTargets.contains(target);
    }
}
