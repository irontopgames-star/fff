package com.pomberito.story;

/**
 * Fase general de la historia.
 */
public enum StoryPhase {
    /** La historia todavia no empezo. */
    NOT_STARTED,
    /** Transcurre el dia actual. */
    DAY,
    /** Transcurre la noche del dia actual (acontecimiento nocturno). */
    NIGHT,
    /** La historia termino. */
    ENDED
}
