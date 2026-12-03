package com.pomberito.entity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;

/**
 * Cadaver de un animal: una "utileria" inmovil que se dibuja con el modelo real del animal
 * (vaca, oveja, cerdo, gallina...) tumbado de costado en el suelo y con tinte rojo, como en
 * la animacion de muerte de Minecraft pero permanente. No suelta nada, no hace ruido, no se puede
 * golpear ni empujar, y no desaparece.
 *
 * El tipo de animal se guarda como texto ("minecraft:cow") y el cliente lo usa para elegir el modelo.
 */
public class CorpseEntity extends PathfinderMob {
    private static final EntityDataAccessor<String> DATA_KIND =
            SynchedEntityData.defineId(CorpseEntity.class, EntityDataSerializers.STRING);

    public CorpseEntity(EntityType<? extends CorpseEntity> type, Level level) {
        super(type, level);
        this.setNoAi(true);
        this.setInvulnerable(true);
        this.setNoGravity(true);
        this.setSilent(true);
        this.setPersistenceRequired();
    }

    public static AttributeSupplier.Builder buildAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 10.0D);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_KIND, "minecraft:cow");
    }

    /** Id del animal que se dibuja, por ejemplo "minecraft:cow". */
    public String getKind() {
        return this.entityData.get(DATA_KIND);
    }

    public void setKind(String kind) {
        this.entityData.set(DATA_KIND, kind);
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("CorpseKind", getKind());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("CorpseKind")) {
            setKind(tag.getString("CorpseKind"));
        }
    }
}
