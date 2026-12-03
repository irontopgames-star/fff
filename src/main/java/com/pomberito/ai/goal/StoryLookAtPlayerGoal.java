package com.pomberito.ai.goal;

import com.pomberito.entity.BaseStoryNpc;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.player.Player;

/**
 * Mirar al jugador cercano, apagado mientras una escena controla al personaje.
 */
public class StoryLookAtPlayerGoal extends LookAtPlayerGoal {
    private final BaseStoryNpc npc;

    public StoryLookAtPlayerGoal(BaseStoryNpc npc, float range) {
        super(npc, Player.class, range);
        this.npc = npc;
    }

    @Override
    public boolean canUse() {
        return !npc.isCinematic() && super.canUse();
    }

    @Override
    public boolean canContinueToUse() {
        return !npc.isCinematic() && super.canContinueToUse();
    }
}
