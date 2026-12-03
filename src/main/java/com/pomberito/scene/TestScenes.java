package com.pomberito.scene;

import com.pomberito.dialogue.Speaker;

import java.util.List;

/**
 * Escenas de prueba para verificar la camara, el bloqueo del jugador y los fundidos.
 * Se ejecutan con: /pomberito scene play test_camera
 */
public final class TestScenes {

    private TestScenes() {
    }

    public static Scene camera() {
        return Scene.of("test_camera", () -> List.of(
                Steps.lock(true),

                // Pantalla a negro y, mientras esta en negro, se corta a la camara
                Steps.fade(10, 5, 15),

                // Plano 1: por detras del jugador, acercandose despacio, mirandolo
                Steps.camera(
                        Targets.offset(Targets.behindPlayer(6.0D), 0.0D, 2.5D, 0.0D),
                        Targets.offset(Targets.behindPlayer(3.0D), 0.0D, 2.0D, 0.0D),
                        Targets.playerEyes(), Targets.playerEyes(), 80, true),

                // Plano 2: de frente, y la mirada se mueve del jugador a Nico (o al jugador si no hay Nico)
                Steps.camera(
                        Targets.offset(Targets.aheadOfPlayer(6.0D), 0.0D, 1.6D, 0.0D),
                        Targets.offset(Targets.aheadOfPlayer(4.0D), 0.0D, 1.6D, 0.0D),
                        Targets.playerEyes(), Targets.actorEyes("nico"), 80, true),

                Steps.dialogue(Speaker.NICO, "d1.nico_01", 2.5F),

                // Corte a negro, se devuelve la camara y se libera al jugador
                Steps.fade(10, 5, 10),
                Steps.cameraEnd(),
                Steps.lock(false)))
                .restartable(false);
    }
}
