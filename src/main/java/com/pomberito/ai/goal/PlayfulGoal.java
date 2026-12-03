package com.pomberito.ai.goal;

import com.pomberito.ai.AiUtil;
import com.pomberito.ai.PomberitoState;
import com.pomberito.anim.ActionAnim;
import com.pomberito.entity.PomberitoEntity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;
import java.util.Optional;

/**
 * El Pomberito juega: corre a puntos cercanos de quien sigue y a veces pega un salto.
 */
public class PlayfulGoal extends Goal {
    private final PomberitoEntity pomberito;
    private Vec3 target;
    private int cooldown;

    public PlayfulGoal(PomberitoEntity pomberito) {
        this.pomberito = pomberito;
        this.setFlags(EnumSet.of(Goal.Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        if (pomberito.isCinematic() || pomberito.getBehavior() != PomberitoState.PLAYFUL) {
            return false;
        }
        if (cooldown > 0) {
            cooldown--;
            return false;
        }
        LivingEntity leader = pomberito.findLeader();
        if (leader == null || pomberito.distanceToSqr(leader) > 256.0D) {
            return false;
        }
        Optional<Vec3> spot = AiUtil.findStandable(pomberito.level(), leader.position(), 2.0D, 6.0D,
                pomberito.getRandom(), 8);
        if (spot.isEmpty()) {
            return false;
        }
        target = spot.get();
        return true;
    }

    @Override
    public boolean canContinueToUse() {
        return !pomberito.isCinematic()
                && pomberito.getBehavior() == PomberitoState.PLAYFUL
                && !pomberito.getNavigation().isDone();
    }

    @Override
    public void start() {
        pomberito.setWantsRun(true);
        pomberito.getNavigation().moveTo(target.x, target.y, target.z, 1.3D);
    }

    @Override
    public void stop() {
        pomberito.setWantsRun(false);
        if (target != null && pomberito.distanceToSqr(target) < 6.0D && pomberito.getRandom().nextFloat() < 0.5F) {
            pomberito.playAction(ActionAnim.JUMP);
        }
        cooldown = 60 + pomberito.getRandom().nextInt(100);
        pomberito.getNavigation().stop();
    }
}
