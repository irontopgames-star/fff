package com.pomberito.anim;

import java.util.Optional;

/**
 * Estados de animacion "de bucle" de los NPC. Se sincronizan servidor -> cliente.
 * El id de cada estado es el sufijo del nombre de la animacion en el archivo .animation.json:
 * "animation.<modelo>.<id>".
 */
public enum AnimState {
    /** El cliente elige solo entre idle y walk segun si la entidad se mueve. */
    AUTO("auto"),
    IDLE("idle"),
    WALK("walk"),
    RUN("run"),
    SIT("sit"),
    SLEEP("sleep"),
    CRY("cry"),
    STARE("stare"),
    HIDE("hide"),
    CRAWL("crawl"),
    CEILING_WALK("ceiling_walk"),
    CROUCH("crouch"),
    OBSERVE("observe"),
    BACK_AWAY("back_away"),
    TREMBLE("tremble"),
    CHASE("chase");

    private final String id;

    AnimState(String id) {
        this.id = id;
    }

    public String getId() {
        return id;
    }

    public static Optional<AnimState> byId(String id) {
        for (AnimState state : values()) {
            if (state.id.equalsIgnoreCase(id)) {
                return Optional.of(state);
            }
        }
        return Optional.empty();
    }

    public static AnimState byOrdinal(int ordinal) {
        AnimState[] all = values();
        return ordinal >= 0 && ordinal < all.length ? all[ordinal] : AUTO;
    }
}
