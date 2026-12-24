package dev.crawlmode.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class FloorSkipTest {
    private static final UUID CARL = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final UUID DONUT = UUID.fromString("00000000-0000-0000-0000-000000000002");
    private static final HostLineSource TOPIC_ECHO = topic -> Optional.of(new HostLine(topic, topic));
    private static final long MIN = 20 * 60;
    private static final long TIMER = 90 * MIN;

    private final FakeClock clock = new FakeClock();
    private CrawlEngine engine;

    private void start(UUID... crawlers) {
        engine = new CrawlEngine(clock, new CrawlConfig(72_000, 0, TIMER), TOPIC_ECHO);
        for (UUID c : crawlers) {
            engine.handle(new Event.CrawlerJoined(c));
        }
    }

    private void startCrawl(UUID... crawlers) {
        start(crawlers);
        engine.handle(new Event.ApocalypseCommanded());
    }

    private List<Effect> tickTo(long tick) {
        clock.advance(tick - clock.nowTicks());
        return engine.tick();
    }

    @Test
    void skipToTheDescentWindowLetsEveryCrawlerDescend() {
        startCrawl(CARL, DONUT);
        tickTo(5 * MIN);

        List<Effect> skipped = engine.handle(new Event.FloorSkipped(OptionalInt.empty()));

        assertEquals(new Effect.TimerSkipped(10 * MIN), skipped.get(0));
        assertEquals(new Effect.PullToFloor(CARL, 2), engine.handle(new Event.StairwellUsed(CARL)).getFirst());
        assertEquals(new Effect.PullToFloor(DONUT, 2), engine.handle(new Event.StairwellUsed(DONUT)).getFirst());
    }

    @Test
    void skipToMinutesRemainingSetsTheTimeLeft() {
        startCrawl(CARL);

        engine.handle(new Event.FloorSkipped(OptionalInt.of(30)));

        assertTrue(tickTo(20).contains(new Effect.ShowTimer(CARL, 30 * MIN - 20)));
    }

    @Test
    void skipToZeroMinutesCollapsesTheFloorOnTheNextTick() {
        startCrawl(CARL);

        engine.handle(new Event.FloorSkipped(OptionalInt.of(0)));

        assertTrue(tickTo(1).contains(new Effect.Collapse(CARL, 1)));
    }

    @Test
    void skipBeyondTheFullTimerIsClampedToTheFullTimer() {
        startCrawl(CARL);

        List<Effect> skipped = engine.handle(new Event.FloorSkipped(OptionalInt.of(500)));

        assertEquals(new Effect.TimerSkipped(TIMER), skipped.get(0));
    }

    @Test
    void skipBackOutOfTheWindowSealsTheStairwellAgain() {
        startCrawl(CARL);
        engine.handle(new Event.FloorSkipped(OptionalInt.empty()));

        engine.handle(new Event.FloorSkipped(OptionalInt.of(40)));

        assertEquals(List.of(new Effect.StairwellSealed(CARL, 30 * MIN)),
                engine.handle(new Event.StairwellUsed(CARL)));
    }

    @Test
    void skipIntoTheWindowAnnouncesItOnTheNextTick() {
        startCrawl(CARL);

        engine.handle(new Event.FloorSkipped(OptionalInt.empty()));

        assertTrue(tickTo(1).stream()
                .anyMatch(e -> e instanceof Effect.HostSays s && s.line().text().equals("descent-window")));
    }

    @Test
    void skipBeforeTheApocalypseIsRefused() {
        start(CARL);

        assertEquals(List.of(new Effect.SkipRefused()), engine.handle(new Event.FloorSkipped(OptionalInt.empty())));
    }

    @Test
    void refusedSkipLeavesTheTimerUntouched() {
        start(CARL);
        engine.handle(new Event.FloorSkipped(OptionalInt.of(1)));

        engine.handle(new Event.ApocalypseCommanded());

        assertEquals(List.of(), tickTo(1));
    }

    @Test
    void skipAfterEveryoneWentDownEarlyMovesOnToTheirFloor() {
        startCrawl(CARL);
        engine.handle(new Event.FloorSkipped(OptionalInt.empty()));
        engine.handle(new Event.StairwellUsed(CARL));

        List<Effect> skipped = engine.handle(new Event.FloorSkipped(OptionalInt.empty()));

        assertTrue(skipped.contains(new Effect.TimerSkipped(10 * MIN)));
        assertEquals(new Effect.PullToFloor(CARL, 3), engine.handle(new Event.StairwellUsed(CARL)).getFirst());
    }

    @Test
    void anEarlyArrivalSeesTheTimeUntilTheirOwnFloorCollapses() {
        startCrawl(CARL);
        engine.handle(new Event.FloorSkipped(OptionalInt.empty()));
        engine.handle(new Event.StairwellUsed(CARL));

        assertTrue(tickTo(20).contains(new Effect.ShowTimer(CARL, 10 * MIN - 20 + TIMER)));
    }

    @Test
    void anEarlyArrivalKeepsTheirTimeWhenTheFloorAboveCollapses() {
        startCrawl(CARL);
        engine.handle(new Event.FloorSkipped(OptionalInt.empty()));
        engine.handle(new Event.StairwellUsed(CARL));

        tickTo(10 * MIN);

        assertTrue(tickTo(10 * MIN + 20).contains(new Effect.ShowTimer(CARL, TIMER - 20)));
    }
}
