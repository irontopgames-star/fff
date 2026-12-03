package com.pomberito.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;

/**
 * Barras negras de cine (mientras la camara cinematografica esta activa) y fundidos a negro.
 */
public final class CinematicOverlay implements IGuiOverlay {
    public static final CinematicOverlay INSTANCE = new CinematicOverlay();

    private CinematicOverlay() {
    }

    @Override
    public void render(ForgeGui gui, GuiGraphics graphics, float partialTick, int screenWidth, int screenHeight) {
        float bars = CinematicClient.getLetterboxProgress(partialTick);
        if (bars > 0.001F) {
            int barHeight = (int) (screenHeight * CinematicClient.getLetterboxFraction() * bars);
            graphics.fill(0, 0, screenWidth, barHeight, 0xFF000000);
            graphics.fill(0, screenHeight - barHeight, screenWidth, screenHeight, 0xFF000000);
        }

        float fade = CinematicClient.getFadeAlpha(partialTick);
        int alpha = (int) (fade * 255.0F);
        if (alpha >= 4) {
            graphics.fill(0, 0, screenWidth, screenHeight, alpha << 24);
        }
    }
}
