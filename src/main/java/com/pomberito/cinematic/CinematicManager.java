package com.pomberito.cinematic;

import com.pomberito.PomberitoMod;
import com.pomberito.network.CinematicPacket;
import com.pomberito.network.ModNetwork;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Control de cinematicas del lado servidor: bloqueo del jugador, camara y fundidos.
 * Mientras el jugador esta bloqueado es invulnerable (no puede perder una escena por un golpe).
 */
@Mod.EventBusSubscriber(modid = PomberitoMod.MODID)
public final class CinematicManager {
    private static final Set<UUID> LOCKED = new HashSet<>();
    private static final Set<UUID> CAMERA = new HashSet<>();

    private CinematicManager() {
    }

    public static boolean isLocked(ServerPlayer player) {
        return LOCKED.contains(player.getUUID());
    }

    public static void lock(ServerPlayer player, boolean locked) {
        if (locked) {
            LOCKED.add(player.getUUID());
        } else {
            LOCKED.remove(player.getUUID());
        }
        ModNetwork.sendTo(player, CinematicPacket.lock(locked));
    }

    public static void shot(ServerPlayer player, Vec3 fromPos, Vec3 toPos, Vec3 lookFrom, Vec3 lookTo,
                            int durationTicks, boolean smooth) {
        CAMERA.add(player.getUUID());
        ModNetwork.sendTo(player, CinematicPacket.shot(fromPos, toPos, lookFrom, lookTo, durationTicks, smooth));
    }

    public static void cameraEnd(ServerPlayer player) {
        CAMERA.remove(player.getUUID());
        ModNetwork.sendTo(player, CinematicPacket.cameraEnd());
    }

    public static void fade(ServerPlayer player, int in, int hold, int out) {
        ModNetwork.sendTo(player, CinematicPacket.fade(in, hold, out));
    }

    /**
     * Deja al jugador libre: desbloquea y devuelve la camara si quedaron activas.
     * clearFade = true tambien borra cualquier fundido en curso (se usa al cancelar una escena).
     */
    public static void release(ServerPlayer player, boolean clearFade) {
        if (LOCKED.contains(player.getUUID())) {
            lock(player, false);
        }
        if (CAMERA.contains(player.getUUID())) {
            cameraEnd(player);
        }
        if (clearFade) {
            fade(player, 0, 0, 0);
        }
    }

    public static void clearAll() {
        LOCKED.clear();
        CAMERA.clear();
    }

    @SubscribeEvent
    public static void onAttack(LivingAttackEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && LOCKED.contains(player.getUUID())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        clearAll();
    }
}
