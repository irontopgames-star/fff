package com.pomberito.ai.goal;

import com.pomberito.ai.AiUtil;
import com.pomberito.ai.NicoState;
import com.pomberito.entity.NicoEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;
import java.util.Optional;

/**
 * Nico recorre los alrededores del jugador, deteniendose un rato entre un punto y otro.
 */
public class ExploreGoal extends Goal {
    private final NicoEntity nico;
    private Vec3 target;
    private int waitTicks;

    public ExploreGoal(NicoEntity nico) {
        this.nico = nico;
        this.setFlags(EnumSet.of(Goal.Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        if (nico.isCinematic() || nico.getBehavior() != NicoState.EXPLORING) {
            return false;
        }
        if (waitTicks > 0) {
            waitTicks--;
            return false;
        }
        Player player = nico.getNearestPlayer();
        if (player == null) {
            return false;
        }
        Optional<Vec3> spot = AiUtil.findStandable(nico.level(), player.position(), 2.0D, 10.0D, nico.getRandom(), 8);
        if (spot.isEmpty()) {
            return false;
        }
        target = spot.get();
        return true;
    }

    @Override
    public boolean canContinueToUse() {
        return !nico.isCinematic()
                && nico.getBehavior() == NicoState.EXPLORING
                && !nico.getNavigation().isDone();
    }

    @Override
    public void start() {
        nico.getNavigation().moveTo(target.x, target.y, target.z, 0.9D);
    }

    @Override
    public void stop() {
        waitTicks = 40 + nico.getRandom().nextInt(80);
        nico.getNavigation().stop();
    }
}
