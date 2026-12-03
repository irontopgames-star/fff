package com.pomberito.story;

import com.pomberito.PomberitoMod;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/**
 * Revisa periodicamente si algun acontecimiento debe dispararse.
 * Un evento se marca como hecho ANTES de ejecutarse, asi que aunque algo falle
 * a mitad de la accion, nunca se repite.
 */
public final class EventScheduler {

    public enum RunResult {
        OK, UNKNOWN, ALREADY_DONE
    }

    private EventScheduler() {
    }

    public static void evaluate(MinecraftServer server) {
        StoryState state = StoryState.get(server);
        if (!state.isRunning()) {
            return;
        }
        for (StoryEvent event : StoryEvents.all()) {
            if (state.isEventDone(event.id())) {
                continue;
            }
            if (event.day() != StoryEvent.ANY_DAY && event.day() != state.getDay()) {
                continue;
            }
            if (event.phase() != null && event.phase() != state.getPhase()) {
                continue;
            }
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                if (event.condition().test(player)) {
                    state.markEventDone(event.id());
                    PomberitoMod.LOGGER.info("Acontecimiento disparado: {}", event.id());
                    runAction(event, player);
                    break;
                }
            }
        }
    }

    /** Ejecuta un evento a mano (comandos de prueba), respetando la regla de "una sola vez". */
    public static RunResult force(String id, ServerPlayer player) {
        StoryEvent event = StoryEvents.get(id);
        if (event == null) {
            return RunResult.UNKNOWN;
        }
        StoryState state = StoryState.get(player.getServer());
        if (state.isEventDone(id)) {
            return RunResult.ALREADY_DONE;
        }
        state.markEventDone(id);
        PomberitoMod.LOGGER.info("Acontecimiento ejecutado a mano: {}", id);
        runAction(event, player);
        return RunResult.OK;
    }

    /** Un error en la accion de un evento se registra en el log y no tumba el juego. */
    private static void runAction(StoryEvent event, ServerPlayer player) {
        try {
            event.action().accept(player);
        } catch (RuntimeException ex) {
            PomberitoMod.LOGGER.error("Fallo el acontecimiento '{}'", event.id(), ex);
        }
    }
}
