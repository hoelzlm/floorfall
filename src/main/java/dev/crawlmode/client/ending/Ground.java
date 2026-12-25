package dev.crawlmode.client.ending;

import dev.crawlmode.ending.Hollow;
import dev.crawlmode.engine.ending.Shards;
import it.unimi.dsi.fastutil.longs.LongLinkedOpenHashSet;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

final class Ground {
    private static final int HEADROOM = 5;
    private static final int SEARCH = 48;
    private static final int TALLEST = 40;
    private static final int CROWN = 6;
    private static final int LARGEST_TREE = 260;

    private final ClientLevel level;
    private final boolean covered;
    private final int from;
    private final Map<Shards.Column, OptionalInt> known = new HashMap<>();

    Ground(ClientLevel level, BlockPos crawler) {
        this.level = level;
        this.covered = level.getHeight(Heightmap.Types.MOTION_BLOCKING, crawler.getX(), crawler.getZ()) > crawler.getY() + SEARCH / 2;
        this.from = crawler.getY() + HEADROOM;
    }

    OptionalInt at(Shards.Column column) {
        return known.computeIfAbsent(column, this::search);
    }

    private OptionalInt search(Shards.Column column) {
        if (!level.hasChunkAt(new BlockPos(column.x(), from, column.z()))) {
            return OptionalInt.empty();
        }
        int top = covered ? from : level.getHeight(Heightmap.Types.WORLD_SURFACE, column.x(), column.z());
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos(column.x(), top, column.z());
        if (covered && !level.getBlockState(at).isAir()) {
            return OptionalInt.empty();
        }
        for (int y = top; y > Math.max(level.getMinY(), top - SEARCH); y--) {
            BlockState state = level.getBlockState(at.setY(y));
            if (!state.getFluidState().isEmpty()) {
                return OptionalInt.empty();
            }
            if (state.is(Hollow.BREAKS_OPEN) && state.isCollisionShapeFullBlock(level, at)) {
                return OptionalInt.of(y);
            }
        }
        return OptionalInt.empty();
    }

    LongLinkedOpenHashSet piece(List<Shards.Column> columns, int depth, Excavation excavation) {
        LongLinkedOpenHashSet blocks = new LongLinkedOpenHashSet();
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (Shards.Column column : columns) {
            OptionalInt ground = at(column);
            if (ground.isEmpty()) {
                continue;
            }
            for (int y = ground.getAsInt() + 1; y <= ground.getAsInt() + TALLEST; y++) {
                BlockState state = level.getBlockState(at.set(column.x(), y, column.z()));
                if (level.getBlockEntity(at) != null) {
                    return new LongLinkedOpenHashSet();
                }
                if (y == ground.getAsInt() + 1 && state.is(BlockTags.LOGS)) {
                    fell(at.immutable(), blocks, excavation);
                } else if (!(state.getBlock() instanceof LeavesBlock) && !state.is(BlockTags.LOGS)) {
                    take(at, state, blocks, excavation);
                }
                if (state.isAir() && !covered && y > level.getHeight(Heightmap.Types.WORLD_SURFACE, column.x(), column.z())) {
                    break;
                }
                if (covered && !state.isAir() && state.isCollisionShapeFullBlock(level, at)) {
                    break;
                }
            }
            for (int y = ground.getAsInt(); y > ground.getAsInt() - depth; y--) {
                take(at.set(column.x(), y, column.z()), level.getBlockState(at), blocks, excavation);
            }
        }
        return blocks;
    }

    boolean carriesSomething(List<Shards.Column> columns) {
        for (Shards.Column column : columns) {
            OptionalInt ground = at(column);
            if (ground.isPresent() && !level.getBlockState(new BlockPos(column.x(), ground.getAsInt() + 2, column.z())).isAir()) {
                return true;
            }
        }
        return false;
    }

    private void fell(BlockPos foot, LongLinkedOpenHashSet blocks, Excavation excavation) {
        record Step(BlockPos at, int fromTheTrunk) {}
        Deque<Step> next = new ArrayDeque<>(List.of(new Step(foot, 0)));
        LongLinkedOpenHashSet seen = new LongLinkedOpenHashSet(new long[] {foot.asLong()});
        while (!next.isEmpty() && seen.size() < LARGEST_TREE * 8) {
            Step step = next.poll();
            BlockState state = level.getBlockState(step.at());
            take(step.at(), state, blocks, excavation);
            for (BlockPos beside : BlockPos.betweenClosed(step.at().offset(-1, -1, -1), step.at().offset(1, 1, 1))) {
                BlockState other = level.getBlockState(beside);
                boolean trunk = step.fromTheTrunk() == 0 && other.is(BlockTags.LOGS) && beside.getY() >= foot.getY() && beside.distManhattan(foot) < TALLEST;
                boolean leaf = other.getBlock() instanceof LeavesBlock && step.fromTheTrunk() < CROWN && beside.distManhattan(step.at()) == 1
                        && (!other.hasProperty(LeavesBlock.DISTANCE) || other.getValue(LeavesBlock.DISTANCE) >= step.fromTheTrunk() + 1);
                if ((trunk || leaf) && seen.add(beside.asLong())) {
                    next.add(new Step(beside.immutable(), trunk ? 0 : step.fromTheTrunk() + 1));
                }
            }
        }
    }

    private void take(BlockPos at, BlockState state, LongLinkedOpenHashSet blocks, Excavation excavation) {
        if (!state.isAir() && state.getFluidState().isEmpty() && level.getBlockEntity(at) == null && !excavation.isGone(at)) {
            blocks.add(at.asLong());
        }
    }
}
