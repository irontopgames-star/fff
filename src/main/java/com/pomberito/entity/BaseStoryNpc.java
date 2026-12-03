package com.pomberito.entity;

import com.pomberito.PomberitoMod;
import com.pomberito.anim.ActionAnim;
import com.pomberito.anim.AnimState;
import com.pomberito.dialogue.Speaker;
import com.pomberito.story.StoryState;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/**
 * Base de todos los personajes de la historia (Nico, Pomberito, Anciano, criatura final).
 *
 * Animaciones con GeckoLib, en tres controladores independientes:
 *  - "locomotion": animaciones de bucle segun {@link AnimState} (sincronizado con el servidor).
 *  - "action":     animaciones de una sola vez, disparadas con {@link #playAction(ActionAnim)}.
 *  - "speech":     animacion de hablar, activa mientras {@link #isTalking()}.
 *
 * IMPORTANTE para Blockbench: cada controlador debe mover huesos DISTINTOS
 * (locomotion: piernas/cuerpo, action: brazos/cabeza, speech: cabeza), o se pisan entre si.
 *
 * Modo cinematico: cuando una escena controla al personaje ({@link #setCinematic(boolean)}),
 * toda la IA normal queda apagada y el personaje es invulnerable.
 */
public abstract class BaseStoryNpc extends PathfinderMob implements GeoEntity {
    public static final String LOCOMOTION_CONTROLLER = "locomotion";
    public static final String ACTION_CONTROLLER = "action";
    public static final String SPEECH_CONTROLLER = "speech";

    private static final EntityDataAccessor<Integer> DATA_ANIM_STATE =
            SynchedEntityData.defineId(BaseStoryNpc.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_TALKING =
            SynchedEntityData.defineId(BaseStoryNpc.class, EntityDataSerializers.BOOLEAN);

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final Map<String, RawAnimation> loopCache = new HashMap<>();

    private boolean cinematic = false;
    private boolean wantsRun = false;
    private int cachedDay = 0;
    private int cachedDayAt = -1000;

    protected BaseStoryNpc(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        this.setPersistenceRequired();
        if (this.getNavigation() instanceof GroundPathNavigation navigation) {
            navigation.setCanOpenDoors(true);
            navigation.setCanPassDoors(true);
            navigation.setCanFloat(true);
        }
    }

    // ------------------------------------------------------------------ datos propios de cada personaje

    /** Nombre del modelo: define los archivos geo/animations/textures y el prefijo "animation.<nombre>.". */
    public abstract String getModelName();

    /** Quien aparece como hablante cuando este personaje habla. */
    public abstract Speaker getSpeaker();

    /** Estados de bucle que este personaje tiene realmente en su .animation.json. */
    protected abstract Set<AnimState> supportedStates();

    /** Animaciones de una sola vez que este personaje tiene realmente en su .animation.json. */
    protected abstract Set<ActionAnim> supportedActions();

    /** Si existe la animacion "talk" en su .animation.json. */
    protected boolean supportsTalk() {
        return true;
    }

    // ------------------------------------------------------------------ comportamiento base

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }

    /** true mientras una escena controla al personaje. No se guarda: al recargar el mundo vuelve a la IA normal. */
    public boolean isCinematic() {
        return cinematic;
    }

    public void setCinematic(boolean value) {
        this.cinematic = value;
        if (value) {
            this.getNavigation().stop();
            this.setTarget(null);
            this.wantsRun = false;
        }
    }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return cinematic || super.isInvulnerableTo(source);
    }

    /** Lo usan los objetivos de IA para avisar que el desplazamiento actual es una carrera. */
    public boolean wantsRun() {
        return wantsRun;
    }

    public void setWantsRun(boolean value) {
        this.wantsRun = value;
    }

    /** Jugador mas cercano (hasta 64 bloques), o null. */
    public Player getNearestPlayer() {
        return this.level().getNearestPlayer(this, 64.0D);
    }

    /** Gira al personaje (cuerpo y cabeza) para mirar a un punto. */
    public void faceTowards(Vec3 target) {
        double dx = target.x - this.getX();
        double dz = target.z - this.getZ();
        float yaw = (float) (Mth.atan2(dz, dx) * (180.0D / Math.PI)) - 90.0F;
        this.setYRot(yaw);
        this.setYHeadRot(yaw);
        this.setYBodyRot(yaw);
    }

    /** Dia actual de la historia (0 si no empezo). Solo servidor; se actualiza cada 5 segundos. */
    public int getStoryDay() {
        if (this.level().isClientSide()) {
            return 0;
        }
        if (this.tickCount - cachedDayAt >= 100) {
            MinecraftServer server = this.getServer();
            cachedDay = server != null ? StoryState.get(server).getDay() : 0;
            cachedDayAt = this.tickCount;
        }
        return cachedDay;
    }

    // ------------------------------------------------------------------ estado sincronizado

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_ANIM_STATE, AnimState.AUTO.ordinal());
        this.entityData.define(DATA_TALKING, Boolean.FALSE);
    }

    public AnimState getAnimState() {
        return AnimState.byOrdinal(this.entityData.get(DATA_ANIM_STATE));
    }

    public boolean supportsState(AnimState state) {
        return state == AnimState.AUTO || supportedStates().contains(state);
    }

    public boolean supportsAction(ActionAnim action) {
        return supportedActions().contains(action);
    }

    /** Cambia la animacion de bucle. Solo se acepta si el personaje la tiene. */
    public void setAnimState(AnimState state) {
        if (!supportsState(state)) {
            PomberitoMod.LOGGER.warn("{} no tiene la animacion de estado '{}'", getModelName(), state.getId());
            return;
        }
        this.entityData.set(DATA_ANIM_STATE, state.ordinal());
    }

    public boolean isTalking() {
        return this.entityData.get(DATA_TALKING);
    }

    public void setTalking(boolean talking) {
        this.entityData.set(DATA_TALKING, talking);
    }

    /** Dispara una animacion de una sola vez (solo en el servidor). */
    public boolean playAction(ActionAnim action) {
        if (this.level().isClientSide() || !supportsAction(action)) {
            return false;
        }
        this.triggerAnim(ACTION_CONTROLLER, action.getId());
        return true;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("PomberitoAnimState", getAnimState().getId());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("PomberitoAnimState")) {
            AnimState.byId(tag.getString("PomberitoAnimState"))
                    .filter(this::supportsState)
                    .ifPresent(state -> this.entityData.set(DATA_ANIM_STATE, state.ordinal()));
        }
    }

    // ------------------------------------------------------------------ GeckoLib

    protected String animationName(String id) {
        return "animation." + getModelName() + "." + id;
    }

    private RawAnimation loopAnimation(String id) {
        return loopCache.computeIfAbsent(id, key -> RawAnimation.begin().thenLoop(animationName(key)));
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<BaseStoryNpc>(this, LOCOMOTION_CONTROLLER, 4, this::locomotionPredicate));

        AnimationController<BaseStoryNpc> action =
                new AnimationController<BaseStoryNpc>(this, ACTION_CONTROLLER, 2, state -> PlayState.STOP);
        for (ActionAnim anim : supportedActions()) {
            action.triggerableAnim(anim.getId(), RawAnimation.begin().thenPlay(animationName(anim.getId())));
        }
        controllers.add(action);

        controllers.add(new AnimationController<BaseStoryNpc>(this, SPEECH_CONTROLLER, 4, this::speechPredicate));
    }

    private PlayState locomotionPredicate(AnimationState<BaseStoryNpc> state) {
        AnimState current = getAnimState();
        if (current == AnimState.AUTO || !supportedStates().contains(current)) {
            current = state.isMoving() ? AnimState.WALK : AnimState.IDLE;
        }
        return state.setAndContinue(loopAnimation(current.getId()));
    }

    private PlayState speechPredicate(AnimationState<BaseStoryNpc> state) {
        if (supportsTalk() && isTalking()) {
            return state.setAndContinue(loopAnimation("talk"));
        }
        return PlayState.STOP;
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
