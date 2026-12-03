package com.pomberito.scene;

import com.pomberito.PomberitoMod;
import com.pomberito.cinematic.CinematicManager;
import com.pomberito.story.StoryState;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Motor de escenas (servidor). Ejecuta una escena por jugador, paso a paso.
 *
 * Seguridades:
 *  - Si un paso lanza un error, la escena se cancela y todo vuelve a la normalidad (nunca queda el jugador trabado).
 *  - Si una escena pasa su tiempo maximo, se cancela.
 *  - Si el jugador se desconecta, la escena se cancela; la escena activa queda guardada y, al volver a entrar,
 *    se reinicia o se saltea segun lo que declare la propia escena (ver {@link Scene}).
 */
public final class SceneRunner {
    private static final int MAX_STEPS_PER_TICK = 32;

    private static final Map<UUID, Instance> RUNNING = new HashMap<>();

    private SceneRunner() {
    }

    private static final class Instance {
        private final Scene scene;
        private final SceneContext context;
        private final List<SceneStep> steps;
        private int index;
        private boolean stepStarted;
        private int ticks;

        private Instance(Scene scene, SceneContext context) {
            this.scene = scene;
            this.context = context;
            this.steps = scene.createSteps();
        }
    }

    public static boolean isRunning(ServerPlayer player) {
        return RUNNING.containsKey(player.getUUID());
    }

    /** Inicia una escena. Devuelve false si no existe o si el jugador ya esta en una. */
    public static boolean start(ServerPlayer player, String sceneId) {
        Scene scene = SceneLibrary.get(sceneId);
        MinecraftServer server = player.getServer();
        if (scene == null || server == null || RUNNING.containsKey(player.getUUID())) {
            return false;
        }
        StoryState.get(server).setActiveScene(sceneId);
        RUNNING.put(player.getUUID(), new Instance(scene, new SceneContext(server, player)));
        PomberitoMod.LOGGER.info("Escena iniciada: {}", sceneId);
        return true;
    }

    public static void tick(MinecraftServer server) {
        if (RUNNING.isEmpty()) {
            return;
        }
        Iterator<Map.Entry<UUID, Instance>> it = RUNNING.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, Instance> entry = it.next();
            Instance instance = entry.getValue();
            String sceneId = instance.scene.getId();

            if (server.getPlayerList().getPlayer(entry.getKey()) == null) {
                cleanup(instance, true);
                it.remove();
                continue;
            }

            boolean finished;
            try {
                finished = advance(instance);
                if (!finished && ++instance.ticks > instance.scene.getMaxTicks()) {
                    PomberitoMod.LOGGER.warn("La escena '{}' paso su tiempo maximo y se cancela", sceneId);
                    cleanup(instance, true);
                    StoryState.get(server).setActiveScene(null);
                    it.remove();
                    continue;
                }
            } catch (RuntimeException ex) {
                PomberitoMod.LOGGER.error("La escena '{}' fallo y se cancela", sceneId, ex);
                cleanup(instance, true);
                StoryState.get(server).setActiveScene(null);
                it.remove();
                continue;
            }

            if (finished) {
                cleanup(instance, false);
                StoryState.get(server).setActiveScene(null);
                it.remove();
                PomberitoMod.LOGGER.info("Escena terminada: {}", sceneId);
            }
        }
    }

    private static boolean advance(Instance instance) {
        int budget = MAX_STEPS_PER_TICK;
        while (instance.index < instance.steps.size() && budget-- > 0) {
            SceneStep step = instance.steps.get(instance.index);
            if (!instance.stepStarted) {
                step.start(instance.context);
                instance.stepStarted = true;
            }
            if (step.tick(instance.context)) {
                step.finish(instance.context);
                instance.index++;
                instance.stepStarted = false;
            } else {
                return false;
            }
        }
        return instance.index >= instance.steps.size();
    }

    /** Deja todo en orden: termina el paso a medias, devuelve los personajes a su IA y libera al jugador. */
    private static void cleanup(Instance instance, boolean aborted) {
        if (aborted && instance.stepStarted && instance.index < instance.steps.size()) {
            try {
                instance.steps.get(instance.index).finish(instance.context);
            } catch (RuntimeException ex) {
                PomberitoMod.LOGGER.warn("Error al cerrar un paso de la escena '{}'", instance.scene.getId(), ex);
            }
        }
        instance.context.releaseAll();
        ServerPlayer player = instance.context.playerOrNull();
        if (player != null) {
            CinematicManager.release(player, aborted);
        }
    }

    /** Cancela la escena del jugador y borra su estado guardado (comando /pomberito scene stop). */
    public static boolean stop(ServerPlayer player) {
        Instance instance = RUNNING.remove(player.getUUID());
        if (instance == null) {
            return false;
        }
        cleanup(instance, true);
        MinecraftServer server = player.getServer();
        if (server != null) {
            StoryState.get(server).setActiveScene(null);
        }
        return true;
    }

    /** El jugador se desconecta: se cancela la escena pero queda guardada para recuperarla al volver. */
    public static void onLogout(ServerPlayer player) {
        Instance instance = RUNNING.remove(player.getUUID());
        if (instance != null) {
            cleanup(instance, true);
        }
    }

    /**
     * El jugador entra al mundo: si habia una escena a medias, se reinicia o se saltea
     * segun lo que declare la propia escena.
     */
    public static void onLogin(ServerPlayer player) {
        MinecraftServer server = player.getServer();
        if (server == null) {
            return;
        }
        StoryState state = StoryState.get(server);
        String sceneId = state.getActiveScene();
        if (sceneId == null || RUNNING.containsKey(player.getUUID())) {
            return;
        }
        Scene scene = SceneLibrary.get(sceneId);
        if (scene == null) {
            state.setActiveScene(null);
            return;
        }
        if (scene.isRestartable()) {
            PomberitoMod.LOGGER.info("Reiniciando la escena '{}' que quedo a medias", sceneId);
            start(player, sceneId);
        } else {
            PomberitoMod.LOGGER.info("Salteando la escena '{}' que quedo a medias", sceneId);
            scene.getOnSkip().accept(player);
            state.setActiveScene(null);
        }
    }

    public static void clearAll() {
        RUNNING.clear();
    }
}
