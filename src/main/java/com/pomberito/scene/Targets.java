package com.pomberito.scene;

import com.pomberito.ai.AiUtil;
import com.pomberito.entity.BaseStoryNpc;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * Puntos del mundo que usan los pasos de las escenas.
 */
public final class Targets {

    private Targets() {
    }

    public static Target fixed(double x, double y, double z) {
        Vec3 point = new Vec3(x, y, z);
        return ctx -> point;
    }

    /** Un lugar importante guardado en la historia (la puerta de la casa, el corral...). Si no existe, el jugador. */
    public static Target point(String name) {
        return ctx -> {
            BlockPos pos = ctx.story().getPoint(name);
            return pos == null ? ctx.player().position() : Vec3.atBottomCenterOf(pos);
        };
    }

    public static Target player() {
        return ctx -> ctx.player().position();
    }

    public static Target playerEyes() {
        return ctx -> ctx.player().getEyePosition();
    }

    /** Donde estan los pies de un personaje (si no existe, donde esta el jugador). */
    public static Target actor(String name) {
        return ctx -> ctx.actor(name).map(BaseStoryNpc::position).orElse(ctx.player().position());
    }

    /** Donde estan los ojos de un personaje (si no existe, los ojos del jugador). */
    public static Target actorEyes(String name) {
        return ctx -> ctx.actor(name).map(npc -> npc.getEyePosition()).orElse(ctx.player().getEyePosition());
    }

    /** Un punto de suelo delante del jugador, segun hacia donde mira (en horizontal). */
    public static Target aheadOfPlayer(double distance) {
        return ctx -> groundAt(ctx, horizontalLook(ctx).scale(distance));
    }

    /** Un punto de suelo detras del jugador. */
    public static Target behindPlayer(double distance) {
        return ctx -> groundAt(ctx, horizontalLook(ctx).scale(-distance));
    }

    public static Target offset(Target base, double dx, double dy, double dz) {
        return ctx -> base.resolve(ctx).add(dx, dy, dz);
    }

    /** Un punto donde se puede parar, entre minRadius y maxRadius del punto base. */
    public static Target near(Target base, double minRadius, double maxRadius) {
        return ctx -> {
            Vec3 center = base.resolve(ctx);
            return AiUtil.findStandable(ctx.level(), center, minRadius, maxRadius, ctx.level().getRandom(), 16)
                    .orElse(center);
        };
    }

    private static Vec3 horizontalLook(SceneContext ctx) {
        Vec3 look = ctx.player().getLookAngle();
        Vec3 flat = new Vec3(look.x, 0.0D, look.z);
        return flat.lengthSqr() < 1.0E-4D ? new Vec3(0.0D, 0.0D, 1.0D) : flat.normalize();
    }

    private static Vec3 groundAt(SceneContext ctx, Vec3 offset) {
        Vec3 point = ctx.player().position().add(offset);
        return AiUtil.standableAt(ctx.level(), Mth.floor(point.x), Mth.floor(point.z), Mth.floor(ctx.player().getY()))
                .orElse(point);
    }
}
