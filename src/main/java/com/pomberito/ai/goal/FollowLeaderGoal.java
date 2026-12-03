package com.pomberito.ai.goal;

import com.pomberito.ai.AiUtil;
import com.pomberito.entity.BaseStoryNpc;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;
import java.util.Optional;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

/**
 * Seguir a un lider (el jugador o Nico): camina si esta algo lejos, corre si esta muy lejos
 * y, si no puede llegar, se acerca "por detras" sin aparecer a la vista del jugador.
 */
public class FollowLeaderGoal extends Goal {
    private final BaseStoryNpc npc;
    private final BooleanSupplier active;
    private final Supplier<? extends LivingEntity> leaderSupplier;
    private final double startDistance;
    private final double stopDistance;
    private final double walkSpeed;
    private final double runSpeed;

    private LivingEntity leader;
    private int repathTimer;

    public FollowLeaderGoal(BaseStoryNpc npc, BooleanSupplier active, Supplier<? extends LivingEntity> leaderSupplier,
                            double startDistance, double stopDistance, double walkSpeed, double runSpeed) {
        this.npc = npc;
        this.active = active;
        this.leaderSupplier = leaderSupplier;
        this.startDistance = startDistance;
        this.stopDistance = stopDistance;
        this.walkSpeed = walkSpeed;
        this.runSpeed = runSpeed;
        this.setFlags(EnumSet.of(Goal.Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        if (npc.isCinematic() || !active.getAsBoolean()) {
            return false;
        }
        LivingEntity candidate = leaderSupplier.get();
        if (candidate == null || !candidate.isAlive() || candidate.isSpectator()) {
            return false;
        }
        if (npc.distanceToSqr(candidate) <= startDistance * startDistance) {
            return false;
        }
        leader = candidate;
        return true;
    }

    @Override
    public boolean canContinueToUse() {
        if (npc.isCinematic() || !active.getAsBoolean()) {
            return false;
        }
        return leader != null && leader.isAlive() && npc.distanceToSqr(leader) > stopDistance * stopDistance;
    }

    @Override
    public void start() {
        repathTimer = 0;
    }

    @Override
    public void stop() {
        leader = null;
        npc.getNavigation().stop();
        npc.setWantsRun(false);
    }

    @Override
    public void tick() {
        npc.getLookControl().setLookAt(leader, 10.0F, (float) npc.getMaxHeadXRot());
        if (--repathTimer > 0) {
            return;
        }
        repathTimer = this.adjustedTickDelay(10);
        double distance = npc.distanceTo(leader);
        boolean run = distance > startDistance * 2.0D;
        npc.setWantsRun(run);
        boolean moving = npc.getNavigation().moveTo(leader, run ? runSpeed : walkSpeed);
        if (!moving && distance > 32.0D) {
            tryTeleportNearLeader();
        }
    }

    private void tryTeleportNearLeader() {
        Player witness = npc.getNearestPlayer();
        if (witness != null && witness.hasLineOfSight(npc)) {
            return; // nunca aparecer a la vista del jugador
        }
        Optional<Vec3> spot = AiUtil.findStandable(npc.level(), leader.position(), 3.0D, 6.0D, npc.getRandom(), 12);
        if (spot.isPresent()) {
            npc.getNavigation().stop();
            npc.teleportTo(spot.get().x, spot.get().y, spot.get().z);
        }
    }
}
