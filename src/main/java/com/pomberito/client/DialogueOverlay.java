package com.pomberito.client;

import com.pomberito.dialogue.Speaker;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;

import java.util.List;

/**
 * Dibuja el dialogo automatico en la parte inferior de la pantalla:
 * nombre del personaje (con su color) y el texto, con aparicion y desvanecimiento suaves.
 */
public final class DialogueOverlay implements IGuiOverlay {
    public static final DialogueOverlay INSTANCE = new DialogueOverlay();

    private static final float FADE_TICKS = 8.0F;

    private DialogueOverlay() {
    }

    @Override
    public void render(ForgeGui gui, GuiGraphics graphics, float partialTick, int screenWidth, int screenHeight) {
        if (!ClientDialogueState.isActive()) {
            return;
        }

        float elapsed = ClientDialogueState.getElapsed() + partialTick;
        float remaining = ClientDialogueState.getRemaining() - partialTick;
        float alpha = Mth.clamp(Math.min(elapsed, remaining) / FADE_TICKS, 0.0F, 1.0F);
        int a = (int) (alpha * 255.0F);
        if (a < 8) {
            return;
        }

        Font font = gui.getFont();
        Speaker speaker = ClientDialogueState.getSpeaker();
        Component name = Component.translatable(speaker.getLangKey()).withStyle(ChatFormatting.BOLD);

        int maxTextWidth = Math.min(screenWidth - 60, 340);
        List<FormattedCharSequence> lines =
                font.split(Component.translatable(ClientDialogueState.getTextKey()), maxTextWidth);

        int textWidth = font.width(name);
        for (FormattedCharSequence line : lines) {
            textWidth = Math.max(textWidth, font.width(line));
        }

        int lineHeight = font.lineHeight + 1;
        int boxWidth = textWidth + 16;
        int boxHeight = (lines.size() + 1) * lineHeight + 12;
        int x = (screenWidth - boxWidth) / 2;
        int bottom = screenHeight - 72;
        int y = bottom - boxHeight;

        graphics.fill(x, y, x + boxWidth, bottom, ((int) (a * 0.6F)) << 24);

        int textX = x + 8;
        int textY = y + 6;
        graphics.drawString(font, name, textX, textY, (a << 24) | speaker.getColor(), true);
        textY += lineHeight;
        for (FormattedCharSequence line : lines) {
            graphics.drawString(font, line, textX, textY, (a << 24) | 0xFFFFFF, true);
            textY += lineHeight;
        }
    }
}
