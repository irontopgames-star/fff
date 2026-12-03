package com.pomberito.client.render;

import com.pomberito.PomberitoMod;
import com.pomberito.entity.BaseStoryNpc;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/**
 * Renderizador GeckoLib comun a todos los personajes.
 *
 * Archivos que busca para el modelo "nico" (igual para los demas):
 *   assets/pomberito/geo/entity/nico.geo.json
 *   assets/pomberito/animations/entity/nico.animation.json
 *   assets/pomberito/textures/entity/nico.png
 */
public class StoryNpcRenderer<T extends BaseStoryNpc> extends GeoEntityRenderer<T> {

    public StoryNpcRenderer(EntityRendererProvider.Context context, String modelName) {
        super(context, new DefaultedEntityGeoModel<>(new ResourceLocation(PomberitoMod.MODID, modelName)));
        this.shadowRadius = 0.4F;
    }
}
