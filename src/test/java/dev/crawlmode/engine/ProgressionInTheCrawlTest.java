package dev.crawlmode.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.crawlmode.engine.faction.Rank;
import dev.crawlmode.engine.floorgen.FloorSpec;
import dev.crawlmode.engine.progression.CharacterSheet;
import dev.crawlmode.engine.progression.ProgressionRules;
import dev.crawlmode.engine.progression.Stat;
import java.io.InputStreamReader;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ProgressionInTheCrawlTest {
    private static final UUID ANA = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final UUID BEN = UUID.fromString("00000000-0000-0000-0000-000000000002");
    private static final EliminationConfig RESPAWN = new EliminationConfig(EliminationConfig.Mode.RESPAWN, false);
    private static final EliminationConfig SINGLE_PLAYER = new EliminationConfig(EliminationConfig.Mode.PERMANENT, true);
    private static final int GRUNT = 11;
    private static final int GOLD_BOSS = (int) Math.round(170 * FloorSpec.ALL.getFirst().bossExperienceFactor());
    private static final int DESCENT = 150;
    private static final int COPPER_ACHIEVEMENT = 15;

    private final FakeClock clock = new FakeClock();

    private CrawlEngine waiting(EliminationConfig elimination, UUID... crawlers) {
        ProgressionRules rules = ProgressionRules.load(new InputStreamReader(
                ProgressionInTheCrawlTest.class.getResourceAsStream("/data/crawlmode/progression/progression.txt"),
                StandardCharsets.UTF_8));
        CrawlEngine engine = new CrawlEngine(clock, new CrawlConfig(72_000),
                topic -> Optional.of(new HostLine(topic, topic)), elimination).withProgression(rules);
        for (UUID crawler : crawlers) {
            engine.handle(new Event.CrawlerJoined(crawler));
        }
        return engine;
    }

    private CrawlEngine crawl(EliminationConfig elimination, UUID... crawlers) {
        CrawlEngine engine = waiting(elimination, crawlers);
        engine.handle(new Event.ApocalypseCommanded());
        return engine;
    }

    private static Optional<CharacterSheet> shown(List<Effect> effects, UUID crawler) {
        return effects.stream().filter(e -> e instanceof Effect.ShowCharacterSheet s && s.crawler().equals(crawler))
                .map(e -> ((Effect.ShowCharacterSheet) e).sheet()).reduce((first, last) -> last);
    }

    private static int experience(List<Effect> effects, UUID crawler) {
        return shown(effects, crawler).orElseThrow().experience();
    }

    private static void levelUp(CrawlEngine engine, UUID crawler) {
        engine.handle(new Event.BossKilled(crawler, LootTier.GOLD, 0, 0, List.of()));
    }

    private void openWindow(CrawlEngine engine) {
        engine.handle(new Event.FloorSkipped(OptionalInt.empty()));
        engine.tick();
    }

    @Test
    void theApocalypseBeginsEveryCrawlerAtLevelOne() {
        CrawlEngine engine = waiting(EliminationConfig.DEFAULT, ANA, BEN);
        List<Effect> effects = engine.handle(new Event.ApocalypseCommanded());
        assertEquals(1, shown(effects, ANA).orElseThrow().level());
        assertEquals(1, shown(effects, BEN).orElseThrow().level());
    }

    @Test
    void aLateArrivalBeginsAtLevelOne() {
        CrawlEngine engine = crawl(EliminationConfig.DEFAULT, ANA);
        assertEquals(1, shown(engine.handle(new Event.CrawlerJoined(BEN)), BEN).orElseThrow().level());
    }

    @Test
    void aKillCreditsTheKillerAlone() {
        CrawlEngine engine = crawl(EliminationConfig.DEFAULT, ANA, BEN);
        List<Effect> effects = engine.handle(new Event.MobKilled(ANA, Rank.GRUNT));
        assertEquals(2 * GRUNT, experience(effects, ANA));
        assertEquals(Optional.empty(), shown(effects, BEN));
    }

    @Test
    void killsBeforeTheApocalypseGiveNoExperience() {
        CrawlEngine engine = waiting(EliminationConfig.DEFAULT, ANA);
        assertEquals(Optional.empty(), shown(engine.handle(new Event.MobKilled(ANA, Rank.GRUNT)), ANA));
        assertEquals(0, experience(engine.handle(new Event.ApocalypseCommanded()), ANA));
    }

    @Test
    void aBossKillLevelsUpAndTheHostSaysSo() {
        CrawlEngine engine = crawl(EliminationConfig.DEFAULT, ANA);
        List<Effect> effects = engine.handle(new Event.BossKilled(ANA, LootTier.GOLD, 0, 0, List.of()));
        assertEquals(2, shown(effects, ANA).orElseThrow().level());
        assertEquals(GOLD_BOSS - 90, experience(effects, ANA));
        assertTrue(effects.contains(new Effect.HostSays(ANA, new HostLine("level-up", "level-up"))));
    }

    @Test
    void anAchievementGivesExperience() {
        CrawlEngine engine = crawl(EliminationConfig.DEFAULT, ANA)
                .withAchievements(Achievements.load(new StringReader("hop | jump.100 | copper | Hop!")));
        assertEquals(COPPER_ACHIEVEMENT, experience(engine.handle(new Event.Triggered(ANA, "jump.100")), ANA));
    }

    @Test
    void descendingGivesExperienceAndDeeperFloorsGiveMore() {
        CrawlEngine engine = crawl(EliminationConfig.DEFAULT, ANA);
        openWindow(engine);
        assertEquals(DESCENT - 90, experience(engine.handle(new Event.StairwellUsed(ANA)), ANA));
        assertEquals(DESCENT - 90 + 3 * GRUNT, experience(engine.handle(new Event.MobKilled(ANA, Rank.GRUNT)), ANA));
    }

    @Test
    void aSealedStairwellGivesNoExperience() {
        CrawlEngine engine = crawl(EliminationConfig.DEFAULT, ANA);
        assertEquals(Optional.empty(), shown(engine.handle(new Event.StairwellUsed(ANA)), ANA));
    }

    @Test
    void pointsAreSpentThroughAnEvent() {
        CrawlEngine engine = crawl(EliminationConfig.DEFAULT, ANA);
        levelUp(engine, ANA);
        CharacterSheet sheet = shown(engine.handle(new Event.StatPointsSpent(ANA, "vigor", 2)), ANA).orElseThrow();
        assertEquals(2, sheet.stat(Stat.VIGOR));
        assertEquals(1, sheet.unspentPoints());
        assertEquals(List.of(), engine.handle(new Event.StatPointsSpent(ANA, "vigor", 2)));
    }

    @Test
    void eliminationClearsTheProgress() {
        CrawlEngine engine = crawl(EliminationConfig.DEFAULT, ANA, BEN);
        levelUp(engine, ANA);
        assertTrue(engine.handle(new Event.CrawlerDied(ANA)).contains(new Effect.ClearCharacterSheet(ANA)));
        assertEquals(List.of(), engine.handle(new Event.StatPointsSpent(ANA, "vigor", 1)));
        assertEquals(List.of(), engine.handle(new Event.MobKilled(ANA, Rank.GRUNT)));
    }

    @Test
    void winningClearsTheProgress() {
        CrawlEngine engine = crawl(EliminationConfig.DEFAULT, ANA);
        List<Effect> effects = List.of();
        for (int floor = 1; floor <= FloorSpec.last().floor(); floor++) {
            openWindow(engine);
            effects = engine.handle(new Event.StairwellUsed(ANA));
            clock.advance(CrawlConfig.DEFAULT_FLOOR_TIMER_TICKS);
            engine.tick();
        }
        assertTrue(effects.contains(new Effect.ClearCharacterSheet(ANA)));
    }

    @Test
    void aFreshCrawlBeginsAgainAtLevelOne() {
        CrawlEngine engine = crawl(SINGLE_PLAYER, ANA, BEN);
        levelUp(engine, BEN);
        engine.handle(new Event.CrawlerDied(ANA));
        assertTrue(engine.handle(new Event.FreshCrawlChosen(ANA)).contains(new Effect.ClearCharacterSheet(BEN)));
        assertEquals(1, shown(engine.handle(new Event.ApocalypseCommanded()), BEN).orElseThrow().level());
    }

    @Test
    void deathInRespawnModeKeepsTheProgressAndShowsItAgain() {
        CrawlEngine engine = crawl(RESPAWN, ANA);
        levelUp(engine, ANA);
        assertEquals(2, shown(engine.handle(new Event.CrawlerDied(ANA)), ANA).orElseThrow().level());
    }

    @Test
    void rejoiningShowsTheProgressAgain() {
        CrawlEngine engine = crawl(EliminationConfig.DEFAULT, ANA, BEN);
        levelUp(engine, ANA);
        engine.handle(new Event.CrawlerLeft(ANA));
        assertEquals(2, shown(engine.handle(new Event.CrawlerJoined(ANA)), ANA).orElseThrow().level());
    }

    @Test
    void joiningOutsideTheCrawlClearsWhatAnEarlierCrawlLeftBehind() {
        CrawlEngine engine = waiting(EliminationConfig.DEFAULT);
        assertTrue(engine.handle(new Event.CrawlerJoined(ANA)).contains(new Effect.ClearCharacterSheet(ANA)));
    }

    @Test
    void anEliminatedCrawlerWhoRejoinsHasNoSheet() {
        CrawlEngine engine = crawl(EliminationConfig.DEFAULT, ANA, BEN);
        engine.handle(new Event.CrawlerDied(ANA));
        engine.handle(new Event.CrawlerLeft(ANA));
        List<Effect> effects = engine.handle(new Event.CrawlerJoined(ANA));
        assertTrue(effects.contains(new Effect.ClearCharacterSheet(ANA)));
        assertEquals(Optional.empty(), shown(effects, ANA));
    }

    @Test
    void killsAfterTheLastFloorCollapsedCountForNothing() {
        CrawlEngine engine = crawl(EliminationConfig.DEFAULT, ANA);
        for (int floor = 1; floor <= FloorSpec.last().floor(); floor++) {
            clock.advance(CrawlConfig.DEFAULT_FLOOR_TIMER_TICKS);
            engine.tick();
        }
        engine.handle(new Event.CrawlerJoined(BEN));
        assertEquals(Optional.empty(), shown(engine.handle(new Event.MobKilled(BEN, Rank.GRUNT)), BEN));
    }

    @Test
    void restoredManaIsAddedAndShownButNeverAboveTheMost() {
        CrawlEngine engine = crawl(RESPAWN, ANA);
        levelUp(engine, ANA);
        engine.handle(new Event.StatPointsSpent(ANA, "wits", 3));
        CharacterSheet before = engine.characterSheet(ANA).orElseThrow();

        CharacterSheet sipped = shown(engine.handle(new Event.ManaRestored(ANA, 2)), ANA).orElseThrow();
        CharacterSheet full = shown(engine.handle(new Event.ManaRestored(ANA, 1000)), ANA).orElseThrow();

        assertEquals(before.mana() + 2, sipped.mana());
        assertEquals(before.maxMana(), full.mana());
    }

    @Test
    void aPlayerOutsideTheCrawlHasNoCharacterSheet() {
        assertEquals(Optional.empty(), waiting(RESPAWN, ANA).characterSheet(ANA));
    }
}
