package com.pomberito.story;

import com.pomberito.PomberitoMod;
import com.pomberito.cinematic.CinematicManager;
import com.pomberito.dialogue.DialogueManager;
import com.pomberito.quest.QuestManager;
import com.pomberito.scene.SceneRunner;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.server.ServerLifecycleHooks;

/**
 * Reloj del servidor: hace avanzar los dialogos y evalua los acontecimientos.
 */
@Mod.EventBusSubscriber(modid = PomberitoMod.MODID)
public final class StoryTicker {

    private StoryTicker() {
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null) {
            return;
        }
        SceneRunner.tick(server);
        DialogueManager.tick(server);
        if (server.getTickCount() % 10 == 0) {
            EventScheduler.evaluate(server);
            QuestManager.tick(server);
        }
    }

    @SubscribeEvent
    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            QuestManager.onLogin(player);
            SceneRunner.onLogin(player);
        }
    }

    @SubscribeEvent
    public static void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            SceneRunner.onLogout(player);
            CinematicManager.release(player, true);
            DialogueManager.clear(player);
        }
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        SceneRunner.clearAll();
        DialogueManager.clearAll();
    }
}
