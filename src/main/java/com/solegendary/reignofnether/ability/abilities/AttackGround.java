package com.solegendary.reignofnether.ability.abilities;

import com.solegendary.reignofnether.ReignOfNether;
import com.solegendary.reignofnether.ability.Ability;
import com.solegendary.reignofnether.cursor.CursorClientEvents;
import com.solegendary.reignofnether.hud.HudClientEvents;
import com.solegendary.reignofnether.hud.buttons.AbilityButton;
import com.solegendary.reignofnether.keybinds.Keybinding;
import com.solegendary.reignofnether.unit.UnitAction;
import com.solegendary.reignofnether.unit.goals.RangedAttackGroundGoal;
import com.solegendary.reignofnether.unit.interfaces.AttackerUnit;
import com.solegendary.reignofnether.unit.interfaces.RangedAttackerUnit;
import com.solegendary.reignofnether.unit.interfaces.Unit;
import com.solegendary.reignofnether.unit.units.villagers.CobbleColossusUnit;
import com.solegendary.reignofnether.unit.units.villagers.PillagerUnit;
import com.solegendary.reignofnether.unit.units.villagers.RavagerUnit;
import com.solegendary.reignofnether.util.LanguageUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;

import java.util.List;
import static com.solegendary.reignofnether.util.MiscUtil.fcs;

public class AttackGround extends Ability {

    private static final int CD_MAX = 0;


    public AttackGround(float attackRange) {
        super(
                UnitAction.ATTACK_GROUND,
                CD_MAX,
                attackRange,
                0,
                false,
                false
        );
    }

    @Override
    public AbilityButton getButton(Keybinding hotkey, Unit unit) {
        return new AbilityButton(
                "Attack Ground",
                ResourceLocation.fromNamespaceAndPath(ReignOfNether.MOD_ID, "textures/icons/items/fireball.png"),
                hotkey,
                () -> {
                    boolean actionSelected = CursorClientEvents.getLeftClickAction() == UnitAction.ATTACK_GROUND;
                    boolean isGroundAttacking =
                            (unit instanceof RangedAttackerUnit rau &&
                            rau.getRangedAttackGroundGoal() != null &&
                            rau.getRangedAttackGroundGoal().getGroundTarget() != null) ||
                            (unit instanceof CobbleColossusUnit colossus &&
                            colossus.getAttackGoal().getGroundTarget() != null);
                    return actionSelected || isGroundAttacking;
                },
                () -> {
                    if (unit instanceof RavagerUnit ravagerUnit)
                        return !(ravagerUnit.getFirstPassenger() instanceof PillagerUnit) || (ravagerUnit.getSiegeState() != RavagerUnit.SiegeState.SIEGED);
                    return false;
                },
                () -> true,
                () -> {
                    if (HudClientEvents.hudSelectedEntity instanceof AttackerUnit aUnit) {
                        this.range = aUnit.getAttackRange();
                    }
                    CursorClientEvents.setLeftClickAction(UnitAction.ATTACK_GROUND);
                },
                null,
                List.of(
                        fcs(LanguageUtil.getTranslation("abilities.reignofnether.attack_ground"))
                ),
                this,
                unit
        );
    }

    @Override
    public void use(Level level, Unit unitUsing, BlockPos targetBp) {
        if (unitUsing instanceof RavagerUnit ravagerUnit && ravagerUnit.getFirstPassenger() instanceof RangedAttackerUnit rangedPassenger) {
            RangedAttackGroundGoal<?> attackGroundGoal = rangedPassenger.getRangedAttackGroundGoal();
            if (attackGroundGoal != null)
                attackGroundGoal.setGroundTarget(targetBp);
        } else if (unitUsing instanceof RangedAttackerUnit rangedUnit){
            RangedAttackGroundGoal<?> attackGroundGoal = rangedUnit.getRangedAttackGroundGoal();
            if (attackGroundGoal != null)
                attackGroundGoal.setGroundTarget(targetBp);
        } else if (unitUsing instanceof CobbleColossusUnit colossus) {
            colossus.getAttackGoal().setGroundTarget(targetBp);
        }
    }
}
