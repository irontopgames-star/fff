package com.pomberito.story;

import com.pomberito.dialogue.DialogueLine;
import com.pomberito.dialogue.DialogueManager;
import com.pomberito.dialogue.Speaker;
import com.pomberito.scene.SceneRunner;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Registro de los acontecimientos de la historia: cosas que se disparan solas cuando se cumplen
 * sus condiciones, una sola vez (aunque recargues el mundo).
 *
 * La noche del Pomberito se encadena asi: el comando /pomberito story start inicia la escena
 * "night_door"; cuando termina (bandera n_legend_done) se dispara "night_guide"; al llegar al corral
 * se dispara "night_corral".
 */
public final class StoryEvents {
    private static final Map<String, StoryEvent> EVENTS = new LinkedHashMap<>();

    private StoryEvents() {
    }

    public static void bootstrap() {
        if (!EVENTS.isEmpty()) {
            return;
        }
        // Evento de prueba: nunca se dispara solo (condicion siempre falsa).
        // Se ejecuta con: /pomberito event run debug_demo
        register(new StoryEvent("debug_demo", StoryEvent.ANY_DAY, null,
                player -> false, StoryEvents::playDemo));

        // Acto 2: despues de la leyenda, Nico guia al jugador hasta el corral
        register(new StoryEvent("n_guide", StoryEvent.ANY_DAY, null,
                player -> sceneReady(player, StoryFlags.N_LEGEND_DONE, StoryFlags.N_ARRIVED_CORRAL),
                player -> SceneRunner.start(player, "night_guide")));

        // Acto 2: al llegar al corral, investigacion y aparicion del Pomberito
        register(new StoryEvent("n_corral", StoryEvent.ANY_DAY, null,
                player -> sceneReady(player, StoryFlags.N_ARRIVED_CORRAL, StoryFlags.N_CLUE_FOUND),
                player -> SceneRunner.start(player, "night_corral")));
    }

    public static void register(StoryEvent event) {
        EVENTS.put(event.id(), event);
    }

    public static StoryEvent get(String id) {
        return EVENTS.get(id);
    }

    public static Collection<StoryEvent> all() {
        return Collections.unmodifiableCollection(EVENTS.values());
    }

    public static Collection<String> ids() {
        return Collections.unmodifiableCollection(EVENTS.keySet());
    }

    /** Dialogo de prueba con las primeras lineas de la leyenda. */
    public static void playDemo(ServerPlayer player) {
        DialogueManager.play(player, List.of(
                DialogueLine.of(Speaker.NICO, "n.door_01", 2.5F),
                DialogueLine.of(Speaker.NICO, "n.door_02", 3.5F),
                DialogueLine.of(Speaker.NICO, "n.leg_02", 4.0F),
                DialogueLine.of(Speaker.NICO, "n.leg_03", 4.5F)));
    }

    /** true cuando se cumplio la bandera anterior, todavia no la de este paso, y no hay otra escena en curso. */
    private static boolean sceneReady(ServerPlayer player, String requiredFlag, String doneFlag) {
        MinecraftServer server = player.getServer();
        if (server == null || SceneRunner.isRunning(player)) {
            return false;
        }
        StoryState state = StoryState.get(server);
        return state.isRunning() && state.hasFlag(requiredFlag) && !state.hasFlag(doneFlag);
    }
}
