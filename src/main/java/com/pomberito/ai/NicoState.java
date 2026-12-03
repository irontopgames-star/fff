package com.pomberito.ai;

import java.util.Locale;
import java.util.Optional;

/**
 * Estados de comportamiento de Nico.
 */
public enum NicoState {
    /** Acompana al jugador. */
    NORMAL,
    /** Recorre los alrededores del jugador. */
    EXPLORING,
    /** Va hasta un punto de interes y lo observa. */
    INVESTIGATING,
    /** Temblando de miedo despues de una amenaza. */
    SCARED,
    /** Escapando de una amenaza. */
    FLEEING,
    /** Se interpone entre el jugador y una amenaza. */
    PROTECTING,
    /** Una escena lo controla: la IA normal queda apagada. */
    CINEMATIC;

    public String getId() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static Optional<NicoState> byId(String id) {
        for (NicoState state : values()) {
            if (state.getId().equalsIgnoreCase(id)) {
                return Optional.of(state);
            }
        }
        return Optional.empty();
    }
}
