package com.pomberito.registry;

import com.pomberito.PomberitoMod;
import com.pomberito.entity.AncianoEntity;
import com.pomberito.entity.BaseStoryNpc;
import com.pomberito.entity.CorpseEntity;
import com.pomberito.entity.CriaturaDelMonteEntity;
import com.pomberito.entity.NicoEntity;
import com.pomberito.entity.PomberitoEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Registro de las entidades del mod.
 */
public final class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, PomberitoMod.MODID);

    public static final RegistryObject<EntityType<NicoEntity>> NICO =
            register("nico", NicoEntity::new, 0.6F, 1.8F);

    public static final RegistryObject<EntityType<PomberitoEntity>> POMBERITO =
            register("pomberito", PomberitoEntity::new, 0.5F, 1.05F);

    public static final RegistryObject<EntityType<AncianoEntity>> ANCIANO =
            register("anciano", AncianoEntity::new, 0.6F, 1.8F);

    public static final RegistryObject<EntityType<CriaturaDelMonteEntity>> CRIATURA =
            register("criatura_del_monte", CriaturaDelMonteEntity::new, 1.8F, 5.4F);

    /** Cadaver de un animal (utileria de escenas de terror). */
    public static final RegistryObject<EntityType<CorpseEntity>> CORPSE =
            ENTITIES.register("corpse", () -> EntityType.Builder.of(CorpseEntity::new, MobCategory.MISC)
                    .sized(1.0F, 0.6F)
                    .clientTrackingRange(10)
                    .build(PomberitoMod.MODID + ":corpse"));

    private ModEntities() {
    }

    private static <T extends BaseStoryNpc> RegistryObject<EntityType<T>> register(
            String name, EntityType.EntityFactory<T> factory, float width, float height) {
        return ENTITIES.register(name, () -> EntityType.Builder.of(factory, MobCategory.CREATURE)
                .sized(width, height)
                .clientTrackingRange(10)
                .build(PomberitoMod.MODID + ":" + name));
    }
}
