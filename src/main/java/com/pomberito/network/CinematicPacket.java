package com.pomberito.network;

import com.pomberito.client.CinematicClient;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Servidor -> cliente: ordenes de cinematica (bloquear/desbloquear al jugador, planos de camara, fundidos).
 */
public record CinematicPacket(Type type, double[] values, int[] ints) {

    public enum Type {
        LOCK, UNLOCK, SHOT, CAMERA_END, FADE
    }

    private static final double[] NO_DOUBLES = new double[0];
    private static final int[] NO_INTS = new int[0];

    public static CinematicPacket lock(boolean locked) {
        return new CinematicPacket(locked ? Type.LOCK : Type.UNLOCK, NO_DOUBLES, NO_INTS);
    }

    /** Plano de camara: la camara va de fromPos a toPos mientras mira de lookFrom a lookTo. */
    public static CinematicPacket shot(Vec3 fromPos, Vec3 toPos, Vec3 lookFrom, Vec3 lookTo,
                                       int durationTicks, boolean smooth) {
        double[] values = {
                fromPos.x, fromPos.y, fromPos.z,
                toPos.x, toPos.y, toPos.z,
                lookFrom.x, lookFrom.y, lookFrom.z,
                lookTo.x, lookTo.y, lookTo.z
        };
        int[] ints = {durationTicks, smooth ? 1 : 0};
        return new CinematicPacket(Type.SHOT, values, ints);
    }

    public static CinematicPacket cameraEnd() {
        return new CinematicPacket(Type.CAMERA_END, NO_DOUBLES, NO_INTS);
    }

    /** Pantalla a negro (in ticks), se mantiene (hold) y vuelve (out). Todo en 0 = borrar el fundido. */
    public static CinematicPacket fade(int in, int hold, int out) {
        return new CinematicPacket(Type.FADE, NO_DOUBLES, new int[]{in, hold, out});
    }

    public static void encode(CinematicPacket msg, FriendlyByteBuf buf) {
        buf.writeEnum(msg.type());
        buf.writeVarInt(msg.values().length);
        for (double value : msg.values()) {
            buf.writeDouble(value);
        }
        buf.writeVarInt(msg.ints().length);
        for (int value : msg.ints()) {
            buf.writeVarInt(value);
        }
    }

    public static CinematicPacket decode(FriendlyByteBuf buf) {
        Type type = buf.readEnum(Type.class);
        double[] values = new double[buf.readVarInt()];
        for (int i = 0; i < values.length; i++) {
            values[i] = buf.readDouble();
        }
        int[] ints = new int[buf.readVarInt()];
        for (int i = 0; i < ints.length; i++) {
            ints[i] = buf.readVarInt();
        }
        return new CinematicPacket(type, values, ints);
    }

    public static void handle(CinematicPacket msg, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> CinematicClient.handle(msg)));
        context.setPacketHandled(true);
    }
}
