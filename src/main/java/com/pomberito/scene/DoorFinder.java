package com.pomberito.scene;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

import java.util.Optional;

/**
 * Busca la puerta mas cercana (la de la casa del jugador) y el lugar de afuera donde se para quien golpea.
 */
public final class DoorFinder {

    /** door = bloque inferior de la puerta; outside = bloque de afuera, justo frente a la puerta. */
    public record DoorSpot(BlockPos door, BlockPos outside) {
    }

    private DoorFinder() {
    }

    public static Optional<DoorSpot> findNearest(ServerLevel level, BlockPos center, int radius) {
        BlockPos best = null;
        double bestDistance = Double.MAX_VALUE;
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                for (int dy = -6; dy <= 8; dy++) {
                    BlockPos pos = center.offset(dx, dy, dz);
                    if (!level.hasChunkAt(pos)) {
                        continue;
                    }
                    BlockState state = level.getBlockState(pos);
                    if (state.getBlock() instanceof DoorBlock && state.getValue(DoorBlock.HALF) == DoubleBlockHalf.LOWER) {
                        double distance = pos.distSqr(center);
                        if (distance < bestDistance) {
                            best = pos;
                            bestDistance = distance;
                        }
                    }
                }
            }
        }
        if (best == null) {
            return Optional.empty();
        }

        Direction facing = level.getBlockState(best).getValue(DoorBlock.FACING);
        BlockPos sideA = best.relative(facing);
        BlockPos sideB = best.relative(facing.getOpposite());
        boolean skyA = level.canSeeSky(sideA);
        boolean skyB = level.canSeeSky(sideB);
        BlockPos outside;
        if (skyA != skyB) {
            outside = skyA ? sideA : sideB;               // el lado que ve el cielo es "afuera"
        } else {
            outside = sideA.distSqr(center) >= sideB.distSqr(center) ? sideA : sideB; // el lado mas lejos del jugador
        }
        return Optional.of(new DoorSpot(best, outside));
    }
}
