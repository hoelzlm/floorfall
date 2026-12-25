package dev.crawlmode.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.crawlmode.engine.audience.AudienceRules;
import dev.crawlmode.engine.audience.AudienceView;
import dev.crawlmode.engine.audience.KillStyle;
import dev.crawlmode.engine.content.DataFile;
import dev.crawlmode.engine.floorgen.FloorSpec;
import dev.crawlmode.engine.progression.ProgressionRules;
import java.io.StringReader;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class AudienceInTheCrawlTest {
    private static final UUID ANA = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final UUID BEN = UUID.fromString("00000000-0000-0000-0000-000000000002");
    private static final UUID CRATE = UUID.fromString("00000000-0000-0000-0000-00000000000c");
    private static final UUID SECOND_CRATE = UUID.fromString("00000000-0000-0000-0000-00000000000d");
    private static final DoorPos DOOR = new DoorPos(1, 0, 61, 0, DoorFacing.NORTH);
    private static final EliminationConfig SINGLE_PLAYER = new EliminationConfig(EliminationConfig.Mode.PERMANENT, true);
    private static final int START = 1000;
    private static final int KILL = 1000;
    private static final int BOSS = 30_000;

    private final FakeClock clock = new FakeClock();

    private CrawlEngine waiting(UUID... crawlers) {
        CrawlEngine engine = new CrawlEngine(clock, new CrawlConfig(72_000), topic -> Optional.of(new HostLine(topic, topic)),
                SINGLE_PLAYER)
                .withProgression(ProgressionRules.load(new StringReader(
                        DataFile.read("/data/crawlmode/progression/progression.txt").text())))
                .withAchievements(Achievements.load(new StringReader(
                        "hop | jump.100 | copper | Hop!\nstairs | reach.stairwell | copper | Stairs!")))
                .withAudience(AudienceRules.load(new StringReader(DataFile.read("/data/crawlmode/audience/audience.txt").text())));
        for (UUID crawler : crawlers) {
            engine.handle(new Event.CrawlerJoined(crawler));
        }
        return engine;
    }

    private CrawlEngine crawl(UUID... crawlers) {
        CrawlEngine engine = waiting(crawlers);
        engine.handle(new Event.ApocalypseCommanded());
        return engine;
    }

    private static Optional<AudienceView> shown(List<Effect> effects, UUID crawler) {
        return effects.stream().filter(e -> e instanceof Effect.ShowAudience s && s.crawler().equals(crawler))
                .map(e -> ((Effect.ShowAudience) e).view()).findFirst();
    }

    private static long viewers(List<Effect> effects, UUID crawler) {
        return shown(effects, crawler).orElseThrow().viewers();
    }

    private static List<Effect> killBoss(CrawlEngine engine, UUID crawler) {
        return engine.handle(new Event.BossKilled(crawler, LootTier.GOLD, 0, 0, List.of()));
    }

    private static List<String> topics(List<Effect> effects) {
        return effects.stream().flatMap(e -> e instanceof Effect.HostSays s ? List.of(s.line().topic()).stream()
                : List.<String>of().stream()).toList();
    }

    private List<Effect> pass(CrawlEngine engine, int ticks) {
        List<Effect> effects = new ArrayList<>();
        for (int i = 0; i < ticks; i++) {
            clock.advance(1);
            effects.addAll(engine.tick());
        }
        return effects;
    }

    private static long drops(List<Effect> effects) {
        return effects.stream().filter(e -> e instanceof Effect.DropSponsorCrate).count();
    }

    @Test
    void theShowBeginsWithTheApocalypseAndForLateArrivals() {
        CrawlEngine engine = waiting(ANA);
        assertEquals(START, viewers(engine.handle(new Event.ApocalypseCommanded()), ANA));
        assertEquals(START, viewers(engine.handle(new Event.CrawlerJoined(BEN)), BEN));
    }

    @Test
    void killsCreditTheKillerAlone() {
        List<Effect> effects = crawl(ANA, BEN).handle(new Event.KillSeen(ANA, KillStyle.WEAPON, 1));
        assertEquals(START + KILL, viewers(effects, ANA));
        assertEquals(Optional.empty(), shown(effects, BEN));
    }

    @Test
    void bossKillsWeaponsAndOwnBlastsReachTheAudience() {
        CrawlEngine engine = crawl(ANA);
        assertEquals(START + BOSS, viewers(killBoss(engine, ANA), ANA));
        assertEquals(START + BOSS + 3000, viewers(engine.handle(new Event.KilledWith(ANA, "minecraft:stick")), ANA));
        assertEquals(START + BOSS + 7000, viewers(engine.handle(new Event.CrawlerHurt(ANA, 0.9, true)), ANA));
    }

    @Test
    void aSillyAchievementWinsViewersAndAnOrdinaryOneDoesNot() {
        CrawlEngine engine = crawl(ANA);
        assertEquals(Optional.empty(), shown(engine.handle(new Event.Triggered(ANA, "reach.stairwell")), ANA));
        assertEquals(START + 6000, viewers(engine.handle(new Event.Triggered(ANA, "jump.100")), ANA));
        assertEquals(Optional.empty(), shown(engine.handle(new Event.Triggered(ANA, "jump.100")), ANA));
    }

    @Test
    void presenceRaisesTheGains() {
        CrawlEngine engine = crawl(ANA);
        killBoss(engine, ANA);
        engine.handle(new Event.StatPointsSpent(ANA, "presence", 3));
        long before = START + BOSS;
        assertEquals(before + Math.round(KILL * 1.09), viewers(engine.handle(new Event.KillSeen(ANA, KillStyle.WEAPON, 1)), ANA));
    }

    @Test
    void anotherLineInTheSameMomentSilencesTheAudience() {
        List<String> topics = topics(crawl(ANA).handle(new Event.Triggered(ANA, "jump.100")));
        assertTrue(topics.contains("achievement.hop"));
        assertTrue(topics.stream().noneMatch(topic -> topic.startsWith("audience.")), topics.toString());
    }

    @Test
    void aCrateWaitsUntilTheCrawlerLeavesTheSafeRoom() {
        CrawlEngine engine = crawl(ANA);
        killBoss(engine, ANA);
        engine.handle(new Event.SafeRoomDoorUsed(ANA, DOOR));
        assertEquals(0, drops(pass(engine, 40)));
        engine.handle(new Event.SafeRoomExited(ANA));
        assertEquals(2, drops(pass(engine, 40)));
    }

    @Test
    void openingACrateGivesTheLootBoxTheExtraAndTheSlogan() {
        CrawlEngine engine = crawl(ANA, BEN);
        killBoss(engine, ANA);
        engine.handle(new Event.SponsorCrateDropped(ANA, CRATE));

        assertEquals(List.of(new Effect.RefuseSponsorCrate(BEN)), engine.handle(new Event.SponsorCrateOpened(BEN, CRATE)));
        List<Effect> effects = engine.handle(new Event.SponsorCrateOpened(ANA, CRATE));
        assertEquals(new Effect.OpenSponsorCrate(ANA, CRATE), effects.getFirst());
        assertTrue(effects.contains(new Effect.GiveLootBox(ANA, LootTier.COPPER)));
        assertTrue(effects.stream().anyMatch(e -> e instanceof Effect.GrantLoot g
                && g.items().getFirst().id().equals("minecraft:golden_apple")));
        assertTrue(topics(effects).contains("audience.sponsor.big_casserole"));
    }

    @Test
    void aCrateLeftOnAFloorFallsAgainBelowAndGivesItsGiftOnlyOnce() {
        CrawlEngine engine = crawl(ANA, BEN);
        killBoss(engine, ANA);
        pass(engine, 20);
        engine.handle(new Event.SponsorCrateDropped(ANA, CRATE));
        assertEquals(0, drops(pass(engine, 40)));

        engine.handle(new Event.FloorChosen(ANA, 2));

        assertEquals(1, drops(pass(engine, 20)));
        assertEquals(List.of(new Effect.RefuseSponsorCrate(ANA)), engine.handle(new Event.SponsorCrateOpened(ANA, CRATE)));
        engine.handle(new Event.SponsorCrateDropped(ANA, SECOND_CRATE));
        assertEquals(new Effect.OpenSponsorCrate(ANA, SECOND_CRATE),
                engine.handle(new Event.SponsorCrateOpened(ANA, SECOND_CRATE)).getFirst());
        assertEquals(0, drops(pass(engine, 40)));
    }

    @Test
    void aCrateLeftOnAFloorThatIsThrownAwayCannotBeOpenedThereAfterwards() {
        CrawlEngine engine = crawl(ANA);
        killBoss(engine, ANA);
        pass(engine, 20);
        engine.handle(new Event.SponsorCrateDropped(ANA, CRATE));

        engine.handle(new Event.FloorChosen(ANA, 3));

        assertEquals(List.of(new Effect.RefuseSponsorCrate(ANA)), engine.handle(new Event.SponsorCrateOpened(ANA, CRATE)));
        assertEquals(1, drops(pass(engine, 20)));
    }

    @Test
    void aCrateWaitsOutsideTheSafeRoom() {
        CrawlEngine engine = crawl(ANA, BEN);
        killBoss(engine, ANA);
        pass(engine, 20);
        engine.handle(new Event.SponsorCrateDropped(ANA, CRATE));
        engine.handle(new Event.SafeRoomDoorUsed(ANA, DOOR));
        pass(engine, 40);
        engine.handle(new Event.SafeRoomExited(ANA));

        assertEquals(0, drops(pass(engine, 40)));
        assertEquals(new Effect.OpenSponsorCrate(ANA, CRATE), engine.handle(new Event.SponsorCrateOpened(ANA, CRATE)).getFirst());
    }

    @Test
    void theAudienceLeavesWithTheCrawler() {
        CrawlEngine engine = crawl(ANA, BEN);
        assertTrue(engine.handle(new Event.CrawlerDied(ANA)).contains(new Effect.ClearAudience(ANA)));
        assertEquals(Optional.empty(), shown(engine.handle(new Event.KillSeen(ANA, KillStyle.WEAPON, 1)), ANA));
    }

    @Test
    void theAudienceLeavesTheWinner() {
        CrawlEngine engine = crawl(ANA);
        List<Effect> effects = List.of();
        for (int floor = 1; floor <= FloorSpec.last().floor(); floor++) {
            engine.handle(new Event.FloorSkipped(OptionalInt.empty()));
            engine.tick();
            effects = engine.handle(new Event.StairwellUsed(ANA));
            clock.advance(CrawlConfig.DEFAULT_FLOOR_TIMER_TICKS);
            engine.tick();
        }
        assertTrue(effects.contains(new Effect.ClearAudience(ANA)));
    }

    @Test
    void aFreshCrawlHasAFreshAudience() {
        CrawlEngine engine = crawl(ANA, BEN);
        killBoss(engine, BEN);
        engine.handle(new Event.CrawlerDied(ANA));
        assertTrue(engine.handle(new Event.FreshCrawlChosen(ANA)).contains(new Effect.ClearAudience(BEN)));
        assertEquals(START, viewers(engine.handle(new Event.ApocalypseCommanded()), BEN));
        assertEquals(0, drops(pass(engine, 40)));
    }

    @Test
    void rejoiningShowsTheViewersAgain() {
        CrawlEngine engine = crawl(ANA, BEN);
        killBoss(engine, ANA);
        engine.handle(new Event.CrawlerLeft(ANA));
        assertEquals(START + BOSS, viewers(engine.handle(new Event.CrawlerJoined(ANA)), ANA));
    }

    @Test
    void joiningOutsideTheCrawlClearsTheDisplay() {
        assertTrue(waiting().handle(new Event.CrawlerJoined(ANA)).contains(new Effect.ClearAudience(ANA)));
    }
}
