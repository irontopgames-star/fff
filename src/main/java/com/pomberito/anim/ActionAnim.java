package com.pomberito.anim;

import java.util.Optional;

/**
 * Animaciones de "una sola vez" que se disparan desde un evento narrativo
 * (GeckoLib triggerAnim). El id es el sufijo del nombre en el .animation.json.
 *
 * ticks = duracion de la animacion (20 ticks = 1 segundo). Las escenas la usan para saber cuando
 * termino (el servidor no ve la animacion). Tiene que coincidir con "animation_length" del
 * .animation.json: si cambias el largo en Blockbench, cambialo aca tambien
 * (python3 tools/check_animations.py lo verifica).
 */
public enum ActionAnim {
    SURPRISED("surprised", 16),
    POINT("point", 32),
    SCARED("scared", 24),
    SCREAM("scream", 28),
    ATTACK("attack", 12),
    JUMP("jump", 14),
    EAT("eat", 32),
    LAUGH("laugh", 40),
    TURN_HEAD("turn_head", 60),
    TRANSFORM("transform", 60),
    ROAR("roar", 40);

    private final String id;
    private final int ticks;

    ActionAnim(String id, int ticks) {
        this.id = id;
        this.ticks = ticks;
    }

    public String getId() {
        return id;
    }

    public int getTicks() {
        return ticks;
    }

    public static Optional<ActionAnim> byId(String id) {
        for (ActionAnim action : values()) {
            if (action.id.equalsIgnoreCase(id)) {
                return Optional.of(action);
            }
        }
        return Optional.empty();
    }
}
