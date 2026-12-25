package dev.crawlmode.combat;

import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;

public final class LoadedBlocks {
    private LoadedBlocks() {}

    public static BlockState at(ServerLevel level, BlockPos at) {
        LevelChunk chunk = level.getChunkSource().getChunkNow(SectionPos.blockToSectionCoord(at.getX()), SectionPos.blockToSectionCoord(at.getZ()));
        return chunk == null ? Blocks.AIR.defaultBlockState() : chunk.getBlockState(at);
    }
}
