package com.pomberito.client;

import com.pomberito.PomberitoMod;
import com.pomberito.client.render.CorpseRenderer;
import com.pomberito.client.render.StoryNpcRenderer;
import com.pomberito.entity.BaseStoryNpc;
import com.pomberito.registry.ModEntities;
import net.minecraft.world.entity.EntityType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.RegistryObject;

/**
 * Eventos del bus del mod que solo existen en el cliente: renderizadores y HUD.
 */
@Mod.EventBusSubscriber(modid = PomberitoMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientModEvents {

    private ClientModEvents() {
    }

    @SubscribeEvent
    public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        registerNpc(event, ModEntities.NICO, "nico");
        registerNpc(event, ModEntities.POMBERITO, "pomberito");
        registerNpc(event, ModEntities.ANCIANO, "anciano");
        registerNpc(event, ModEntities.CRIATURA, "criatura_del_monte");
        event.registerEntityRenderer(ModEntities.CORPSE.get(), CorpseRenderer::new);
    }

    @SubscribeEvent
    public static void onRegisterOverlays(RegisterGuiOverlaysEvent event) {
        // Primero las barras y fundidos; el dialogo se dibuja encima para que se lea siempre
        event.registerAboveAll("cinematic", CinematicOverlay.INSTANCE);
        event.registerAboveAll("quest", QuestOverlay.INSTANCE);
        event.registerAboveAll("dialogue", DialogueOverlay.INSTANCE);
    }

    private static <T extends BaseStoryNpc> void registerNpc(
            EntityRenderersEvent.RegisterRenderers event, RegistryObject<EntityType<T>> type, String modelName) {
        event.registerEntityRenderer(type.get(), context -> new StoryNpcRenderer<T>(context, modelName));
    }
}
