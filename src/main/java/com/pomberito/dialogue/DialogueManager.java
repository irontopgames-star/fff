package com.pomberito.dialogue;

import com.pomberito.entity.BaseStoryNpc;
import com.pomberito.network.DialoguePacket;
import com.pomberito.network.ModNetwork;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

import java.util.ArrayDeque;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Cola de dialogos automaticos por jugador (lado servidor).
 *
 * Cada linea: se envia al cliente (que la dibuja abajo en pantalla), y mientras dura,
 * el NPC que habla (si esta cerca) tiene activada la animacion de hablar.
 * No hay respuestas ni menus: el jugador solo escucha.
 */
public final class DialogueManager {
    /** Pausa entre una linea y la siguiente. */
    private static final int GAP_TICKS = 12;

    private static final Map<UUID, Track> TRACKS = new HashMap<>();

    private DialogueManager() {
    }

    private static final class Track {
        private final Deque<DialogueLine> queue = new ArrayDeque<>();
        private DialogueLine current;
        private int remaining;
        private int gap;
        private UUID speakerEntity;
    }

    /** Agrega lineas al final de la cola del jugador. */
    public static void play(ServerPlayer player, List<DialogueLine> lines) {
        Track track = TRACKS.computeIfAbsent(player.getUUID(), id -> new Track());
        track.queue.addAll(lines);
    }

    /** true mientras al jugador le quedan lineas por mostrar (o la ultima todavia se esta mostrando). */
    public static boolean isBusy(ServerPlayer player) {
        return TRACKS.containsKey(player.getUUID());
    }

    /** Corta cualquier dialogo en curso y vacia la cola del jugador. */
    public static void clear(ServerPlayer player) {
        Track track = TRACKS.remove(player.getUUID());
        if (track != null) {
            stopTalking(player, track);
        }
    }

    public static void clearAll() {
        TRACKS.clear();
    }

    public static void tick(MinecraftServer server) {
        if (TRACKS.isEmpty()) {
            return;
        }
        Iterator<Map.Entry<UUID, Track>> it = TRACKS.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, Track> entry = it.next();
            Track track = entry.getValue();
            ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
            if (player == null) {
                it.remove();
                continue;
            }

            if (track.current != null) {
                track.remaining--;
                if (track.remaining <= 0) {
                    stopTalking(player, track);
                    track.current = null;
                    track.gap = GAP_TICKS;
                }
                continue;
            }

            if (track.gap > 0) {
                track.gap--;
                continue;
            }

            DialogueLine next = track.queue.poll();
            if (next == null) {
                it.remove();
                continue;
            }
            start(player, track, next);
        }
    }

    private static void start(ServerPlayer player, Track track, DialogueLine line) {
        Optional<BaseStoryNpc> npc = findSpeaker(player, line.speaker());
        if (npc.isPresent()) {
            npc.get().setTalking(true);
            track.speakerEntity = npc.get().getUUID();
        }
        ModNetwork.sendTo(player, new DialoguePacket(line.speaker(), line.textKey(), line.durationTicks()));
        track.current = line;
        track.remaining = line.durationTicks();
    }

    private static Optional<BaseStoryNpc> findSpeaker(ServerPlayer player, Speaker speaker) {
        return player.serverLevel()
                .getEntitiesOfClass(BaseStoryNpc.class, player.getBoundingBox().inflate(48.0D),
                        npc -> npc.getSpeaker() == speaker && npc.isAlive())
                .stream()
                .min(Comparator.comparingDouble(npc -> npc.distanceToSqr(player)));
    }

    private static void stopTalking(ServerPlayer player, Track track) {
        if (track.speakerEntity == null) {
            return;
        }
        Entity entity = player.serverLevel().getEntity(track.speakerEntity);
        if (entity instanceof BaseStoryNpc npc) {
            npc.setTalking(false);
        }
        track.speakerEntity = null;
    }
}
