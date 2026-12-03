package com.pomberito.ai;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.Optional;

/**
 * Utilidades comunes de la IA: buscar suelo donde pararse y saber si el jugador mira algo.
 */
public final class AiUtil {

    private AiUtil() {
    }

    /** Busca un punto donde pararse, en un anillo alrededor de center. */
    public static Optional<Vec3> findStandable(Level level, Vec3 center, double minRadius, double maxRadius,
                                               RandomSource random, int attempts) {
        for (int i = 0; i < attempts; i++) {
            double angle = random.nextDouble() * Math.PI * 2.0D;
            double radius = minRadius + random.nextDouble() * (maxRadius - minRadius);
            int x = Mth.floor(center.x + Math.cos(angle) * radius);
            int z = Mth.floor(center.z + Math.sin(angle) * radius);
            Optional<Vec3> spot = standableAt(level, x, z, Mth.floor(center.y));
            if (spot.isPresent()) {
                return spot;
            }
        }
        return Optional.empty();
    }

    /**
     * Busca, cerca de la altura nearY, un hueco de 2 bloques de aire sobre un suelo firme.
     * Empieza apenas por encima de nearY para no subirse a las copas de los arboles.
     */
    public static Optional<Vec3> standableAt(Level level, int x, int z, int nearY) {
        for (int y = nearY + 2; y >= nearY - 8; y--) {
            BlockPos feet = new BlockPos(x, y, z);
            if (!level.hasChunkAt(feet)) {
                return Optional.empty();
            }
            BlockPos below = feet.below();
            BlockPos head = feet.above();
            if (level.getBlockState(below).isFaceSturdy(level, below, Direction.UP)
                    && level.getBlockState(feet).getCollisionShape(level, feet).isEmpty()
                    && level.getBlockState(head).getCollisionShape(level, head).isEmpty()
                    && level.getFluidState(feet).isEmpty()) {
                return Optional.of(new Vec3(x + 0.5D, y, z + 0.5D));
            }
        }
        return Optional.empty();
    }

    /** true si el jugador tiene al objetivo cerca del centro de su vision y sin obstaculos. */
    public static boolean isLookingAt(LivingEntity viewer, Entity target) {
        Vec3 look = viewer.getViewVector(1.0F).normalize();
        Vec3 toTarget = target.getEyePosition().subtract(viewer.getEyePosition()).normalize();
        return look.dot(toTarget) > 0.9D && viewer.hasLineOfSight(target);
    }
}
