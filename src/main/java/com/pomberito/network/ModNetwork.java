package com.pomberito.network;

import com.pomberito.PomberitoMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

/**
 * Canal de red del mod.
 */
public final class ModNetwork {
    private static final String PROTOCOL_VERSION = "1";

    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(PomberitoMod.MODID, "main"),
            () -> PROTOCOL_VERSION,
            PROTOCOL_VERSION::equals,
            PROTOCOL_VERSION::equals);

    private static boolean registered = false;

    private ModNetwork() {
    }

    public static void register() {
        if (registered) {
            return;
        }
        registered = true;
        int id = 0;
        CHANNEL.registerMessage(id++, DialoguePacket.class,
                DialoguePacket::encode, DialoguePacket::decode, DialoguePacket::handle);
        CHANNEL.registerMessage(id++, CinematicPacket.class,
                CinematicPacket::encode, CinematicPacket::decode, CinematicPacket::handle);
        CHANNEL.registerMessage(id++, QuestPacket.class,
                QuestPacket::encode, QuestPacket::decode, QuestPacket::handle);
    }

    public static void sendTo(ServerPlayer player, Object message) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), message);
    }
}
