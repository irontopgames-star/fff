package com.pomberito.scene;

import com.pomberito.PomberitoMod;
import com.pomberito.anim.ActionAnim;
import com.pomberito.anim.AnimState;
import com.pomberito.cinematic.CinematicManager;
import com.pomberito.dialogue.DialogueLine;
import com.pomberito.dialogue.DialogueManager;
import com.pomberito.dialogue.Speaker;
import com.pomberito.entity.BaseStoryNpc;
import com.pomberito.quest.QuestManager;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Catalogo de pasos para armar escenas. Cada metodo devuelve un {@link SceneStep}.
 *
 * Ejemplo:
 * <pre>
 *   Steps.control("nico"),
 *   Steps.lookAt("nico", Targets.actor("pomberito")),
 *   Steps.action("nico", ActionAnim.SURPRISED, true),
 *   Steps.dialogue(Speaker.NICO, "d1.nico_01", 2.5F)
 * </pre>
 */
public final class Steps {

    private Steps() {
    }

    // ================================================================== tiempo y estructura

    /** Espera una cantidad de ticks (20 = 1 segundo). */
    public static SceneStep waitTicks(int ticks) {
        return new WaitStep(ticks);
    }

    /** Ejecuta varios pasos a la vez; termina cuando terminaron todos. */
    public static SceneStep parallel(SceneStep... steps) {
        return new ParallelStep(Arrays.asList(steps));
    }

    /** Ejecuta varios pasos uno tras otro (sirve para usarlos dentro de un parallel). */
    public static SceneStep sequence(SceneStep... steps) {
        return new SequenceStep(Arrays.asList(steps));
    }

    /** Ejecuta codigo propio y sigue. */
    public static SceneStep run(Consumer<SceneContext> action) {
        return ctx -> {
            action.accept(ctx);
            return true;
        };
    }

    public static SceneStep setFlag(String flag, boolean value) {
        return ctx -> {
            ctx.story().setFlag(flag, value);
            return true;
        };
    }

    // ================================================================== dialogos

    /** Muestra lineas de dialogo y espera a que terminen todas. */
    public static SceneStep dialogue(DialogueLine... lines) {
        return new DialogueStep(Arrays.asList(lines));
    }

    public static SceneStep dialogue(Speaker speaker, String key, float seconds) {
        return new DialogueStep(List.of(DialogueLine.of(speaker, key, seconds)));
    }

    // ================================================================== personajes

    /** Toma el control de los personajes: su IA normal se apaga hasta el final de la escena. */
    public static SceneStep control(String... actors) {
        return ctx -> {
            for (String actor : actors) {
                ctx.control(actor);
            }
            return true;
        };
    }

    /** Devuelve un personaje a su IA normal antes de que termine la escena. */
    public static SceneStep release(String... actors) {
        return ctx -> {
            for (String actor : actors) {
                ctx.release(actor);
            }
            return true;
        };
    }

    /**
     * Hace caminar (o correr) a un personaje hasta un punto.
     *
     * @param speed        0.7 lento, 1.0 caminando normal, 1.3 corriendo
     * @param stopDistance a que distancia del punto se considera que llego
     * @param timeoutTicks si no llega en este tiempo, el paso termina igual
     */
    public static SceneStep moveTo(String actor, Target target, double speed, double stopDistance, int timeoutTicks) {
        return new MoveStep(actor, target, speed, stopDistance, timeoutTicks);
    }

    /** Gira al personaje (cuerpo y cabeza) hacia un punto. */
    public static SceneStep lookAt(String actor, Target target) {
        return ctx -> {
            Vec3 point = target.resolve(ctx);
            ctx.actor(actor).ifPresent(npc -> npc.faceTowards(point));
            return true;
        };
    }

    /** Cambia la animacion de bucle del personaje (cry, stare, sleep...). */
    public static SceneStep animState(String actor, AnimState state) {
        return ctx -> {
            ctx.actor(actor).ifPresent(npc -> npc.setAnimState(state));
            return true;
        };
    }

    /** Dispara una animacion de una vez; si wait es true, espera lo que dura. */
    public static SceneStep action(String actor, ActionAnim action, boolean wait) {
        return new ActionStep(actor, action, wait);
    }

    /** Teletransporta a un personaje. */
    public static SceneStep teleport(String actor, Target target) {
        return ctx -> {
            Vec3 point = target.resolve(ctx);
            ctx.actor(actor).ifPresent(npc -> {
                npc.getNavigation().stop();
                npc.teleportTo(point.x, point.y, point.z);
            });
            return true;
        };
    }

    /**
     * Crea un personaje, lo registra con el nombre dado y lo deja bajo control de la escena.
     *
     * @param init ajustes iniciales (animacion, etc.), se ejecuta antes de agregarlo al mundo
     */
    public static SceneStep spawn(String name, Supplier<? extends EntityType<? extends BaseStoryNpc>> type,
                                  Target at, Consumer<BaseStoryNpc> init) {
        return ctx -> {
            EntityType<? extends BaseStoryNpc> entityType = type.get();
            BaseStoryNpc npc = entityType.create(ctx.level());
            if (npc == null) {
                PomberitoMod.LOGGER.warn("No se pudo crear a '{}' en la escena", name);
                return true;
            }
            Vec3 point = at.resolve(ctx);
            npc.moveTo(point.x, point.y, point.z, ctx.player().getYRot() + 180.0F, 0.0F);
            ctx.registerActor(name, npc);
            ctx.control(npc);
            init.accept(npc);
            ctx.level().addFreshEntity(npc);
            return true;
        };
    }

    /** Elimina a un personaje del mundo. */
    public static SceneStep despawn(String actor) {
        return ctx -> {
            ctx.actor(actor).ifPresent(npc -> npc.discard());
            return true;
        };
    }

    // ================================================================== ambiente

    /**
     * Reproduce un sonido por su id (por ejemplo "minecraft:entity.generic.explode").
     * Si el sonido no existe se avisa en el log y la escena sigue.
     */
    public static SceneStep sound(String soundId, Target at, float volume, float pitch) {
        return ctx -> {
            SoundEvent event = ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation(soundId));
            if (event == null) {
                PomberitoMod.LOGGER.warn("Sonido inexistente en la escena: {}", soundId);
                return true;
            }
            Vec3 point = at.resolve(ctx);
            ctx.level().playSound(null, point.x, point.y, point.z, event, SoundSource.AMBIENT, volume, pitch);
            return true;
        };
    }

    /** Cambia la hora del dia del mundo (0 = amanecer, 6000 = mediodia, 13000 = noche, 21000 = las 3 AM). */
    public static SceneStep setTime(long dayTime) {
        return ctx -> {
            ctx.level().setDayTime(dayTime);
            return true;
        };
    }

    // ================================================================== cinematica

    /** Bloquea o libera al jugador (sin movimiento, sin interaccion, invulnerable). */
    public static SceneStep lock(boolean locked) {
        return ctx -> {
            CinematicManager.lock(ctx.player(), locked);
            return true;
        };
    }

    /**
     * Pantalla a negro: tarda "in" ticks en oscurecer y se queda "hold" ticks en negro.
     * El paso termina al terminar el hold (ahi se puede cambiar la camara) y el "out" (volver a ver)
     * ocurre mientras la escena sigue.
     */
    public static SceneStep fade(int in, int hold, int out) {
        return new FadeStep(in, hold, out);
    }

    /**
     * Plano de camara: la camara va de fromPos a toPos mientras mira de lookFrom a lookTo.
     * Espera a que termine el plano. Varios planos seguidos son varios cortes.
     */
    public static SceneStep camera(Target fromPos, Target toPos, Target lookFrom, Target lookTo,
                                   int ticks, boolean smooth) {
        return new CameraStep(fromPos, toPos, lookFrom, lookTo, ticks, smooth);
    }

    /** Camara fija en un punto, mirando a otro. */
    public static SceneStep cameraStatic(Target pos, Target look, int ticks) {
        return new CameraStep(pos, pos, look, look, ticks, false);
    }

    /** Devuelve la camara al jugador. */
    public static SceneStep cameraEnd() {
        return ctx -> {
            CinematicManager.cameraEnd(ctx.player());
            return true;
        };
    }

    // ================================================================== guia, apariciones y ambiente (noche del Pomberito)

    /** Espera a que el jugador se acerque a un personaje (o a que pase el tiempo maximo). */
    public static SceneStep waitUntilPlayerNear(String actor, double distance, int timeoutTicks) {
        return new NearStep(actor, distance, timeoutTicks);
    }

    /**
     * El personaje guia al jugador hasta un punto con nombre: camina hacia alli, se detiene a esperar
     * si el jugador se queda atras, y termina cuando llegaron los dos.
     *
     * @param stopDistance a que distancia del punto se considera que el personaje llego
     * @param waitDistance si el jugador esta mas lejos que esto, el personaje lo espera
     */
    public static SceneStep guideTo(String actor, String pointName, double stopDistance, double waitDistance,
                                    int timeoutTicks) {
        return new GuideStep(actor, pointName, stopDistance, waitDistance, timeoutTicks);
    }

    /**
     * Ejecuta "main" y, mientras tanto, una linea de tiempo de pasos secundarios (sustos, dialogos).
     * Termina cuando termina "main": lo que quedaba pendiente de la linea secundaria se corta.
     */
    public static SceneStep withBackground(SceneStep main, SceneStep... background) {
        return new BackgroundStep(main, Arrays.asList(background));
    }

    /**
     * Crea un personaje con su IA normal (no queda bajo control de la escena).
     * Si ya existe uno con ese nombre cerca, lo reutiliza y solo le aplica "init".
     */
    public static SceneStep spawnFree(String name, Supplier<? extends EntityType<? extends BaseStoryNpc>> type,
                                      Target at, Consumer<BaseStoryNpc> init) {
        return ctx -> {
            Optional<BaseStoryNpc> existing = ctx.actor(name);
            if (existing.isPresent()) {
                init.accept(existing.get());
                return true;
            }
            Optional<BaseStoryNpc> created = createNpc(ctx, name, type, at);
            if (created.isPresent()) {
                init.accept(created.get());
                ctx.level().addFreshEntity(created.get());
            }
            return true;
        };
    }

    /** Toma el control de un personaje que ya existe; si no existe, lo crea y lo deja bajo control de la escena. */
    public static SceneStep takeOrSpawn(String name, Supplier<? extends EntityType<? extends BaseStoryNpc>> type,
                                        Target at, Consumer<BaseStoryNpc> init) {
        return ctx -> {
            Optional<BaseStoryNpc> existing = ctx.actor(name);
            if (existing.isPresent()) {
                ctx.control(existing.get());
                init.accept(existing.get());
                return true;
            }
            Optional<BaseStoryNpc> created = createNpc(ctx, name, type, at);
            if (created.isPresent()) {
                ctx.control(created.get());
                init.accept(created.get());
                ctx.level().addFreshEntity(created.get());
            }
            return true;
        };
    }

    /** Apaga todas las antorchas y fogatas en un radio alrededor de un punto. */
    public static SceneStep extinguish(Target center, int radius) {
        return ctx -> {
            ServerLevel level = ctx.level();
            Vec3 middle = center.resolve(ctx);
            BlockPos origin = BlockPos.containing(middle);
            int count = 0;
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dy = -3; dy <= 4; dy++) {
                    for (int dz = -radius; dz <= radius; dz++) {
                        BlockPos pos = origin.offset(dx, dy, dz);
                        BlockState state = level.getBlockState(pos);
                        if (state.is(Blocks.TORCH) || state.is(Blocks.WALL_TORCH)) {
                            level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
                            count++;
                        } else if (state.is(Blocks.CAMPFIRE) && state.getValue(CampfireBlock.LIT)) {
                            level.setBlock(pos, state.setValue(CampfireBlock.LIT, false), 3);
                            count++;
                        }
                    }
                }
            }
            if (count > 0) {
                level.playSound(null, middle.x, middle.y, middle.z, SoundEvents.FIRE_EXTINGUISH,
                        SoundSource.BLOCKS, 1.5F, 0.8F);
            }
            return true;
        };
    }

    /** Empieza una mision (aparece el cartel en pantalla). */
    public static SceneStep startQuest(String questId) {
        return ctx -> {
            QuestManager.start(ctx.player(), questId);
            return true;
        };
    }

    private static Optional<BaseStoryNpc> createNpc(SceneContext ctx, String name,
                                                     Supplier<? extends EntityType<? extends BaseStoryNpc>> type,
                                                     Target at) {
        EntityType<? extends BaseStoryNpc> entityType = type.get();
        BaseStoryNpc npc = entityType.create(ctx.level());
        if (npc == null) {
            PomberitoMod.LOGGER.warn("No se pudo crear a '{}' en la escena", name);
            return Optional.empty();
        }
        Vec3 point = at.resolve(ctx);
        npc.moveTo(point.x, point.y, point.z, ctx.player().getYRot() + 180.0F, 0.0F);
        ctx.registerActor(name, npc);
        return Optional.of(npc);
    }

    // ================================================================== implementaciones

    private static final class WaitStep implements SceneStep {
        private final int ticks;
        private int age;

        private WaitStep(int ticks) {
            this.ticks = ticks;
        }

        @Override
        public void start(SceneContext ctx) {
            age = 0;
        }

        @Override
        public boolean tick(SceneContext ctx) {
            return ++age >= ticks;
        }
    }

    private static final class DialogueStep implements SceneStep {
        private final List<DialogueLine> lines;

        private DialogueStep(List<DialogueLine> lines) {
            this.lines = lines;
        }

        @Override
        public void start(SceneContext ctx) {
            DialogueManager.play(ctx.player(), lines);
        }

        @Override
        public boolean tick(SceneContext ctx) {
            return !DialogueManager.isBusy(ctx.player());
        }

        @Override
        public void finish(SceneContext ctx) {
            // Si la escena se cancela a mitad de un dialogo, no queda texto colgado
            if (ctx.playerOrNull() != null && DialogueManager.isBusy(ctx.player())) {
                DialogueManager.clear(ctx.player());
            }
        }
    }

    private static final class MoveStep implements SceneStep {
        private final String actor;
        private final Target target;
        private final double speed;
        private final double stopDistance;
        private final int timeoutTicks;

        private Vec3 destination = Vec3.ZERO;
        private int age;

        private MoveStep(String actor, Target target, double speed, double stopDistance, int timeoutTicks) {
            this.actor = actor;
            this.target = target;
            this.speed = speed;
            this.stopDistance = stopDistance;
            this.timeoutTicks = timeoutTicks;
        }

        @Override
        public void start(SceneContext ctx) {
            age = 0;
            destination = target.resolve(ctx);
            Optional<BaseStoryNpc> found = ctx.control(actor);
            if (found.isPresent()) {
                BaseStoryNpc npc = found.get();
                boolean run = speed > 1.15D;
                npc.setWantsRun(run);
                npc.setAnimState(run ? AnimState.RUN : AnimState.AUTO);
                npc.getNavigation().moveTo(destination.x, destination.y, destination.z, speed);
            }
        }

        @Override
        public boolean tick(SceneContext ctx) {
            Optional<BaseStoryNpc> found = ctx.actor(actor);
            if (found.isEmpty()) {
                return true;
            }
            BaseStoryNpc npc = found.get();
            age++;
            if (npc.distanceToSqr(destination) <= stopDistance * stopDistance) {
                return true;
            }
            if (age > timeoutTicks) {
                return true;
            }
            return age > 20 && npc.getNavigation().isDone();
        }

        @Override
        public void finish(SceneContext ctx) {
            ctx.actor(actor).ifPresent(npc -> {
                npc.getNavigation().stop();
                npc.setWantsRun(false);
                npc.setAnimState(AnimState.AUTO);
            });
        }
    }

    private static final class ActionStep implements SceneStep {
        private final String actor;
        private final ActionAnim action;
        private final boolean wait;
        private int age;

        private ActionStep(String actor, ActionAnim action, boolean wait) {
            this.actor = actor;
            this.action = action;
            this.wait = wait;
        }

        @Override
        public void start(SceneContext ctx) {
            age = 0;
            Optional<BaseStoryNpc> found = ctx.actor(actor);
            if (found.isEmpty() || !found.get().playAction(action)) {
                age = Integer.MAX_VALUE / 2; // no existe o no tiene la animacion: no hay nada que esperar
            }
        }

        @Override
        public boolean tick(SceneContext ctx) {
            if (!wait) {
                return true;
            }
            age++;
            return age >= action.getTicks();
        }
    }

    private static final class FadeStep implements SceneStep {
        private final int in;
        private final int hold;
        private final int out;
        private int age;

        private FadeStep(int in, int hold, int out) {
            this.in = in;
            this.hold = hold;
            this.out = out;
        }

        @Override
        public void start(SceneContext ctx) {
            age = 0;
            CinematicManager.fade(ctx.player(), in, hold, out);
        }

        @Override
        public boolean tick(SceneContext ctx) {
            return ++age >= in + hold;
        }
    }

    private static final class CameraStep implements SceneStep {
        private final Target fromPos;
        private final Target toPos;
        private final Target lookFrom;
        private final Target lookTo;
        private final int ticks;
        private final boolean smooth;
        private int age;

        private CameraStep(Target fromPos, Target toPos, Target lookFrom, Target lookTo, int ticks, boolean smooth) {
            this.fromPos = fromPos;
            this.toPos = toPos;
            this.lookFrom = lookFrom;
            this.lookTo = lookTo;
            this.ticks = ticks;
            this.smooth = smooth;
        }

        @Override
        public void start(SceneContext ctx) {
            age = 0;
            CinematicManager.shot(ctx.player(), fromPos.resolve(ctx), toPos.resolve(ctx),
                    lookFrom.resolve(ctx), lookTo.resolve(ctx), ticks, smooth);
        }

        @Override
        public boolean tick(SceneContext ctx) {
            return ++age >= ticks;
        }
    }

    private static final class ParallelStep implements SceneStep {
        private final List<SceneStep> steps;
        private final boolean[] done;

        private ParallelStep(List<SceneStep> steps) {
            this.steps = new ArrayList<>(steps);
            this.done = new boolean[steps.size()];
        }

        @Override
        public void start(SceneContext ctx) {
            Arrays.fill(done, false);
            for (SceneStep step : steps) {
                step.start(ctx);
            }
        }

        @Override
        public boolean tick(SceneContext ctx) {
            boolean all = true;
            for (int i = 0; i < steps.size(); i++) {
                if (done[i]) {
                    continue;
                }
                SceneStep step = steps.get(i);
                if (step.tick(ctx)) {
                    step.finish(ctx);
                    done[i] = true;
                } else {
                    all = false;
                }
            }
            return all;
        }

        @Override
        public void finish(SceneContext ctx) {
            // Si se cancela a la mitad, los que no terminaron tambien deben dejar todo en orden
            for (int i = 0; i < steps.size(); i++) {
                if (!done[i]) {
                    steps.get(i).finish(ctx);
                    done[i] = true;
                }
            }
        }
    }

    private static final class SequenceStep implements SceneStep {
        private static final int MAX_STEPS_PER_TICK = 32;

        private final List<SceneStep> steps;
        private int index;
        private boolean started;

        private SequenceStep(List<SceneStep> steps) {
            this.steps = new ArrayList<>(steps);
        }

        @Override
        public void start(SceneContext ctx) {
            index = 0;
            started = false;
        }

        @Override
        public boolean tick(SceneContext ctx) {
            int budget = MAX_STEPS_PER_TICK;
            while (index < steps.size() && budget-- > 0) {
                SceneStep step = steps.get(index);
                if (!started) {
                    step.start(ctx);
                    started = true;
                }
                if (step.tick(ctx)) {
                    step.finish(ctx);
                    index++;
                    started = false;
                } else {
                    return false;
                }
            }
            return index >= steps.size();
        }

        @Override
        public void finish(SceneContext ctx) {
            if (started && index < steps.size()) {
                steps.get(index).finish(ctx);
                started = false;
            }
        }
    }

    private static final class NearStep implements SceneStep {
        private final String actor;
        private final double distance;
        private final int timeoutTicks;
        private int age;

        private NearStep(String actor, double distance, int timeoutTicks) {
            this.actor = actor;
            this.distance = distance;
            this.timeoutTicks = timeoutTicks;
        }

        @Override
        public void start(SceneContext ctx) {
            age = 0;
        }

        @Override
        public boolean tick(SceneContext ctx) {
            age++;
            Optional<BaseStoryNpc> found = ctx.actor(actor);
            if (found.isEmpty() || age >= timeoutTicks) {
                return true;
            }
            return found.get().distanceToSqr(ctx.player()) <= distance * distance;
        }
    }

    private static final class GuideStep implements SceneStep {
        private final String actor;
        private final String pointName;
        private final double stopDistance;
        private final double waitDistance;
        private final int timeoutTicks;

        private int age;
        private boolean waiting;

        private GuideStep(String actor, String pointName, double stopDistance, double waitDistance, int timeoutTicks) {
            this.actor = actor;
            this.pointName = pointName;
            this.stopDistance = stopDistance;
            this.waitDistance = waitDistance;
            this.timeoutTicks = timeoutTicks;
        }

        @Override
        public void start(SceneContext ctx) {
            age = 0;
            waiting = false;
            ctx.control(actor);
        }

        @Override
        public boolean tick(SceneContext ctx) {
            Optional<BaseStoryNpc> found = ctx.actor(actor);
            BlockPos point = ctx.story().getPoint(pointName);
            if (found.isEmpty() || point == null) {
                return true;
            }
            BaseStoryNpc npc = found.get();
            ServerPlayer player = ctx.player();
            Vec3 destination = Vec3.atBottomCenterOf(point);
            age++;
            if (age >= timeoutTicks) {
                return true;
            }

            double playerDistance = npc.distanceTo(player);
            boolean arrived = npc.distanceToSqr(destination) <= stopDistance * stopDistance;
            double playerLimit = stopDistance + waitDistance;
            boolean playerArrived = player.distanceToSqr(destination) <= playerLimit * playerLimit;
            if (arrived && playerArrived) {
                return true;
            }

            // Si el jugador se queda atras, lo espera mirandolo; cuando se acerca, sigue
            if (playerDistance > waitDistance + 4.0D) {
                waiting = true;
            } else if (playerDistance < waitDistance - 4.0D) {
                waiting = false;
            }

            if (waiting || arrived) {
                npc.getNavigation().stop();
                npc.faceTowards(player.getEyePosition());
                npc.setWantsRun(false);
                npc.setAnimState(AnimState.AUTO);
            } else if (age % 10 == 1) {
                npc.setWantsRun(false);
                npc.setAnimState(AnimState.AUTO);
                npc.getNavigation().moveTo(destination.x, destination.y, destination.z, 1.0D);
            }
            return false;
        }

        @Override
        public void finish(SceneContext ctx) {
            ctx.actor(actor).ifPresent(npc -> {
                npc.getNavigation().stop();
                npc.setAnimState(AnimState.AUTO);
            });
        }
    }

    private static final class BackgroundStep implements SceneStep {
        private final SceneStep main;
        private final List<SceneStep> background;
        private final boolean[] backgroundDone;
        private boolean mainFinished;

        private BackgroundStep(SceneStep main, List<SceneStep> background) {
            this.main = main;
            this.background = new ArrayList<>(background);
            this.backgroundDone = new boolean[background.size()];
        }

        @Override
        public void start(SceneContext ctx) {
            Arrays.fill(backgroundDone, false);
            mainFinished = false;
            main.start(ctx);
            for (SceneStep step : background) {
                step.start(ctx);
            }
        }

        @Override
        public boolean tick(SceneContext ctx) {
            for (int i = 0; i < background.size(); i++) {
                if (backgroundDone[i]) {
                    continue;
                }
                SceneStep step = background.get(i);
                if (step.tick(ctx)) {
                    step.finish(ctx);
                    backgroundDone[i] = true;
                }
            }
            if (main.tick(ctx)) {
                main.finish(ctx);
                mainFinished = true;
                return true;
            }
            return false;
        }

        @Override
        public void finish(SceneContext ctx) {
            // Lo que no termino (por ejemplo un dialogo a medias) se corta para dejar todo en orden
            for (int i = 0; i < background.size(); i++) {
                if (!backgroundDone[i]) {
                    background.get(i).finish(ctx);
                    backgroundDone[i] = true;
                }
            }
            if (!mainFinished) {
                main.finish(ctx);
                mainFinished = true;
            }
        }
    }
}
