package com.pomberito.scene;

import net.minecraft.server.level.ServerPlayer;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Definicion de una escena: una lista de pasos que se arma de nuevo cada vez que corre
 * (asi los pasos no arrastran estado de una ejecucion anterior).
 *
 * restartable: si el mundo se cierra a la mitad de la escena,
 *   true  -> al volver a entrar la escena empieza de nuevo (sus primeros pasos deben limpiar lo que dejo la corrida anterior);
 *   false -> no se repite: se ejecuta onSkip (que deja la historia en el estado final de la escena) y sigue el juego.
 */
public final class Scene {
    private final String id;
    private final Supplier<List<SceneStep>> steps;
    private boolean restartable = true;
    private Consumer<ServerPlayer> onSkip = player -> {
    };
    private int maxTicks = 20 * 180;

    private Scene(String id, Supplier<List<SceneStep>> steps) {
        this.id = id;
        this.steps = steps;
    }

    public static Scene of(String id, Supplier<List<SceneStep>> steps) {
        return new Scene(id, steps);
    }

    public Scene restartable(boolean value) {
        this.restartable = value;
        return this;
    }

    public Scene onSkip(Consumer<ServerPlayer> action) {
        this.onSkip = action;
        return this;
    }

    /** Tiempo maximo de la escena; si se pasa, se cancela (seguro contra escenas trabadas). */
    public Scene maxTicks(int ticks) {
        this.maxTicks = ticks;
        return this;
    }

    public String getId() {
        return id;
    }

    public boolean isRestartable() {
        return restartable;
    }

    public Consumer<ServerPlayer> getOnSkip() {
        return onSkip;
    }

    public int getMaxTicks() {
        return maxTicks;
    }

    public List<SceneStep> createSteps() {
        return steps.get();
    }
}
