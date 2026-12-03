package com.pomberito.quest;

import com.pomberito.story.StoryState;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.phys.Vec3;

/**
 * Tipos de objetivos disponibles para las misiones.
 */
public final class Objectives {

    private Objectives() {
    }

    /** Se cumple cuando una escena activa una bandera de la historia. */
    public static Objective flag(String flag, String textKey) {
        return new FlagObjective(flag, textKey);
    }

    /** Se cumple cuando el jugador llega a menos de "radius" bloques de un punto con nombre. */
    public static Objective reach(String pointName, double radius, String textKey) {
        return new ReachObjective(pointName, radius, textKey);
    }

    /** Se cumple cuando el jugador tiene al menos "count" de un objeto en el inventario. */
    public static Objective item(Item item, int count, String textKey) {
        return new ItemObjective(item, count, textKey);
    }

    private record FlagObjective(String flag, String textKey) implements Objective {
        @Override
        public boolean isComplete(ServerPlayer player, StoryState state) {
            return state.hasFlag(flag);
        }
    }

    private record ReachObjective(String pointName, double radius, String textKey) implements Objective {
        @Override
        public boolean isComplete(ServerPlayer player, StoryState state) {
            BlockPos point = state.getPoint(pointName);
            return point != null && player.distanceToSqr(Vec3.atCenterOf(point)) <= radius * radius;
        }
    }

    private record ItemObjective(Item item, int count, String textKey) implements Objective {
        @Override
        public boolean isComplete(ServerPlayer player, StoryState state) {
            return player.getInventory().countItem(item) >= count;
        }
    }
}
