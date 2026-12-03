package com.pomberito;

import com.mojang.logging.LogUtils;
import com.pomberito.network.ModNetwork;
import com.pomberito.quest.Quests;
import com.pomberito.registry.ModEntities;
import com.pomberito.registry.ModSounds;
import com.pomberito.scene.SceneLibrary;
import com.pomberito.story.StoryEvents;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;

/**
 * Punto de entrada del mod "Pomberito - El Horror del Monte".
 */
@Mod(PomberitoMod.MODID)
public class PomberitoMod {
    public static final String MODID = "pomberito";
    public static final Logger LOGGER = LogUtils.getLogger();

    public PomberitoMod() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        ModEntities.ENTITIES.register(modBus);
        ModSounds.SOUNDS.register(modBus);
        modBus.addListener(this::commonSetup);
    }

    private void commonSetup(final FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            ModNetwork.register();
            Quests.bootstrap();
            SceneLibrary.bootstrap();
            StoryEvents.bootstrap();
        });
    }
}
