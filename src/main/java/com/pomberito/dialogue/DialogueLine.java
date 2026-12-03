package com.pomberito.dialogue;

/**
 * Una linea de dialogo automatica.
 *
 * @param speaker       quien habla
 * @param textKey       clave de idioma completa (dialogue.pomberito.*)
 * @param durationTicks cuanto tiempo se muestra (20 ticks = 1 segundo)
 */
public record DialogueLine(Speaker speaker, String textKey, int durationTicks) {

    /**
     * @param key     clave corta, por ejemplo "d1.nico_01" (se completa con el prefijo dialogue.pomberito.)
     * @param seconds duracion en segundos
     */
    public static DialogueLine of(Speaker speaker, String key, float seconds) {
        return new DialogueLine(speaker, "dialogue.pomberito." + key, Math.max(20, Math.round(seconds * 20.0F)));
    }
}
