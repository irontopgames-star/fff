package com.pomberito.client;

/**
 * Mision que se muestra en pantalla (solo cliente).
 */
public final class ClientQuestState {
    private static String titleKey = "";
    private static String objectiveKey = "";

    private ClientQuestState() {
    }

    public static void set(String newTitleKey, String newObjectiveKey) {
        titleKey = newTitleKey;
        objectiveKey = newObjectiveKey;
    }

    public static void clear() {
        titleKey = "";
        objectiveKey = "";
    }

    public static boolean isActive() {
        return !titleKey.isEmpty() && !objectiveKey.isEmpty();
    }

    public static String getTitleKey() {
        return titleKey;
    }

    public static String getObjectiveKey() {
        return objectiveKey;
    }
}
