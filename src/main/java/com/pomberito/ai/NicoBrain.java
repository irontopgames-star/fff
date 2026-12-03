package com.pomberito.ai;

import com.pomberito.anim.AnimState;
import com.pomberito.entity.CriaturaDelMonteEntity;
import com.pomberito.entity.NicoEntity;
import com.pomberito.entity.PomberitoEntity;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;

/**
 * Cerebro de Nico: decide su estado de comportamiento segun las amenazas cercanas,
 * el dia de la historia y si una escena lo controla; y elige la animacion que corresponde.
 */
public final class NicoBrain {
    private static final double THREAT_RANGE = 16.0D;
    private static final double MONSTER_RANGE = 12.0D;
    /** Ticks sin amenaza antes de que se le pase el susto. */
    private static final int CALM_TICKS = 80;

    private NicoBrain() {
    }

    public static void tick(NicoEntity nico) {
        if (nico.isCinematic()) {
            nico.setBehavior(NicoState.CINEMATIC);
            return;
        }
        if (nico.getBehavior() == NicoState.CINEMATIC) {
            nico.setBehavior(NicoState.NORMAL);
        }
        if (nico.tickCount % 10 == 0) {
            evaluate(nico);
        }
        applyAnimation(nico);
    }

    private static void evaluate(NicoEntity nico) {
        NicoState current = nico.getBehavior();
        Entity threat = findThreat(nico);

        if (threat != null) {
            nico.setThreat(threat);
            nico.resetCalm();
            NicoState reaction = react(nico, threat);
            if (current == NicoState.INVESTIGATING && reaction != NicoState.FLEEING) {
                return;
            }
            nico.setBehavior(reaction);
            return;
        }

        nico.setThreat(null);
        if (current == NicoState.FLEEING || current == NicoState.PROTECTING) {
            nico.setBehavior(NicoState.SCARED);
            nico.resetCalm();
        } else if (current == NicoState.SCARED && nico.addCalm(10) >= CALM_TICKS) {
            nico.setBehavior(NicoState.NORMAL);
        }
    }

    private static Entity findThreat(NicoEntity nico) {
        int day = nico.getStoryDay();
        Entity best = null;
        double bestDistance = Double.MAX_VALUE;
        AABB box = nico.getBoundingBox().inflate(THREAT_RANGE);
        for (Entity entity : nico.level().getEntitiesOfClass(Entity.class, box, e -> isThreat(nico, e, day))) {
            double distance = nico.distanceToSqr(entity);
            if (distance < bestDistance) {
                best = entity;
                bestDistance = distance;
            }
        }
        return best;
    }

    private static boolean isThreat(NicoEntity nico, Entity entity, int day) {
        if (entity == nico || !entity.isAlive()) {
            return false;
        }
        if (entity instanceof CriaturaDelMonteEntity) {
            return true;
        }
        if (entity instanceof PomberitoEntity pomberito) {
            PomberitoState state = pomberito.getBehavior();
            return state == PomberitoState.AGGRESSIVE
                    || (state == PomberitoState.SUPERNATURAL && day >= 4 && nico.distanceToSqr(pomberito) < 64.0D);
        }
        if (entity instanceof Monster) {
            return nico.distanceToSqr(entity) <= MONSTER_RANGE * MONSTER_RANGE;
        }
        return false;
    }

    private static NicoState react(NicoEntity nico, Entity threat) {
        if (threat instanceof CriaturaDelMonteEntity || threat instanceof PomberitoEntity) {
            return NicoState.FLEEING;
        }
        boolean weak = nico.getHealth() < nico.getMaxHealth() * 0.5F;
        Player player = nico.getNearestPlayer();
        if (!weak && player != null && nico.distanceToSqr(player) < 24.0D * 24.0D) {
            return NicoState.PROTECTING;
        }
        return NicoState.FLEEING;
    }

    private static void applyAnimation(NicoEntity nico) {
        boolean moving = nico.getNavigation().isInProgress();
        AnimState animation;
        switch (nico.getBehavior()) {
            case SCARED -> animation = AnimState.TREMBLE;
            case FLEEING -> animation = moving ? AnimState.RUN : AnimState.TREMBLE;
            case PROTECTING -> animation = moving ? (nico.wantsRun() ? AnimState.RUN : AnimState.AUTO) : AnimState.OBSERVE;
            case INVESTIGATING -> animation = nico.isObserving()
                    ? AnimState.OBSERVE
                    : (moving && nico.wantsRun() ? AnimState.RUN : AnimState.AUTO);
            default -> animation = moving && nico.wantsRun() ? AnimState.RUN : AnimState.AUTO;
        }
        nico.setAnimState(animation);
    }
}
