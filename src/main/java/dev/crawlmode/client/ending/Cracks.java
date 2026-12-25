package dev.crawlmode.client.ending;

import dev.crawlmode.ending.Hollow;
import it.unimi.dsi.fastutil.longs.Long2IntLinkedOpenHashMap;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

final class Cracks {
    private static final int FIRST_ID = -7_600_000;
    private static final int MOST = 420;

    private final ClientLevel level;
    private final Long2IntLinkedOpenHashMap depths = new Long2IntLinkedOpenHashMap();

    Cracks(ClientLevel level) {
        this.level = level;
    }

    void deepen(BlockPos at, int deepest) {
        BlockState state = level.getBlockState(at);
        long key = at.asLong();
        int depth = depths.getOrDefault(key, 0);
        if (depth >= deepest || state.isAir() || state.getBlock() instanceof Hollow || depth == 0 && depths.size() >= MOST) {
            return;
        }
        depths.put(key, Math.min(deepest, depth + 2));
        level.destroyBlockProgress(idOf(key), at, depths.get(key));
    }

    void clear() {
        depths.keySet().forEach(key -> level.destroyBlockProgress(idOf(key), BlockPos.of(key), -1));
        depths.clear();
    }

    private static int idOf(long key) {
        return FIRST_ID - (Long.hashCode(key * 0x9E3779B97F4A7C15L) & 0xFFFFFFF);
    }
}
