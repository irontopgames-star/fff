package com.pomberito.story;

/**
 * Nombres de las banderas (flags) de la historia que usan la IA, las escenas y las misiones.
 */
public final class StoryFlags {
    /** Nico termino de contar la leyenda en la puerta de la casa (Acto 1). */
    public static final String N_LEGEND_DONE = "n_legend_done";
    /** Se construyo el corral abandonado (para no construirlo dos veces). */
    public static final String N_FARM_BUILT = "n_farm_built";
    /** El jugador llego al corral siguiendo a Nico (Acto 2). */
    public static final String N_ARRIVED_CORRAL = "n_arrived_corral";
    /** Se investigo el corral y aparecio el Pomberito (Acto 2). */
    public static final String N_CLUE_FOUND = "n_clue_found";
    /** Comienza la persecucion final: el Pomberito pasa a estado agresivo (Acto 5). */
    public static final String D5_CHASE = "d5_chase";

    private StoryFlags() {
    }
}
