package com.pomberito.client;

import com.pomberito.dialogue.Speaker;

/**
 * Estado del dialogo que se esta mostrando en pantalla (solo cliente).
 */
public final class ClientDialogueState {
    private static Speaker speaker = Speaker.NICO;
    private static String textKey = "";
    private static int remaining = 0;
    private static int elapsed = 0;

    private ClientDialogueState() {
    }

    public static void show(Speaker newSpeaker, String newTextKey, int durationTicks) {
        speaker = newSpeaker;
        textKey = newTextKey;
        remaining = Math.max(1, durationTicks);
        elapsed = 0;
    }

    public static void tick() {
        if (remaining > 0) {
            remaining--;
            elapsed++;
        }
    }

    public static void clear() {
        remaining = 0;
        elapsed = 0;
        textKey = "";
    }

    public static boolean isActive() {
        return remaining > 0 && !textKey.isEmpty();
    }

    public static Speaker getSpeaker() {
        return speaker;
    }

    public static String getTextKey() {
        return textKey;
    }

    public static int getRemaining() {
        return remaining;
    }

    public static int getElapsed() {
        return elapsed;
    }
}
