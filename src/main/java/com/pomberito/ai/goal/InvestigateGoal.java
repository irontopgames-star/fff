package com.pomberito.ai.goal;

import com.pomberito.ai.NicoState;
import com.pomberito.entity.NicoEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

/**
 * Nico va hasta un punto de interes, se queda observandolo un rato y despues vuelve a su comportamiento normal.
 */
public class InvestigateGoal extends Goal {
    private static final int OBSERVE_TICKS = 80;
    private static final int GIVE_UP_TICKS = 400;

    private final NicoEntity nico;
    private int ticks;
    private int observeTicks;
    private boolean arrived;

    public InvestigateGoal(NicoEntity nico) {
        this.nico = nico;
        this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        return !nico.isCinematic()
                && nico.getBehavior() == NicoState.INVESTIGATING
                && nico.getInvestigateTarget() != null;
    }

    @Override
    public boolean canContinueToUse() {
        return canUse();
    }

    @Override
    public void start() {
        ticks = 0;
        observeTicks = 0;
        arrived = false;
        nico.setObserving(false);
    }

    @Override
    public void tick() {
        BlockPos target = nico.getInvestigateTarget();
        if (target == null) {
            return;
        }
        ticks++;
        if (!arrived) {
            double distanceSqr = nico.distanceToSqr(Vec3.atCenterOf(target));
            if (distanceSqr <= 6.25D || ticks > GIVE_UP_TICKS) {
                arrived = true;
                nico.getNavigation().stop();
                nico.setWantsRun(false);
                nico.setObserving(true);
            } else if (ticks % 10 == 1) {
                nico.getNavigation().moveTo(target.getX() + 0.5D, target.getY(), target.getZ() + 0.5D, 1.0D);
            }
        } else {
            nico.getLookControl().setLookAt(target.getX() + 0.5D, target.getY() + 0.5D, target.getZ() + 0.5D);
            if (++observeTicks >= OBSERVE_TICKS) {
                nico.finishInvestigating();
            }
        }
    }

    @Override
    public void stop() {
        nico.setObserving(false);
        nico.getNavigation().stop();
    }
}
