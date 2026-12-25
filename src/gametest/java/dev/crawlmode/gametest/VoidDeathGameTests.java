package dev.crawlmode.gametest;

import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;

final class VoidDeathGameTests {
    private VoidDeathGameTests() {}

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void aCrawlerWhoFallsOutOfTheWorldWatchesFromInsideIt(GameTestHelper helper) {
        ServerPlayer crawler = MockCrawlers.join(helper);
        Crawls.apocalypse(helper.getLevel().getServer());
        Crawls.visitFloor(crawler, 1);
        MockCrawlers.arrive(crawler);
        crawler.teleportTo(crawler.getX(), crawler.level().getMinY() - 80, crawler.getZ());
        MockCrawlers.arrive(crawler);

        crawler.hurtServer(crawler.level(), crawler.damageSources().fellOutOfWorld(), Float.MAX_VALUE);

        helper.assertValueEqual(crawler.gameMode(), GameType.SPECTATOR, "game mode");
        helper.assertTrue(crawler.getY() > crawler.level().getMinY(), "still falling at " + crawler.getY());
        helper.succeed();
    }
}
