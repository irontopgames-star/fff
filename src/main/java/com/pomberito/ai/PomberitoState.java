package com.pomberito.ai;

import java.util.Locale;
import java.util.Optional;

/**
 * Estados de comportamiento del Pomberito.
 */
public enum PomberitoState {
    /** Tranquilo: sigue a Nico o al jugador. */
    CALM,
    /** Juguetón: corre y salta cerca de quien sigue. */
    PLAYFUL,
    /** Asustado: se aleja del jugador. */
    SCARED,
    /** Observando: quieto, mirando fijamente al jugador. */
    OBSERVING,
    /** Escondido: busca un lugar sin linea de vision con el jugador. */
    HIDDEN,
    /** Agresivo: persigue y ataca. */
    AGGRESSIVE,
    /** Sobrenatural: aparece donde el jugador no mira y desaparece cuando lo miran. */
    SUPERNATURAL;

    public String getId() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static Optional<PomberitoState> byId(String id) {
        for (PomberitoState state : values()) {
            if (state.getId().equalsIgnoreCase(id)) {
                return Optional.of(state);
            }
        }
        return Optional.empty();
    }
}
