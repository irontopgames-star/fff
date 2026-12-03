package com.pomberito.ai;

import com.pomberito.anim.AnimState;
import com.pomberito.entity.PomberitoEntity;
import com.pomberito.story.StoryFlags;
import com.pomberito.story.StoryState;
import net.minecraft.server.MinecraftServer;

/**
 * Cerebro del Pomberito: su estado cambia segun el dia de la historia, la hora y las banderas.
 * Una escena (o un comando) puede forzar un estado bloqueandolo con setBehaviorLocked(true).
 *
 *  Fuera de la historia (creado con un comando de prueba): tranquilo.
 *  Durante la historia (actos 1 a 5): sobrenatural (aparece donde no se lo mira y desaparece),
 *  y agresivo cuando empieza la persecucion final (bandera d5_chase, acto 5).
 */
public final class PomberitoBrain {

    private PomberitoBrain() {
    }

    public static void tick(PomberitoEntity pomberito) {
        if (pomberito.isCinematic()) {
            return;
        }
        if (!pomberito.isBehaviorLocked() && pomberito.tickCount % 20 == 0) {
            PomberitoState desired = chooseBase(pomberito);
            if (desired != pomberito.getBehavior()) {
                pomberito.setBehavior(desired);
            }
        }
        applyAnimation(pomberito);
    }

    private static PomberitoState chooseBase(PomberitoEntity pomberito) {
        int act = pomberito.getStoryDay();
        if (act == 0) {
            return PomberitoState.CALM; // fuera de la historia (por ejemplo, creado con un comando de prueba)
        }
        if (act >= 5 && chaseStarted(pomberito)) {
            return PomberitoState.AGGRESSIVE;
        }
        return PomberitoState.SUPERNATURAL;
    }

    private static boolean chaseStarted(PomberitoEntity pomberito) {
        MinecraftServer server = pomberito.getServer();
        return server != null && StoryState.get(server).hasFlag(StoryFlags.D5_CHASE);
    }

    private static void applyAnimation(PomberitoEntity pomberito) {
        boolean moving = pomberito.getNavigation().isInProgress();
        AnimState animation = switch (pomberito.getBehavior()) {
            case CALM -> moving && pomberito.wantsRun() ? AnimState.RUN : AnimState.AUTO;
            case PLAYFUL -> moving ? AnimState.RUN : AnimState.AUTO;
            case SCARED -> moving ? AnimState.RUN : AnimState.HIDE;
            case OBSERVING, SUPERNATURAL -> AnimState.STARE;
            case HIDDEN -> moving ? AnimState.CRAWL : AnimState.HIDE;
            case AGGRESSIVE -> moving || pomberito.getTarget() != null ? AnimState.RUN : AnimState.AUTO;
        };
        pomberito.setAnimState(animation);
    }
}
