package dev.crawlmode.engine.arms;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.crawlmode.engine.Clock;
import dev.crawlmode.engine.CrawlConfig;
import dev.crawlmode.engine.CrawlEngine;
import dev.crawlmode.engine.EliminationConfig;
import dev.crawlmode.engine.Event;
import dev.crawlmode.engine.HostLineSource;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ArmourSetTest {
    private static final UUID ONE = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final UUID TWO = UUID.fromString("00000000-0000-0000-0000-000000000002");
    private static final ArmourSet SET = new ArmourSet("set", 1, 1, 1, 1, 1, 0.25, 10);

    private long now;

    private CrawlEngine engine() {
        Clock clock = () -> now;
        return new CrawlEngine(clock, new CrawlConfig(72_000)).withArmourSet(SET);
    }

    @Test
    void onlyAFullSetSoftensTheWearersOwnBlast() {
        assertEquals(2, SET.ownBlast(8, 4), 1e-9);
        assertEquals(8, SET.ownBlast(8, 3), 1e-9);
    }

    @Test
    void aFullSetRescuesOnceAndThenNeedsItsCooldown() {
        CrawlEngine engine = engine();

        assertTrue(engine.rescue(ONE, 4));
        now = 199;
        assertFalse(engine.rescue(ONE, 4));
        now = 200;
        assertTrue(engine.rescue(ONE, 4));
    }

    @Test
    void anIncompleteSetRescuesNobodyAndSpendsNothing() {
        CrawlEngine engine = engine();

        assertFalse(engine.rescue(ONE, 3));
        assertTrue(engine.rescue(ONE, 4));
    }

    @Test
    void oneCrawlersRescueDoesNotSpendAnothers() {
        CrawlEngine engine = engine();
        engine.rescue(ONE, 4);

        assertTrue(engine.rescue(TWO, 4));
    }

    @Test
    void leavingAndRejoiningDoesNotResetTheCooldown() {
        CrawlEngine engine = engine();
        engine.handle(new Event.CrawlerJoined(ONE));
        engine.rescue(ONE, 4);
        engine.handle(new Event.CrawlerLeft(ONE));
        engine.handle(new Event.CrawlerJoined(ONE));

        assertFalse(engine.rescue(ONE, 4));
    }

    @Test
    void aFreshCrawlStartsWithTheRescueReady() {
        Clock clock = () -> now;
        CrawlEngine engine = new CrawlEngine(clock, new CrawlConfig(72_000), HostLineSource.SILENT,
                new EliminationConfig(EliminationConfig.Mode.PERMANENT, true)).withArmourSet(SET);
        engine.handle(new Event.CrawlerJoined(ONE));
        engine.handle(new Event.ApocalypseCommanded());
        engine.rescue(ONE, 4);
        engine.handle(new Event.CrawlerDied(ONE));
        engine.handle(new Event.FreshCrawlChosen(ONE));

        assertTrue(engine.rescue(ONE, 4));
    }
}
