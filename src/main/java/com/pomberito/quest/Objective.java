package com.pomberito.quest;

import com.pomberito.story.StoryState;
import net.minecraft.server.level.ServerPlayer;

/**
 * Un objetivo de una mision: un texto para mostrar en pantalla y una condicion que el servidor revisa.
 */
public interface Objective {

    /** Clave de idioma del texto que se muestra en el cartel de la mision. */
    String textKey();

    boolean isComplete(ServerPlayer player, StoryState state);
}
