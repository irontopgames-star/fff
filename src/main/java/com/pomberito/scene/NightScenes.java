package com.pomberito.scene;

import com.pomberito.ai.AiUtil;
import com.pomberito.ai.PomberitoState;
import com.pomberito.anim.ActionAnim;
import com.pomberito.anim.AnimState;
import com.pomberito.dialogue.DialogueLine;
import com.pomberito.dialogue.Speaker;
import com.pomberito.entity.BaseStoryNpc;
import com.pomberito.entity.CorpseEntity;
import com.pomberito.entity.PomberitoEntity;
import com.pomberito.registry.ModEntities;
import com.pomberito.story.StoryFlags;
import com.pomberito.story.StoryState;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Optional;

/**
 * "La noche del Pomberito": escenas de los actos 1 y 2.
 *
 *  Acto 1 - night_door:   Nico golpea la puerta de tu casa y te cuenta la leyenda del Pombero.
 *  Acto 2 - night_guide:  Nico te guia hasta un corral abandonado; silbidos y sombras por el camino.
 *  Acto 2 - night_corral: investigacion del corral, las antorchas se apagan y aparece el Pomberito.
 */
public final class NightScenes {
    private static final String KNOCK = "minecraft:entity.zombie.attack_wooden_door";
    /** Sonido propio del mod (ver docs/SONIDOS.md). */
    private static final String WHISTLE = "pomberito:whistle";
    private static final String HEARTBEAT = "minecraft:entity.warden.heartbeat";
    private static final String LAUGH = "minecraft:entity.witch.celebrate";

    private NightScenes() {
    }

    // ================================================================== Acto 1

    public static Scene door() {
        return Scene.of("night_door", () -> List.of(
                // Limpia lo que haya quedado de una corrida anterior, ubica la puerta y elige el lugar del corral
                Steps.run(NightScenes::prepareDoor),

                // Nico aparece afuera de la puerta, mirandola
                Steps.spawn("nico", () -> ModEntities.NICO.get(), Targets.point("casa_afuera"), npc -> {
                }),
                Steps.lookAt("nico", Targets.point("casa_puerta")),
                Steps.waitTicks(100),

                // Tres golpes en la puerta
                knock(), Steps.waitTicks(14), knock(), Steps.waitTicks(14), knock(),
                Steps.waitTicks(50),
                Steps.dialogue(Speaker.NICO, "n.door_01", 2.5F),
                Steps.waitTicks(30),
                knock(),
                Steps.dialogue(Speaker.NICO, "n.door_02", 3.5F),

                // Espera a que el jugador salga o se acerque a la puerta
                Steps.waitUntilPlayerNear("nico", 5.0D, 20 * 60),
                Steps.lookAt("nico", Targets.playerEyes()),
                Steps.waitTicks(20),

                // La leyenda
                Steps.dialogue(Speaker.NICO, "n.leg_01", 3.5F),
                Steps.parallel(
                        Steps.dialogue(
                                DialogueLine.of(Speaker.NICO, "n.leg_02", 4.0F),
                                DialogueLine.of(Speaker.NICO, "n.leg_03", 4.5F)),
                        Steps.sequence(
                                Steps.waitTicks(110),
                                Steps.lookAt("nico", Targets.point("corral")),
                                Steps.action("nico", ActionAnim.POINT, true),
                                Steps.lookAt("nico", Targets.playerEyes()))),
                Steps.dialogue(
                        DialogueLine.of(Speaker.NICO, "n.leg_04", 3.5F),
                        DialogueLine.of(Speaker.NICO, "n.leg_05", 4.0F),
                        DialogueLine.of(Speaker.NICO, "n.leg_06", 4.5F),
                        DialogueLine.of(Speaker.NICO, "n.leg_07", 4.5F)),
                Steps.parallel(
                        Steps.dialogue(Speaker.NICO, "n.leg_08", 3.5F),
                        Steps.action("nico", ActionAnim.SCARED, true)),
                Steps.dialogue(
                        DialogueLine.of(Speaker.NICO, "n.leg_09", 4.5F),
                        DialogueLine.of(Speaker.NICO, "n.leg_10", 4.0F),
                        DialogueLine.of(Speaker.NICO, "n.leg_11", 4.0F),
                        DialogueLine.of(Speaker.NICO, "n.leg_12", 4.0F)),

                Steps.setFlag(StoryFlags.N_LEGEND_DONE, true),
                Steps.startQuest("q_rastro")))
                .restartable(true)
                .maxTicks(20 * 600);
    }

    private static SceneStep knock() {
        return Steps.sound(KNOCK, Targets.point("casa_puerta"), 1.8F, 0.9F);
    }

    /** Ubica la puerta mas cercana, deja a Nico un lugar afuera y elige donde estara el corral. */
    private static void prepareDoor(SceneContext ctx) {
        ServerPlayer player = ctx.player();
        ServerLevel level = ctx.level();
        StoryState state = ctx.story();

        // Corrida anterior: no deben quedar personajes de la historia
        for (BaseStoryNpc npc : level.getEntitiesOfClass(BaseStoryNpc.class, player.getBoundingBox().inflate(160.0D))) {
            npc.discard();
        }
        for (CorpseEntity corpse : level.getEntitiesOfClass(CorpseEntity.class, player.getBoundingBox().inflate(160.0D))) {
            corpse.discard();
        }

        Optional<DoorFinder.DoorSpot> door = DoorFinder.findNearest(level, player.blockPosition(), 24);
        BlockPos doorPos;
        BlockPos outside;
        if (door.isPresent()) {
            doorPos = door.get().door();
            outside = door.get().outside();
        } else {
            // No hay puertas cerca: Nico golpea "en el aire" unos pasos delante del jugador
            BlockPos ahead = BlockPos.containing(Targets.aheadOfPlayer(5.0D).resolve(ctx));
            doorPos = ahead;
            outside = ahead;
        }
        final BlockPos origin = doorPos;

        Vec3 spot = AiUtil.standableAt(level, outside.getX(), outside.getZ(), outside.getY())
                .orElse(Vec3.atBottomCenterOf(outside));
        state.setAnchor(player.blockPosition());
        state.setPoint("casa_puerta", doorPos);
        state.setPoint("casa_afuera", BlockPos.containing(spot));

        BlockPos corral = Sites.chooseSite(level, origin, 80, 100)
                .orElseGet(() -> Sites.surface(level, origin.getX() + 70, origin.getZ()));
        state.setPoint("corral", corral);
        state.setFlag(StoryFlags.N_FARM_BUILT, false);
    }

    // ================================================================== Acto 2: el camino al corral

    public static Scene guide() {
        return Scene.of("night_guide", () -> List.of(
                Steps.run(NightScenes::buildFarm),
                Steps.control("nico"),
                Steps.dialogue(Speaker.NICO, "n.trail_01", 3.0F),

                // Nico guia al jugador; mientras tanto, sustos en el camino
                Steps.withBackground(
                        Steps.guideTo("nico", "corral", 6.0D, 14.0D, 20 * 420),
                        Steps.sequence(
                                Steps.waitTicks(20 * 12),
                                Steps.sound(WHISTLE, Targets.behindPlayer(10.0D), 2.0F, 1.0F),
                                Steps.waitTicks(40),
                                Steps.dialogue(
                                        DialogueLine.of(Speaker.NICO, "n.trail_02", 3.0F),
                                        DialogueLine.of(Speaker.NICO, "n.trail_03", 3.5F)),
                                Steps.waitTicks(20 * 8),
                                // El Pomberito empieza a rondar: aparece donde no se lo mira
                                Steps.spawnFree("pomberito", () -> ModEntities.POMBERITO.get(),
                                        Targets.near(Targets.behindPlayer(40.0D), 0.0D, 6.0D),
                                        NightScenes::makeSupernatural),
                                Steps.waitTicks(20 * 10),
                                Steps.sound(HEARTBEAT, Targets.player(), 1.5F, 1.0F),
                                Steps.dialogue(
                                        DialogueLine.of(Speaker.NICO, "n.trail_04", 3.0F),
                                        DialogueLine.of(Speaker.NICO, "n.trail_05", 3.5F)))),

                Steps.lookAt("nico", Targets.point("corral")),
                Steps.dialogue(Speaker.NICO, "n.farm_01", 3.0F),
                Steps.setFlag(StoryFlags.N_ARRIVED_CORRAL, true)))
                .restartable(true)
                .maxTicks(20 * 600);
    }

    /** Construye el corral abandonado (una sola vez) y guarda donde esta el poste del Pomberito. */
    private static void buildFarm(SceneContext ctx) {
        StoryState state = ctx.story();
        BlockPos center = state.getPoint("corral");
        if (center == null || state.hasFlag(StoryFlags.N_FARM_BUILT)) {
            return;
        }
        ServerLevel level = ctx.level();
        level.getChunkAt(center); // asegura que el terreno este cargado
        BlockPos post = Sites.buildDeadFarm(level, center);
        state.setPoint("corral_post", post);
        state.setFlag(StoryFlags.N_FARM_BUILT, true);
    }

    private static void makeSupernatural(BaseStoryNpc npc) {
        if (npc instanceof PomberitoEntity pomberito) {
            pomberito.setBehavior(PomberitoState.SUPERNATURAL);
            pomberito.setBehaviorLocked(true);
        }
    }

    // ================================================================== Acto 2: el corral

    public static Scene corral() {
        Target perch = Targets.offset(Targets.point("corral_post"), 0.0D, 1.5D, 0.0D);
        Target overShoulder = Targets.offset(Targets.behindPlayer(1.6D), 0.0D, 2.0D, 0.0D);

        return Scene.of("night_corral", () -> List.of(
                Steps.control("nico"),
                Steps.lookAt("nico", Targets.point("corral")),

                // Investigacion
                Steps.dialogue(
                        DialogueLine.of(Speaker.NICO, "n.farm_02", 3.5F),
                        DialogueLine.of(Speaker.NICO, "n.farm_03", 4.0F)),
                Steps.parallel(
                        Steps.action("nico", ActionAnim.POINT, true),
                        Steps.dialogue(Speaker.NICO, "n.farm_04", 3.5F)),

                // El susto: latido, antorchas que se apagan de golpe
                Steps.sound(HEARTBEAT, Targets.player(), 1.6F, 0.9F),
                Steps.waitTicks(60),
                Steps.extinguish(Targets.point("corral"), 9),
                Steps.waitTicks(20),
                Steps.parallel(
                        Steps.action("nico", ActionAnim.SCARED, true),
                        Steps.dialogue(Speaker.NICO, "n.farm_05", 3.0F)),
                Steps.sound(WHISTLE, Targets.point("corral_post"), 2.5F, 1.0F),
                Steps.waitTicks(30),

                // El Pomberito aparece sobre el poste
                Steps.takeOrSpawn("pomberito", () -> ModEntities.POMBERITO.get(), perch,
                        npc -> npc.setAnimState(AnimState.STARE)),
                Steps.teleport("pomberito", perch),
                Steps.animState("pomberito", AnimState.STARE),

                // Camara de cine: obliga a mirarlo mientras se rie
                Steps.lock(true),
                Steps.parallel(
                        Steps.camera(overShoulder, overShoulder,
                                Targets.actorEyes("pomberito"), Targets.actorEyes("pomberito"), 100, false),
                        Steps.dialogue(
                                DialogueLine.of(Speaker.NICO, "n.farm_06", 3.0F),
                                DialogueLine.of(Speaker.NICO, "n.farm_07", 3.5F)),
                        Steps.sequence(
                                Steps.waitTicks(10),
                                Steps.lookAt("pomberito", Targets.playerEyes()),
                                Steps.waitTicks(25),
                                Steps.parallel(
                                        Steps.action("pomberito", ActionAnim.LAUGH, true),
                                        Steps.sound(LAUGH, Targets.actor("pomberito"), 2.5F, 0.55F)))),
                Steps.cameraEnd(),
                Steps.lock(false),

                // Desaparece y vuelve a rondar
                Steps.teleport("pomberito", Targets.near(Targets.behindPlayer(50.0D), 0.0D, 8.0D)),
                Steps.release("pomberito"),
                Steps.waitTicks(40),
                Steps.dialogue(
                        DialogueLine.of(Speaker.NICO, "n.farm_08", 4.0F),
                        DialogueLine.of(Speaker.NICO, "n.farm_09", 4.5F)),

                Steps.setFlag(StoryFlags.N_CLUE_FOUND, true),
                Steps.run(NightScenes::announceEndOfAvailableStory)))
                .restartable(true)
                .maxTicks(20 * 300);
    }

    private static void announceEndOfAvailableStory(SceneContext ctx) {
        ctx.player().sendSystemMessage(Component.literal(
                "[Pomberito] Fin de la parte disponible de la historia (actos 1 y 2). "
                        + "El resto llega en la proxima version. "
                        + "Usa /pomberito story reset para volver al dia y a la dificultad que tenia tu mundo."));
    }
}
