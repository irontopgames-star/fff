package com.pomberito.scene;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import com.pomberito.entity.CorpseEntity;
import com.pomberito.registry.ModEntities;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.Optional;

/**
 * Lugares de la historia en el mundo: elegirlos y "decorarlos" con escenas de terror
 * (por ejemplo el corral abandonado con animales muertos).
 */
public final class Sites {

    private Sites() {
    }

    /** Primer bloque libre sobre el suelo, en esa columna (ignora las copas de los arboles). */
    public static BlockPos surface(ServerLevel level, int x, int z) {
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        return new BlockPos(x, y, z);
    }

    /** Elige un lugar bastante plano, de suelo firme y sin agua, a esa distancia del origen. */
    public static Optional<BlockPos> chooseSite(ServerLevel level, BlockPos origin, int minDistance, int maxDistance) {
        RandomSource random = level.getRandom();
        for (int attempt = 0; attempt < 24; attempt++) {
            double angle = random.nextDouble() * Math.PI * 2.0D;
            double distance = minDistance + random.nextDouble() * (maxDistance - minDistance);
            int x = origin.getX() + (int) Math.round(Math.cos(angle) * distance);
            int z = origin.getZ() + (int) Math.round(Math.sin(angle) * distance);
            BlockPos site = surface(level, x, z);
            if (isGoodSite(level, site)) {
                return Optional.of(site);
            }
        }
        return Optional.empty();
    }

    private static boolean isGoodSite(ServerLevel level, BlockPos site) {
        int[][] offsets = {{0, 0}, {4, 0}, {-4, 0}, {0, 4}, {0, -4}};
        int minY = Integer.MAX_VALUE;
        int maxY = Integer.MIN_VALUE;
        for (int[] offset : offsets) {
            BlockPos pos = surface(level, site.getX() + offset[0], site.getZ() + offset[1]);
            BlockPos below = pos.below();
            if (!level.getFluidState(pos).isEmpty() || !level.getFluidState(below).isEmpty()) {
                return false;
            }
            BlockState ground = level.getBlockState(below);
            if (!ground.isFaceSturdy(level, below, Direction.UP) || ground.is(BlockTags.LOGS)) {
                return false;
            }
            minY = Math.min(minY, pos.getY());
            maxY = Math.max(maxY, pos.getY());
        }
        return maxY - minY <= 3;
    }

    /**
     * Construye el corral abandonado: vallado roto, fogata y antorchas, heno, telarananas, huesos y calaveras,
     * manchas de sangre con un rastro hacia el monte, animales muertos tumbados en el suelo, y un poste
     * donde se va a parar el Pomberito. Devuelve la posicion de ese poste.
     */
    public static BlockPos buildDeadFarm(ServerLevel level, BlockPos center) {
        RandomSource random = level.getRandom();
        int cx = center.getX();
        int cz = center.getZ();

        // Vallado roto (le faltan tramos)
        for (int i = 0; i < 44; i++) {
            if (random.nextFloat() < 0.35F) {
                continue;
            }
            double angle = i / 44.0D * Math.PI * 2.0D;
            place(level, cx + (int) Math.round(Math.cos(angle) * 5.0D),
                    cz + (int) Math.round(Math.sin(angle) * 5.0D), Blocks.OAK_FENCE.defaultBlockState());
        }

        // El poste donde se va a parar el Pomberito
        BlockPos post = surface(level, cx + 4, cz - 4);
        level.setBlock(post, Blocks.OAK_FENCE.defaultBlockState(), 3);

        // Fogata y antorchas (despues se apagan de golpe)
        place(level, cx, cz, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, true));
        place(level, cx + 3, cz + 3, Blocks.TORCH.defaultBlockState());
        place(level, cx - 3, cz + 3, Blocks.TORCH.defaultBlockState());
        place(level, cx + 3, cz - 3, Blocks.TORCH.defaultBlockState());
        place(level, cx - 3, cz - 3, Blocks.TORCH.defaultBlockState());

        // Heno, telaranas, huesos y calaveras
        for (int i = 0; i < 3; i++) {
            place(level, cx + random.nextInt(7) - 3, cz + random.nextInt(7) - 3, Blocks.HAY_BLOCK.defaultBlockState());
        }
        for (int i = 0; i < 6; i++) {
            place(level, cx + random.nextInt(9) - 4, cz + random.nextInt(9) - 4, Blocks.COBWEB.defaultBlockState());
        }
        for (int i = 0; i < 4; i++) {
            place(level, cx + random.nextInt(7) - 3, cz + random.nextInt(7) - 3, Blocks.BONE_BLOCK.defaultBlockState());
        }
        for (int i = 0; i < 2; i++) {
            place(level, cx + random.nextInt(7) - 3, cz + random.nextInt(7) - 3,
                    Blocks.SKELETON_SKULL.defaultBlockState());
        }

        // Sangre: manchas alrededor y un rastro que se va hacia el monte
        for (int i = 0; i < 14; i++) {
            placeBlood(level, cx + random.nextInt(9) - 4, cz + random.nextInt(9) - 4);
        }
        double trail = random.nextDouble() * Math.PI * 2.0D;
        for (int i = 3; i <= 22; i++) {
            placeBlood(level, cx + (int) Math.round(Math.cos(trail) * i) + random.nextInt(3) - 1,
                    cz + (int) Math.round(Math.sin(trail) * i) + random.nextInt(3) - 1);
        }

        // Animales muertos: el modelo del animal tumbado en el suelo, con un charco de sangre alrededor.
        // No sueltan nada (ni carne ni cuero): son solo escenografia.
        String[] animals = {"minecraft:cow", "minecraft:cow", "minecraft:sheep", "minecraft:sheep",
                "minecraft:pig", "minecraft:chicken", "minecraft:chicken"};
        for (String kind : animals) {
            CorpseEntity corpse = ModEntities.CORPSE.get().create(level);
            if (corpse == null) {
                continue;
            }
            BlockPos pos = surface(level, cx + random.nextInt(9) - 4, cz + random.nextInt(9) - 4);
            corpse.setKind(kind);
            corpse.moveTo(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D, random.nextFloat() * 360.0F, 0.0F);
            level.addFreshEntity(corpse);
            placeBlood(level, pos.getX(), pos.getZ());
            placeBlood(level, pos.getX() + 1, pos.getZ());
            placeBlood(level, pos.getX() - 1, pos.getZ());
            placeBlood(level, pos.getX(), pos.getZ() + 1);
            placeBlood(level, pos.getX(), pos.getZ() - 1);
        }

        // Huesos sueltos y briznas de paja (pista del sombrero)
        for (int i = 0; i < 4; i++) {
            BlockPos pos = surface(level, cx + random.nextInt(9) - 4, cz + random.nextInt(9) - 4);
            level.addFreshEntity(new ItemEntity(level, pos.getX() + 0.5D, pos.getY() + 0.3D, pos.getZ() + 0.5D,
                    new ItemStack(Items.BONE, 1 + random.nextInt(2))));
        }
        for (int i = 0; i < 3; i++) {
            BlockPos pos = surface(level, cx + random.nextInt(9) - 4, cz + random.nextInt(9) - 4);
            level.addFreshEntity(new ItemEntity(level, pos.getX() + 0.5D, pos.getY() + 0.3D, pos.getZ() + 0.5D,
                    new ItemStack(Items.WHEAT, 1 + random.nextInt(2))));
        }
        return post;
    }

    /** Pone un bloque sobre el suelo de esa columna, reemplazando pasto y plantas bajas. */
    private static void place(ServerLevel level, int x, int z, BlockState state) {
        BlockPos pos = surface(level, x, z);
        BlockPos below = pos.below();
        if (level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()
                && level.getFluidState(pos).isEmpty()
                && level.getBlockState(below).isFaceSturdy(level, below, Direction.UP)) {
            level.setBlock(pos, state, 3);
        }
    }

    private static void placeBlood(ServerLevel level, int x, int z) {
        place(level, x, z, Blocks.REDSTONE_WIRE.defaultBlockState());
    }
}
