package com.pomberito.dialogue;

import java.util.Optional;

/**
 * Quien habla en un dialogo automatico. El nombre mostrado sale de la clave de idioma.
 */
public enum Speaker {
    NICO("nico", "speaker.pomberito.nico", 0x6FC3FF),
    POMBERITO("pomberito", "speaker.pomberito.pomberito", 0xE6B466),
    ANCIANO("anciano", "speaker.pomberito.anciano", 0xC9C9C9),
    DESCONOCIDO("desconocido", "speaker.pomberito.desconocido", 0xB04040);

    private final String id;
    private final String langKey;
    private final int color;

    Speaker(String id, String langKey, int color) {
        this.id = id;
        this.langKey = langKey;
        this.color = color;
    }

    public String getId() {
        return id;
    }

    public String getLangKey() {
        return langKey;
    }

    /** Color RGB (sin alfa) del nombre. */
    public int getColor() {
        return color;
    }

    public static Optional<Speaker> byId(String id) {
        for (Speaker speaker : values()) {
            if (speaker.id.equalsIgnoreCase(id)) {
                return Optional.of(speaker);
            }
        }
        return Optional.empty();
    }
}
