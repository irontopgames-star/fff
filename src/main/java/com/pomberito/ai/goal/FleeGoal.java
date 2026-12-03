package com.pomberito.ai.goal;

import com.pomberito.entity.BaseStoryNpc;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

/**
 * Huir de una amenaza corriendo en direccion contraria.
 */
public class FleeGoal extends Goal {
    private final BaseStoryNpc npc;
    private final BooleanSupplier active;
    private final Supplier<? extends Entity> threatSupplier;
    private final double speed;
    private final double safeDistance;

    private Entity threat;

    public FleeGoal(BaseStoryNpc npc, BooleanSupplier active, Supplier<? extends Entity> threatSupplier,
                    double speed, double safeDistance) {
        this.npc = npc;
        this.active = active;
        this.threatSupplier = threatSupplier;
        this.speed = speed;
        this.safeDistance = safeDistance;
        this.setFlags(EnumSet.of(Goal.Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        if (npc.isCinematic() || !active.getAsBoolean()) {
            return false;
        }
        Entity candidate = threatSupplier.get();
        if (candidate == null || !candidate.isAlive()) {
            return false;
        }
        if (npc.distanceToSqr(candidate) >= safeDistance * safeDistance) {
            return false;
        }
        threat = candidate;
        return true;
    }

    @Override
    public boolean canContinueToUse() {
        if (npc.isCinematic() || !active.getAsBoolean()) {
            return false;
        }
        double keepDistance = safeDistance + 6.0D;
        return threat != null && threat.isAlive() && npc.distanceToSqr(threat) < keepDistance * keepDistance;
    }

    @Override
    public void start() {
        npc.setWantsRun(true);
        flee();
    }

    @Override
    public void tick() {
        if (npc.getNavigation().isDone()) {
            flee();
        }
    }

    @Override
    public void stop() {
        npc.setWantsRun(false);
        npc.getNavigation().stop();
        threat = null;
    }

    private void flee() {
        Vec3 away = DefaultRandomPos.getPosAway(npc, 16, 7, threat.position());
        if (away != null) {
            npc.getNavigation().moveTo(away.x, away.y, away.z, speed);
        }
    }
}
