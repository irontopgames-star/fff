package com.pomberito.story;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameRules;

/**
 * Reglas del mundo durante la historia:
 *  - Dificultad PACIFICA: no aparecen mobs hostiles que arruinen las escenas.
 *    (El Pomberito hace dano con un tipo de dano que la dificultad pacifica no anula.)
 *  - La noche queda congelada (sin ciclo dia/noche) hasta que termina la historia.
 * Al terminar o reiniciar, se devuelve la dificultad y el ciclo de dia que tenia el mundo.
 */
public final class StoryRules {
    /** Hora del mundo al empezar: casi medianoche. */
    private static final long START_TIME = 17000L;

    private StoryRules() {
    }

    public static void begin(MinecraftServer server, StoryState state) {
        if (state.getPreviousDifficulty() < 0) {
            state.setPreviousDifficulty(server.getWorldData().getDifficulty().getId());
        }
        server.setDifficulty(Difficulty.PEACEFUL, true);
        server.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false, server);

        ServerLevel overworld = server.overworld();
        long dayIndex = overworld.getDayTime() / 24000L;
        overworld.setDayTime(dayIndex * 24000L + START_TIME);
    }

    /**
     * Devuelve el mundo a la normalidad.
     *
     * @param advanceToMorning true = ademas pasa la hora a la manana siguiente (final de la noche)
     */
    public static void end(MinecraftServer server, StoryState state, boolean advanceToMorning) {
        server.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(true, server);
        int previous = state.getPreviousDifficulty();
        if (previous >= 0) {
            server.setDifficulty(Difficulty.byId(previous), true);
            state.setPreviousDifficulty(-1);
        }
        if (advanceToMorning) {
            ServerLevel overworld = server.overworld();
            long dayIndex = overworld.getDayTime() / 24000L;
            overworld.setDayTime((dayIndex + 1L) * 24000L + 100L);
        }
    }
}
