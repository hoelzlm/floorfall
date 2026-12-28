package dev.crawlmode.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.crawlmode.engine.map.DotKind;
import dev.crawlmode.engine.map.FloorMapConfig;
import dev.crawlmode.engine.map.MapCell;
import dev.crawlmode.engine.map.MapDot;
import dev.crawlmode.engine.map.MapRect;
import dev.crawlmode.engine.map.Sighting;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class BossMarksTest {
    private static final UUID CARL = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final MapCell LAIR = new MapCell(100, 0);

    private final CrawlEngine engine = crawl();

    private static CrawlEngine crawl() {
        CrawlEngine engine = new CrawlEngine(new FakeClock(), new CrawlConfig(72_000)).withFloorMap(new FloorMapConfig(10, 10, 1));
        engine.handle(new Event.CrawlerJoined(CARL));
        engine.handle(new Event.ApocalypseCommanded());
        engine.handle(new Event.CrawlerMoved(CARL, 0, 0));
        engine.handle(new Event.BossesLocated(1, List.of(LAIR)));
        return engine;
    }

    private List<Effect> scan(Sighting... sightings) {
        return engine.handle(new Event.EntitiesScanned(CARL, 0, 0, List.of(sightings)));
    }

    private static List<Effect> marks(MapDot... dots) {
        return List.of(new Effect.UpdateMapDots(CARL, 1, List.of(dots)));
    }

    private void revealLair() {
        engine.handle(new Event.BossKilled(CARL, LootTier.GOLD, 0, 0, List.of(new MapRect(96, -8, 111, 7))));
    }

    @Test
    void aBossOutsideTheRevealedAreaHasNoMark() {
        assertEquals(List.of(), scan());
    }

    @Test
    void aBossInsideARevealedAreaIsMarkedHoweverFarAway() {
        revealLair();

        assertEquals(marks(new MapDot(DotKind.BOSS, 100, 0)), scan());
    }

    @Test
    void theMarkFollowsTheBossAndStandsBesideOtherDots() {
        revealLair();
        engine.handle(new Event.BossesLocated(1, List.of(new MapCell(101, 2))));

        assertEquals(marks(new MapDot(DotKind.MONSTER, 3, 0), new MapDot(DotKind.BOSS, 101, 2)),
                scan(new Sighting(DotKind.MONSTER, 3, 0)));
    }

    @Test
    void aDeadBossLosesItsMark() {
        revealLair();
        scan();
        engine.handle(new Event.BossesLocated(1, List.of()));

        assertEquals(marks(), scan());
    }

    @Test
    void aBossOfAnotherFloorHasNoMark() {
        engine.handle(new Event.BossesLocated(1, List.of()));
        engine.handle(new Event.BossesLocated(2, List.of(new MapCell(1, 1))));

        assertEquals(List.of(), scan());
    }

    @Test
    void anAreaBossHasAMarkOfItsOwn() {
        revealLair();
        engine.handle(new Event.BossesLocated(1, List.of(), List.of(LAIR)));

        assertEquals(marks(new MapDot(DotKind.AREA_BOSS, 100, 0)), scan());
    }
}
