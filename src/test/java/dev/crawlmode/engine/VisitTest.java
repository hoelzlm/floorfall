package dev.crawlmode.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.crawlmode.engine.party.PartyOrder;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class VisitTest {
    private static final UUID ANA = id(1);
    private static final UUID BEN = id(2);
    private static final UUID CLEO = id(3);
    private static final DoorPos DOOR = new DoorPos(1, 10, 64, 20, DoorFacing.NORTH);
    private static final DoorPos ELSEWHERE = new DoorPos(1, -30, 64, 5, DoorFacing.NORTH);
    private static final long TIMER = 30 * 20 * 60;

    private final FakeClock clock = new FakeClock();
    private final CrawlEngine engine = crawl();

    private static UUID id(int n) {
        return UUID.fromString("00000000-0000-0000-0000-%012d".formatted(n));
    }

    private CrawlEngine crawl() {
        CrawlEngine crawl = new CrawlEngine(clock, new CrawlConfig(72_000, 0, TIMER), topic -> Optional.of(new HostLine(topic, topic)));
        for (UUID crawler : List.of(ANA, BEN, CLEO)) {
            crawl.handle(new Event.CrawlerNamed(crawler, "c" + crawler.getLeastSignificantBits()));
            crawl.handle(new Event.CrawlerJoined(crawler));
        }
        crawl.handle(new Event.PartyOrdered(ANA, new PartyOrder.Found("")));
        crawl.handle(new Event.PartyOrdered(ANA, new PartyOrder.Invite("c2", Set.of(BEN))));
        crawl.handle(new Event.PartyOrdered(BEN, new PartyOrder.Accept("")));
        crawl.handle(new Event.ApocalypseCommanded());
        return crawl;
    }

    private void home(UUID crawler) {
        engine.handle(new Event.SafeRoomDoorUsed(crawler, DOOR));
    }

    private void visit() {
        home(ANA);
        engine.handle(new Event.SafeRoomChosen(BEN, DOOR, ANA));
    }

    private List<Effect> nextTick() {
        clock.advance(1);
        return engine.tick();
    }

    private static boolean shownOut(List<Effect> effects, UUID visitor, DoorPos door) {
        return effects.contains(new Effect.ExitSafeRoom(visitor, door));
    }

    @Test
    void aMateAtTheDoorOfAMateAtHomeIsAskedWhichRoom() {
        home(ANA);

        assertEquals(List.of(new Effect.OfferSafeRooms(BEN, DOOR, List.of(new Effect.SafeRoomHost(ANA, "c1")))),
                engine.handle(new Event.SafeRoomDoorUsed(BEN, DOOR)));
        assertFalse(engine.isInSafeRoom(BEN));
    }

    @Test
    void aStrangerGoesStraightHome() {
        home(ANA);
        home(CLEO);

        assertTrue(engine.isInSafeRoom(CLEO));
    }

    @Test
    void anotherDoorLeadsStraightHome() {
        home(ANA);
        engine.handle(new Event.SafeRoomDoorUsed(BEN, ELSEWHERE));

        assertTrue(engine.isInSafeRoom(BEN));
    }

    @Test
    void choosingAMateLetsTheVisitorIntoTheirRoom() {
        home(ANA);

        List<Effect> effects = engine.handle(new Event.SafeRoomChosen(BEN, DOOR, ANA));

        assertTrue(effects.contains(new Effect.EnterSafeRoom(BEN, false, List.of(), ANA)));
        assertTrue(engine.isInSafeRoom(BEN));
    }

    @Test
    void choosingTheOwnRoomGoesHome() {
        home(ANA);

        assertTrue(engine.handle(new Event.SafeRoomChosen(BEN, DOOR, BEN))
                .contains(new Effect.EnterSafeRoom(BEN, true, List.of())));
    }

    @Test
    void aStrangerCannotChooseARoomTheyWereNeverOffered() {
        home(ANA);

        engine.handle(new Event.SafeRoomChosen(CLEO, DOOR, ANA));

        assertFalse(engine.isInSafeRoom(CLEO));
    }

    @Test
    void choosingARoomWhoseOwnerHasLeftKeepsTheVisitorOutside() {
        home(ANA);
        engine.handle(new Event.SafeRoomExited(ANA));

        engine.handle(new Event.SafeRoomChosen(BEN, DOOR, ANA));

        assertFalse(engine.isInSafeRoom(BEN));
    }

    @Test
    void leavingBringsTheVisitorBackToTheDoorTheyCameFrom() {
        visit();

        assertTrue(shownOut(engine.handle(new Event.SafeRoomExited(BEN)), BEN, DOOR));
        assertTrue(engine.isInSafeRoom(ANA));
    }

    @Test
    void theVisitorStaysWhileTheOwnerIsHome() {
        visit();

        assertFalse(shownOut(nextTick(), BEN, DOOR));
    }

    @Test
    void theOwnerWalkingOutShowsTheVisitorOut() {
        visit();
        engine.handle(new Event.SafeRoomExited(ANA));

        assertTrue(shownOut(nextTick(), BEN, DOOR));
        assertFalse(engine.isInSafeRoom(BEN));
    }

    @Test
    void theOwnerDisconnectingShowsTheVisitorOut() {
        visit();
        engine.handle(new Event.CrawlerLeft(ANA));

        assertTrue(shownOut(nextTick(), BEN, DOOR));
    }

    @Test
    void theOwnerFallingShowsTheVisitorOutBeforeTheRoomIsDeleted() {
        visit();

        List<Effect> effects = engine.handle(new Event.CrawlerDied(ANA));

        assertTrue(effects.indexOf(new Effect.ExitSafeRoom(BEN, DOOR)) >= 0);
        assertTrue(effects.indexOf(new Effect.ExitSafeRoom(BEN, DOOR)) < effects.indexOf(new Effect.DeleteSafeRoom(ANA)));
    }

    @Test
    void theOwnerGoingToAnotherFloorShowsTheVisitorOut() {
        visit();
        engine.handle(new Event.FloorChosen(ANA, 2));

        assertTrue(shownOut(nextTick(), BEN, DOOR));
    }

    @Test
    void leavingThePartyEndsTheVisit() {
        visit();
        engine.handle(new Event.PartyOrdered(BEN, new PartyOrder.Leave()));

        assertTrue(shownOut(nextTick(), BEN, DOOR));
    }

    @Test
    void removingTheVisitorFromThePartyEndsTheVisit() {
        visit();
        engine.handle(new Event.PartyOrdered(ANA, new PartyOrder.Kick("c2")));

        assertTrue(shownOut(nextTick(), BEN, DOOR));
    }

    @Test
    void theOwnerWinningShowsTheVisitorOutBeforeTheRoomIsDeleted() {
        engine.handle(new Event.FloorChosen(ANA, 9));
        engine.handle(new Event.FloorChosen(BEN, 9));
        engine.handle(new Event.FloorChosen(CLEO, 9));
        DoorPos door = new DoorPos(9, 1, 64, 1, DoorFacing.NORTH);
        engine.handle(new Event.SafeRoomDoorUsed(ANA, door));
        engine.handle(new Event.SafeRoomChosen(BEN, door, ANA));
        engine.handle(new Event.SafeRoomExited(ANA));
        engine.handle(new Event.FloorSkipped(OptionalInt.empty()));
        engine.handle(new Event.SafeRoomDoorUsed(ANA, door));
        engine.handle(new Event.SafeRoomChosen(BEN, door, ANA));

        List<Effect> effects = engine.handle(new Event.StairwellUsed(ANA));

        assertTrue(effects.indexOf(new Effect.ExitSafeRoom(BEN, door)) >= 0);
        assertTrue(effects.indexOf(new Effect.ExitSafeRoom(BEN, door)) < effects.indexOf(new Effect.DeleteSafeRoom(ANA)));
    }

    @Test
    void theCollapsingFloorTakesOwnerAndVisitorAlike() {
        visit();

        clock.advance(TIMER + 1);
        List<Effect> effects = engine.tick();

        assertTrue(effects.contains(new Effect.Spectate(ANA)));
        assertTrue(effects.contains(new Effect.Spectate(BEN)));
        assertFalse(engine.isInSafeRoom(BEN));
    }

    @Test
    void aVisitorWhoFallsLeavesTheRoomAlone() {
        visit();

        List<Effect> effects = engine.handle(new Event.CrawlerDied(BEN));

        assertTrue(shownOut(effects, BEN, DOOR));
        assertFalse(effects.contains(new Effect.DeleteSafeRoom(ANA)));
        assertTrue(engine.isInSafeRoom(ANA));
    }

    @Test
    void aVisitorWhoDisconnectsAndReturnsWhileTheOwnerIsHomeIsStillTheirGuest() {
        visit();
        engine.handle(new Event.CrawlerLeft(BEN));
        nextTick();

        assertTrue(engine.handle(new Event.CrawlerJoined(BEN))
                .contains(new Effect.EnterSafeRoom(BEN, false, List.of(), ANA)));
    }

    @Test
    void aVisitorWhoReturnsAfterTheOwnerLeftComesOutAtTheDoor() {
        visit();
        engine.handle(new Event.CrawlerLeft(BEN));
        engine.handle(new Event.SafeRoomExited(ANA));

        List<Effect> effects = engine.handle(new Event.CrawlerJoined(BEN));

        assertTrue(shownOut(effects, BEN, DOOR));
        assertFalse(effects.stream().anyMatch(Effect.EnterSafeRoom.class::isInstance));
    }

    @Test
    void afterARestartAVisitorWhoIsFirstBackComesOutAtTheDoor() {
        visit();
        CrawlEngine restarted = new CrawlEngine(clock, new CrawlConfig(72_000, 0, TIMER), topic -> Optional.of(new HostLine(topic, topic)));
        restarted.restore(engine.snapshot());

        List<Effect> effects = restarted.handle(new Event.CrawlerJoined(BEN));

        assertTrue(shownOut(effects, BEN, DOOR));
    }

    @Test
    void afterARestartAVisitorWhoComesBackSecondIsStillInTheRoom() {
        visit();
        CrawlEngine restarted = new CrawlEngine(clock, new CrawlConfig(72_000, 0, TIMER), topic -> Optional.of(new HostLine(topic, topic)));
        restarted.restore(engine.snapshot());
        restarted.handle(new Event.CrawlerJoined(ANA));

        assertTrue(restarted.handle(new Event.CrawlerJoined(BEN))
                .contains(new Effect.EnterSafeRoom(BEN, false, List.of(), ANA)));
    }
}
