package com.pomberito.quest;

import com.pomberito.story.StoryFlags;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Todas las misiones de la historia.
 */
public final class Quests {
    private static final Map<String, Quest> QUESTS = new LinkedHashMap<>();

    private Quests() {
    }

    public static void bootstrap() {
        if (!QUESTS.isEmpty()) {
            return;
        }

        // Acto 2: seguir a Nico hasta el corral e investigar
        register(new Quest("q_rastro", "quest.pomberito.rastro.title",
                List.of(
                        Objectives.flag(StoryFlags.N_ARRIVED_CORRAL, "quest.pomberito.rastro.obj1"),
                        Objectives.flag(StoryFlags.N_CLUE_FOUND, "quest.pomberito.rastro.obj2")),
                player -> QuestManager.start(player, "q_aldea")));

        // Acto 3 (se implementa en la proxima version): buscar al viejo de la aldea
        register(new Quest("q_aldea", "quest.pomberito.aldea.title",
                List.of(Objectives.flag("n_village_done", "quest.pomberito.aldea.obj1")),
                player -> {
                }));
    }

    public static void register(Quest quest) {
        QUESTS.put(quest.id(), quest);
    }

    public static Quest get(String id) {
        return QUESTS.get(id);
    }

    public static Collection<String> ids() {
        return Collections.unmodifiableCollection(QUESTS.keySet());
    }
}
