package com.pomberito.ai.goal;

import com.pomberito.ai.AiUtil;
import com.pomberito.ai.PomberitoState;
import com.pomberito.entity.PomberitoEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;
import java.util.Optional;

/**
 * El Pomberito busca un lugar donde el jugador no lo pueda ver y se queda ahi.
 * Si el jugador lo vuelve a ver, busca otro escondite.
 */
public class HideGoal extends Goal {
    private final PomberitoEntity pomberito;
    private Vec3 spot;
    private int searchCooldown;

    public HideGoal(PomberitoEntity pomberito) {
        this.pomberito = pomberito;
        this.setFlags(EnumSet.of(Goal.Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        return !pomberito.isCinematic()
                && pomberito.getBehavior() == PomberitoState.HIDDEN
                && pomberito.getNearestPlayer() != null;
    }

    @Override
    public boolean canContinueToUse() {
        return canUse();
    }

    @Override
    public void start() {
        spot = null;
        searchCooldown = 0;
    }

    @Override
    public void stop() {
        pomberito.getNavigation().stop();
        spot = null;
    }

    @Override
    public void tick() {
        Player player = pomberito.getNearestPlayer();
        if (player == null) {
            return;
        }
        if (searchCooldown > 0) {
            searchCooldown--;
        }
        boolean seen = player.hasLineOfSight(pomberito);
        boolean idle = pomberito.getNavigation().isDone();
        if ((spot == null || (seen && idle)) && searchCooldown <= 0) {
            searchCooldown = 40;
            spot = findHiddenSpot(player);
            if (spot != null) {
                pomberito.getNavigation().moveTo(spot.x, spot.y, spot.z, 1.1D);
            }
        }
    }

    private Vec3 findHiddenSpot(Player player) {
        for (int i = 0; i < 10; i++) {
            Optional<Vec3> candidate = AiUtil.findStandable(pomberito.level(), pomberito.position(),
                    4.0D, 12.0D, pomberito.getRandom(), 1);
            if (candidate.isEmpty()) {
                continue;
            }
            Vec3 c = candidate.get();
            if (c.distanceToSqr(player.position()) < 36.0D) {
                continue;
            }
            Vec3 to = new Vec3(c.x, c.y + 0.8D, c.z);
            BlockHitResult hit = pomberito.level().clip(new ClipContext(
                    player.getEyePosition(), to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
            if (hit.getType() != HitResult.Type.MISS) {
                return c; // hay un bloque en el medio: el jugador no lo ve
            }
        }
        return null;
    }
}
