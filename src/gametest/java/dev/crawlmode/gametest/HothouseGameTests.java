package dev.crawlmode.gametest;

import dev.crawlmode.hothouse.SpringLeaves;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;

final class HothouseGameTests {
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
}
