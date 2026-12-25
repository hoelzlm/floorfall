package dev.crawlmode.engine.party;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.crawlmode.engine.CrawlConfig;
import dev.crawlmode.engine.CrawlEngine;
import dev.crawlmode.engine.Effect;
import dev.crawlmode.engine.EliminationConfig;
import dev.crawlmode.engine.Event;
import dev.crawlmode.engine.FakeClock;
import dev.crawlmode.engine.HostLine;
import dev.crawlmode.engine.HostLineSource;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class PartiesTest {
    private static final UUID ANA = id(1);
    private static final UUID BEN = id(2);
    private static final UUID CLEO = id(3);
    private static final HostLineSource TOPIC_ECHO = topic -> Optional.of(new HostLine(topic, topic));

    private final FakeClock clock = new FakeClock();
    private final CrawlEngine engine = new CrawlEngine(clock, new CrawlConfig(72_000), TOPIC_ECHO);

    private static UUID id(int n) {
        return UUID.fromString("00000000-0000-0000-0000-%012d".formatted(n));
    }

    private void join(UUID crawler, String name) {
        engine.handle(new Event.CrawlerNamed(crawler, name));
        engine.handle(new Event.CrawlerJoined(crawler));
    }

    private void three() {
        join(ANA, "Ana");
        join(BEN, "Ben");
        join(CLEO, "Cleo");
    }

    private List<Effect> order(UUID crawler, PartyOrder order) {
        return engine.handle(new Event.PartyOrdered(crawler, order));
    }

    private static List<String> told(List<Effect> effects, UUID crawler) {
        List<String> topics = new ArrayList<>();
        for (Effect effect : effects) {
            if (effect instanceof Effect.HostSays says && says.crawler().equals(crawler)) {
                topics.add(says.line().topic());
            }
        }
        return topics;
    }

    private List<Effect> invite(UUID from, String name) {
        return order(from, new PartyOrder.Invite(name, Set.of()));
    }

    private void recruit(UUID leader, UUID crawler, String name) {
        invite(leader, name);
        order(crawler, new PartyOrder.Accept(""));
    }

    private Party partyOf(UUID crawler) {
        return engine.partyOf(crawler).orElseThrow();
    }

    @Test
    void whoeverFoundsAPartyLeadsIt() {
        three();

        List<Effect> effects = order(ANA, new PartyOrder.Found("The Plumbers"));

        assertEquals(new Party(1, "The Plumbers", ANA, List.of(ANA)), partyOf(ANA));
        assertEquals(List.of("party.founded"), told(effects, ANA));
        assertEquals(List.of(), told(effects, BEN));
    }

    @Test
    void anUnnamedPartyIsNamedAfterItsFounder() {
        three();

        order(ANA, new PartyOrder.Found(""));

        assertEquals("Ana's Party", partyOf(ANA).name());
    }

    @Test
    void namesAreShortPlainAndUnique() {
        three();
        order(ANA, new PartyOrder.Found("The Plumbers"));

        for (String bad : List.of("ab", "a".repeat(25), "§4Red", "two  spaces", "'quoted'", "semi;colon")) {
            assertEquals(List.of("party.bad-name"), told(order(BEN, new PartyOrder.Found(bad)), BEN), bad);
        }
        assertEquals(List.of("party.name-taken"), told(order(BEN, new PartyOrder.Found("the plumbers")), BEN));
    }

    @Test
    void aCrawlerIsInAtMostOneParty() {
        three();
        order(ANA, new PartyOrder.Found("One"));

        List<Effect> effects = order(ANA, new PartyOrder.Found("Two"));

        assertEquals(List.of("party.already-in"), told(effects, ANA));
        assertEquals(1, engine.parties().size());
    }

    @Test
    void anInvitationIsOfferedAndAcceptingItMakesMates() {
        three();
        order(ANA, new PartyOrder.Found("One"));

        List<Effect> invited = invite(ANA, "ben");
        List<Effect> joined = order(BEN, new PartyOrder.Accept(""));

        assertTrue(invited.contains(new Effect.PartyInvitation(BEN, "One", "Ana")));
        assertEquals(List.of(ANA, BEN), partyOf(BEN).members());
        assertTrue(engine.areMates(ANA, BEN));
        assertFalse(engine.areMates(ANA, CLEO));
        assertFalse(engine.areMates(ANA, ANA));
        assertEquals(List.of("party.joined"), told(joined, ANA));
    }

    @Test
    void anInvitationExpiresAfterTwoMinutes() {
        three();
        order(ANA, new PartyOrder.Found("One"));
        invite(ANA, "Ben");

        clock.advance(2_400);

        assertEquals(List.of("party.no-invitation"), told(order(BEN, new PartyOrder.Accept("")), BEN));
    }

    @Test
    void aDeclinedInvitationCannotBeSentAgainAtOnce() {
        three();
        order(ANA, new PartyOrder.Found("One"));
        invite(ANA, "Ben");
        order(BEN, new PartyOrder.Decline(""));

        List<Effect> again = invite(ANA, "Ben");

        assertEquals(List.of("party.already-invited"), told(again, ANA));
        assertEquals(List.of(), told(again, BEN));
        assertFalse(again.stream().anyMatch(Effect.PartyInvitation.class::isInstance));
    }

    @Test
    void foundingAnewDoesNotAllowInvitingTheSameCrawlerAgain() {
        three();
        order(ANA, new PartyOrder.Found("One"));
        invite(ANA, "Ben");
        order(ANA, new PartyOrder.Leave());
        order(ANA, new PartyOrder.Found("Two"));

        assertEquals(List.of("party.already-invited"), told(invite(ANA, "Ben"), ANA));
    }

    @Test
    void whoHasAPartyCannotBeInvited() {
        three();
        order(ANA, new PartyOrder.Found("One"));
        order(BEN, new PartyOrder.Found("Two"));

        assertEquals(List.of("party.has-party"), told(invite(ANA, "Ben"), ANA));
    }

    @Test
    void twoPartiesAtOnceAreListedInTheOrderTheyWereFounded() {
        three();
        order(BEN, new PartyOrder.Found("Second Floor"));
        order(ANA, new PartyOrder.Found("Aardvarks"));
        recruit(ANA, CLEO, "Cleo");

        assertEquals(List.of("Second Floor", "Aardvarks"), engine.parties().stream().map(Party::name).toList());
    }

    @Test
    void theEleventhMemberFindsThePartyFull() {
        List<UUID> crawlers = IntStream.rangeClosed(1, 11).mapToObj(PartiesTest::id).toList();
        crawlers.forEach(c -> join(c, "c" + crawlers.indexOf(c)));
        order(crawlers.getFirst(), new PartyOrder.Found("Big"));
        for (int i = 1; i < 10; i++) {
            recruit(crawlers.getFirst(), crawlers.get(i), "c" + i);
        }

        List<Effect> effects = invite(crawlers.getFirst(), "c10");

        assertEquals(10, partyOf(crawlers.getFirst()).members().size());
        assertEquals(List.of("party.full"), told(effects, crawlers.getFirst()));
    }

    @Test
    void theLeadPassesToTheLongestMemberWhenTheLeaderLeaves() {
        three();
        order(ANA, new PartyOrder.Found("One"));
        recruit(ANA, CLEO, "Cleo");
        recruit(ANA, BEN, "Ben");

        List<Effect> effects = order(ANA, new PartyOrder.Leave());

        assertEquals(new Party(1, "One", CLEO, List.of(CLEO, BEN)), partyOf(BEN));
        assertEquals(List.of("party.left", "party.lead"), told(effects, BEN));
    }

    @Test
    void thePartyIsGoneWhenItsLastMemberLeaves() {
        three();
        order(ANA, new PartyOrder.Found("One"));

        order(ANA, new PartyOrder.Leave());

        assertEquals(List.of(), engine.parties());
        assertEquals(List.of("party.none"), told(order(ANA, new PartyOrder.Leave()), ANA));
    }

    @Test
    void onlyTheLeaderKicksAndHandsOverTheLead() {
        three();
        order(ANA, new PartyOrder.Found("One"));
        recruit(ANA, BEN, "Ben");
        recruit(ANA, CLEO, "Cleo");

        assertEquals(List.of("party.not-leader"), told(order(BEN, new PartyOrder.Kick("Cleo")), BEN));
        order(ANA, new PartyOrder.Lead("Ben"));
        List<Effect> effects = order(BEN, new PartyOrder.Kick("Cleo"));

        assertEquals(new Party(1, "One", BEN, List.of(ANA, BEN)), partyOf(ANA));
        assertEquals(List.of("party.kicked"), told(effects, CLEO));
    }

    @Test
    void whileTheLeaderIsOfflineTheLongestMemberOnlineMayKick() {
        three();
        order(ANA, new PartyOrder.Found("One"));
        recruit(ANA, BEN, "Ben");
        recruit(ANA, CLEO, "Cleo");
        engine.handle(new Event.CrawlerLeft(ANA));
        engine.handle(new Event.CrawlerLeft(CLEO));

        order(BEN, new PartyOrder.Kick("cleo"));

        assertEquals(new Party(1, "One", ANA, List.of(ANA, BEN)), partyOf(BEN));
    }

    @Test
    void theLeaderRenamesTheParty() {
        three();
        order(ANA, new PartyOrder.Found("One"));

        order(ANA, new PartyOrder.Rename("Two"));

        assertEquals("Two", partyOf(ANA).name());
    }

    @Test
    void partyChatReachesEveryMemberAndNobodyElse() {
        three();
        order(ANA, new PartyOrder.Found("One"));
        recruit(ANA, BEN, "Ben");

        List<Effect> effects = order(BEN, new PartyOrder.Say("go §4left"));

        assertEquals(List.of(new Effect.PartySays(ANA, "Ben", "go 4left"), new Effect.PartySays(BEN, "Ben", "go 4left")),
                effects.stream().filter(Effect.PartySays.class::isInstance).toList());
    }

    @Test
    void afterTheApocalypseInvitationsOnlyReachSomebodyNearby() {
        three();
        order(ANA, new PartyOrder.Found("One"));
        engine.handle(new Event.ApocalypseCommanded());

        assertEquals(List.of("party.too-far"), told(invite(ANA, "Ben"), ANA));
        order(ANA, new PartyOrder.Invite("Ben", Set.of(BEN)));
        order(BEN, new PartyOrder.Accept("One"));

        assertTrue(engine.areMates(ANA, BEN));
    }

    @Test
    void anInvitationFromBeforeTheApocalypseEndsWithIt() {
        three();
        order(ANA, new PartyOrder.Found("One"));
        invite(ANA, "Ben");

        engine.handle(new Event.ApocalypseCommanded());

        assertEquals(List.of("party.no-invitation"), told(order(BEN, new PartyOrder.Accept("")), BEN));
    }

    @Test
    void aFallenMemberStaysListedAndCountsAsNoMateOnTheFloor() {
        three();
        order(ANA, new PartyOrder.Found("One"));
        recruit(ANA, BEN, "Ben");
        recruit(ANA, CLEO, "Cleo");
        engine.handle(new Event.ApocalypseCommanded());

        engine.handle(new Event.CrawlerDied(BEN));

        assertEquals(3, partyOf(ANA).members().size());
        assertTrue(engine.partyView(ANA).members().get(1).fallen());
        assertEquals(List.of(ANA, CLEO), engine.matesOnFloor(ANA));
    }

    @Test
    void matesOnOtherFloorsAndOfflineAreNotOnTheFloor() {
        three();
        order(ANA, new PartyOrder.Found("One"));
        recruit(ANA, BEN, "Ben");
        recruit(ANA, CLEO, "Cleo");
        engine.handle(new Event.ApocalypseCommanded());

        engine.handle(new Event.FloorChosen(BEN, 2));
        engine.handle(new Event.CrawlerLeft(CLEO));

        assertEquals(List.of(ANA), engine.matesOnFloor(ANA));
        assertEquals(List.of(BEN), engine.matesOnFloor(BEN));
    }

    @Test
    void everyOnlineMemberIsShownThePartyWhenItChanges() {
        three();
        order(ANA, new PartyOrder.Found("One"));
        invite(ANA, "Ben");

        List<Effect> effects = order(BEN, new PartyOrder.Accept(""));

        List<PartyView> shown = new ArrayList<>();
        for (Effect effect : effects) {
            if (effect instanceof Effect.ShowParty show && show.crawler().equals(ANA)) {
                shown.add(show.view());
            }
        }
        assertEquals(List.of(new PartyView("One", List.of(
                new PartyView.Member(ANA, "Ana", true, true, false, false, 0),
                new PartyView.Member(BEN, "Ben", false, true, false, false, 0)), List.of())), shown);
        assertFalse(engine.tick().stream().anyMatch(Effect.ShowParty.class::isInstance));
    }

    @Test
    void whoLeavesAPartyIsShownThatTheyHaveNone() {
        three();
        order(ANA, new PartyOrder.Found("One"));

        List<Effect> effects = order(ANA, new PartyOrder.Leave());

        assertTrue(effects.contains(new Effect.ShowParty(ANA, PartyView.NONE)));
    }

    @Test
    void theStartIsBroughtForwardWhenEverybodyOnlineIsReady() {
        three();
        order(ANA, new PartyOrder.Found("One"));
        recruit(ANA, BEN, "Ben");
        order(ANA, new PartyOrder.Ready(true));
        order(BEN, new PartyOrder.Ready(true));
        assertEquals(List.of(), told(engine.tick(), ANA));

        order(CLEO, new PartyOrder.Ready(true));
        List<Effect> announced = engine.tick();
        clock.advance(199);
        List<Effect> early = engine.tick();
        clock.advance(1);
        List<Effect> start = engine.tick();

        assertEquals(List.of("party.countdown"), told(announced, CLEO));
        assertFalse(early.stream().anyMatch(Effect.PullToFloor.class::isInstance));
        assertTrue(start.contains(new Effect.PullToFloor(CLEO, 1)));
    }

    @Test
    void whoIsReadyAloneOnAServerWaitsForOthers() {
        join(ANA, "Ana");

        List<Effect> ready = order(ANA, new PartyOrder.Ready(true));
        List<Effect> alone = engine.tick();
        join(BEN, "Ben");
        order(BEN, new PartyOrder.Ready(true));

        assertEquals(List.of("party.ready.alone"), told(ready, ANA));
        assertEquals(List.of(), told(alone, ANA));
        assertEquals(List.of("party.countdown"), told(engine.tick(), ANA));
    }

    @Test
    void theCountdownStopsWhenOnlyOneIsLeft() {
        join(ANA, "Ana");
        join(BEN, "Ben");
        order(ANA, new PartyOrder.Ready(true));
        order(BEN, new PartyOrder.Ready(true));
        engine.tick();

        engine.handle(new Event.CrawlerLeft(BEN));
        List<Effect> stopped = engine.tick();
        clock.advance(500);

        assertEquals(List.of("party.countdown.stopped"), told(stopped, ANA));
        assertEquals(List.of(), told(engine.tick(), ANA));
    }

    @Test
    void whoPlaysAloneInSinglePlayerIsEnoughToStart() {
        CrawlEngine alone = new CrawlEngine(clock, new CrawlConfig(72_000), TOPIC_ECHO,
                new EliminationConfig(EliminationConfig.Mode.PERMANENT, true));
        alone.handle(new Event.CrawlerNamed(ANA, "Ana"));
        alone.handle(new Event.CrawlerJoined(ANA));

        assertEquals(List.of("party.ready"), told(alone.handle(new Event.PartyOrdered(ANA, new PartyOrder.Ready(true))), ANA));
        assertEquals(List.of("party.countdown"), told(alone.tick(), ANA));
    }

    @Test
    void theCountdownStopsWhenSomebodyIsNoLongerReady() {
        join(ANA, "Ana");
        join(BEN, "Ben");
        order(BEN, new PartyOrder.Ready(true));
        order(ANA, new PartyOrder.Ready(true));
        engine.tick();

        order(ANA, new PartyOrder.Ready(false));
        List<Effect> stopped = engine.tick();
        clock.advance(500);

        assertEquals(List.of("party.countdown.stopped"), told(stopped, ANA));
        assertFalse(engine.tick().stream().anyMatch(Effect.PullToFloor.class::isInstance));
    }

    @Test
    void aStoppedCountdownIsNotAnnouncedAgainAtOnce() {
        join(ANA, "Ana");
        join(BEN, "Ben");
        order(BEN, new PartyOrder.Ready(true));
        order(ANA, new PartyOrder.Ready(true));
        engine.tick();
        order(ANA, new PartyOrder.Ready(false));
        engine.tick();

        order(ANA, new PartyOrder.Ready(true));
        List<Effect> atOnce = engine.tick();
        clock.advance(300);

        assertEquals(List.of(), told(atOnce, ANA));
        assertEquals(List.of("party.countdown"), told(engine.tick(), ANA));
    }

    @Test
    void readyMeansNothingAfterTheApocalypse() {
        three();
        engine.handle(new Event.ApocalypseCommanded());

        assertEquals(List.of("party.too-late"), told(order(ANA, new PartyOrder.Ready(true)), ANA));
    }

    @Test
    void whoJoinsDuringTheApocalypseForTheFirstTimeHearsHowPartiesAreJoined() {
        join(ANA, "Ana");
        order(ANA, new PartyOrder.Found("One"));
        engine.handle(new Event.ApocalypseCommanded());

        engine.handle(new Event.CrawlerNamed(BEN, "Ben"));
        List<Effect> effects = engine.handle(new Event.CrawlerJoined(BEN));

        assertEquals(List.of("party.latecomer"), told(effects, BEN).stream().filter(t -> t.startsWith("party.")).toList());
    }

    @Test
    void partiesSurviveARestart() {
        three();
        order(ANA, new PartyOrder.Found("One"));
        recruit(ANA, BEN, "Ben");
        invite(ANA, "Cleo");

        CrawlEngine after = new CrawlEngine(clock, new CrawlConfig(72_000), TOPIC_ECHO);
        after.restore(engine.snapshot());
        after.handle(new Event.CrawlerJoined(CLEO));
        after.handle(new Event.PartyOrdered(CLEO, new PartyOrder.Accept("")));
        after.handle(new Event.PartyOrdered(CLEO, new PartyOrder.Found("Two")));

        assertEquals(List.of(new Party(1, "One", ANA, List.of(ANA, BEN, CLEO))), after.parties());
        assertEquals(List.of("Ana", "Ben", "Cleo"), after.partyView(ANA).members().stream().map(PartyView.Member::name).toList());
    }

    @Test
    void theBoardShowsEveryPartyAndWhoHasNone() {
        three();
        order(ANA, new PartyOrder.Found("The Plumbers"));
        order(CLEO, new PartyOrder.Ready(true));

        PartyBoard board = engine.partyBoard(BEN);

        assertEquals(List.of(new PartyBoard.Listing("The Plumbers", false,
                List.of(new PartyBoard.Entry("Ana", true, true, false, false)))), board.parties());
        assertEquals(List.of(new PartyBoard.Unattached("Ben", false), new PartyBoard.Unattached("Cleo", true)),
                board.alone());
        assertEquals(1, board.readyCount());
        assertEquals(3, board.present());
    }

    @Test
    void theBoardSaysWhoMayActAsLeader() {
        three();
        order(ANA, new PartyOrder.Found("The Plumbers"));
        recruit(ANA, BEN, "Ben");
        engine.handle(new Event.CrawlerLeft(ANA));

        assertTrue(engine.partyBoard(BEN).leads());
        assertFalse(engine.partyBoard(CLEO).leads());
    }

    @Test
    void aJoinerIsPointedToTheParties() {
        engine.handle(new Event.CrawlerNamed(ANA, "Ana"));

        List<Effect> effects = engine.handle(new Event.CrawlerJoined(ANA));

        assertTrue(effects.contains(new Effect.HintAtParties(ANA)));
    }

    @Test
    void partyChatCarriesNoControlCharacters() {
        three();
        order(ANA, new PartyOrder.Found("The Plumbers"));

        List<Effect> effects = order(ANA, new PartyOrder.Say("he\nllo\u0007 \u00a7cred"));

        assertTrue(effects.contains(new Effect.PartySays(ANA, "Ana", "hello cred")));
    }

    @Test
    void ordersThatComeTooFastAreRefused() {
        Throttle throttle = new Throttle(4);

        assertTrue(throttle.allows(ANA, 100));
        assertFalse(throttle.allows(ANA, 103));
        assertTrue(throttle.allows(BEN, 103));
        assertTrue(throttle.allows(ANA, 104));
    }
}
