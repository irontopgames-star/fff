package com.pomberito.scene;

/**
 * Un paso de una escena. El motor ejecuta los pasos en orden:
 * start() una vez al comenzar, tick() cada tick hasta que devuelva true, y finish() al terminar
 * (tambien si la escena se cancela a la mitad, para que cada paso deje todo en orden).
 *
 * Los pasos "instantaneos" se escriben como lambda: ctx -> { ...; return true; }
 */
@FunctionalInterface
public interface SceneStep {

    default void start(SceneContext ctx) {
    }

    /** @return true cuando el paso termino. */
    boolean tick(SceneContext ctx);

    default void finish(SceneContext ctx) {
    }
}
