package dev.crawlmode.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.crawlmode.engine.content.DataFile;
import dev.crawlmode.engine.faction.Rank;
import dev.crawlmode.engine.party.PartyOrder;
import dev.crawlmode.engine.progression.ProgressionRules;
import dev.crawlmode.engine.ranking.Ranks;
import java.io.StringReader;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class RivalsInTheCrawlTest {
    private final FakeClock clock = new FakeClock();
    private final CrawlEngine engine = new CrawlEngine(clock, new CrawlConfig(72_000),
            topic -> Optional.of(new HostLine(topic, topic.startsWith("rival.") ? topic + " {name} {floor}" : topic)), null, bound -> 0)
            .withProgression(ProgressionRules.load(new StringReader(
                    DataFile.read("/data/crawlmode/progression/progression.txt").text())));

    private static UUID id(int n) {
        return UUID.fromString("00000000-0000-0000-0000-%012d".formatted(n));
    }

    private List<UUID> start(int crawlers) {
        List<UUID> present = new ArrayList<>();
        for (int i = 1; i <= crawlers; i++) {
            engine.handle(new Event.CrawlerNamed(id(i), "c" + i));
            engine.handle(new Event.CrawlerJoined(id(i)));
            present.add(id(i));
        }
        engine.handle(new Event.ApocalypseCommanded());
        return present;
    }

    private void party(int leader, int other) {
        engine.handle(new Event.PartyOrdered(id(leader), new PartyOrder.Found("P" + leader + "x")));
        engine.handle(new Event.PartyOrdered(id(leader), new PartyOrder.Invite("c" + other, Set.of(id(other)))));
        engine.handle(new Event.PartyOrdered(id(other), new PartyOrder.Accept("")));
    }

    private int gained(UUID crawler) {
        int before = total(crawler);
        engine.handle(new Event.MobKilled(crawler, Rank.GRUNT));
        return total(crawler) - before;
    }

    private int total(UUID crawler) {
        var sheet = engine.characterSheet(crawler).orElseThrow();
        return sheet.experience() + IntStream.range(1, sheet.level()).map(level -> 90 + 25 * (level - 1)).sum();
    }

    private static List<String> rivalLines(List<Effect> effects, UUID hearer) {
        return effects.stream().filter(Effect.HostSays.class::isInstance).map(Effect.HostSays.class::cast)
                .filter(said -> said.crawler().equals(hearer) && said.line().topic().startsWith("rival."))
                .map(said -> said.line().text()).toList();
    }

    @Test
    void theLinesAboutAFallReadForALonerAsForAParty() {
        for (int i = 0; i < 3; i++) {
            int pick = i;
            String said = DataFileHostLineSource.shipped(bound -> pick % bound).lineFor("rival.fall").orElseThrow().text();

            assertFalse(said.contains("in {name}") || said.startsWith("{name}") || said.contains("! {name}"), said);
        }
    }

    @Test
    void aCrawlerWhoRespawnsAfterADeathScreenOverTheApocalypseIsPulledToTheirFloor() {
        engine.handle(new Event.CrawlerJoined(id(1)));
        engine.handle(new Event.ApocalypseCommanded());

        List<Effect> effects = engine.handle(new Event.CrawlerRespawned(id(1)));

        assertTrue(effects.contains(new Effect.PullToFloor(id(1), 1)));
    }

    @Test
    void aRespawnBeforeTheApocalypseIsOnlyVanilla() {
        engine.handle(new Event.CrawlerJoined(id(1)));

        assertEquals(List.of(), engine.handle(new Event.CrawlerRespawned(id(1))));
    }

    @Test
    void aCrawlerAloneGetsTheUsualExperience() {
        start(1);
        engine.handle(new Event.FloorStocked(1, 0.5));

        assertEquals(11, gained(id(1)));
    }

    @Test
    void theSizeOfTheCrawlIsFixedAtTheApocalypse() {
        start(10);
        engine.handle(new Event.CrawlerNamed(id(11), "late"));
        engine.handle(new Event.CrawlerJoined(id(11)));

        assertEquals(6, engine.monstersPerRoom());
    }

    @Test
    void aLonerAmongTenGetsMoreForEachMonsterBecauseFewerFallToThem() {
        start(10);
        engine.handle(new Event.FloorStocked(1, 1.0));

        assertEquals(110, gained(id(1)));
    }

    @Test
    void theFallenNoLongerCountTowardsTheCrowd() {
        start(10);
        engine.handle(new Event.FloorStocked(1, 1.0));
        engine.handle(new Event.CrawlerDied(id(10)));

        assertEquals(99, gained(id(1)));
    }

    @Test
    void othersHearOfAFallButNotTheMates() {
        start(3);
        party(1, 2);

        List<Effect> effects = engine.handle(new Event.CrawlerDied(id(1)));

        assertEquals(List.of("rival.fall P1x 0"), rivalLines(effects, id(3)));
        assertEquals(List.of(), rivalLines(effects, id(2)));
    }

    @Test
    void theHostDoesNotTellOfRivalsTwiceWithinHalfAMinute() {
        start(3);

        List<Effect> first = engine.handle(new Event.CrawlerDied(id(1)));
        List<Effect> second = engine.handle(new Event.CrawlerDied(id(2)));

        assertEquals(1, rivalLines(first, id(3)).size());
        assertEquals(List.of(), rivalLines(second, id(3)));
    }

    @Test
    void aPartyReachingAFloorIsToldOfOnce() {
        start(3);
        party(1, 2);

        List<Effect> first = engine.handle(new Event.FloorChosen(id(1), 2));
        clock.advance(1_000);
        List<Effect> second = engine.handle(new Event.FloorChosen(id(2), 2));

        assertEquals(List.of("rival.floor P1x 2"), rivalLines(first, id(3)));
        assertEquals(List.of(), rivalLines(second, id(3)));
    }

    @Test
    void theRankingPutsTheDeeperAheadAndKeepsTheFallen() {
        start(3);
        party(1, 2);
        engine.handle(new Event.FloorChosen(id(3), 3));
        engine.handle(new Event.CrawlerDied(id(3)));

        Ranks ranks = engine.ranks(id(1));

        assertEquals("c3", ranks.crawlers().getFirst().name());
        assertTrue(ranks.crawlers().getFirst().out());
        assertEquals(List.of("P1x"), ranks.parties().stream().map(rank -> rank.name()).toList());
    }
}
