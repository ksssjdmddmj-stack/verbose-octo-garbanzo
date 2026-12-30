package dev.ultimates;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Remembers every block an ability removes so it can be put back exactly. */
final class Journal {
    /** Send to clients, no neighbour shape updates, no drops. */
    static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS;

    private final ServerLevel level;
    private final Map<BlockPos, BlockState> saved = new LinkedHashMap<>();
    private List<BlockPos> queue;
    private int next;

    Journal(ServerLevel level) {
        this.level = level;
    }

    /** Containers, unbreakable blocks and fluids are left alone. */
    boolean canTake(BlockPos pos, BlockState state) {
        return !state.isAir() && !state.hasBlockEntity() && state.getFluidState().isEmpty()
                && state.getDestroySpeed(level, pos) >= 0;
    }

    void take(BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (!canTake(pos, state)) return;
        saved.putIfAbsent(pos.immutable(), state);
        level.setBlock(pos, Blocks.AIR.defaultBlockState(), FLAGS);
    }

    /** Restores up to count blocks, lowest first. */
    void restoreSome(int count) {
        if (queue == null) {
            queue = new ArrayList<>(saved.keySet());
            queue.sort(Comparator.comparingInt(BlockPos::getY));
            next = 0;
        }
        for (int i = 0; i < count && next < queue.size(); i++, next++) {
            BlockPos pos = queue.get(next);
            level.setBlock(pos, saved.get(pos), FLAGS);
            unbury(pos);
        }
        if (next >= queue.size()) {
            saved.clear();
            queue = null;
        }
    }

    void restoreAll() {
        while (!saved.isEmpty()) restoreSome(Integer.MAX_VALUE);
    }

    int size() {
        return saved.size();
    }

    private void unbury(BlockPos pos) {
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(pos))) {
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING, e.getBlockX(), e.getBlockZ());
            e.teleportTo(e.getX(), y + 0.1, e.getZ());
        }
    }
}
