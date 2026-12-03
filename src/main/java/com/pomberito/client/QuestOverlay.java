package com.pomberito.client;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;

import java.util.List;

/**
 * Cartel de la mision en curso, arriba a la izquierda. Se oculta durante las cinematicas con camara.
 */
public final class QuestOverlay implements IGuiOverlay {
    public static final QuestOverlay INSTANCE = new QuestOverlay();

    private static final int MAX_TEXT_WIDTH = 220;

    private QuestOverlay() {
    }

    @Override
    public void render(ForgeGui gui, GuiGraphics graphics, float partialTick, int screenWidth, int screenHeight) {
        if (!ClientQuestState.isActive() || CinematicClient.isCameraActive()) {
            return;
        }
        Font font = gui.getFont();
        Component header = Component.translatable("quest.pomberito.header").withStyle(ChatFormatting.BOLD);
        Component title = Component.translatable(ClientQuestState.getTitleKey());
        Component objective = Component.literal("\u2022 ")
                .append(Component.translatable(ClientQuestState.getObjectiveKey()));
        List<FormattedCharSequence> objectiveLines = font.split(objective, MAX_TEXT_WIDTH);

        int width = Math.max(font.width(header), font.width(title));
        for (FormattedCharSequence line : objectiveLines) {
            width = Math.max(width, font.width(line));
        }
        int lineHeight = font.lineHeight + 2;
        int x = 8;
        int y = 8;
        int height = (2 + objectiveLines.size()) * lineHeight + 4;

        graphics.fill(x - 4, y - 4, x + width + 6, y - 4 + height + 4, 0x90000000);
        graphics.drawString(font, header, x, y, 0xE0A030, true);
        y += lineHeight;
        graphics.drawString(font, title, x, y, 0xFFFFFF, true);
        y += lineHeight;
        for (FormattedCharSequence line : objectiveLines) {
            graphics.drawString(font, line, x, y, 0xCFCFCF, true);
            y += lineHeight;
        }
    }
}
