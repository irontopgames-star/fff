package com.pomberito.story;

import net.minecraft.server.level.ServerPlayer;

import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * Un acontecimiento narrativo: ocurre UNA sola vez cuando se cumplen sus condiciones
 * (dia, fase, condicion propia). Una vez ejecutado queda guardado en {@link StoryState}
 * y no vuelve a ejecutarse, ni siquiera al recargar el mundo.
 *
 * @param id        identificador unico
 * @param day       dia en que puede ocurrir, o {@link #ANY_DAY}
 * @param phase     fase en que puede ocurrir, o null para cualquiera
 * @param condition condicion extra evaluada sobre un jugador
 * @param action    lo que se ejecuta
 */
public record StoryEvent(String id, int day, StoryPhase phase,
                         Predicate<ServerPlayer> condition, Consumer<ServerPlayer> action) {
    public static final int ANY_DAY = -1;
}
