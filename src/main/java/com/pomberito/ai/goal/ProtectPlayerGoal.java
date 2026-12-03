package com.pomberito.ai.goal;

import com.pomberito.ai.NicoState;
import com.pomberito.anim.ActionAnim;
import com.pomberito.entity.NicoEntity;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

/**
 * Nico se interpone entre el jugador y la amenaza y la golpea si se acerca.
 */
public class ProtectPlayerGoal extends Goal {
    private static final int ATTACK_COOLDOWN = 20;

    private final NicoEntity nico;
    private int repathTimer;
    private int attackCooldown;

    public ProtectPlayerGoal(NicoEntity nico) {
        this.nico = nico;
        this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        return !nico.isCinematic()
                && nico.getBehavior() == NicoState.PROTECTING
                && nico.getThreat() != null
                && nico.getNearestPlayer() != null;
    }

    @Override
    public boolean canContinueToUse() {
        return canUse();
    }

    @Override
    public void start() {
        repathTimer = 0;
        attackCooldown = 0;
    }

    @Override
    public void stop() {
        nico.setWantsRun(false);
        nico.getNavigation().stop();
    }

    @Override
    public void tick() {
        Player player = nico.getNearestPlayer();
        Entity threat = nico.getThreat();
        if (player == null || threat == null) {
            return;
        }

        Vec3 direction = threat.position().subtract(player.position());
        direction = new Vec3(direction.x, 0.0D, direction.z);
        if (direction.lengthSqr() > 1.0E-4D) {
            Vec3 guard = player.position().add(direction.normalize().scale(2.5D));
            nico.setWantsRun(nico.distanceToSqr(guard) > 16.0D);
            if (--repathTimer <= 0) {
                repathTimer = 10;
                nico.getNavigation().moveTo(guard.x, guard.y, guard.z, 1.2D);
            }
        }

        nico.getLookControl().setLookAt(threat, 30.0F, 30.0F);

        if (attackCooldown > 0) {
            attackCooldown--;
        } else if (nico.distanceToSqr(threat) < 6.25D) {
            nico.playAction(ActionAnim.ATTACK);
            threat.hurt(nico.damageSources().mobAttack(nico), 2.0F);
            attackCooldown = ATTACK_COOLDOWN;
        }
    }
}
