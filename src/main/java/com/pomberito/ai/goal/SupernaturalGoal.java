package com.pomberito.ai.goal;

import com.pomberito.ai.AiUtil;
import com.pomberito.ai.PomberitoState;
import com.pomberito.entity.PomberitoEntity;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;
import java.util.Optional;

/**
 * Comportamiento sobrenatural del Pomberito:
 *  - aparece de golpe a un costado o detras del jugador (nunca a la vista);
 *  - se queda mirandolo fijamente;
 *  - si el jugador lo mira de frente demasiado rato, o se acerca, desaparece.
 * Cuanto mas avanzada la historia, mas seguido aparece.
 */
public class SupernaturalGoal extends Goal {
    private final PomberitoEntity pomberito;

    private boolean appeared;
    private int nextAppearTicks;
    private int visibleTicks;
    private int stareTicks;

    public SupernaturalGoal(PomberitoEntity pomberito) {
        this.pomberito = pomberito;
        this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        return !pomberito.isCinematic()
                && pomberito.getBehavior() == PomberitoState.SUPERNATURAL
                && pomberito.getNearestPlayer() != null;
    }

    @Override
    public boolean canContinueToUse() {
        return canUse();
    }

    @Override
    public void start() {
        appeared = false;
        visibleTicks = 0;
        stareTicks = 0;
        schedule();
    }

    @Override
    public void tick() {
        Player player = pomberito.getNearestPlayer();
        if (player == null) {
            return;
        }
        pomberito.getNavigation().stop();

        if (appeared) {
            pomberito.faceTowards(player.getEyePosition());
            visibleTicks++;
            boolean looking = AiUtil.isLookingAt(player, pomberito);
            if (looking) {
                stareTicks++;
            }
            boolean tooClose = pomberito.distanceToSqr(player) < 25.0D;
            if ((looking && (stareTicks > 40 || tooClose)) || visibleTicks > 400) {
                vanish(player);
            }
        } else if (--nextAppearTicks <= 0) {
            appear(player);
        }
    }

    private void schedule() {
        int day = pomberito.getStoryDay();
        int base = day >= 4 ? 100 : 200;
        nextAppearTicks = base + pomberito.getRandom().nextInt(base + 100);
    }

    /** Aparece en el costado o detras del jugador, fuera de su campo de vision. */
    private void appear(Player player) {
        double yaw = Math.toRadians(player.getYRot());
        for (int i = 0; i < 8; i++) {
            double offset = Math.toRadians(100.0D + pomberito.getRandom().nextDouble() * 160.0D);
            double angle = yaw + (pomberito.getRandom().nextBoolean() ? offset : -offset);
            double radius = 6.0D + pomberito.getRandom().nextDouble() * 10.0D;
            int x = Mth.floor(player.getX() + (-Math.sin(angle)) * radius);
            int z = Mth.floor(player.getZ() + Math.cos(angle) * radius);
            Optional<Vec3> spot = AiUtil.standableAt(pomberito.level(), x, z, Mth.floor(player.getY()));
            if (spot.isPresent()) {
                pomberito.teleportTo(spot.get().x, spot.get().y, spot.get().z);
                pomberito.faceTowards(player.getEyePosition());
                appeared = true;
                visibleTicks = 0;
                stareTicks = 0;
                return;
            }
        }
        nextAppearTicks = 40; // no encontro lugar: reintenta pronto
    }

    /** Se va lejos de golpe. */
    private void vanish(Player player) {
        Optional<Vec3> far = AiUtil.findStandable(pomberito.level(), player.position(), 40.0D, 60.0D,
                pomberito.getRandom(), 12);
        if (far.isPresent()) {
            pomberito.teleportTo(far.get().x, far.get().y, far.get().z);
            appeared = false;
            schedule();
        } else {
            stareTicks = 0;
            visibleTicks = 0;
        }
    }
}
