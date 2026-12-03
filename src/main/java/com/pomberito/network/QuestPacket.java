package com.pomberito.network;

import com.pomberito.client.ClientQuestState;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Servidor -> cliente: actualiza el cartel de la mision en curso. Textos vacios = ocultar el cartel.
 */
public record QuestPacket(String titleKey, String objectiveKey) {

    public static void encode(QuestPacket msg, FriendlyByteBuf buf) {
        buf.writeUtf(msg.titleKey());
        buf.writeUtf(msg.objectiveKey());
    }

    public static QuestPacket decode(FriendlyByteBuf buf) {
        String titleKey = buf.readUtf();
        String objectiveKey = buf.readUtf();
        return new QuestPacket(titleKey, objectiveKey);
    }

    public static void handle(QuestPacket msg, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> ClientQuestState.set(msg.titleKey(), msg.objectiveKey())));
        context.setPacketHandled(true);
    }
}
