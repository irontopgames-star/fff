package com.pomberito.quest;

import net.minecraft.server.level.ServerPlayer;

import java.util.List;
import java.util.function.Consumer;

/**
 * Una mision: un titulo, objetivos que se cumplen en orden y algo que ocurre al completarla.
 */
public record Quest(String id, String titleKey, List<Objective> objectives, Consumer<ServerPlayer> onComplete) {
}
