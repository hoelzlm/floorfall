package dev.crawlmode.engine.ending;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.crawlmode.engine.CrawlConfig;
import dev.crawlmode.engine.CrawlEngine;
import dev.crawlmode.engine.DoorFacing;
import dev.crawlmode.engine.DoorPos;
import dev.crawlmode.engine.Effect;
import dev.crawlmode.engine.Event;
import dev.crawlmode.engine.HostLine;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class EndingsInTheCrawlTest {
    private static final UUID ANA = new UUID(0, 1);
    private static final UUID BEN = new UUID(0, 2);
    private static final long DELAY = 72_000;
    private static final long FLOOR = 24_000;
    private static final DoorPos DOOR = new DoorPos(1, 10, 61, 10, DoorFacing.NORTH);

    private long now;
    private final CrawlEngine engine = new CrawlEngine(() -> now, new CrawlConfig(DELAY, 0, FLOOR), topic -> Optional.of(new HostLine(topic, topic)))
            .withEndings();

    private List<Effect> pass(long ticks) {
        List<Effect> effects = new ArrayList<>();
        for (long tick = 0; tick < ticks; tick++) {
            now++;
            effects.addAll(engine.tick());
        }
        return effects;
    }

    private static List<Show> shows(List<Effect> effects, UUID crawler) {
        return effects.stream().filter(e -> e instanceof Effect.ShowEnding shown && shown.crawler().equals(crawler))
                .map(e -> ((Effect.ShowEnding) e).show()).toList();
    }

    private static boolean pulls(List<Effect> effects, UUID crawler) {
        return effects.contains(new Effect.PullToFloor(crawler, 1));
    }

    private void join(UUID... crawlers) {
        for (UUID crawler : crawlers) {
            engine.handle(new Event.CrawlerJoined(crawler));
        }
    }

    private void onFloorOne(UUID... crawlers) {
        join(crawlers);
        engine.handle(new Event.ApocalypseCommanded());
    }

    @Test
    void theUpheavalBeginsTenSecondsBeforeTheApocalypse() {
        join(ANA);

        assertEquals(List.of(), shows(pass(DELAY - Endings.UPHEAVAL_TICKS - 1), ANA));
        assertEquals(List.of(new Show(Scene.UPHEAVAL, 0, 200, 200)), shows(pass(1), ANA));
    }

    @Test
    void theApocalypseComesWhenItAlwaysDid() {
        join(ANA);

        assertFalse(pulls(pass(DELAY - 1), ANA));
        assertTrue(pulls(pass(1), ANA));
    }

    @Test
    void theUpheavalEndsWithTheApocalypse() {
        join(ANA);
        pass(DELAY - 1);

        assertEquals(List.of(Show.QUIET), shows(pass(1), ANA));
    }

    @Test
    void aShowIsToldAgainOnlyEveryFiveSeconds() {
        join(ANA);

        assertEquals(List.of(200L, 100L), shows(pass(DELAY - 1), ANA).stream().map(Show::ticksLeft).toList());
    }

    @Test
    void whoeverJoinsInTheMiddleSeesTheRest() {
        join(ANA);
        pass(DELAY - 60);
        join(BEN);

        assertEquals(List.of(new Show(Scene.UPHEAVAL, 0, 59, 200)), shows(pass(1), BEN));
    }

    @Test
    void theHostSpeaksOnceWhenTheUpheavalBegins() {
        join(ANA);

        assertEquals(1, pass(DELAY - 1).stream().filter(new Effect.HostSays(ANA, new HostLine("apocalypse-now", "apocalypse-now"))::equals).count());
    }

    @Test
    void calledTheApocalypseComesAfterAShortUpheaval() {
        join(ANA);
        engine.handle(new Event.ApocalypseCalled());

        List<Effect> before = pass(Endings.SHORT_UPHEAVAL_TICKS - 1);

        assertEquals(new Show(Scene.UPHEAVAL, 0, 119, 120), shows(before, ANA).getFirst());
        assertFalse(pulls(before, ANA));
        assertTrue(pulls(pass(1), ANA));
    }

    @Test
    void callingTwiceDoesNotPutItOff() {
        join(ANA);
        engine.handle(new Event.ApocalypseCalled());
        pass(100);
        engine.handle(new Event.ApocalypseCalled());

        assertTrue(pulls(pass(20), ANA));
    }

    @Test
    void aRunningCrawlRefusesTheCall() {
        onFloorOne(ANA);

        assertEquals(List.of(new Effect.ApocalypseRefused()), engine.handle(new Event.ApocalypseCalled()));
    }

    @Test
    void aFloorCrumblesInItsLastMinute() {
        onFloorOne(ANA);

        assertEquals(List.of(), shows(pass(FLOOR - Endings.CRUMBLING_TICKS - 1), ANA));
        assertEquals(List.of(new Show(Scene.CRUMBLING, 1, 1200, 1200)), shows(pass(1), ANA));
    }

    @Test
    void nobodyIsEliminatedBeforeTheTimerRunsOut() {
        onFloorOne(ANA);

        assertFalse(pass(FLOOR - 1).contains(new Effect.Spectate(ANA)));
        assertTrue(pass(1).contains(new Effect.Spectate(ANA)));
    }

    @Test
    void theFloorGivesWayUnderWhoeverIsLeftBeforeTheElimination() {
        onFloorOne(ANA);
        pass(FLOOR - 1);

        List<Effect> effects = pass(1);

        Effect fall = new Effect.ShowEnding(ANA, new Show(Scene.FALL, 1, Endings.FALL_TICKS, Endings.FALL_TICKS));
        assertTrue(effects.contains(fall));
        assertTrue(effects.indexOf(fall) < effects.indexOf(new Effect.Spectate(ANA)));
        assertEquals(List.of(), shows(pass(100), ANA), "nothing cuts the fall short");
    }

    @Test
    void whoeverDescendedSeesNothingOfTheFloorAbove() {
        onFloorOne(ANA, BEN);
        pass(FLOOR - 1_000);
        engine.handle(new Event.StairwellUsed(BEN));

        List<Effect> effects = pass(1_000);

        assertEquals(List.of(Show.QUIET), shows(effects, BEN));
        assertEquals(Scene.FALL, shows(effects, ANA).getLast().scene());
    }

    @Test
    void aSafeRoomHearsOnlyAFarRumble() {
        onFloorOne(ANA);
        engine.handle(new Event.SafeRoomDoorUsed(ANA, DOOR));
        assertTrue(engine.isInSafeRoom(ANA));

        assertEquals(List.of(Scene.FAR_RUMBLE), shows(pass(FLOOR - 1), ANA).stream().map(Show::scene).distinct().toList());
    }

    @Test
    void skippingTheTimerCarriesTheShowAlong() {
        onFloorOne(ANA);
        pass(FLOOR - 400);
        engine.handle(new Event.FloorSkipped(OptionalInt.of(5)));

        assertEquals(List.of(Show.QUIET), shows(pass(1), ANA));
    }
}
