package com.pomberito.scene;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Registro de todas las escenas del mod.
 */
public final class SceneLibrary {
    private static final Map<String, Scene> SCENES = new LinkedHashMap<>();

    private SceneLibrary() {
    }

    public static void bootstrap() {
        if (!SCENES.isEmpty()) {
            return;
        }
        register(NightScenes.door());
        register(NightScenes.guide());
        register(NightScenes.corral());
        register(TestScenes.camera());
    }

    public static void register(Scene scene) {
        SCENES.put(scene.getId(), scene);
    }

    public static Scene get(String id) {
        return SCENES.get(id);
    }

    public static Collection<String> ids() {
        return Collections.unmodifiableCollection(SCENES.keySet());
    }
}
