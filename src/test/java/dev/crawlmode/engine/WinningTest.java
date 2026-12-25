package dev.crawlmode.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.crawlmode.engine.arms.Arsenal;
import dev.crawlmode.engine.audience.KillStyle;
import dev.crawlmode.engine.feat.Credits;
import dev.crawlmode.engine.feat.FeatLog;
import dev.crawlmode.engine.floorgen.FloorSpec;
import dev.crawlmode.engine.stairwell.StairwellSign;
import java.io.StringReader;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class WinningTest {
    private static final UUID CARL = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final UUID DONUT = UUID.fromString("00000000-0000-0000-0000-000000000002");
    private static final UUID MONGO = UUID.fromString("00000000-0000-0000-0000-000000000003");
    private static final HostLineSource TOPIC_ECHO = topic -> Optional.of(new HostLine(topic, topic));
    private static final long MIN = 20 * 60;
    private static final long TIMER = 30 * MIN;
    private static final long LAST_FLOOR_START = (FloorSpec.last().floor() - 1) * TIMER;

    private final FakeClock clock = new FakeClock();
    private CrawlEngine engine;

    private void start(UUID... crawlers) {
        engine = new CrawlEngine(clock, new CrawlConfig(72_000, 0, TIMER), TOPIC_ECHO);
        for (UUID c : crawlers) {
            engine.handle(new Event.CrawlerJoined(c));
        }
        engine.handle(new Event.ApocalypseCommanded());
    }

    private List<Effect> tickTo(long tick) {
        clock.advance(tick - clock.nowTicks());
        return engine.tick();
    }

    private void everyoneToTheLastFloor(UUID... crawlers) {
        for (long floorStart = 0; floorStart < LAST_FLOOR_START; floorStart += TIMER) {
            tickTo(floorStart + 22 * MIN);
            for (UUID c : crawlers) {
                engine.handle(new Event.StairwellUsed(c));
            }
        }
        tickTo(LAST_FLOOR_START + 25 * MIN);
    }

    @Test
    void passingTheLastStairwellShowsTheWinScreenAndReturnsTheCrawlerToVanilla() {
        start(CARL);
        everyoneToTheLastFloor(CARL);
        assertEquals(
                List.of(new Effect.RestoreWorld(CARL),
                        new Effect.ShowWinScreen(CARL, Credits.of(1, 0, 1, Optional.empty())),
                        new Effect.HostSays(CARL, new HostLine("win", "win")),
                        new Effect.EndTheSeason(List.of(CARL))),
                engine.handle(new Event.StairwellUsed(CARL)));
    }

    @Test
    void aBoxStillHeldAtTheWinOpensAtHomeWithTheLastFloorsPrizes() {
        engine = new CrawlEngine(clock, new CrawlConfig(72_000, 0, TIMER), TOPIC_ECHO,
                LootTables.load(new StringReader("copper rolls 1\ncopper food minecraft:bread weight=1\nsilver rolls 1\nsilver food minecraft:bread weight=1\ngold rolls 1\ngold food minecraft:bread weight=1\nradiant rolls 1\nradiant food minecraft:bread weight=1\nmidnight rolls 1\nmidnight food minecraft:bread weight=1\njackpot rolls 1\njackpot food minecraft:bread weight=1\n")), bound -> 0);
        engine.handle(new Event.CrawlerJoined(CARL));
        engine.handle(new Event.CrawlerJoined(DONUT));
        engine.handle(new Event.ApocalypseCommanded());
        everyoneToTheLastFloor(CARL, DONUT);
        engine.handle(new Event.StairwellUsed(CARL));

        List<Effect> effects = engine.handle(new Event.LootBoxOpened(CARL, LootTier.COPPER));

        assertTrue(effects.stream().anyMatch(Effect.LootBoxOpening.class::isInstance), effects.toString());
        assertFalse(effects.stream().anyMatch(Effect.LootBoxBursts.class::isInstance), effects.toString());
    }

    private static Credits credits(List<Effect> effects) {
        return effects.stream().filter(Effect.ShowWinScreen.class::isInstance).map(Effect.ShowWinScreen.class::cast).findFirst()
                .orElseThrow().credits();
    }

    private static List<String> topics(List<Effect> effects) {
        return effects.stream().filter(Effect.HostSays.class::isInstance).map(says -> ((Effect.HostSays) says).line().topic()).toList();
    }

    @Test
    void aGroupIsCountedOutAndEverybodyHearsOfEachWinner() {
        start(CARL, DONUT, MONGO);
        everyoneToTheLastFloor(CARL, DONUT, MONGO);

        List<Effect> first = engine.handle(new Event.StairwellUsed(CARL));
        List<Effect> second = engine.handle(new Event.StairwellUsed(DONUT));
        List<Effect> last = engine.handle(new Event.StairwellUsed(MONGO));

        assertEquals(List.of("win", "win.next", "win.last"),
                List.of(first, second, last).stream().flatMap(won -> topics(won).stream()).toList());
        assertEquals(List.of(1, 2, 3), List.of(first, second, last).stream().map(won -> credits(won).place()).toList());
        assertEquals(List.of(2, 1, 0), List.of(first, second, last).stream().map(won -> credits(won).stillInside()).toList());
        assertTrue(second.contains(new Effect.TellOfAWin(DONUT, List.of(CARL, MONGO), new HostLine("win.others", "win.others"))));
    }

    @Test
    void theSeasonEndsForAllWinnersOnceTheLastOneIsOut() {
        start(CARL, DONUT);
        everyoneToTheLastFloor(CARL, DONUT);

        assertTrue(engine.handle(new Event.StairwellUsed(CARL)).stream().noneMatch(Effect.EndTheSeason.class::isInstance));
        assertTrue(engine.handle(new Event.StairwellUsed(DONUT)).contains(new Effect.EndTheSeason(List.of(CARL, DONUT))));
    }

    @Test
    void theCreditsNameWhatTheWinnerDid() {
        start(CARL);
        engine.withFeats(new FeatLog(Arsenal.shipped()));
        everyoneToTheLastFloor(CARL);
        for (KillStyle style : List.of(KillStyle.WEAPON, KillStyle.EXPLOSION)) {
            engine.handle(new Event.KillSeen(CARL, style, 1));
        }
        engine.handle(new Event.KilledWith(CARL, "crawlmode:showstopper"));

        Credits credits = credits(engine.handle(new Event.StairwellUsed(CARL)));
        assertEquals(2, credits.kills());
        assertEquals(1, credits.weapons());
        assertEquals(0, credits.bosses());
    }

    @Test
    void everyWinHasItsShippedLines() {
        DataFileHostLineSource host = DataFileHostLineSource.shipped(size -> 0);
        for (String topic : List.of("win", "win.next", "win.last")) {
            assertTrue(host.lineFor(topic).isPresent(), topic);
        }
        assertTrue(host.lineFor("win.others").orElseThrow().text().contains(Effect.TellOfAWin.NAME));
    }

    @Test
    void onlyAWinnerMayTravelOutOfARunningCrawl() {
        start(CARL, DONUT);
        everyoneToTheLastFloor(CARL, DONUT);
        engine.handle(new Event.StairwellUsed(CARL));
        assertTrue(engine.mayTravelOut(CARL));
        assertFalse(engine.mayTravelOut(DONUT));
    }

    @Test
    void theBoardCountsDownToTheWindowAndThenToTheCollapse() {
        start(CARL);

        assertEquals(Optional.of(new StairwellSign(false, 20 * MIN)), engine.stairwellSign(1));
        tickTo(22 * MIN);
        assertEquals(Optional.of(new StairwellSign(true, 8 * MIN)), engine.stairwellSign(1));
        tickTo(31 * MIN);
        assertEquals(Optional.empty(), engine.stairwellSign(1));
    }

    @Test
    void theLastStairwellIsStillSealedOutsideTheWindow() {
        start(CARL);
        everyoneToTheLastFloor(CARL);
        tickTo(LAST_FLOOR_START + 5 * MIN);
        assertTrue(engine.handle(new Event.StairwellUsed(CARL)).get(0) instanceof Effect.StairwellSealed);
    }

    @Test
    void aWinnerIsNotKilledByTheLaterCollapseOfTheLastFloor() {
        start(CARL, DONUT);
        everyoneToTheLastFloor(CARL, DONUT);
        engine.handle(new Event.StairwellUsed(CARL));
        List<Effect> collapse = tickTo(LAST_FLOOR_START + TIMER);
        assertFalse(collapse.contains(new Effect.Collapse(CARL, FloorSpec.last().floor())));
        assertTrue(collapse.contains(new Effect.Collapse(DONUT, FloorSpec.last().floor())));
    }

    @Test
    void aWinnerWhoRejoinsIsNotPulledBackIntoTheCrawl() {
        start(CARL);
        everyoneToTheLastFloor(CARL);
        engine.handle(new Event.StairwellUsed(CARL));
        engine.handle(new Event.CrawlerLeft(CARL));
        assertEquals(List.of(), engine.handle(new Event.CrawlerJoined(CARL)));
    }

    @Test
    void aWinnerDyingLaterIsNotEliminated() {
        start(CARL);
        everyoneToTheLastFloor(CARL);
        engine.handle(new Event.StairwellUsed(CARL));
        assertEquals(List.of(), engine.handle(new Event.CrawlerDied(CARL)));
        assertFalse(engine.isEliminated(CARL));
    }
}
