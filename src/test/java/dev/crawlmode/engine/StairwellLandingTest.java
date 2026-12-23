package dev.crawlmode.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.OptionalInt;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class StairwellLandingTest {
    private static final UUID CARL = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final UUID DONUT = UUID.fromString("00000000-0000-0000-0000-000000000002");
    private static final long MIN = 20 * 60;
    private static final long TIMER = 90 * MIN;

    private final FakeClock clock = new FakeClock();
    private CrawlEngine engine;

    private void startCrawl(UUID... crawlers) {
        engine = new CrawlEngine(clock, new CrawlConfig(72_000, 0, TIMER));
        for (UUID c : crawlers) {
            engine.handle(new Event.CrawlerJoined(c));
        }
        engine.handle(new Event.ApocalypseCommanded());
    }

    private List<Effect> tickTo(long tick) {
        clock.advance(tick - clock.nowTicks());
        return engine.tick();
    }

    @Test
    void theStairwellsOpenWhenTheDescentWindowOpens() {
        startCrawl(CARL);

        assertFalse(tickTo(TIMER - 10 * MIN - 1).contains(new Effect.OpenStairwells(1)));
        assertTrue(tickTo(TIMER - 10 * MIN).contains(new Effect.OpenStairwells(1)));
        assertFalse(tickTo(TIMER - 5 * MIN).contains(new Effect.OpenStairwells(1)));
    }

    @Test
    void theNextFloorsStairwellsAreSealedAfterACollapse() {
        startCrawl(CARL);
        tickTo(TIMER - 5 * MIN);
        engine.handle(new Event.StairwellUsed(CARL));

        assertTrue(tickTo(TIMER).contains(new Effect.SealStairwells(2)));
    }

    @Test
    void skippingBackOutOfTheWindowSealsTheStairwellsAgain() {
        startCrawl(CARL);
        tickTo(TIMER - 5 * MIN);

        List<Effect> skipped = engine.handle(new Event.FloorSkipped(OptionalInt.of(30)));

        assertTrue(skipped.contains(new Effect.SealStairwells(1)));
        assertTrue(tickTo(TIMER - 5 * MIN + 20 * MIN).contains(new Effect.OpenStairwells(1)));
    }

    @Test
    void skippingToTheWindowOpensTheStairwells() {
        startCrawl(CARL);

        engine.handle(new Event.FloorSkipped(OptionalInt.empty()));

        assertTrue(tickTo(1).contains(new Effect.OpenStairwells(1)));
    }

    @Test
    void walkingOntoTheLandingInTheWindowDescends() {
        startCrawl(CARL);
        tickTo(TIMER - 5 * MIN);

        assertEquals(List.of(new Effect.PullToFloor(CARL, 2)), engine.handle(new Event.LandingsScanned(Set.of(CARL))));
    }

    @Test
    void walkingOntoTheLandingBeforeTheWindowOnlyShowsTheOpeningTime() {
        startCrawl(CARL);
        tickTo(5 * MIN);

        assertEquals(List.of(new Effect.StairwellSealed(CARL, TIMER - 15 * MIN)),
                engine.handle(new Event.LandingsScanned(Set.of(CARL))));
    }

    @Test
    void aCrawlerAlreadyOnTheLandingDescendsWhenTheWindowOpens() {
        startCrawl(CARL, DONUT);
        tickTo(5 * MIN);
        engine.handle(new Event.LandingsScanned(Set.of(CARL)));

        List<Effect> opened = tickTo(TIMER - 10 * MIN);

        assertTrue(opened.contains(new Effect.PullToFloor(CARL, 2)));
        assertFalse(opened.contains(new Effect.PullToFloor(DONUT, 2)));
    }

    @Test
    void aCrawlerWhoLeftTheLandingBeforeTheWindowOpensStaysOnTheFloor() {
        startCrawl(CARL);
        tickTo(5 * MIN);
        engine.handle(new Event.LandingsScanned(Set.of(CARL)));
        engine.handle(new Event.LandingsScanned(Set.of()));

        assertFalse(tickTo(TIMER - 10 * MIN).contains(new Effect.PullToFloor(CARL, 2)));
    }

    @Test
    void aCrawlerDescendsOnlyOnceFromTheLanding() {
        startCrawl(CARL);
        tickTo(5 * MIN);
        engine.handle(new Event.LandingsScanned(Set.of(CARL)));
        tickTo(TIMER - 10 * MIN);

        assertFalse(tickTo(TIMER - 9 * MIN).contains(new Effect.PullToFloor(CARL, 2)));
    }

    @Test
    void aCrawlerStandingOnTheLandingIsTreatedAsEnteringOnlyOnce() {
        startCrawl(CARL);
        tickTo(5 * MIN);
        engine.handle(new Event.LandingsScanned(Set.of(CARL)));

        assertEquals(List.of(), engine.handle(new Event.LandingsScanned(Set.of(CARL))));
    }

    @Test
    void aCrawlerWhoWalksOffAndBackOntoTheLandingEntersAgain() {
        startCrawl(CARL);
        tickTo(5 * MIN);
        engine.handle(new Event.LandingsScanned(Set.of(CARL)));
        engine.handle(new Event.LandingsScanned(Set.of()));

        assertEquals(List.of(new Effect.StairwellSealed(CARL, TIMER - 15 * MIN)),
                engine.handle(new Event.LandingsScanned(Set.of(CARL))));
    }

    @Test
    void anEliminatedCrawlerStandingOnTheLandingNeverDescends() {
        startCrawl(CARL, DONUT);
        tickTo(5 * MIN);
        engine.handle(new Event.LandingsScanned(Set.of(CARL)));
        engine.handle(new Event.CrawlerDied(CARL));

        assertEquals(List.of(), engine.handle(new Event.LandingsScanned(Set.of(CARL))));
        assertFalse(tickTo(TIMER - 10 * MIN).contains(new Effect.PullToFloor(CARL, 2)));
    }

    @Test
    void theLandingIsForgottenWhenTheFloorCollapses() {
        startCrawl(CARL, DONUT);
        engine.handle(new Event.LandingsScanned(Set.of(CARL)));
        tickTo(TIMER);

        assertEquals(List.of(), engine.handle(new Event.LandingsScanned(Set.of(CARL))));
    }
}
