package com.pomberito.quest;

import com.pomberito.network.ModNetwork;
import com.pomberito.network.QuestPacket;
import com.pomberito.story.StoryState;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;

/**
 * Maneja la mision en curso: la guarda en el progreso del mundo, revisa sus objetivos
 * y mantiene actualizado el cartel de mision en la pantalla del jugador.
 */
public final class QuestManager {

    private QuestManager() {
    }

    /** Empieza una mision (reemplaza a la que hubiera en curso). */
    public static void start(ServerPlayer player, String questId) {
        MinecraftServer server = player.getServer();
        Quest quest = Quests.get(questId);
        if (server == null || quest == null) {
            return;
        }
        StoryState state = StoryState.get(server);
        state.setQuest(questId, 0);
        sync(player, state);
    }

    /** Revisa si se cumplio el objetivo actual (se llama cada medio segundo). */
    public static void tick(MinecraftServer server) {
        StoryState state = StoryState.get(server);
        String id = state.getQuestId();
        if (id == null) {
            return;
        }
        Quest quest = Quests.get(id);
        if (quest == null) {
            state.clearQuest();
            return;
        }
        List<ServerPlayer> players = server.getPlayerList().getPlayers();
        if (players.isEmpty()) {
            return;
        }
        ServerPlayer player = players.get(0);
        int index = state.getQuestIndex();
        if (index >= quest.objectives().size()) {
            finish(player, state, quest);
            return;
        }
        if (quest.objectives().get(index).isComplete(player, state)) {
            state.setQuestIndex(index + 1);
            if (index + 1 >= quest.objectives().size()) {
                finish(player, state, quest);
            } else {
                sync(player, state);
            }
        }
    }

    private static void finish(ServerPlayer player, StoryState state, Quest quest) {
        state.clearQuest();
        ModNetwork.sendTo(player, new QuestPacket("", ""));
        quest.onComplete().accept(player);
    }

    /** Vuelve a mostrar el cartel de la mision (al entrar al mundo). */
    public static void onLogin(ServerPlayer player) {
        MinecraftServer server = player.getServer();
        if (server != null) {
            sync(player, StoryState.get(server));
        }
    }

    private static void sync(ServerPlayer player, StoryState state) {
        String id = state.getQuestId();
        Quest quest = id == null ? null : Quests.get(id);
        if (quest == null || state.getQuestIndex() >= quest.objectives().size()) {
            ModNetwork.sendTo(player, new QuestPacket("", ""));
            return;
        }
        String objectiveKey = quest.objectives().get(state.getQuestIndex()).textKey();
        ModNetwork.sendTo(player, new QuestPacket(quest.titleKey(), objectiveKey));
    }
}
