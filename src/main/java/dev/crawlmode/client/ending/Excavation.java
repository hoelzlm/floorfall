package dev.crawlmode.client.ending;

import com.mojang.logging.LogUtils;
import dev.crawlmode.ending.Hollow;
import it.unimi.dsi.fastutil.longs.Long2IntLinkedOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectLinkedOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import java.util.function.LongPredicate;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueInput;
import org.slf4j.Logger;

final class Excavation {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int PER_TICK = 900;
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    private record Known(BlockState state, CompoundTag contents) {}

    private final ClientLevel level;
    private final Long2ObjectLinkedOpenHashMap<Known> hidden = new Long2ObjectLinkedOpenHashMap<>();
    private final Long2IntLinkedOpenHashMap waiting = new Long2IntLinkedOpenHashMap();

    Excavation(ClientLevel level) {
        this.level = level;
        Hollow.recall(this::stoodAt);
    }

    private BlockState stoodAt(BlockPos at) {
        Known known = hidden.get(at.asLong());
        return known == null ? Blocks.AIR.defaultBlockState() : known.state();
    }

    int backlogTicks() {
        return waiting.size() / PER_TICK;
    }

    boolean isGone(BlockPos at) {
        return waiting.containsKey(at.asLong()) || level.getBlockState(at).getBlock() instanceof Hollow;
    }

    void dig(BlockPos at, int gloom) {
        BlockState state = level.getBlockState(at);
        if (!state.isAir() && state.getFluidState().isEmpty() && !(state.getBlock() instanceof Hollow)) {
            waiting.put(at.asLong(), gloom);
        }
    }

    void tick() {
        for (int i = 0; i < PER_TICK && !waiting.isEmpty(); i++) {
            long key = waiting.firstLongKey();
            replace(BlockPos.of(key), waiting.removeFirstInt());
        }
    }

    private void replace(BlockPos at, int gloom) {
        BlockState state = level.getBlockState(at);
        if (state.isAir() || state.getBlock() instanceof Hollow) {
            return;
        }
        BlockState hollow = Hollow.inPlaceOf(state, level, at, gloom);
        BlockEntity contents = level.getBlockEntity(at);
        hidden.put(at.asLong(), new Known(state, contents == null ? null : contents.saveWithoutMetadata(level.registryAccess())));
        level.setBlock(at, hollow, FLAGS);
    }

    void restore(LongPredicate which) {
        waiting.keySet().removeIf(which::test);
        var entries = hidden.long2ObjectEntrySet().iterator();
        while (entries.hasNext()) {
            Long2ObjectMap.Entry<Known> entry = entries.next();
            if (which.test(entry.getLongKey())) {
                putBack(BlockPos.of(entry.getLongKey()), entry.getValue());
                entries.remove();
            }
        }
    }

    private void putBack(BlockPos at, Known known) {
        if (!(level.getBlockState(at).getBlock() instanceof Hollow)) {
            return;
        }
        level.setBlock(at, known.state(), FLAGS);
        BlockEntity contents = level.getBlockEntity(at);
        if (contents != null && known.contents() != null) {
            contents.loadWithComponents(TagValueInput.create(new ProblemReporter.ScopedCollector(contents.problemPath(), LOGGER),
                    level.registryAccess(), known.contents()));
        }
    }
}
