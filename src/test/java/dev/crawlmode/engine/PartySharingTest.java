package dev.crawlmode.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.crawlmode.engine.aids.StairwellAids;
import dev.crawlmode.engine.content.DataFile;
import dev.crawlmode.engine.faction.Rank;
import dev.crawlmode.engine.floorgen.CellPos;
import dev.crawlmode.engine.floorgen.Stairwell;
import dev.crawlmode.engine.map.DotKind;
import dev.crawlmode.engine.map.FloorMapConfig;
import dev.crawlmode.engine.map.MapCell;
import dev.crawlmode.engine.map.MapDot;
import dev.crawlmode.engine.map.MapRect;
import dev.crawlmode.engine.npc.NpcService;
import dev.crawlmode.engine.npc.Npcs;
import dev.crawlmode.engine.npc.Tips;
import dev.crawlmode.engine.party.PartyOrder;
import dev.crawlmode.engine.progression.ProgressionRules;
import dev.crawlmode.engine.trade.ShopRules;
import java.io.StringReader;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class PartySharingTest {
    private static final UUID ANA = id(1);
    private static final UUID BEN = id(2);
    private static final UUID CLEO = id(3);
    private static final UUID MONSTER = id(99);
    private final FakeClock clock = new FakeClock();
    private final CrawlEngine engine = crawl();

    private static UUID id(int n) {
        return UUID.fromString("00000000-0000-0000-0000-%012d".formatted(n));
    }

    private CrawlEngine crawl() {
        Npcs npcs = Npcs.shipped();
        return new CrawlEngine(clock, new CrawlConfig(72_000), topic -> Optional.of(new HostLine(topic, topic)), null,
                bound -> 0)
                .withProgression(ProgressionRules.load(new StringReader(
                        DataFile.read("/data/crawlmode/progression/progression.txt").text())))
                .withNpcs(new NpcService(npcs, Tips.shipped(), ShopRules.shipped(npcs)))
                .withFloorMap(new FloorMapConfig(2, 4, 3));
    }

    private void join(UUID crawler) {
        engine.handle(new Event.CrawlerNamed(crawler, "c" + crawler.getLeastSignificantBits()));
        engine.handle(new Event.CrawlerJoined(crawler));
    }

    private void found(UUID leader, UUID... others) {
        engine.handle(new Event.PartyOrdered(leader, new PartyOrder.Found("")));
        for (UUID other : others) {
            recruit(leader, other);
        }
    }

    private void recruit(UUID leader, UUID crawler) {
        engine.handle(new Event.PartyOrdered(leader,
                new PartyOrder.Invite("c" + crawler.getLeastSignificantBits(), Set.of(crawler))));
        engine.handle(new Event.PartyOrdered(crawler, new PartyOrder.Accept("")));
    }

    private void leave(UUID crawler) {
        engine.handle(new Event.PartyOrdered(crawler, new PartyOrder.Leave()));
    }

    private void start(UUID... crawlers) {
        for (UUID crawler : crawlers) {
            join(crawler);
        }
        engine.handle(new Event.ApocalypseCommanded());
    }

    private void party(UUID... members) {
        start(ANA, BEN, CLEO);
        found(members[0], Arrays.copyOfRange(members, 1, members.length));
    }

    private int experience(UUID crawler) {
        return engine.characterSheet(crawler).orElseThrow().experience()
                + 1_000_000 * engine.characterSheet(crawler).orElseThrow().level();
    }

    private void kill(UUID killer, UUID... near) {
        engine.handle(new Event.MobKilled(killer, Rank.GRUNT, Set.of(near)));
    }

    private static <T extends Effect> List<T> of(Class<T> type, List<Effect> effects) {
        return effects.stream().filter(type::isInstance).map(type::cast).toList();
    }

    private List<Effect> move(UUID crawler, int x, int z) {
        return engine.handle(new Event.CrawlerMoved(crawler, x, z));
    }

    private boolean knows(UUID crawler, int x, int z) {
        return engine.revealedCells(crawler).contains(new MapCell(x, z));
    }

    @Test
    void everyMateNearGetsTheFullExperienceOfAKill() {
        party(ANA, BEN);
        int before = experience(ANA);

        kill(ANA, ANA, BEN, CLEO);

        assertTrue(experience(ANA) > before);
        assertEquals(experience(ANA), experience(BEN));
        assertEquals(before, experience(CLEO));
    }

    @Test
    void aMateTooFarAwayGetsNothing() {
        party(ANA, BEN);
        int before = experience(BEN);

        kill(ANA, ANA);

        assertEquals(before, experience(BEN));
    }

    @Test
    void aStrangersKillNextToAPartyGivesThePartyNothing() {
        party(ANA, BEN);
        int before = experience(ANA);

        kill(CLEO, ANA, BEN, CLEO);

        assertEquals(before, experience(ANA));
        assertTrue(experience(CLEO) > before);
    }

    @Test
    void theOfflineTheFallenAndThoseInASafeRoomGetNothing() {
        start(ANA, BEN, CLEO, id(4));
        found(ANA, BEN, CLEO, id(4));
        int before = experience(ANA);
        engine.handle(new Event.CrawlerLeft(BEN));
        engine.handle(new Event.SafeRoomDoorUsed(CLEO, new DoorPos(1, 0, 61, 0, DoorFacing.NORTH)));
        engine.handle(new Event.CrawlerDied(id(4)));

        kill(ANA, BEN, CLEO, id(4));

        engine.handle(new Event.CrawlerJoined(BEN));
        assertEquals(before, experience(BEN));
        assertEquals(before, experience(CLEO));
        assertTrue(engine.characterSheet(id(4)).isEmpty());
    }

    @Test
    void aMateOnAnotherFloorGetsNothing() {
        party(ANA, BEN);
        engine.handle(new Event.FloorChosen(BEN, 2));
        int before = experience(BEN);

        kill(ANA, BEN);

        assertEquals(before, experience(BEN));
    }

    @Test
    void whoLeftGetsNothingAndWhoJoinedJustBeforeGetsItOnce() {
        party(ANA, BEN);
        leave(BEN);
        recruit(ANA, CLEO);
        int before = experience(BEN);

        kill(ANA, BEN, CLEO);

        assertEquals(before, experience(BEN));
        assertEquals(experience(ANA), experience(CLEO));
    }

    @Test
    void aBossGivesEveryMateNearABoxExperienceAndTheMapButNobodyElse() {
        party(ANA, BEN);
        int before = experience(CLEO);
        Set<UUID> near = Set.of(ANA, BEN, CLEO);

        List<Effect> loot = engine.handle(new Event.LootBoxGranted(ANA, LootTier.GOLD, LootSource.BOSS_KILL, near));
        engine.handle(new Event.BossKilled(ANA, LootTier.GOLD, 0, 0, List.of(new MapRect(50, 50, 51, 51)), near));

        assertEquals(Set.of(ANA, BEN), of(Effect.GiveLootBox.class, loot).stream().map(Effect.GiveLootBox::crawler)
                .collect(Collectors.toSet()));
        assertEquals(2, of(Effect.GiveLootBox.class, loot).size());
        assertEquals(experience(ANA), experience(BEN));
        assertTrue(experience(BEN) > before);
        assertEquals(before, experience(CLEO));
        assertTrue(knows(BEN, 50, 50));
        assertFalse(knows(CLEO, 50, 50));
    }

    private int coinsOfALoneKill(UUID stranger) {
        return of(Effect.DropCoins.class, engine.handle(new Event.MonsterLooted(stranger, MONSTER, "elite")))
                .getFirst().coins();
    }

    @Test
    void coinsAreMultipliedByTheMembersNearAndSharedOut() {
        party(ANA, BEN);
        int alone = coinsOfALoneKill(CLEO);

        List<Effect> effects = engine.handle(new Event.MonsterLooted(ANA, MONSTER, "elite", 1, Set.of(BEN)));

        assertEquals(List.of(), of(Effect.DropCoins.class, effects));
        assertEquals(List.of(new Effect.GiveCoins(ANA, alone), new Effect.GiveCoins(BEN, alone)),
                of(Effect.GiveCoins.class, effects));
    }

    @Test
    void coinsAreMultipliedAtMostThreeTimesAndNoCoinVanishes() {
        List<UUID> members = IntStream.range(1, 9).mapToObj(PartySharingTest::id).toList();
        start(members.toArray(UUID[]::new));
        join(id(20));
        engine.handle(new Event.FloorChosen(id(20), 1));
        found(ANA, members.subList(1, 8).toArray(UUID[]::new));
        int alone = coinsOfALoneKill(id(20));

        List<Effect.GiveCoins> given = of(Effect.GiveCoins.class, engine.handle(
                new Event.MonsterLooted(ANA, MONSTER, "elite", 1, Set.copyOf(members))));

        assertEquals(3 * alone, given.stream().mapToInt(Effect.GiveCoins::coins).sum());
        assertTrue(given.stream().allMatch(share -> share.coins() <= 3 * alone / 8 + 1));
    }

    @Test
    void aCrawlerAloneStillFindsTheCoinsOnTheGround() {
        start(ANA, BEN);

        List<Effect> effects = engine.handle(new Event.MonsterLooted(ANA, MONSTER, "elite", 1, Set.of(ANA, BEN)));

        assertEquals(List.of(), of(Effect.GiveCoins.class, effects));
        assertEquals(1, of(Effect.DropCoins.class, effects).size());
    }

    @Test
    void matesSeeEachOthersDiscoveriesAsTheyAreMade() {
        party(ANA, BEN);
        move(ANA, 0, 0);
        move(BEN, 100, 100);
        move(CLEO, 200, 200);

        List<Effect> effects = move(ANA, 10, 0);

        assertTrue(knows(BEN, 10, 0));
        assertTrue(knows(ANA, 100, 100));
        assertFalse(knows(CLEO, 10, 0));
        assertTrue(of(Effect.RevealMapCells.class, effects).stream().anyMatch(reveal -> reveal.crawler().equals(BEN)));
    }

    @Test
    void whoJoinsGetsWhatTheMatesKnowAndWhoLeavesKeepsIt() {
        party(ANA, BEN);
        move(ANA, 0, 0);
        move(CLEO, 200, 200);
        recruit(ANA, CLEO);

        move(CLEO, 200, 200);
        move(ANA, 0, 0);
        leave(CLEO);
        move(ANA, 50, 0);

        assertTrue(knows(CLEO, 0, 0));
        assertTrue(knows(ANA, 200, 200));
        assertFalse(knows(CLEO, 50, 0));
    }

    @Test
    void whatWasFoundWhileAMateWasAwayReachesThemOnTheirReturn() {
        party(ANA, BEN);
        move(ANA, 0, 0);
        move(BEN, 0, 0);
        engine.handle(new Event.SafeRoomDoorUsed(BEN, new DoorPos(1, 0, 61, 0, DoorFacing.NORTH)));
        move(BEN, 0, 0);
        move(ANA, 40, 0);
        assertFalse(knows(BEN, 40, 0));

        engine.handle(new Event.SafeRoomExited(BEN));
        move(BEN, 0, 0);
        assertTrue(knows(BEN, 40, 0));

        engine.handle(new Event.CrawlerLeft(BEN));
        move(ANA, 80, 0);
        engine.handle(new Event.CrawlerJoined(BEN));
        move(BEN, 0, 0);
        assertTrue(knows(BEN, 80, 0));
    }

    @Test
    void aMateOnAnotherFloorLearnsNothingOfThisOne() {
        party(ANA, BEN);
        move(BEN, 0, 0);
        engine.handle(new Event.FloorChosen(BEN, 2));
        move(BEN, 0, 0);

        move(ANA, 40, 0);
        move(BEN, 0, 0);

        assertFalse(knows(BEN, 40, 0));
    }

    @Test
    void aStairwellAidPaintsTheMatesMapToo() {
        party(ANA, BEN);

        engine.handle(new Event.StairwellAidUsed(ANA, StairwellAids.FRAGMENT_MAP, 0, 0,
                List.of(new Stairwell(CellPos.containing(30, 30), 30, 61, 30)), 7L));

        assertEquals(engine.paintedAreas(ANA), engine.paintedAreas(BEN));
        assertEquals(1, engine.paintedAreas(BEN).size());
        assertEquals(List.of(), engine.paintedAreas(CLEO));
    }

    private List<MapDot> mateDots(UUID viewer) {
        move(viewer, 0, 0);
        List<MapDot> dots = new ArrayList<>();
        engine.handle(new Event.EntitiesScanned(viewer, 0, 0, List.of())).forEach(effect -> {
            if (effect instanceof Effect.UpdateMapDots update) {
                dots.addAll(update.dots().stream().filter(dot -> dot.kind() == DotKind.MATE).toList());
            }
        });
        return dots;
    }

    @Test
    void matesAreMarkedAtAnyDistanceAndRivalsAreNot() {
        party(ANA, BEN);
        move(BEN, 500, -300);
        move(CLEO, 400, 400);

        assertEquals(List.of(new MapDot(DotKind.MATE, 500, -300)), mateDots(ANA));
    }

    @Test
    void aMateInASafeRoomIsNotMarked() {
        party(ANA, BEN);
        move(BEN, 500, 0);
        engine.handle(new Event.SafeRoomDoorUsed(BEN, new DoorPos(1, 0, 61, 0, DoorFacing.NORTH)));
        move(BEN, 500, 0);

        assertEquals(List.of(), mateDots(ANA));
    }

    @Test
    void sharedMapsSurviveARestart() {
        party(ANA, BEN);
        move(BEN, 100, 100);
        move(ANA, 0, 0);
        CrawlEngine.Snapshot saved = engine.snapshot();

        CrawlEngine restored = crawl();
        restored.restore(saved);

        assertTrue(restored.revealedCells(BEN).contains(new MapCell(0, 0)));
        assertTrue(restored.revealedCells(ANA).contains(new MapCell(100, 100)));
    }

    private int experienceOfAKill() {
        int before = experience(ANA);
        engine.handle(new Event.MobKilled(ANA, Rank.GRUNT));
        return experience(ANA) - before;
    }

    @Test
    void latecomersWhoFallTakeNothingFromWhatAKillIsWorth() {
        List.of(ANA, BEN, CLEO, id(4)).forEach(this::join);
        engine.handle(new Event.ApocalypseCommanded());
        int before = experienceOfAKill();

        for (UUID latecomer : List.of(id(5), id(6), id(7))) {
            join(latecomer);
            engine.handle(new Event.CrawlerDied(latecomer));
        }

        assertEquals(before, experienceOfAKill());
        assertTrue(before > 0);
    }

    @Test
    void whoWasThereFromTheStartAndFallsLeavesTheOthersLessToShare() {
        List.of(ANA, BEN, CLEO, id(4)).forEach(this::join);
        engine.handle(new Event.ApocalypseCommanded());
        int before = experienceOfAKill();

        engine.handle(new Event.CrawlerDied(BEN));

        assertTrue(experienceOfAKill() < before);
    }
}
