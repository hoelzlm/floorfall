package dev.crawlmode.gametest;

import dev.crawlmode.passage.Passages;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

final class PassageGameTests {
    private PassageGameTests() {}

    @CrawlGameTest
    static void aDoorThatWasOutOfSightWhenItShouldCloseClosesOnceItIsBack(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos door = helper.absolutePos(BlockPos.ZERO).offset(40_000, 0, 40_000);
        Passages passages = new Passages();
        helper.assertFalse(level.isLoaded(door), "the door is in sight");
        passages.openForAMoment(level, door);
        BlockState open = Blocks.OAK_DOOR.defaultBlockState().setValue(DoorBlock.OPEN, true);
        level.setBlock(door.below(), Blocks.STONE.defaultBlockState(), 3);
        level.setBlock(door, open, 2);
        level.setBlock(door.above(), open.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER), 2);
        helper.onEachTick(() -> passages.tick(level.getServer()));
        helper.succeedWhen(() -> helper.assertFalse(level.getBlockState(door).getValue(DoorBlock.OPEN), "still open"));
    }
}
