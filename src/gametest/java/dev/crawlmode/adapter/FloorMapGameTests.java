package dev.crawlmode.adapter;

import dev.crawlmode.engine.boss.Bosses;
import dev.crawlmode.engine.floorgen.CellPos;
import dev.crawlmode.engine.floorgen.FloorLayout;
import dev.crawlmode.engine.map.DotKind;
import dev.crawlmode.engine.map.Terrain;
import dev.crawlmode.gametest.CrawlGameTest;
import dev.crawlmode.gametest.Crawls;
import dev.crawlmode.gametest.MockCrawlers;
import dev.crawlmode.network.MapDotsPayload;
import dev.crawlmode.network.MapTerrainPayload;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.GameType;

final class FloorMapGameTests {
    private static final int REACH = 24;

    private FloorMapGameTests() {}

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void theMapReceivesWallsFloorAndDoorwaysOfTheRoomsAround(GameTestHelper helper) {
        ServerPlayer crawler = MockCrawlers.join(helper);
        Crawls.apocalypse(helper.getLevel().getServer());
        helper.succeedWhen(() -> {
            Set<Terrain> kinds = MockCrawlers.received(crawler, MapTerrainPayload.class).stream()
                    .flatMap(payload -> payload.tiles().stream()).flatMap(tile -> tile.terrain().stream()).collect(Collectors.toSet());
            helper.assertTrue(kinds.containsAll(Set.of(Terrain.WALL, Terrain.FLOOR, Terrain.DOORWAY)), "the map shows only " + kinds);
        });
    }

    @CrawlGameTest(ownCrawl = true, maxTicks = 6000)
    static void aBossIsMarkedUntilItDiesByAnyCause(GameTestHelper helper) {
        ServerPlayer crawler = MockCrawlers.join(helper);
        crawler.setGameMode(GameType.CREATIVE);
        Crawls.apocalypse(helper.getLevel().getServer());
        CellPos lair = BossAdapter.bossCells(1).iterator().next();
        crawler.teleportTo(lair.originX() + 8, FloorLayout.FLOOR_Y + 1, lair.originZ() + 8);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(bossMarked(crawler), "no Boss mark"))
                .thenExecute(() -> {
                    helper.assertFalse(bossesNear(crawler).isEmpty(), "a mark without a Boss");
                    bossesNear(crawler).forEach(boss -> boss.kill(crawler.level()));
                })
                .thenWaitUntil(() -> helper.assertFalse(bossMarked(crawler), "the mark of a dead Boss is still there"))
                .thenSucceed();
    }

    private static List<Mob> bossesNear(ServerPlayer crawler) {
        return crawler.level().getEntitiesOfClass(Mob.class, crawler.getBoundingBox().inflate(REACH),
                mob -> mob.entityTags().stream().anyMatch(tag -> tag.startsWith(Bosses.MOB_TAG)));
    }

    private static boolean bossMarked(ServerPlayer crawler) {
        List<MapDotsPayload> pictures = MockCrawlers.received(crawler, MapDotsPayload.class);
        return !pictures.isEmpty() && pictures.getLast().dots().stream().anyMatch(dot -> dot.kind() == DotKind.BOSS);
    }
}
