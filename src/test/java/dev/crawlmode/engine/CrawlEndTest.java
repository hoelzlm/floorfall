package dev.crawlmode.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.crawlmode.engine.boss.BossMoment;
import dev.crawlmode.engine.floorgen.CellPos;
import dev.crawlmode.engine.floorgen.FloorSpec;
import dev.crawlmode.engine.floorgen.Stairwell;
import dev.crawlmode.engine.map.MapCell;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class CrawlEndTest {
    private static final UUID ANA = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final UUID BEN = UUID.fromString("00000000-0000-0000-0000-000000000002");
    private static final UUID CLEO = UUID.fromString("00000000-0000-0000-0000-000000000003");
    private static final DoorPos DOOR = new DoorPos(1, 5, 65, 7, DoorFacing.SOUTH);

    private final FakeClock clock = new FakeClock();

    private CrawlEngine crawl(EliminationConfig elimination, UUID... crawlers) {
        CrawlEngine engine = new CrawlEngine(clock, new CrawlConfig(72_000), topic -> Optional.of(new HostLine(topic, topic)),
                elimination);
        for (UUID crawler : crawlers) {
            engine.handle(new Event.CrawlerJoined(crawler));
        }
        engine.handle(new Event.ApocalypseCommanded());
        return engine;
    }

    private static Effect says(UUID crawler, String topic) {
        return new Effect.HostSays(crawler, new HostLine(topic, topic));
    }

    private List<Effect> collapse(CrawlEngine engine) {
        engine.handle(new Event.FloorSkipped(OptionalInt.of(1)));
        engine.tick();
        clock.advance(CrawlConfig.TICKS_PER_MINUTE);
        return engine.tick();
    }

    private void descendToTheLastFloor(CrawlEngine engine, UUID... crawlers) {
        for (int floor = 1; floor < FloorSpec.last().floor(); floor++) {
            descend(engine, crawlers);
        }
    }

    private void descend(CrawlEngine engine, UUID... crawlers) {
        engine.handle(new Event.FloorSkipped(OptionalInt.of(1)));
        engine.tick();
        for (UUID crawler : crawlers) {
            engine.handle(new Event.StairwellUsed(crawler));
        }
        clock.advance(CrawlConfig.TICKS_PER_MINUTE);
        engine.tick();
    }

    private List<Effect> pass(CrawlEngine engine, int seconds) {
        List<Effect> effects = new ArrayList<>();
        for (int i = 0; i < seconds; i++) {
            clock.advance(20);
            effects.addAll(engine.tick());
        }
        return effects;
    }

    private static boolean showsATimer(List<Effect> effects) {
        return effects.stream().anyMatch(Effect.ShowTimer.class::isInstance);
    }

    private static boolean pulls(List<Effect> effects) {
        return effects.stream().anyMatch(Effect.PullToFloor.class::isInstance);
    }

    @ParameterizedTest
    @EnumSource(EliminationConfig.Mode.class)
    void whoWasOfflineWhenTheirFloorCollapsedIsEliminatedOnRejoining(EliminationConfig.Mode mode) {
        CrawlEngine engine = crawl(new EliminationConfig(mode, false), ANA, BEN);
        engine.handle(new Event.CrawlerLeft(ANA));
        descend(engine, BEN);

        List<Effect> effects = engine.handle(new Event.CrawlerJoined(ANA));

        assertEquals(List.of(new Effect.Collapse(ANA, 1), new Effect.Spectate(ANA), says(ANA, "elimination"), says(BEN, "rival.fall")),
                effects);
        assertTrue(engine.isEliminated(ANA));
    }

    @Test
    void whoWasOfflineInsideTheirSafeRoomWhenTheirFloorCollapsedIsEliminatedToo() {
        CrawlEngine engine = crawl(EliminationConfig.DEFAULT, ANA, BEN);
        engine.handle(new Event.SafeRoomDoorUsed(ANA, DOOR));
        engine.handle(new Event.CrawlerLeft(ANA));
        descend(engine, BEN);

        List<Effect> effects = engine.handle(new Event.CrawlerJoined(ANA));

        assertTrue(effects.containsAll(List.of(new Effect.Spectate(ANA), new Effect.DeleteSafeRoom(ANA))), effects.toString());
        assertFalse(engine.isInSafeRoom(ANA));
    }

    @Test
    void whoRejoinsBeforeTheCollapseIsStillInTheCrawl() {
        CrawlEngine engine = crawl(EliminationConfig.DEFAULT, ANA, BEN);
        engine.handle(new Event.CrawlerLeft(ANA));
        engine.handle(new Event.FloorSkipped(OptionalInt.of(1)));

        assertTrue(engine.handle(new Event.CrawlerJoined(ANA)).contains(new Effect.PullToFloor(ANA, 1)));
    }

    @Test
    void whoGoesOfflineAheadOfTheOthersFindsTheirFloorStanding() {
        CrawlEngine engine = crawl(EliminationConfig.DEFAULT, ANA, BEN);
        engine.handle(new Event.FloorSkipped(OptionalInt.of(1)));
        engine.tick();
        engine.handle(new Event.StairwellUsed(ANA));
        engine.handle(new Event.CrawlerLeft(ANA));
        engine.handle(new Event.StairwellUsed(BEN));
        clock.advance(CrawlConfig.TICKS_PER_MINUTE);
        engine.tick();

        assertTrue(engine.handle(new Event.CrawlerJoined(ANA)).contains(new Effect.PullToFloor(ANA, 2)));
    }

    @Test
    void theCollapseOfTheLastFloorEndsTheCrawl() {
        CrawlEngine engine = crawl(EliminationConfig.DEFAULT, ANA, BEN);
        descendToTheLastFloor(engine, ANA, BEN);

        assertFalse(collapse(engine).contains(new Effect.SealStairwells(4)));
        assertFalse(showsATimer(pass(engine, 5)));
        assertEquals(List.of(says(CLEO, "crawl-over")), engine.handle(new Event.CrawlerJoined(CLEO)));
        assertTrue(engine.mayTravelOut(CLEO));
    }

    @Test
    void theCrawlIsOverOnceNobodyIsLeftInIt() {
        CrawlEngine engine = crawl(EliminationConfig.DEFAULT, ANA, BEN);
        engine.handle(new Event.CrawlerDied(ANA));
        assertTrue(pulls(engine.handle(new Event.CrawlerJoined(CLEO))));
        engine.handle(new Event.CrawlerDied(BEN));
        engine.handle(new Event.CrawlerDied(CLEO));

        UUID late = UUID.fromString("00000000-0000-0000-0000-000000000004");
        assertEquals(List.of(says(late, "crawl-over")), engine.handle(new Event.CrawlerJoined(late)));
    }

    @Test
    void theCrawlIsOverWhenTheLastOneInItWins() {
        CrawlEngine engine = crawl(EliminationConfig.DEFAULT, ANA);
        descendToTheLastFloor(engine, ANA);
        engine.handle(new Event.FloorSkipped(OptionalInt.of(1)));
        engine.tick();
        engine.handle(new Event.StairwellUsed(ANA));

        assertEquals(List.of(says(BEN, "crawl-over")), engine.handle(new Event.CrawlerJoined(BEN)));
    }

    @Test
    void anOfflineCrawlerOnAStandingFloorKeepsTheCrawlGoing() {
        CrawlEngine engine = crawl(EliminationConfig.DEFAULT, ANA, BEN);
        engine.handle(new Event.CrawlerLeft(ANA));
        engine.handle(new Event.CrawlerDied(BEN));

        assertTrue(engine.handle(new Event.CrawlerJoined(ANA)).contains(new Effect.PullToFloor(ANA, 1)));
    }

    @Test
    void whoWasOfflineWhenTheLastFloorCollapsedIsEliminatedOnRejoining() {
        CrawlEngine engine = crawl(EliminationConfig.DEFAULT, ANA, BEN);
        descendToTheLastFloor(engine, ANA, BEN);
        engine.handle(new Event.CrawlerLeft(ANA));
        collapse(engine);

        assertTrue(engine.handle(new Event.CrawlerJoined(ANA)).contains(new Effect.Spectate(ANA)));
    }

    @Test
    void aCrawlThatIsOverDoesNotStartAgainByItself() {
        CrawlEngine engine = crawl(EliminationConfig.DEFAULT, ANA);
        engine.handle(new Event.CrawlerDied(ANA));
        clock.advance(200_000);

        assertEquals(List.of(), engine.tick());
    }

    @Test
    void theCommandAfterTheEndBeginsANewCrawlFromACleanWorld() {
        CrawlEngine engine = crawl(EliminationConfig.DEFAULT, ANA, BEN);
        engine.handle(new Event.SafeRoomDoorUsed(BEN, DOOR));
        engine.handle(new Event.CrawlerDied(ANA));
        engine.handle(new Event.CrawlerDied(BEN));
        engine.handle(new Event.CrawlerJoined(CLEO));

        assertEquals(Stream.concat(FloorSpec.ALL.stream().map(spec -> new Effect.DiscardFloor(spec.floor())),
                Stream.of(new Effect.RestoreWorld(ANA), new Effect.RestoreWorld(BEN), new Effect.BeginAnew())).toList(),
                engine.handle(new Event.ApocalypseCommanded()));
        assertTrue(engine.mayTravelOut(ANA), "the way out of the old Floors must be open while they are cleared");

        List<Effect> begun = engine.handle(new Event.ApocalypseCommanded());
        for (UUID crawler : List.of(ANA, BEN, CLEO)) {
            assertTrue(begun.contains(new Effect.PullToFloor(crawler, 1)));
            assertFalse(engine.isEliminated(crawler));
        }
    }

    @Test
    void aStrangerFoundOnAFloorOfAnotherCrawlIsRestoredBeforeTheyJoinThisOne() {
        CrawlEngine engine = crawl(EliminationConfig.DEFAULT, ANA);

        assertEquals(List.of(new Effect.RestoreWorld(BEN), says(BEN, "crawl-lost")), engine.handle(new Event.CrawlerFoundOnFloor(BEN)));
        assertEquals(List.of(), engine.handle(new Event.CrawlerFoundOnFloor(ANA)));
    }

    @Test
    void theTimerDisappearsForTheEliminatedAndTheWinnerAndOnlyOnce() {
        CrawlEngine engine = crawl(EliminationConfig.DEFAULT, ANA, BEN);
        pass(engine, 1);
        engine.handle(new Event.CrawlerDied(ANA));

        List<Effect> next = pass(engine, 1);
        assertTrue(next.contains(new Effect.HideTimer(ANA)));
        assertFalse(next.contains(new Effect.HideTimer(BEN)));
        assertFalse(pass(engine, 1).contains(new Effect.HideTimer(ANA)));

        descendToTheLastFloor(engine, BEN);
        engine.handle(new Event.FloorSkipped(OptionalInt.of(1)));
        engine.tick();
        engine.handle(new Event.StairwellUsed(BEN));
        assertTrue(pass(engine, 1).contains(new Effect.HideTimer(BEN)));
    }

    @Test
    void theTimerDisappearsWithAFreshCrawl() {
        CrawlEngine engine = crawl(new EliminationConfig(EliminationConfig.Mode.PERMANENT, true), ANA, BEN);
        pass(engine, 1);
        engine.handle(new Event.CrawlerDied(ANA));
        engine.handle(new Event.FreshCrawlChosen(ANA));

        assertTrue(pass(engine, 1).containsAll(List.of(new Effect.HideTimer(ANA), new Effect.HideTimer(BEN))));
    }

    @Test
    void whoDiesInTheSafeRoomInRespawnModeIsOutsideAgain() {
        CrawlEngine engine = crawl(new EliminationConfig(EliminationConfig.Mode.RESPAWN, false), ANA);
        engine.handle(new Event.SafeRoomDoorUsed(ANA, DOOR));

        assertTrue(engine.handle(new Event.CrawlerDied(ANA)).contains(new Effect.PullToFloor(ANA, 1)));
        assertFalse(engine.isInSafeRoom(ANA));
    }

    @Test
    void aBossDoesNothingMoreForWhoIsOut() {
        CrawlEngine engine = crawl(EliminationConfig.DEFAULT, ANA, BEN);
        engine.handle(new Event.CrawlerDied(ANA));
        assertEquals(List.of(), bossFight(engine));
        engine.handle(new Event.CrawlerDied(BEN));
        assertEquals(List.of(), bossFight(engine));
    }

    private static List<Effect> bossFight(CrawlEngine engine) {
        return Stream.of(new Event.BossStaged("goblins", BossMoment.values()[0], Set.of(ANA)),
                        new Event.BossKilled(ANA, LootTier.GOLD, 0, 0, List.of()),
                        new Event.LootBoxGranted(ANA, LootTier.GOLD, LootSource.BOSS_KILL),
                        new Event.StairwellRevealed(new Stairwell(new CellPos(0, 0), 10, 64, 10), Map.of(ANA, new MapCell(0, 0)), 1))
                .flatMap(event -> engine.handle(event).stream()).toList();
    }

    @Test
    void theTimerCanBeSkippedWhileOnlyAnOfflineCrawlerIsLeft() {
        CrawlEngine engine = crawl(EliminationConfig.DEFAULT, ANA, BEN);
        engine.handle(new Event.CrawlerLeft(ANA));
        engine.handle(new Event.CrawlerDied(BEN));

        List<Effect> skipped = engine.handle(new Event.FloorSkipped(OptionalInt.of(0)));
        engine.tick();

        assertTrue(skipped.contains(new Effect.TimerSkipped(0)));
        assertTrue(engine.handle(new Event.ApocalypseCommanded()).contains(new Effect.BeginAnew()));
    }

    @Test
    void skippingFindsTheFloorOfAnOfflineCrawlerWhoIsAhead() {
        CrawlEngine engine = crawl(EliminationConfig.DEFAULT, ANA, BEN);
        engine.handle(new Event.FloorSkipped(OptionalInt.of(1)));
        engine.tick();
        engine.handle(new Event.StairwellUsed(ANA));
        engine.handle(new Event.CrawlerLeft(ANA));
        engine.handle(new Event.CrawlerDied(BEN));

        engine.handle(new Event.FloorSkipped(OptionalInt.of(0)));
        engine.tick();

        assertTrue(engine.handle(new Event.ApocalypseCommanded()).contains(new Effect.BeginAnew()));
    }

    @Test
    void aRunningCrawlWithoutAnybodyInItCanStillBeSkipped() {
        CrawlEngine engine = crawl(EliminationConfig.DEFAULT);

        assertTrue(engine.handle(new Event.FloorSkipped(OptionalInt.of(3)))
                .contains(new Effect.TimerSkipped(3 * CrawlConfig.TICKS_PER_MINUTE)));
    }

    @Test
    void theApocalypseIsRefusedWhileACrawlIsRunning() {
        CrawlEngine engine = crawl(EliminationConfig.DEFAULT, ANA);

        assertEquals(List.of(new Effect.ApocalypseRefused()), engine.handle(new Event.ApocalypseCommanded()));
    }

    @Test
    void endingACrawlHasToBeAskedTwice() {
        CrawlEngine engine = crawl(EliminationConfig.DEFAULT, ANA);

        assertEquals(List.of(new Effect.ConfirmTheEnd(10)), engine.handle(new Event.EndCommanded()));
        assertTrue(engine.apocalypseHappened());

        engine.handle(new Event.EndCommanded());
        assertFalse(engine.apocalypseHappened());
    }

    @Test
    void aSecondRequestThatComesTooLateOnlyAsksAgain() {
        CrawlEngine engine = crawl(EliminationConfig.DEFAULT, ANA);
        engine.handle(new Event.EndCommanded());
        clock.advance(201);

        assertEquals(List.of(new Effect.ConfirmTheEnd(10)), engine.handle(new Event.EndCommanded()));
        assertTrue(engine.apocalypseHappened());
    }

    @Test
    void anEndedCrawlBringsEverybodyBackAndCountsDownAnew() {
        CrawlEngine engine = crawl(EliminationConfig.DEFAULT, ANA, BEN, CLEO);
        engine.handle(new Event.CrawlerLeft(CLEO));
        engine.handle(new Event.CrawlerDied(BEN));
        engine.handle(new Event.SafeRoomDoorUsed(ANA, DOOR));
        engine.handle(new Event.EndCommanded());

        List<Effect> ended = engine.handle(new Event.EndCommanded());

        assertTrue(ended.containsAll(List.of(says(ANA, "crawl-called-off"), says(BEN, "crawl-called-off"),
                new Effect.RestoreWorld(BEN), new Effect.DiscardFloor(1), new Effect.DeleteSafeRoom(ANA), new Effect.CrawlEnded())));
        assertFalse(pulls(ended));
        clock.advance(71_999);
        assertFalse(pulls(engine.tick()));
        clock.advance(1);
        List<Effect> again = engine.tick();
        assertTrue(again.containsAll(List.of(new Effect.PullToFloor(ANA, 1), new Effect.PullToFloor(BEN, 1))));
    }

    @Test
    void thereIsNothingToEndBeforeTheApocalypse() {
        CrawlEngine engine = new CrawlEngine(clock, new CrawlConfig(72_000));

        assertEquals(List.of(new Effect.EndRefused()), engine.handle(new Event.EndCommanded()));
    }

    @Test
    void onlyWhoStillPlaysIsTakenBackAfterTheDeathScreen() {
        CrawlEngine engine = crawl(EliminationConfig.DEFAULT, ANA, BEN);
        engine.handle(new Event.CrawlerDied(BEN));

        assertEquals(List.of(new Effect.PullToFloor(ANA, 1)), engine.handle(new Event.CrawlerRespawnedOutside(ANA)));
        assertEquals(List.of(), engine.handle(new Event.CrawlerRespawnedOutside(BEN)));
    }

    @Test
    void whoJoinsForTheFirstTimeWhileTheFloorIsClosingStartsOnTheNext() {
        CrawlEngine engine = crawl(EliminationConfig.DEFAULT, ANA);
        engine.handle(new Event.FloorSkipped(OptionalInt.of(1)));
        engine.tick();

        List<Effect> joined = engine.handle(new Event.CrawlerJoined(BEN));
        clock.advance(CrawlConfig.TICKS_PER_MINUTE);
        engine.tick();

        assertTrue(joined.contains(new Effect.PullToFloor(BEN, 2)));
        assertTrue(engine.isEliminated(ANA));
        assertFalse(engine.isEliminated(BEN));
    }

    @Test
    void whoComesBackWhileTheFloorIsClosingIsStillOnIt() {
        CrawlEngine engine = crawl(EliminationConfig.DEFAULT, ANA, BEN);
        engine.handle(new Event.CrawlerLeft(BEN));
        engine.handle(new Event.FloorSkipped(OptionalInt.of(1)));
        engine.tick();

        assertTrue(engine.handle(new Event.CrawlerJoined(BEN)).contains(new Effect.PullToFloor(BEN, 1)));
    }

    @Test
    void whoJoinsForTheFirstTimeWhileTheLastFloorIsClosingWaitsForTheNextCrawl() {
        CrawlEngine engine = crawl(EliminationConfig.DEFAULT, ANA);
        descendToTheLastFloor(engine, ANA);
        engine.handle(new Event.FloorSkipped(OptionalInt.of(1)));
        engine.tick();

        List<Effect> joined = engine.handle(new Event.CrawlerJoined(BEN));
        List<Effect> died = engine.handle(new Event.CrawlerDied(BEN));
        engine.handle(new Event.StairwellUsed(ANA));

        assertEquals(List.of(says(BEN, "crawl-closing")), joined);
        assertEquals(List.of(), died);
        assertTrue(engine.mayTravelOut(BEN));
        engine.handle(new Event.ApocalypseCommanded());
        assertTrue(engine.handle(new Event.ApocalypseCommanded()).contains(new Effect.PullToFloor(BEN, 1)));
    }
}
