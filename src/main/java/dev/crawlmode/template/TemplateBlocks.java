package dev.crawlmode.template;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

public final class TemplateBlocks {
    private static final int WRITE_FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SKIP_ON_PLACE;

    private TemplateBlocks() {}

    public static void write(ServerLevel level, BlockPos at, BlockState state) {
        level.setBlock(at, state, WRITE_FLAGS);
    }
}
