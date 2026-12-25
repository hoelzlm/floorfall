package dev.crawlmode.engine;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;
import org.junit.jupiter.api.Test;

class HarmBetweenCrawlersTest {
    private static final UUID CARL = UUID.randomUUID();
    private static final UUID MATE = UUID.randomUUID();

    private final CrawlEngine engine = new CrawlEngine(new FakeClock(), new CrawlConfig(72_000));

    @Test
    void crawlersMayHarmEachOtherBeforeTheApocalypse() {
        engine.handle(new Event.CrawlerJoined(CARL));

        assertTrue(engine.mayHarm(CARL, MATE));
    }

    @Test
    void noCrawlerHarmsAnotherOnceTheApocalypseHappened() {
        engine.handle(new Event.CrawlerJoined(CARL));
        engine.handle(new Event.ApocalypseCommanded());

        assertFalse(engine.mayHarm(CARL, MATE));
    }

    @Test
    void aCrawlerStillHarmsThemself() {
        engine.handle(new Event.CrawlerJoined(CARL));
        engine.handle(new Event.ApocalypseCommanded());

        assertTrue(engine.mayHarm(CARL, CARL));
    }
}
