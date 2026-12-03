package com.pomberito.client;

import com.pomberito.PomberitoMod;
import net.minecraft.client.player.Input;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.MovementInputUpdateEvent;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Eventos del cliente que aplican las cinematicas: bloqueo de controles, camara, HUD y mano.
 */
@Mod.EventBusSubscriber(modid = PomberitoMod.MODID, value = Dist.CLIENT)
public final class CinematicClientEvents {

    private CinematicClientEvents() {
    }

    /** Al principio de cada cuadro: mantiene la mirada fija y mueve la camara cinematografica. */
    @SubscribeEvent
    public static void onRenderTick(TickEvent.RenderTickEvent event) {
        if (event.phase == TickEvent.Phase.START) {
            CinematicClient.onRenderStart(event.renderTickTime);
        }
    }

    /** Jugador bloqueado: no se puede mover. */
    @SubscribeEvent
    public static void onMovementInput(MovementInputUpdateEvent event) {
        if (!CinematicClient.isLocked()) {
            return;
        }
        Input input = event.getInput();
        input.leftImpulse = 0.0F;
        input.forwardImpulse = 0.0F;
        input.up = false;
        input.down = false;
        input.left = false;
        input.right = false;
        input.jumping = false;
        input.shiftKeyDown = false;
    }

    /** Jugador bloqueado: no puede atacar, usar objetos ni romper/colocar bloques. */
    @SubscribeEvent
    public static void onInteraction(InputEvent.InteractionKeyMappingTriggered event) {
        if (CinematicClient.isLocked()) {
            event.setCanceled(true);
            event.setSwingHand(false);
        }
    }

    /** Jugador bloqueado: no puede abrir el inventario ni otros contenedores. */
    @SubscribeEvent
    public static void onScreenOpening(ScreenEvent.Opening event) {
        if (CinematicClient.isLocked() && event.getNewScreen() instanceof AbstractContainerScreen<?>) {
            event.setCanceled(true);
        }
    }

    /** Con la camara cinematografica activa se oculta todo el HUD, salvo los elementos de este mod. */
    @SubscribeEvent
    public static void onRenderOverlay(RenderGuiOverlayEvent.Pre event) {
        if (!CinematicClient.isCameraActive()) {
            return;
        }
        ResourceLocation id = event.getOverlay().id();
        if (!PomberitoMod.MODID.equals(id.getNamespace())) {
            event.setCanceled(true);
        }
    }

    /** Con la camara cinematografica activa no se dibuja la mano del jugador. */
    @SubscribeEvent
    public static void onRenderHand(RenderHandEvent event) {
        if (CinematicClient.isCameraActive()) {
            event.setCanceled(true);
        }
    }
}
