package com.pomberito.ai.goal;

import com.pomberito.entity.BaseStoryNpc;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;

import java.util.EnumSet;
import java.util.function.BooleanSupplier;

/**
 * Quedarse completamente quieto mirando fijamente al jugador.
 */
public class WatchPlayerGoal extends Goal {
    private final BaseStoryNpc npc;
    private final BooleanSupplier active;

    public WatchPlayerGoal(BaseStoryNpc npc, BooleanSupplier active) {
        this.npc = npc;
        this.active = active;
        this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        return !npc.isCinematic() && active.getAsBoolean() && npc.getNearestPlayer() != null;
    }

    @Override
    public boolean canContinueToUse() {
        return canUse();
    }

    @Override
    public void start() {
        npc.getNavigation().stop();
    }

    @Override
    public void tick() {
        Player player = npc.getNearestPlayer();
        if (player != null) {
            npc.faceTowards(player.getEyePosition());
        }
        npc.getNavigation().stop();
    }
}
