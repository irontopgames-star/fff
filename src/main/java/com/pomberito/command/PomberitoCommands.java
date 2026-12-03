package com.pomberito.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.pomberito.ai.NicoState;
import com.pomberito.ai.PomberitoState;
import com.pomberito.anim.ActionAnim;
import com.pomberito.anim.AnimState;
import com.pomberito.dialogue.DialogueLine;
import com.pomberito.dialogue.DialogueManager;
import com.pomberito.dialogue.Speaker;
import com.pomberito.entity.BaseStoryNpc;
import com.pomberito.entity.CorpseEntity;
import com.pomberito.entity.NicoEntity;
import com.pomberito.entity.PomberitoEntity;
import com.pomberito.registry.ModEntities;
import com.pomberito.scene.SceneLibrary;
import com.pomberito.scene.SceneRunner;
import com.pomberito.story.EventScheduler;
import com.pomberito.story.StoryRules;
import com.pomberito.story.StoryEvents;
import com.pomberito.quest.Quests;
import com.pomberito.story.StoryState;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.phys.AABB;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * Comandos de prueba y administracion: /pomberito ...
 * (requieren permisos de operador, nivel 2).
 */
public final class PomberitoCommands {

    private static final List<String> NPC_IDS = List.of("nico", "pomberito", "anciano", "criatura");

    private static final SuggestionProvider<CommandSourceStack> EVENT_IDS =
            (context, builder) -> SharedSuggestionProvider.suggest(StoryEvents.ids(), builder);

    private static final SuggestionProvider<CommandSourceStack> NPC_SUGGESTIONS =
            (context, builder) -> SharedSuggestionProvider.suggest(NPC_IDS, builder);

    private static final SuggestionProvider<CommandSourceStack> STATE_SUGGESTIONS =
            (context, builder) -> SharedSuggestionProvider.suggest(
                    Arrays.stream(AnimState.values()).map(AnimState::getId), builder);

    private static final SuggestionProvider<CommandSourceStack> ACTION_SUGGESTIONS =
            (context, builder) -> SharedSuggestionProvider.suggest(
                    Arrays.stream(ActionAnim.values()).map(ActionAnim::getId), builder);

    private static final SuggestionProvider<CommandSourceStack> SPEAKER_SUGGESTIONS =
            (context, builder) -> SharedSuggestionProvider.suggest(
                    Arrays.stream(Speaker.values()).map(Speaker::getId), builder);

    private static final SuggestionProvider<CommandSourceStack> NICO_STATES =
            (context, builder) -> SharedSuggestionProvider.suggest(
                    Arrays.stream(NicoState.values()).map(NicoState::getId), builder);

    private static final SuggestionProvider<CommandSourceStack> POMBERITO_STATES =
            (context, builder) -> SharedSuggestionProvider.suggest(
                    Arrays.stream(PomberitoState.values()).map(PomberitoState::getId), builder);

    private static final SuggestionProvider<CommandSourceStack> SCENE_IDS =
            (context, builder) -> SharedSuggestionProvider.suggest(SceneLibrary.ids(), builder);

    private PomberitoCommands() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("pomberito")
                .requires(source -> source.hasPermission(2))

                .then(Commands.literal("story")
                        .then(Commands.literal("status")
                                .executes(ctx -> storyStatus(ctx.getSource())))
                        .then(Commands.literal("start")
                                .executes(ctx -> storyStart(ctx.getSource())))
                        .then(Commands.literal("restart")
                                .executes(ctx -> storyRestart(ctx.getSource())))
                        .then(Commands.literal("act")
                                .then(Commands.argument("day", IntegerArgumentType.integer(StoryState.FIRST_DAY, StoryState.LAST_DAY))
                                        .executes(ctx -> storyDay(ctx.getSource(),
                                                IntegerArgumentType.getInteger(ctx, "day")))))
                        .then(Commands.literal("flag")
                                .then(Commands.argument("name", StringArgumentType.word())
                                        .then(Commands.argument("value", BoolArgumentType.bool())
                                                .executes(ctx -> storyFlag(ctx.getSource(),
                                                        StringArgumentType.getString(ctx, "name"),
                                                        BoolArgumentType.getBool(ctx, "value"))))))
                        .then(Commands.literal("reset")
                                .executes(ctx -> storyReset(ctx.getSource()))))

                .then(Commands.literal("event")
                        .then(Commands.literal("list")
                                .executes(ctx -> eventList(ctx.getSource())))
                        .then(Commands.literal("run")
                                .then(Commands.argument("id", StringArgumentType.word())
                                        .suggests(EVENT_IDS)
                                        .executes(ctx -> eventRun(ctx.getSource(),
                                                StringArgumentType.getString(ctx, "id")))))
                        .then(Commands.literal("reset")
                                .then(Commands.argument("id", StringArgumentType.word())
                                        .suggests(EVENT_IDS)
                                        .executes(ctx -> eventReset(ctx.getSource(),
                                                StringArgumentType.getString(ctx, "id"))))))

                .then(Commands.literal("dialogue")
                        .then(Commands.literal("demo")
                                .executes(ctx -> dialogueDemo(ctx.getSource())))
                        .then(Commands.literal("clear")
                                .executes(ctx -> dialogueClear(ctx.getSource())))
                        .then(Commands.literal("say")
                                .then(Commands.argument("speaker", StringArgumentType.word())
                                        .suggests(SPEAKER_SUGGESTIONS)
                                        .then(Commands.argument("key", StringArgumentType.word())
                                                .executes(ctx -> dialogueSay(ctx.getSource(),
                                                        StringArgumentType.getString(ctx, "speaker"),
                                                        StringArgumentType.getString(ctx, "key"), 4.0F))
                                                .then(Commands.argument("seconds", FloatArgumentType.floatArg(0.5F, 30.0F))
                                                        .executes(ctx -> dialogueSay(ctx.getSource(),
                                                                StringArgumentType.getString(ctx, "speaker"),
                                                                StringArgumentType.getString(ctx, "key"),
                                                                FloatArgumentType.getFloat(ctx, "seconds"))))))))

                .then(Commands.literal("spawn")
                        .then(Commands.argument("who", StringArgumentType.word())
                                .suggests(NPC_SUGGESTIONS)
                                .executes(ctx -> spawn(ctx.getSource(),
                                        StringArgumentType.getString(ctx, "who")))))

                .then(Commands.literal("scene")
                        .then(Commands.literal("list")
                                .executes(ctx -> sceneList(ctx.getSource())))
                        .then(Commands.literal("play")
                                .then(Commands.argument("id", StringArgumentType.word())
                                        .suggests(SCENE_IDS)
                                        .executes(ctx -> scenePlay(ctx.getSource(),
                                                StringArgumentType.getString(ctx, "id")))))
                        .then(Commands.literal("stop")
                                .executes(ctx -> sceneStop(ctx.getSource()))))

                .then(Commands.literal("ai")
                        .then(Commands.literal("status")
                                .executes(ctx -> aiStatus(ctx.getSource())))
                        .then(Commands.literal("cinematic")
                                .then(Commands.argument("value", BoolArgumentType.bool())
                                        .executes(ctx -> aiCinematic(ctx.getSource(),
                                                BoolArgumentType.getBool(ctx, "value")))))
                        .then(Commands.literal("nico")
                                .then(Commands.literal("set")
                                        .then(Commands.argument("state", StringArgumentType.word())
                                                .suggests(NICO_STATES)
                                                .executes(ctx -> aiNicoSet(ctx.getSource(),
                                                        StringArgumentType.getString(ctx, "state")))))
                                .then(Commands.literal("investigate")
                                        .then(Commands.argument("pos", BlockPosArgument.blockPos())
                                                .executes(ctx -> aiNicoInvestigate(ctx.getSource(),
                                                        BlockPosArgument.getLoadedBlockPos(ctx, "pos"))))))
                        .then(Commands.literal("pomberito")
                                .then(Commands.literal("set")
                                        .then(Commands.argument("state", StringArgumentType.word())
                                                .suggests(POMBERITO_STATES)
                                                .executes(ctx -> aiPomberitoSet(ctx.getSource(),
                                                        StringArgumentType.getString(ctx, "state")))))
                                .then(Commands.literal("auto")
                                        .executes(ctx -> aiPomberitoAuto(ctx.getSource())))))

                .then(Commands.literal("anim")
                        .then(Commands.literal("state")
                                .then(Commands.argument("id", StringArgumentType.word())
                                        .suggests(STATE_SUGGESTIONS)
                                        .executes(ctx -> animState(ctx.getSource(),
                                                StringArgumentType.getString(ctx, "id")))))
                        .then(Commands.literal("action")
                                .then(Commands.argument("id", StringArgumentType.word())
                                        .suggests(ACTION_SUGGESTIONS)
                                        .executes(ctx -> animAction(ctx.getSource(),
                                                StringArgumentType.getString(ctx, "id")))))));
    }

    // ------------------------------------------------------------------ story

    private static int storyStatus(CommandSourceStack source) {
        StoryState state = StoryState.get(source.getServer());
        int nicos = source.getLevel().getEntitiesOfClass(NicoEntity.class,
                AABB.ofSize(source.getPosition(), 128.0D, 128.0D, 128.0D)).size();
        String message = "Historia: fase=" + state.getPhase() + ", acto=" + state.getDay()
                + ", escena activa=" + state.getActiveScene() + ", mision=" + state.getQuestId()
                + " (objetivo " + state.getQuestIndex() + "), Nico cerca=" + nicos
                + ", puntos=" + state.getPoints().keySet()
                + ", eventos hechos=" + state.getDoneEvents() + ", flags=" + state.getFlags();
        source.sendSuccess(() -> Component.literal(message), false);
        return 1;
    }

    /**
     * Inicia "La noche del Pomberito": pone el mundo en dificultad pacifica con la noche congelada
     * y arranca la escena en que Nico golpea la puerta de la casa del jugador.
     */
    private static int storyStart(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        StoryState state = StoryState.get(source.getServer());
        if (!state.start()) {
            source.sendFailure(Component.literal("La historia ya estaba iniciada (acto " + state.getDay()
                    + "). Usa /pomberito story restart para empezar de cero o /pomberito story status para ver el estado."));
            return 0;
        }
        beginNight(source, player, state);
        return 1;
    }

    /** Borra el progreso y los personajes cercanos, devuelve el mundo a la normalidad y vuelve a empezar la noche. */
    private static int storyRestart(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        StoryState state = StoryState.get(source.getServer());
        SceneRunner.stop(player);
        source.getLevel().getEntitiesOfClass(BaseStoryNpc.class,
                AABB.ofSize(source.getPosition(), 256.0D, 256.0D, 256.0D)).forEach(npc -> npc.discard());
        removeCorpses(source);
        StoryRules.end(source.getServer(), state, false);
        state.resetAll();
        state.start();
        beginNight(source, player, state);
        return 1;
    }

    /** Elimina los cadaveres de animales de la historia que haya cerca (hasta ~128 bloques). */
    private static void removeCorpses(CommandSourceStack source) {
        source.getLevel().getEntitiesOfClass(CorpseEntity.class,
                AABB.ofSize(source.getPosition(), 256.0D, 256.0D, 256.0D)).forEach(corpse -> corpse.discard());
    }

    private static void beginNight(CommandSourceStack source, ServerPlayer player, StoryState state) {
        StoryRules.begin(source.getServer(), state);
        boolean started = SceneRunner.start(player, "night_door");
        source.sendSuccess(() -> Component.literal(started
                ? "La noche comienza. El mundo pasa a dificultad Pacifica con la noche congelada. "
                + "Nico va a golpear la puerta de tu casa..."
                : "No se pudo iniciar la escena de la puerta (hay otra escena en curso: /pomberito scene stop)."), true);
    }

    private static int storyDay(CommandSourceStack source, int day) {
        StoryState state = StoryState.get(source.getServer());
        state.setDay(day);
        source.sendSuccess(() -> Component.literal("Acto actual: " + day), true);
        return 1;
    }

    private static int storyFlag(CommandSourceStack source, String name, boolean value) {
        StoryState state = StoryState.get(source.getServer());
        state.setFlag(name, value);
        source.sendSuccess(() -> Component.literal("Flag '" + name + "' = " + value), true);
        return 1;
    }

    /** Borra el progreso y devuelve al mundo la dificultad y el ciclo de dia que tenia. */
    private static int storyReset(CommandSourceStack source) {
        StoryState state = StoryState.get(source.getServer());
        removeCorpses(source);
        StoryRules.end(source.getServer(), state, false);
        state.resetAll();
        source.sendSuccess(() -> Component.literal(
                "Progreso borrado. El mundo recupera su dificultad y el ciclo de dia y noche."), true);
        return 1;
    }

    // ------------------------------------------------------------------ eventos

    private static int eventList(CommandSourceStack source) {
        StoryState state = StoryState.get(source.getServer());
        StringBuilder text = new StringBuilder("Eventos registrados:");
        for (String id : StoryEvents.ids()) {
            text.append("\n - ").append(id).append(state.isEventDone(id) ? " [hecho]" : " [pendiente]");
        }
        String message = text.toString();
        source.sendSuccess(() -> Component.literal(message), false);
        return StoryEvents.ids().size();
    }

    private static int eventRun(CommandSourceStack source, String id) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        EventScheduler.RunResult result = EventScheduler.force(id, player);
        switch (result) {
            case UNKNOWN -> source.sendFailure(Component.literal("Evento desconocido: " + id));
            case ALREADY_DONE -> source.sendFailure(Component.literal(
                    "El evento '" + id + "' ya se ejecuto. Usa /pomberito event reset " + id));
            case OK -> source.sendSuccess(() -> Component.literal("Evento '" + id + "' ejecutado."), true);
        }
        return result == EventScheduler.RunResult.OK ? 1 : 0;
    }

    private static int eventReset(CommandSourceStack source, String id) {
        if (StoryEvents.get(id) == null) {
            source.sendFailure(Component.literal("Evento desconocido: " + id));
            return 0;
        }
        StoryState.get(source.getServer()).unmarkEvent(id);
        source.sendSuccess(() -> Component.literal("Evento '" + id + "' marcado como pendiente."), true);
        return 1;
    }

    // ------------------------------------------------------------------ dialogos

    private static int dialogueDemo(CommandSourceStack source) throws CommandSyntaxException {
        StoryEvents.playDemo(source.getPlayerOrException());
        return 1;
    }

    private static int dialogueClear(CommandSourceStack source) throws CommandSyntaxException {
        DialogueManager.clear(source.getPlayerOrException());
        return 1;
    }

    private static int dialogueSay(CommandSourceStack source, String speakerId, String key, float seconds)
            throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        Optional<Speaker> speaker = Speaker.byId(speakerId);
        if (speaker.isEmpty()) {
            source.sendFailure(Component.literal("Personaje desconocido: " + speakerId));
            return 0;
        }
        DialogueManager.play(player, List.of(DialogueLine.of(speaker.get(), key, seconds)));
        return 1;
    }

    // ------------------------------------------------------------------ NPC y animaciones

    private static int spawn(CommandSourceStack source, String who) {
        EntityType<? extends BaseStoryNpc> type = switch (who) {
            case "nico" -> ModEntities.NICO.get();
            case "pomberito" -> ModEntities.POMBERITO.get();
            case "anciano" -> ModEntities.ANCIANO.get();
            case "criatura" -> ModEntities.CRIATURA.get();
            default -> null;
        };
        if (type == null) {
            source.sendFailure(Component.literal("Personaje desconocido: " + who + " (opciones: " + NPC_IDS + ")"));
            return 0;
        }
        BaseStoryNpc npc = type.spawn(source.getLevel(), BlockPos.containing(source.getPosition()), MobSpawnType.COMMAND);
        if (npc == null) {
            source.sendFailure(Component.literal("No se pudo crear a " + who));
            return 0;
        }
        source.sendSuccess(() -> Component.literal("Creado: " + who), true);
        return 1;
    }

    private static List<BaseStoryNpc> nearbyNpcs(CommandSourceStack source) {
        return source.getLevel().getEntitiesOfClass(BaseStoryNpc.class,
                AABB.ofSize(source.getPosition(), 32.0D, 32.0D, 32.0D));
    }

    private static int animState(CommandSourceStack source, String id) {
        Optional<AnimState> parsed = AnimState.byId(id);
        if (parsed.isEmpty()) {
            source.sendFailure(Component.literal("Estado desconocido: " + id));
            return 0;
        }
        int applied = 0;
        for (BaseStoryNpc npc : nearbyNpcs(source)) {
            if (npc.supportsState(parsed.get())) {
                npc.setAnimState(parsed.get());
                applied++;
            }
        }
        final int count = applied;
        if (count == 0) {
            source.sendFailure(Component.literal("Ningun personaje cercano (16 bloques) tiene el estado '" + id + "'."));
            return 0;
        }
        source.sendSuccess(() -> Component.literal("Estado '" + id + "' aplicado a " + count + " personaje(s)."), false);
        return count;
    }

    private static int animAction(CommandSourceStack source, String id) {
        Optional<ActionAnim> parsed = ActionAnim.byId(id);
        if (parsed.isEmpty()) {
            source.sendFailure(Component.literal("Accion desconocida: " + id));
            return 0;
        }
        int applied = 0;
        for (BaseStoryNpc npc : nearbyNpcs(source)) {
            if (npc.playAction(parsed.get())) {
                applied++;
            }
        }
        final int count = applied;
        if (count == 0) {
            source.sendFailure(Component.literal("Ningun personaje cercano tiene la accion '" + id + "'."));
            return 0;
        }
        source.sendSuccess(() -> Component.literal("Accion '" + id + "' disparada en " + count + " personaje(s)."), false);
        return count;
    }

    // ------------------------------------------------------------------ IA

    private static <T extends BaseStoryNpc> java.util.Optional<T> nearest(CommandSourceStack source, Class<T> type) {
        return source.getLevel()
                .getEntitiesOfClass(type, AABB.ofSize(source.getPosition(), 64.0D, 64.0D, 64.0D))
                .stream()
                .min(Comparator.comparingDouble(entity -> entity.distanceToSqr(source.getPosition())));
    }

    private static int aiStatus(CommandSourceStack source) {
        StringBuilder text = new StringBuilder("Personajes cercanos:");
        int count = 0;
        for (BaseStoryNpc npc : nearbyNpcs(source)) {
            count++;
            text.append("\n - ").append(npc.getModelName());
            if (npc instanceof NicoEntity nico) {
                text.append(" comportamiento=").append(nico.getBehavior().getId());
            } else if (npc instanceof PomberitoEntity pomberito) {
                text.append(" comportamiento=").append(pomberito.getBehavior().getId())
                        .append(pomberito.isBehaviorLocked() ? " (bloqueado)" : " (automatico)");
            }
            text.append(npc.isCinematic() ? " [cinematico]" : "")
                    .append(" anim=").append(npc.getAnimState().getId());
        }
        String message = count == 0 ? "No hay personajes cerca." : text.toString();
        source.sendSuccess(() -> Component.literal(message), false);
        return count;
    }

    private static int aiCinematic(CommandSourceStack source, boolean value) {
        int count = 0;
        for (BaseStoryNpc npc : nearbyNpcs(source)) {
            npc.setCinematic(value);
            count++;
        }
        final int total = count;
        source.sendSuccess(() -> Component.literal("Modo cinematico " + (value ? "activado" : "desactivado")
                + " en " + total + " personaje(s)."), false);
        return total;
    }

    private static int aiNicoSet(CommandSourceStack source, String id) {
        java.util.Optional<NicoState> parsed = NicoState.byId(id);
        if (parsed.isEmpty()) {
            source.sendFailure(Component.literal("Estado desconocido: " + id));
            return 0;
        }
        if (parsed.get() == NicoState.INVESTIGATING) {
            source.sendFailure(Component.literal("Para investigar usa: /pomberito ai nico investigate <x y z>"));
            return 0;
        }
        java.util.Optional<NicoEntity> nico = nearest(source, NicoEntity.class);
        if (nico.isEmpty()) {
            source.sendFailure(Component.literal("No hay ningun Nico cerca."));
            return 0;
        }
        nico.get().setBehavior(parsed.get());
        source.sendSuccess(() -> Component.literal("Nico -> " + id), false);
        return 1;
    }

    private static int aiNicoInvestigate(CommandSourceStack source, BlockPos pos) {
        java.util.Optional<NicoEntity> nico = nearest(source, NicoEntity.class);
        if (nico.isEmpty()) {
            source.sendFailure(Component.literal("No hay ningun Nico cerca."));
            return 0;
        }
        nico.get().investigate(pos);
        source.sendSuccess(() -> Component.literal("Nico va a investigar " + pos.toShortString()), false);
        return 1;
    }

    private static int aiPomberitoSet(CommandSourceStack source, String id) {
        java.util.Optional<PomberitoState> parsed = PomberitoState.byId(id);
        if (parsed.isEmpty()) {
            source.sendFailure(Component.literal("Estado desconocido: " + id));
            return 0;
        }
        java.util.Optional<PomberitoEntity> pomberito = nearest(source, PomberitoEntity.class);
        if (pomberito.isEmpty()) {
            source.sendFailure(Component.literal("No hay ningun Pomberito cerca."));
            return 0;
        }
        pomberito.get().setBehavior(parsed.get());
        pomberito.get().setBehaviorLocked(true);
        source.sendSuccess(() -> Component.literal("Pomberito -> " + id
                + " (bloqueado; /pomberito ai pomberito auto para volver al automatico)"), false);
        return 1;
    }

    private static int aiPomberitoAuto(CommandSourceStack source) {
        java.util.Optional<PomberitoEntity> pomberito = nearest(source, PomberitoEntity.class);
        if (pomberito.isEmpty()) {
            source.sendFailure(Component.literal("No hay ningun Pomberito cerca."));
            return 0;
        }
        pomberito.get().setBehaviorLocked(false);
        source.sendSuccess(() -> Component.literal("Pomberito: comportamiento automatico segun dia y hora."), false);
        return 1;
    }

    // ------------------------------------------------------------------ escenas

    private static int sceneList(CommandSourceStack source) {
        StringBuilder text = new StringBuilder("Escenas registradas:");
        for (String id : SceneLibrary.ids()) {
            text.append("\n - ").append(id);
        }
        String message = text.toString();
        source.sendSuccess(() -> Component.literal(message), false);
        return SceneLibrary.ids().size();
    }

    private static int scenePlay(CommandSourceStack source, String id) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        if (SceneLibrary.get(id) == null) {
            source.sendFailure(Component.literal("Escena desconocida: " + id));
            return 0;
        }
        if (!SceneRunner.start(player, id)) {
            source.sendFailure(Component.literal("Ya hay una escena en curso (usa /pomberito scene stop)."));
            return 0;
        }
        source.sendSuccess(() -> Component.literal("Escena '" + id + "' iniciada."), true);
        return 1;
    }

    private static int sceneStop(CommandSourceStack source) throws CommandSyntaxException {
        if (SceneRunner.stop(source.getPlayerOrException())) {
            source.sendSuccess(() -> Component.literal("Escena cancelada."), true);
            return 1;
        }
        source.sendFailure(Component.literal("No hay ninguna escena en curso."));
        return 0;
    }
}
