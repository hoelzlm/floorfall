package dev.crawlmode.engine.arrival;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.crawlmode.engine.CrawlConfig;
import dev.crawlmode.engine.CrawlEngine;
import dev.crawlmode.engine.Effect;
import dev.crawlmode.engine.Event;
import dev.crawlmode.engine.FakeClock;
import dev.crawlmode.engine.HostLine;
import dev.crawlmode.engine.party.PartyOrder;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class ArrivalsTest {
    private static final List<UUID> TEN = IntStream.range(0, 10).mapToObj(number -> new UUID(0, 10 - number)).toList();
    private static final UUID ANA = TEN.get(0);
    private static final UUID BEN = TEN.get(1);
    private static final UUID CLEO = TEN.get(2);
    private static final UUID DAN = TEN.get(3);

    private final FakeClock clock = new FakeClock();
    private CrawlEngine engine = newEngine();

    private CrawlEngine newEngine() {
        return new CrawlEngine(clock, new CrawlConfig(72_000), topic -> Optional.of(new HostLine(topic, topic)));
    }

    private void join(UUID crawler) {
        engine.handle(new Event.CrawlerNamed(crawler, "Crawler" + crawler.getLeastSignificantBits()));
        engine.handle(new Event.CrawlerJoined(crawler));
    }

    private void found(UUID crawler, String name) {
        engine.handle(new Event.PartyOrdered(crawler, new PartyOrder.Found(name)));
    }

    private void recruit(UUID leader, UUID crawler) {
        engine.handle(new Event.PartyOrdered(leader, new PartyOrder.Invite("Crawler" + crawler.getLeastSignificantBits(), Set.of(crawler))));
        engine.handle(new Event.PartyOrdered(crawler, new PartyOrder.Accept("")));
    }

    private void apocalypse() {
        engine.handle(new Event.ApocalypseCommanded());
    }

    private void arriveAgain(UUID crawler) {
        engine.handle(new Event.CrawlerLeft(crawler));
        engine.handle(new Event.CrawlerJoined(crawler));
    }

    @Test
    void tenCrawlersAloneGetTenSlots() {
        TEN.forEach(this::join);
        apocalypse();

        assertEquals(10, TEN.stream().map(engine::arrivalSlotOf).distinct().count());
    }

    @Test
    void partiesComeFirstInTheOrderOfTheirFoundingAndMatesArriveTogether() {
        List.of(ANA, BEN, CLEO, DAN).forEach(this::join);
        found(CLEO, "First");
        found(BEN, "Second");
        recruit(CLEO, DAN);
        apocalypse();

        assertEquals(List.of(2, 1, 0, 0), Stream.of(ANA, BEN, CLEO, DAN).map(engine::arrivalSlotOf).toList());
    }

    @Test
    void aPartyThatIsNotThereTakesNoSectionFromThoseWhoAre() {
        List.of(ANA, BEN).forEach(this::join);
        found(ANA, "Absent");
        engine.handle(new Event.CrawlerLeft(ANA));
        apocalypse();

        assertEquals(0, engine.arrivalSlotOf(BEN));
        engine.handle(new Event.CrawlerJoined(ANA));
        assertEquals(1, engine.arrivalSlotOf(ANA));
    }

    @Test
    void aPartyKeepsItsSlotWhenAnEarlierOneDisbands() {
        List.of(ANA, BEN).forEach(this::join);
        found(ANA, "First");
        found(BEN, "Second");
        apocalypse();
        engine.handle(new Event.PartyOrdered(ANA, new PartyOrder.Leave()));
        arriveAgain(BEN);

        assertEquals(1, engine.arrivalSlotOf(BEN));
    }

    @Test
    void whoeverChangesPartyArrivesWithTheNewOne() {
        List.of(ANA, BEN, CLEO).forEach(this::join);
        found(ANA, "First");
        recruit(ANA, CLEO);
        found(BEN, "Second");
        apocalypse();
        engine.handle(new Event.PartyOrdered(CLEO, new PartyOrder.Leave()));
        recruit(BEN, CLEO);

        assertEquals(engine.arrivalSlotOf(BEN), engine.arrivalSlotOf(CLEO));
    }

    @Test
    void whoeverLeavesAPartyArrivesInAPlaceOfTheirOwn() {
        List.of(ANA, BEN).forEach(this::join);
        found(ANA, "First");
        recruit(ANA, BEN);
        apocalypse();
        engine.handle(new Event.PartyOrdered(BEN, new PartyOrder.Leave()));
        arriveAgain(BEN);

        assertNotEquals(engine.arrivalSlotOf(ANA), engine.arrivalSlotOf(BEN));
    }

    @Test
    void aPartyFoundedInTheDungeonTakesOverThePlaceOfItsFounder() {
        List.of(ANA, BEN, CLEO).forEach(this::join);
        apocalypse();
        int before = engine.arrivalSlotOf(CLEO);
        found(CLEO, "Late");
        arriveAgain(ANA);
        arriveAgain(CLEO);

        assertEquals(before, engine.arrivalSlotOf(CLEO));
    }

    @Test
    void aLatecomerGetsAPlaceNobodyHas() {
        List.of(ANA, BEN).forEach(this::join);
        apocalypse();
        join(CLEO);

        assertEquals(Set.of(0, 1, 2), engine.arrivalSlotsTaken());
        assertEquals(2, engine.arrivalSlotOf(CLEO));
    }

    @Test
    void theEleventhSharesAPlace() {
        TEN.forEach(this::join);
        apocalypse();
        UUID eleventh = new UUID(0, 99);
        join(eleventh);

        assertEquals(0, engine.arrivalSlotOf(eleventh));
    }

    @Test
    void everybodyKeepsTheirSlotOverARestart() {
        List.of(ANA, BEN, CLEO).forEach(this::join);
        found(CLEO, "First");
        apocalypse();
        CrawlEngine.Snapshot saved = engine.snapshot();
        List<Integer> before = Stream.of(ANA, BEN, CLEO).map(engine::arrivalSlotOf).toList();

        engine = newEngine();
        engine.restore(saved);
        List.of(CLEO, BEN, ANA).forEach(crawler -> engine.handle(new Event.CrawlerJoined(crawler)));

        assertEquals(before, Stream.of(ANA, BEN, CLEO).map(engine::arrivalSlotOf).toList());
    }

    private boolean isPulledOnJoining(UUID crawler) {
        return engine.handle(new Event.CrawlerJoined(crawler)).contains(new Effect.PullToFloor(crawler, 1));
    }

    @Test
    void matesArriveOnPlacesOfTheirOwn() {
        List.of(ANA, BEN).forEach(this::join);
        found(ANA, "First");
        recruit(ANA, BEN);

        assertEquals(List.of(0, 1, 0), Stream.of(ANA, BEN, CLEO).map(engine::arrivalPlaceOf).toList());
    }

    @Test
    void whoeverRejoinsStaysWhereTheyLeftIfTheWorldKeptThePlace() {
        join(ANA);
        apocalypse();
        engine.handle(new Event.CrawlerLeft(ANA));
        engine.handle(new Event.PlaceKept(ANA, 1));

        assertFalse(isPulledOnJoining(ANA));
    }

    @Test
    void whoeverRejoinsWithoutAKeptPlaceGoesToTheirSlot() {
        join(ANA);
        apocalypse();
        engine.handle(new Event.CrawlerLeft(ANA));

        assertTrue(isPulledOnJoining(ANA));
    }

    @Test
    void afterARestartEverybodyGoesToTheirSlot() {
        join(ANA);
        apocalypse();
        engine.handle(new Event.CrawlerLeft(ANA));
        CrawlEngine.Snapshot saved = engine.snapshot();
        engine = newEngine();
        engine.restore(saved);
        engine.handle(new Event.PlaceKept(ANA, 1));

        assertTrue(isPulledOnJoining(ANA));
    }
}
