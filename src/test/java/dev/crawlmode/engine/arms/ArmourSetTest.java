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
    private static final SetPower.Rescue RESCUE = new SetPower.Rescue(0.25, 10);

    private long now;

    private CrawlEngine engine() {
        Clock clock = () -> now;
        return new CrawlEngine(clock, new CrawlConfig(72_000)).withRescue(RESCUE);
    }

    @Test
    void onlyFourPiecesAreASet() {
        assertTrue(ArmourSet.isComplete(4));
        assertFalse(ArmourSet.isComplete(3));
        assertEquals(2, RESCUE.ownBlast(8), 1e-9);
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
                new EliminationConfig(EliminationConfig.Mode.PERMANENT, true)).withRescue(RESCUE);
        engine.handle(new Event.CrawlerJoined(ONE));
        engine.handle(new Event.ApocalypseCommanded());
        engine.rescue(ONE, 4);
        engine.handle(new Event.CrawlerDied(ONE));
        engine.handle(new Event.FreshCrawlChosen(ONE));

        assertTrue(engine.rescue(ONE, 4));
    }

    @Test
    void theDrumsAreDueAfterAWalk() {
        SetPower.Drums drums = new SetPower.Drums(16, 9, 4);

        assertFalse(drums.isDue(15.9));
        assertTrue(drums.isDue(16));
    }

    @Test
    void theCouchHelpsOnlyWhoHasSatDownAndNeverCompletely() {
        SetPower.Couch couch = new SetPower.Couch(1.5, 35);

        assertEquals(10, couch.taken(10, 29), 1e-9);
        assertEquals(6.5, couch.taken(10, 30), 1e-9);
        assertEquals(6.5, couch.taken(10, 30_000), 1e-9);
    }

    @Test
    void spellsChargeTheNextBlowUpToALimit() {
        SetPower.Duet duet = new SetPower.Duet(2, 1, 50, 12);

        assertEquals(4, duet.charged(0, 8), 1e-9);
        assertEquals(12, duet.charged(10, 8), 1e-9);
    }

    @Test
    void theSuitBurstsBelowItsShareOfHealthButNotForTheDead() {
        SetPower.Dive dive = new SetPower.Dive(30, 6, 5, 60);

        assertTrue(dive.bursts(5, 20));
        assertFalse(dive.bursts(6, 20));
        assertFalse(dive.bursts(0, 20));
    }
}
