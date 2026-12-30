package dev.ultimates;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Random;

/** Builds the two test areas high above the world, 300 blocks east of the player. */
final class Arenas {
    private static final int Y = 150;

    private Arenas() {}

    private static void put(ServerLevel level, int x, int y, int z, BlockState state) {
        level.setBlock(new BlockPos(x, y, z), state, Journal.FLAGS);
    }

    private static void box(ServerLevel level, int x1, int y1, int z1, int x2, int y2, int z2, BlockState state) {
        for (BlockPos pos : BlockPos.betweenClosed(x1, y1, z1, x2, y2, z2)) {
            level.setBlock(pos, state, Journal.FLAGS);
        }
    }

    static void village(ServerPlayer player) {
        ServerLevel level = (ServerLevel) player.level();
        int cx = player.getBlockX() + 300, cz = player.getBlockZ();
        box(level, cx - 30, Y, cz - 30, cx + 30, Y + 18, cz + 30, Blocks.AIR.defaultBlockState());
        box(level, cx - 30, Y - 8, cz - 30, cx + 30, Y - 4, cz + 30, Blocks.STONE.defaultBlockState());
        box(level, cx - 30, Y - 3, cz - 30, cx + 30, Y - 2, cz + 30, Blocks.DIRT.defaultBlockState());
        box(level, cx - 30, Y - 1, cz - 30, cx + 30, Y - 1, cz + 30, Blocks.GRASS_BLOCK.defaultBlockState());
        box(level, cx - 1, Y - 1, cz - 30, cx + 1, Y - 1, cz + 30, Blocks.DIRT_PATH.defaultBlockState());

        int[][] houses = {{-11, 2}, {7, 4}, {-9, 14}, {8, 15}};
        for (int[] h : houses) {
            int x = cx + h[0], z = cz + h[1];
            box(level, x, Y, z, x + 5, Y + 3, z + 5, Blocks.OAK_PLANKS.defaultBlockState());
            box(level, x + 1, Y, z + 1, x + 4, Y + 3, z + 4, Blocks.AIR.defaultBlockState());
            box(level, x + 2, Y, z, x + 3, Y + 1, z, Blocks.AIR.defaultBlockState());
            box(level, x - 1, Y + 4, z - 1, x + 6, Y + 4, z + 6, Blocks.SPRUCE_PLANKS.defaultBlockState());
            box(level, x + 1, Y + 5, z + 1, x + 4, Y + 5, z + 4, Blocks.SPRUCE_PLANKS.defaultBlockState());
        }
        Random random = new Random(7);
        for (int i = 0; i < 24; i++) {
            int x = cx + (random.nextBoolean() ? 1 : -1) * (16 + random.nextInt(12));
            int z = cz + random.nextInt(52) - 26;
            box(level, x - 2, Y + 3, z - 2, x + 2, Y + 4, z + 2, Blocks.OAK_LEAVES.defaultBlockState()
                    .setValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT, true));
            box(level, x, Y, z, x, Y + 4, z, Blocks.OAK_LOG.defaultBlockState());
        }
        player.teleportTo(cx + 0.5, Y, cz - 18.5);
        for (int i = 0; i < 6; i++) {
            spawn(level, EntityType.ZOMBIE, cx - 5 + i * 2, Y, cz + 8);
            spawn(level, EntityType.PIG, cx - 5 + i * 2, Y, cz + 2);
        }
    }

    static void cliff(ServerPlayer player) {
        ServerLevel level = (ServerLevel) player.level();
        int cx = player.getBlockX() + 300, cz = player.getBlockZ() + 100;
        Random random = new Random(11);
        for (int dx = -36; dx <= 36; dx++) {
            for (int dz = -36; dz <= 52; dz++) {
                for (int y = Y; y < Y + 16; y++) put(level, cx + dx, y, cz + dz, Blocks.AIR.defaultBlockState());
                double edge = Math.sqrt(dx * dx + Math.pow((dz - 8) * 0.8, 2))
                        + Math.sin(dx * 0.4) * 2 + Math.cos(dz * 0.3) * 2;
                if (edge > 34) continue;
                int depth = 6 + (int) ((34 - edge) * 0.6) + random.nextInt(3);
                for (int y = Y - depth; y < Y; y++) {
                    BlockState state = y == Y - 1 && random.nextInt(4) == 0
                            ? Blocks.SNOW_BLOCK.defaultBlockState()
                            : random.nextInt(5) == 0 ? Blocks.ANDESITE.defaultBlockState()
                            : Blocks.STONE.defaultBlockState();
                    put(level, cx + dx, y, cz + dz, state);
                }
                // Jagged rim around the back and sides.
                if (edge > 29 && dz > -10) {
                    int peak = 2 + random.nextInt(9);
                    for (int y = Y; y < Y + peak; y++) put(level, cx + dx, y, cz + dz, Blocks.STONE.defaultBlockState());
                }
            }
        }
        player.teleportTo(cx + 0.5, Y, cz - 16.5);
        for (int i = 0; i < 8; i++) spawn(level, EntityType.HUSK, cx - 7 + i * 2, Y, cz + 6 + (i % 3) * 3);
    }

    private static void spawn(ServerLevel level, EntityType<?> type, int x, int y, int z) {
        type.spawn(level, new BlockPos(x, y, z), EntitySpawnReason.COMMAND);
    }
}
