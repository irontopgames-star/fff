package com.pomberito.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.pomberito.entity.CorpseEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Dibuja un cadaver: usa el renderizador del animal verdadero con un "doble" del animal (que nunca existe
 * en el mundo) al que se le fija el estado de muerte. Minecraft lo dibuja entonces tumbado de costado y con
 * tinte rojo, igual que en la animacion de muerte, pero sin que termine nunca.
 */
public class CorpseRenderer extends EntityRenderer<CorpseEntity> {
    private final Map<String, LivingEntity> doubles = new HashMap<>();

    public CorpseRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.0F;
    }

    @Override
    public void render(CorpseEntity corpse, float entityYaw, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffer, int packedLight) {
        LivingEntity animal = doubleFor(corpse.getKind());
        if (animal == null) {
            return;
        }
        float yaw = corpse.getYRot();

        animal.setPos(corpse.getX(), corpse.getY(), corpse.getZ());
        animal.xo = corpse.getX();
        animal.yo = corpse.getY();
        animal.zo = corpse.getZ();
        animal.xOld = corpse.getX();
        animal.yOld = corpse.getY();
        animal.zOld = corpse.getZ();
        animal.setYRot(yaw);
        animal.yRotO = yaw;
        animal.yBodyRot = yaw;
        animal.yBodyRotO = yaw;
        animal.yHeadRot = yaw;
        animal.yHeadRotO = yaw;
        animal.setXRot(0.0F);
        animal.xRotO = 0.0F;
        animal.deathTime = 20; // animacion de muerte completa: tumbado de costado y con tinte rojo
        animal.hurtTime = 0;

        // La posicion ya esta aplicada en poseStack, por eso se dibuja en (0, 0, 0)
        Minecraft.getInstance().getEntityRenderDispatcher()
                .render(animal, 0.0D, 0.0D, 0.0D, yaw, partialTick, poseStack, buffer, packedLight);
    }

    private LivingEntity doubleFor(String kind) {
        LivingEntity existing = doubles.get(kind);
        if (existing != null) {
            return existing;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            return null;
        }

        LivingEntity animal = null;
        Optional<EntityType<?>> type = EntityType.byString(kind);
        if (type.isPresent()) {
            Entity created = type.get().create(minecraft.level);
            if (created instanceof LivingEntity living) {
                animal = living;
            }
        }
        if (animal == null) {
            // Tipo desconocido: se usa una vaca
            Entity fallback = EntityType.COW.create(minecraft.level);
            if (fallback instanceof LivingEntity living) {
                animal = living;
            }
        }
        if (animal == null) {
            return null;
        }
        animal.setHealth(0.0F);
        doubles.put(kind, animal);
        return animal;
    }

    @Override
    public ResourceLocation getTextureLocation(CorpseEntity corpse) {
        return new ResourceLocation("minecraft", "textures/entity/cow/cow.png");
    }
}
