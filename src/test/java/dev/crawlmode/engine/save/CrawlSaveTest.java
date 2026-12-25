package dev.crawlmode.engine.save;

import static dev.crawlmode.engine.save.RichCrawl.ANA;
import static dev.crawlmode.engine.save.RichCrawl.BEN;
import static dev.crawlmode.engine.save.RichCrawl.CLEO;
import static dev.crawlmode.engine.save.RichCrawl.DAN;
import static dev.crawlmode.engine.save.RichCrawl.SECOND;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.crawlmode.engine.CrawlConfig;
import dev.crawlmode.engine.CrawlEngine;
import dev.crawlmode.engine.DoorFacing;
import dev.crawlmode.engine.DoorPos;
import dev.crawlmode.engine.Effect;
import dev.crawlmode.engine.EliminationConfig;
import dev.crawlmode.engine.Event;
import dev.crawlmode.engine.FakeClock;
import dev.crawlmode.engine.HostLine;
import dev.crawlmode.engine.LootTier;
import dev.crawlmode.engine.faction.Fallen;
import dev.crawlmode.engine.floorgen.CellPos;
import dev.crawlmode.engine.magic.Refusal;
import java.util.ArrayList;
import java.util.List;
import java.util.OptionalInt;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class CrawlSaveTest {
    private static final String EDITION = "1.0.0/42";
    private static final DoorPos FIRST_FLOOR_DOOR = new DoorPos(1, 5, 65, 7, DoorFacing.SOUTH);

    private final FakeClock clock = new FakeClock();
    private final FakeClock afterRestart = new FakeClock();

    private static CrawlSave reread(CrawlSave save) {
        return assertInstanceOf(SaveFormat.Reading.Whole.class, SaveFormat.read(SaveFormat.write(save, EDITION), EDITION)).save();
    }

    private CrawlEngine restarted(CrawlEngine engine, EliminationConfig elimination) {
        CrawlSave save = reread(RichCrawl.save(engine, clock));
        CrawlEngine again = RichCrawl.engine(new CrawlClock(afterRestart, save.now()), elimination);
        again.restore(save.crawl());
        return again;
    }

    private CrawlEngine restarted(CrawlEngine engine) {
        return restarted(engine, EliminationConfig.DEFAULT);
    }

    private CrawlEngine freshCrawl(EliminationConfig elimination, UUID... crawlers) {
        CrawlEngine engine = RichCrawl.engine(clock, elimination);
        for (UUID crawler : crawlers) {
            engine.handle(new Event.CrawlerJoined(crawler));
        }
        engine.handle(new Event.ApocalypseCommanded());
        return engine;
    }

    private static List<Effect> join(CrawlEngine engine, UUID crawler) {
        return engine.handle(new Event.CrawlerJoined(crawler));
    }

    private static Effect says(UUID crawler, String topic) {
        return new Effect.HostSays(crawler, new HostLine(topic, topic));
    }

    @Test
    void aRestartInTheMiddleOfARichCrawlChangesNothingThatFollows() {
        CrawlEngine engine = RichCrawl.play(clock);
        RichCrawl.everyoneLeaves(engine);
        CrawlEngine again = restarted(engine);

        assertEquals(String.join("\n", RichCrawl.playOn(engine, clock)), String.join("\n", RichCrawl.playOn(again, afterRestart)));
    }

    @Test
    void aSaveReadTwiceIsStillTheSame() {
        CrawlSave save = RichCrawl.save(RichCrawl.play(clock), clock);
        assertEquals(save, reread(reread(save)));
    }

    @Test
    void theRestoredCrawlSavesExactlyWhatItWasRestoredFrom() {
        CrawlEngine engine = RichCrawl.play(clock);
        CrawlSave save = RichCrawl.save(engine, clock);
        CrawlEngine again = RichCrawl.engine(new CrawlClock(afterRestart, save.now()));
        again.restore(reread(save).crawl());

        assertEquals(save.crawl(), again.snapshot());
    }

    @Test
    void timeStandsStillWhileTheServerIsDown() {
        CrawlEngine engine = freshCrawl(EliminationConfig.DEFAULT, ANA);
        engine.handle(new Event.FloorSkipped(OptionalInt.of(12)));
        clock.advance(30 * SECOND);
        engine.tick();
        CrawlEngine again = restarted(engine);
        afterRestart.advance(5 * SECOND);
        join(again, ANA);
        afterRestart.advance(SECOND);

        assertTrue(again.tick().contains(new Effect.ShowTimer(ANA, (12 * 60 - 31) * SECOND)));
    }

    @Test
    void theClockGoesOnFromTheSavedTickWhateverTheServerCounts() {
        afterRestart.advance(5000);
        CrawlClock crawlTime = new CrawlClock(afterRestart, 700);
        afterRestart.advance(3);

        assertEquals(703, crawlTime.nowTicks());
    }

    @Test
    void theCountdownToTheApocalypseGoesOnWhereItStopped() {
        CrawlEngine engine = RichCrawl.engine(clock);
        join(engine, ANA);
        clock.advance(CrawlConfig.DEFAULT.apocalypseDelayTicks() - SECOND);
        engine.tick();
        CrawlEngine again = restarted(engine);
        join(again, ANA);
        assertTrue(again.tick().stream().noneMatch(Effect.PullToFloor.class::isInstance));
        afterRestart.advance(SECOND);

        assertTrue(again.tick().contains(new Effect.PullToFloor(ANA, 1)));
    }

    @Test
    void aCooldownGoesOnWhereItStopped() {
        CrawlEngine engine = freshCrawl(EliminationConfig.DEFAULT, ANA);
        engine.handle(new Event.SpellTomeRead(ANA, RichCrawl.SPELL));
        engine.handle(new Event.SpellCastAsked(ANA));
        engine.handle(new Event.SpellResolved(ANA, RichCrawl.SPELL, true));
        CrawlEngine again = restarted(engine);
        join(again, ANA);

        assertTrue(again.handle(new Event.SpellCastAsked(ANA)).contains(new Effect.SpellRefused(ANA, Refusal.COOLING_DOWN)));
    }

    @Test
    void aCrashInTheMiddleOfAnUnboxingHandsOutThePrizesThatWereLeftAndNoOthers() {
        CrawlEngine engine = freshCrawl(EliminationConfig.DEFAULT, ANA);
        engine.handle(new Event.SafeRoomDoorUsed(ANA, FIRST_FLOOR_DOOR));
        engine.handle(new Event.LootBoxOpened(ANA, LootTier.GOLD));
        clock.advance(40);
        engine.tick();
        CrawlEngine again = restarted(engine);
        List<Effect> left = engine.handle(new Event.CrawlerLeft(ANA));

        assertEquals(left, join(again, ANA).stream().filter(Effect.HandOutPrizes.class::isInstance).toList());
        assertEquals(1, left.size());
        again.handle(new Event.CrawlerLeft(ANA));
        assertTrue(join(again, ANA).stream().noneMatch(Effect.HandOutPrizes.class::isInstance));
    }

    @Test
    void anUnboxingWaitsForItsCrawlerToComeBack() {
        CrawlEngine engine = freshCrawl(EliminationConfig.DEFAULT, ANA);
        engine.handle(new Event.SafeRoomDoorUsed(ANA, FIRST_FLOOR_DOOR));
        engine.handle(new Event.LootBoxOpened(ANA, LootTier.GOLD));
        CrawlEngine again = restarted(engine);
        List<Effect> meanwhile = new ArrayList<>();
        for (int i = 0; i < 20; i++) {
            afterRestart.advance(SECOND);
            meanwhile.addAll(again.tick());
        }

        assertTrue(meanwhile.stream().noneMatch(Effect.RevealPrize.class::isInstance));
        assertTrue(join(again, ANA).stream().anyMatch(Effect.HandOutPrizes.class::isInstance));
    }

    @Test
    void aSaveThatARecordRefusesIsUnusableInsteadOfStoppingTheServer() {
        CrawlEngine engine = freshCrawl(EliminationConfig.DEFAULT, ANA);
        String[] parts = SaveFormat.write(RichCrawl.save(engine, clock), "edition").split("\n", 4);
        String body = parts[3].replaceFirst("\"running\":\\{", "\"running\":{\"" + ANA + "\":null");
        String text = String.join("\n", parts[0], parts[1], SaveFormat.checksum(body), body);

        assertTrue(SaveFormat.read(text, "edition") instanceof SaveFormat.Reading.Unusable);
    }

    @Test
    void aCrateThatWaitedOnTheFloorFallsAgainAndOnlyOnce() {
        CrawlEngine engine = freshCrawl(EliminationConfig.DEFAULT, ANA);
        engine.handle(new Event.BossKilled(ANA, LootTier.GOLD, 0, 0, List.of()));
        engine.handle(new Event.SponsorCrateDropped(ANA, BEN));
        CrawlEngine again = restarted(engine);
        join(again, ANA);
        afterRestart.advance(SECOND);
        assertEquals(1, again.tick().stream().filter(Effect.DropSponsorCrate.class::isInstance).count());
        again.handle(new Event.SponsorCrateDropped(ANA, CLEO));
        afterRestart.advance(SECOND);

        assertTrue(again.tick().stream().noneMatch(Effect.DropSponsorCrate.class::isInstance));
        assertTrue(again.handle(new Event.SponsorCrateOpened(ANA, BEN)).contains(new Effect.RefuseSponsorCrate(ANA)));
    }

    @Test
    void whoWasInTheirSafeRoomComesBackIntoItAndItsPantryIsNotFilledAgain() {
        CrawlEngine engine = freshCrawl(EliminationConfig.DEFAULT, ANA);
        engine.handle(new Event.SafeRoomDoorUsed(ANA, FIRST_FLOOR_DOOR));
        CrawlEngine again = restarted(engine);

        assertEquals(Set.of(ANA), again.safeRooms());
        assertTrue(join(again, ANA).contains(new Effect.EnterSafeRoom(ANA, false, List.of())));
        assertTrue(again.handle(new Event.SafeRoomExited(ANA)).contains(new Effect.ExitSafeRoom(ANA, FIRST_FLOOR_DOOR)));
    }

    @Test
    void openStairwellsAreOpenAgainInTheRebuiltFloor() {
        CrawlEngine engine = freshCrawl(EliminationConfig.DEFAULT, ANA);
        engine.handle(new Event.FloorSkipped(OptionalInt.of(5)));
        assertEquals(List.of(), restarted(engine).resume());
        engine.tick();

        assertEquals(List.of(new Effect.OpenStairwells(1)), restarted(engine).resume());
    }

    @Test
    void whoStaysAwayWhileTheirFloorCollapsesAfterARestartIsEliminated() {
        CrawlEngine engine = freshCrawl(EliminationConfig.DEFAULT, ANA, BEN);
        CrawlEngine again = restarted(engine);
        join(again, BEN);
        again.handle(new Event.FloorSkipped(OptionalInt.of(1)));
        again.tick();
        again.handle(new Event.StairwellUsed(BEN));
        afterRestart.advance(60 * SECOND);
        again.tick();

        assertTrue(join(again, ANA).contains(new Effect.Collapse(ANA, 1)));
        assertTrue(again.isEliminated(ANA));
    }

    @Test
    void aRestartRevivesNobodyButOffersALonelyLoserAFreshCrawl() {
        EliminationConfig alone = new EliminationConfig(EliminationConfig.Mode.PERMANENT, true);
        CrawlEngine engine = freshCrawl(alone, ANA);
        engine.handle(new Event.CrawlerDied(ANA));
        CrawlEngine again = restarted(engine, alone);

        assertEquals(List.of(new Effect.Spectate(ANA), says(ANA, "game-over"), new Effect.OfferGameOverChoice(ANA)), join(again, ANA)
                .stream().filter(effect -> !(effect.getClass().getSimpleName().matches("(Clear|Show).*"))).toList());
        assertTrue(again.handle(new Event.FreshCrawlChosen(ANA)).contains(new Effect.RestoreWorld(ANA)));
    }

    @Test
    void aLonelyWinnerIsOfferedAnotherCrawlAfterARestart() {
        EliminationConfig alone = new EliminationConfig(EliminationConfig.Mode.PERMANENT, true);
        CrawlEngine engine = freshCrawl(alone, ANA);
        engine.handle(new Event.FloorChosen(ANA, 9));
        engine.handle(new Event.FloorSkipped(OptionalInt.empty()));
        engine.handle(new Event.StairwellUsed(ANA));
        CrawlEngine again = restarted(engine, alone);

        assertTrue(join(again, ANA).containsAll(List.of(says(ANA, "encore"), new Effect.OfferGameOverChoice(ANA))));
        assertTrue(again.handle(new Event.FreshCrawlChosen(ANA)).contains(new Effect.DiscardFloor(9)));
        assertTrue(!again.apocalypseHappened());
    }

    @Test
    void aSettingChangedDuringTheRestartGivesTheRunningFloorNoMoreTime() {
        CrawlEngine engine = freshCrawl(EliminationConfig.DEFAULT, ANA);
        CrawlSave save = RichCrawl.save(engine, clock);
        CrawlEngine again = new CrawlEngine(new CrawlClock(afterRestart, save.now()), new CrawlConfig(0, 0, 90 * CrawlConfig.TICKS_PER_MINUTE));
        again.restore(save.crawl());
        join(again, ANA);
        afterRestart.advance(SECOND);

        assertTrue(again.tick().contains(new Effect.ShowTimer(ANA, CrawlConfig.DEFAULT_FLOOR_TIMER_TICKS - SECOND)));
    }

    @Test
    void monstersThatFellStayFallen() {
        CellPos cell = new CellPos(-3, 4);
        Fallen fallen = new Fallen();
        fallen.died(List.of("other", Fallen.tag(cell, 2)));
        Fallen again = new Fallen();
        again.restore(fallen.snapshot());

        assertEquals(List.of(false, false, true), List.of(again.isEmptied(cell, 0), again.isEmptied(cell, 1), again.isEmptied(cell, 2)));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "\n\n\n", "not a save", "{\"now\":3}"})
    void whatIsNoSaveIsUnusable(String text) {
        assertInstanceOf(SaveFormat.Reading.Unusable.class, SaveFormat.read(text, EDITION));
    }

    @Test
    void aSaveWithOneByteChangedOrCutOffOrFromAnotherEditionIsUnusable() {
        String text = SaveFormat.write(RichCrawl.save(RichCrawl.play(clock), clock), EDITION);

        assertInstanceOf(SaveFormat.Reading.Unusable.class, SaveFormat.read(text.replace("RUNNING", "WAITING"), EDITION));
        assertInstanceOf(SaveFormat.Reading.Unusable.class, SaveFormat.read(text.substring(0, text.length() / 2), EDITION));
        assertInstanceOf(SaveFormat.Reading.Unusable.class, SaveFormat.read(text, "1.0.1/42"));
    }

    @Test
    void afterALostCrawlTheHostSaysSoOnceAndANewCountdownRuns() {
        CrawlEngine engine = RichCrawl.engine(clock).afterALostCrawl();

        assertTrue(join(engine, ANA).containsAll(List.of(says(ANA, "crawl-lost"), says(ANA, "apocalypse-start"))));
        engine.handle(new Event.CrawlerLeft(ANA));
        assertTrue(!join(engine, ANA).contains(says(ANA, "crawl-lost")));
    }

    @Test
    void whateverCannotBeTakenBackIsSavedAtOnce() {
        CrawlEngine engine = freshCrawl(EliminationConfig.DEFAULT, ANA, DAN);
        assertTrue(!SavePoints.isDueAfter(engine.handle(new Event.CrawlerMoved(ANA, 3, 3))));

        assertTrue(SavePoints.isDueAfter(engine.handle(new Event.SafeRoomDoorUsed(ANA, FIRST_FLOOR_DOOR))));
        assertTrue(SavePoints.isDueAfter(engine.handle(new Event.LootBoxOpened(ANA, LootTier.GOLD))));
        assertTrue(SavePoints.isDueAfter(engine.handle(new Event.CrawlerDied(DAN))));
    }
}
