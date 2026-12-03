package com.pomberito.registry;

import com.pomberito.PomberitoMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Sonidos propios del mod. Cada sonido se declara aca y en assets/pomberito/sounds.json.
 * Ver docs/SONIDOS.md para agregar o cambiar un sonido.
 */
public final class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUNDS =
            DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, PomberitoMod.MODID);

    /** El silbido del Pomberito. */
    public static final RegistryObject<SoundEvent> WHISTLE = register("whistle");

    private ModSounds() {
    }

    private static RegistryObject<SoundEvent> register(String name) {
        return SOUNDS.register(name,
                () -> SoundEvent.createVariableRangeEvent(new ResourceLocation(PomberitoMod.MODID, name)));
    }
}
