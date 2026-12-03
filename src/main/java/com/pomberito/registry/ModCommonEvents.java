package com.pomberito.registry;

import com.pomberito.PomberitoMod;
import com.pomberito.entity.AncianoEntity;
import com.pomberito.entity.CorpseEntity;
import com.pomberito.entity.CriaturaDelMonteEntity;
import com.pomberito.entity.NicoEntity;
import com.pomberito.entity.PomberitoEntity;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Eventos del bus del mod (comunes a cliente y servidor).
 */
@Mod.EventBusSubscriber(modid = PomberitoMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ModCommonEvents {

    private ModCommonEvents() {
    }

    @SubscribeEvent
    public static void onAttributes(EntityAttributeCreationEvent event) {
        event.put(ModEntities.NICO.get(), NicoEntity.buildAttributes().build());
        event.put(ModEntities.POMBERITO.get(), PomberitoEntity.buildAttributes().build());
        event.put(ModEntities.ANCIANO.get(), AncianoEntity.buildAttributes().build());
        event.put(ModEntities.CRIATURA.get(), CriaturaDelMonteEntity.buildAttributes().build());
        event.put(ModEntities.CORPSE.get(), CorpseEntity.buildAttributes().build());
    }
}
