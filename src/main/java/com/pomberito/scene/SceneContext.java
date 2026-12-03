package com.pomberito.scene;

import com.pomberito.entity.BaseStoryNpc;
import com.pomberito.story.StoryState;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Datos compartidos por todos los pasos de una escena en ejecucion:
 * el jugador, los "actores" (personajes por nombre) y cuales estan bajo control de la escena.
 *
 * Un actor se nombra por su modelo ("nico", "pomberito", "anciano", "criatura_del_monte") o por
 * el nombre con que lo registro un paso de aparicion.
 */
public final class SceneContext {
    private final MinecraftServer server;
    private final UUID playerId;
    private final Map<String, UUID> actors = new HashMap<>();
    private final Set<UUID> controlled = new HashSet<>();

    public SceneContext(MinecraftServer server, ServerPlayer player) {
        this.server = server;
        this.playerId = player.getUUID();
    }

    public MinecraftServer server() {
        return server;
    }

    /** El jugador de la escena (se busca de nuevo cada vez, porque el objeto cambia si el jugador revive). */
    public ServerPlayer player() {
        ServerPlayer player = server.getPlayerList().getPlayer(playerId);
        if (player == null) {
            throw new IllegalStateException("El jugador de la escena ya no esta conectado");
        }
        return player;
    }

    /** El jugador si sigue conectado, o null. */
    public ServerPlayer playerOrNull() {
        return server.getPlayerList().getPlayer(playerId);
    }

    public ServerLevel level() {
        return player().serverLevel();
    }

    public StoryState story() {
        return StoryState.get(server);
    }

    /** Busca un personaje por nombre: primero los ya registrados, si no el mas cercano al jugador. */
    public Optional<BaseStoryNpc> actor(String name) {
        ServerLevel level = level();
        UUID id = actors.get(name);
        if (id != null) {
            Entity entity = level.getEntity(id);
            if (entity instanceof BaseStoryNpc npc && npc.isAlive()) {
                return Optional.of(npc);
            }
        }
        ServerPlayer player = player();
        List<BaseStoryNpc> found = level.getEntitiesOfClass(BaseStoryNpc.class,
                player.getBoundingBox().inflate(96.0D),
                npc -> npc.getModelName().equals(name) && npc.isAlive());
        Optional<BaseStoryNpc> best = found.stream()
                .min(Comparator.comparingDouble(npc -> npc.distanceToSqr(player)));
        best.ifPresent(npc -> actors.put(name, npc.getUUID()));
        return best;
    }

    public void registerActor(String name, BaseStoryNpc npc) {
        actors.put(name, npc.getUUID());
    }

    /** Pone al personaje bajo control de la escena (su IA normal se apaga). */
    public Optional<BaseStoryNpc> control(String name) {
        Optional<BaseStoryNpc> npc = actor(name);
        npc.ifPresent(this::control);
        return npc;
    }

    public void control(BaseStoryNpc npc) {
        npc.setCinematic(true);
        controlled.add(npc.getUUID());
    }

    public void release(String name) {
        actor(name).ifPresent(npc -> {
            npc.setCinematic(false);
            controlled.remove(npc.getUUID());
        });
    }

    /** Devuelve a la IA normal a todos los personajes que la escena tenia controlados. */
    public void releaseAll() {
        ServerPlayer player = playerOrNull();
        if (player != null) {
            ServerLevel level = player.serverLevel();
            for (UUID id : controlled) {
                Entity entity = level.getEntity(id);
                if (entity instanceof BaseStoryNpc npc) {
                    npc.setCinematic(false);
                }
            }
        }
        controlled.clear();
    }
}
