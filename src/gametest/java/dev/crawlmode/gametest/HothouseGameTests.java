package dev.crawlmode.gametest;

import dev.crawlmode.hothouse.SpringLeaves;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;

final class HothouseGameTests {
    private static final int UNVISITED = 4096;
    private static final int STILL_SMARTING = 100;

    private HothouseGameTests() {}

    @CrawlGameTest(ownCrawl = true)
    static void aSpringLeafThrowsUpWhoeverStandsOnItButNotWhoeverSneaks(GameTestHelper helper) {
        FloorArena arena = FloorArena.enter(helper);
        arena.set(2, 0, 6, Blocks.SLIME_BLOCK);
        arena.set(8, 0, 6, Blocks.SLIME_BLOCK);
        var sneaking = arena.companion(8.5, 6.5);
        sneaking.setShiftKeyDown(true);
        helper.succeedWhen(() -> {
            helper.assertTrue(MockCrawlers.timesMoved(arena.crawler(), motion -> motion.y > SpringLeaves.THROW / 2) > 0, "the spring leaf did not throw");
            helper.assertTrue(arena.crawler().isIgnoringFallDamageFromCurrentImpulse(), "the way down from a spring leaf hurts");
            helper.assertTrue(sneaking.getDeltaMovement().y <= 0, "thrown although sneaking");
        });
    }

    @CrawlGameTest(ownCrawl = true)
    static void theTickHandlersLoadNoChunk(GameTestHelper helper) {
        FloorArena arena = FloorArena.enter(helper);
        ServerPlayer gone = arena.companion(8.5, 6.5);
        helper.startSequence().thenIdle(2).thenExecute(() -> {
            MockCrawlers.leave(gone);
            gone.snapTo(new Vec3(gone.getX() + UNVISITED, Math.floor(gone.getY()), gone.getZ() + UNVISITED));
            ChunkPos there = gone.chunkPosition();
            helper.assertTrue(gone.level().getChunkSource().getChunkNow(there.x(), there.z()) == null, "the chunk is loaded already");
            EventHooks.firePlayerTickPost(gone);
            helper.assertTrue(gone.level().getChunkSource().getChunkNow(there.x(), there.z()) == null, "a tick handler loaded a chunk");
        }).thenSucceed();
    }

    @CrawlGameTest(ownCrawl = true)
    static void aCrawlerWhoHasLeftIsNotTickedAnyMore(GameTestHelper helper) {
        ServerPlayer gone = MockCrawlers.join(helper);
        MockCrawlers.rejoin(helper, gone);
        gone.hurtTime = STILL_SMARTING;
        helper.startSequence()
                .thenIdle(3)
                .thenExecute(() -> helper.assertValueEqual(gone.hurtTime, STILL_SMARTING, "ticks of a Crawler who has left"))
                .thenSucceed();
    }
}
