package com.pomberito.network;

import com.pomberito.client.ClientDialogueState;
import com.pomberito.dialogue.Speaker;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Servidor -> cliente: muestra una linea de dialogo abajo en pantalla.
 */
public record DialoguePacket(Speaker speaker, String textKey, int durationTicks) {

    public static void encode(DialoguePacket msg, FriendlyByteBuf buf) {
        buf.writeEnum(msg.speaker());
        buf.writeUtf(msg.textKey());
        buf.writeVarInt(msg.durationTicks());
    }

    public static DialoguePacket decode(FriendlyByteBuf buf) {
        Speaker speaker = buf.readEnum(Speaker.class);
        String textKey = buf.readUtf();
        int durationTicks = buf.readVarInt();
        return new DialoguePacket(speaker, textKey, durationTicks);
    }

    public static void handle(DialoguePacket msg, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> ClientDialogueState.show(msg.speaker(), msg.textKey(), msg.durationTicks())));
        context.setPacketHandled(true);
    }
}
