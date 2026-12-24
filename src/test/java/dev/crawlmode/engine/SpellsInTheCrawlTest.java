package dev.crawlmode.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.crawlmode.engine.audience.AudienceRules;
import dev.crawlmode.engine.content.DataFile;
import dev.crawlmode.engine.magic.KnownSpell;
import dev.crawlmode.engine.magic.Refusal;
import dev.crawlmode.engine.magic.SpellRules;
import dev.crawlmode.engine.magic.Spellbook;
import dev.crawlmode.engine.magic.TomeOutcome;
import dev.crawlmode.engine.progression.CharacterSheet;
import dev.crawlmode.engine.progression.ProgressionRules;
import java.io.StringReader;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class SpellsInTheCrawlTest {
    private static final UUID ANA = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final UUID BEN = UUID.fromString("00000000-0000-0000-0000-000000000002");
    private static final EliminationConfig RESPAWN = new EliminationConfig(EliminationConfig.Mode.RESPAWN, false);
    private static final EliminationConfig SINGLE_PLAYER = new EliminationConfig(EliminationConfig.Mode.PERMANENT, true);
    private static final String ZAP = "zap";
    private static final String HUM = "hum";
    private static final String ICE = "ice";
    private static final String BOW = "bow";
    private static final int FULL_MANA = 40;
    private static final int ZAP_COST = 10;
    private static final int ZAP_COOLDOWN = 40;
    private static final String SPELLS = """
            ranks | 3 | 5
            tome | 2
            bosses | 0.25
            spell | zap | Zap | bolt | ff8800 | cost=10+2 cooldown=2 power=5+1 range=30 count=1 | Goes zap.
            spell | hum | Hum | mend | 00ff88 | cost=4 cooldown=1 power=3 radius=5 | Goes hum.
            spell | ice | Ice | nova | 0088ff | cost=4 cooldown=1 power=3 radius=5 seconds=2 | Goes cold.
            spell | bow | Bow | ovation | 88ffff | cost=4 cooldown=2 power=5 range=8 | Goes on.
            """;

    private final FakeClock clock = new FakeClock();

    private CrawlEngine waiting(EliminationConfig elimination, UUID... crawlers) {
        CrawlEngine engine = new CrawlEngine(clock, new CrawlConfig(72_000),
                topic -> Optional.of(new HostLine(topic, topic + " {spell} {rank}")), elimination)
                .withProgression(ProgressionRules.load(new StringReader(DataFile.read("/data/crawlmode/progression/progression.txt").text())))
                .withSpells(SpellRules.load(new StringReader(SPELLS)));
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

    private CrawlEngine anaKnows(String... spells) {
        CrawlEngine engine = crawl(EliminationConfig.DEFAULT, ANA);
        for (String spell : spells) {
            engine.handle(new Event.SpellTomeRead(ANA, spell));
        }
        return engine;
    }

    private static <T extends Effect> Optional<T> last(List<Effect> effects, Class<T> type) {
        return effects.stream().filter(type::isInstance).map(type::cast).reduce((first, last) -> last);
    }

    private static Spellbook book(List<Effect> effects) {
        return last(effects, Effect.ShowSpellbook.class).orElseThrow().book();
    }

    private static int mana(List<Effect> effects) {
        return last(effects, Effect.ShowCharacterSheet.class).map(Effect.ShowCharacterSheet::sheet)
                .map(CharacterSheet::mana).orElseThrow();
    }

    private static Optional<Refusal> refusal(List<Effect> effects) {
        return last(effects, Effect.SpellRefused.class).map(Effect.SpellRefused::reason);
    }

    private List<Effect> castAndHit(CrawlEngine engine) {
        List<Effect> cast = engine.handle(new Event.SpellCastAsked(ANA));
        String spell = last(cast, Effect.CastSpell.class).orElseThrow().spell();
        List<Effect> resolved = engine.handle(new Event.SpellResolved(ANA, spell, true));
        clock.advance(20 * 60);
        engine.tick();
        return resolved;
    }

    @Test
    void readingATomeTeachesItsSpellAndSelectsIt() {
        CrawlEngine engine = crawl(EliminationConfig.DEFAULT, ANA);
        List<Effect> effects = engine.handle(new Event.SpellTomeRead(ANA, ZAP));
        assertEquals(TomeOutcome.LEARNED, last(effects, Effect.TomeStudied.class).orElseThrow().outcome());
        assertEquals(Optional.of(ZAP), book(effects).selected().map(KnownSpell::id));
        assertEquals(1, book(effects).selected().orElseThrow().rank());
    }

    @Test
    void theCastIsPerformedAfterEverythingItAlreadyChangedIsShown() {
        assertInstanceOf(Effect.CastSpell.class, anaKnows(ZAP).handle(new Event.SpellCastAsked(ANA)).getLast());
    }

    @Test
    void theHostNamesTheSpellACrawlerLearns() {
        List<Effect> effects = crawl(EliminationConfig.DEFAULT, ANA).handle(new Event.SpellTomeRead(ANA, ZAP));
        assertTrue(last(effects, Effect.HostSays.class).orElseThrow().line().text().contains("Zap"));
    }

    @Test
    void aSecondTomeLeavesTheSelectedSpellAlone() {
        CrawlEngine engine = anaKnows(ZAP);
        assertEquals(Optional.of(ZAP), book(engine.handle(new Event.SpellTomeRead(ANA, HUM))).selected().map(KnownSpell::id));
    }

    @Test
    void aTomeOutsideTheCrawlTeachesNothing() {
        List<Effect> effects = waiting(EliminationConfig.DEFAULT, ANA).handle(new Event.SpellTomeRead(ANA, ZAP));
        assertEquals(TomeOutcome.OUTSIDE_THE_CRAWL, last(effects, Effect.TomeStudied.class).orElseThrow().outcome());
        assertTrue(last(effects, Effect.ShowSpellbook.class).isEmpty());
    }

    @Test
    void aTomeOfAKnownSpellGivesExperienceInstead() {
        List<Effect> effects = anaKnows(ZAP).handle(new Event.SpellTomeRead(ANA, ZAP));
        assertEquals(TomeOutcome.PRACTISED, last(effects, Effect.TomeStudied.class).orElseThrow().outcome());
        assertEquals(2, book(effects).selected().orElseThrow().experience());
    }

    @Test
    void aTomeOfAMasteredSpellIsKept() {
        CrawlEngine engine = anaKnows(ZAP, ZAP, ZAP, ZAP, ZAP);
        assertEquals(TomeOutcome.MASTERED, last(engine.handle(new Event.SpellTomeRead(ANA, ZAP)),
                Effect.TomeStudied.class).orElseThrow().outcome());
        assertTrue(TomeOutcome.LEARNED.spendsTheTome());
        assertTrue(TomeOutcome.PRACTISED.spendsTheTome());
        assertEquals(false, TomeOutcome.MASTERED.spendsTheTome());
    }

    @Test
    void castingSpendsManaAndStartsTheCooldown() {
        List<Effect> effects = anaKnows(ZAP).handle(new Event.SpellCastAsked(ANA));
        Effect.CastSpell cast = last(effects, Effect.CastSpell.class).orElseThrow();
        assertEquals(ZAP, cast.spell());
        assertEquals(5, cast.strength().power(), 1e-9);
        assertEquals(FULL_MANA - ZAP_COST, mana(effects));
        assertEquals(ZAP_COOLDOWN, book(effects).selected().orElseThrow().cooldownLeft());
    }

    @Test
    void aSpellCoolsDownBeforeTheNextCast() {
        CrawlEngine engine = anaKnows(ZAP);
        engine.handle(new Event.SpellCastAsked(ANA));
        clock.advance(ZAP_COOLDOWN - 1);
        assertEquals(Optional.of(Refusal.COOLING_DOWN), refusal(engine.handle(new Event.SpellCastAsked(ANA))));
        clock.advance(1);
        assertEquals(Optional.empty(), refusal(engine.handle(new Event.SpellCastAsked(ANA))));
    }

    @Test
    void eachSpellHasItsOwnCooldown() {
        CrawlEngine engine = anaKnows(ZAP, HUM);
        engine.handle(new Event.SpellCastAsked(ANA));
        engine.handle(new Event.SpellsCycled(ANA, 1));
        assertEquals(HUM, last(engine.handle(new Event.SpellCastAsked(ANA)), Effect.CastSpell.class).orElseThrow().spell());
    }

    @Test
    void aCastWithoutEnoughManaIsRefusedAndCostsNothing() {
        CrawlEngine engine = anaKnows(ZAP);
        for (int i = 0; i < FULL_MANA / ZAP_COST; i++) {
            engine.handle(new Event.SpellCastAsked(ANA));
            clock.advance(ZAP_COOLDOWN);
        }
        List<Effect> effects = engine.handle(new Event.SpellCastAsked(ANA));
        assertEquals(Optional.of(Refusal.NOT_ENOUGH_MANA), refusal(effects));
        assertTrue(last(effects, Effect.CastSpell.class).isEmpty());
        assertTrue(last(effects, Effect.ShowSpellbook.class).isEmpty());
    }

    @Test
    void aCrawlerWithoutSpellsIsToldSo() {
        CrawlEngine engine = crawl(EliminationConfig.DEFAULT, ANA);
        assertEquals(Optional.of(Refusal.NO_SPELL), refusal(engine.handle(new Event.SpellCastAsked(ANA))));
    }

    @Test
    void nobodyCastsInsideTheSafeRoom() {
        CrawlEngine engine = anaKnows(ZAP);
        engine.handle(new Event.SafeRoomDoorUsed(ANA, new DoorPos(1, 0, 64, 0, DoorFacing.NORTH)));
        assertEquals(Optional.of(Refusal.SAFE_ROOM), refusal(engine.handle(new Event.SpellCastAsked(ANA))));
    }

    @Test
    void aSpellThatFindsNothingToDoGivesItsManaAndCooldownBack() {
        CrawlEngine engine = anaKnows(ZAP);
        engine.handle(new Event.SpellCastAsked(ANA));
        List<Effect> effects = engine.handle(new Event.SpellResolved(ANA, ZAP, false));
        assertEquals(FULL_MANA, mana(effects));
        assertEquals(0, book(effects).selected().orElseThrow().cooldownLeft());
        assertEquals(0, book(effects).selected().orElseThrow().experience());
        assertEquals(Optional.of(Refusal.NOTHING_TO_DO), refusal(effects));
        assertEquals(Map.of(), engine.spellCasts(ANA));
    }

    @Test
    void aResultNobodyAskedForChangesNothing() {
        CrawlEngine engine = anaKnows(ZAP);
        assertEquals(List.of(), engine.handle(new Event.SpellResolved(ANA, ZAP, true)));
        assertEquals(List.of(), engine.handle(new Event.SpellResolved(ANA, ZAP, false)));
    }

    @Test
    void castsRaiseTheRankAndWithItPowerAndCost() {
        CrawlEngine engine = anaKnows(ZAP);
        castAndHit(engine);
        castAndHit(engine);
        List<Effect> third = castAndHit(engine);
        assertEquals(2, last(third, Effect.SpellRankedUp.class).orElseThrow().rank());
        assertEquals(12, book(third).selected().orElseThrow().cost());
        assertEquals(6, last(engine.handle(new Event.SpellCastAsked(ANA)), Effect.CastSpell.class).orElseThrow()
                .strength().power(), 1e-9);
    }

    @Test
    void theRankStopsAtTheHighest() {
        CrawlEngine engine = anaKnows(ZAP);
        List<Effect> effects = List.of();
        for (int i = 0; i < 20; i++) {
            effects = castAndHit(engine);
        }
        assertEquals(3, book(effects).selected().orElseThrow().rank());
        assertEquals(0, book(effects).selected().orElseThrow().experienceForNextRank());
        assertTrue(last(effects, Effect.SpellRankedUp.class).isEmpty());
    }

    @Test
    void witsMakeSpellsStronger() {
        CrawlEngine engine = anaKnows(ZAP);
        engine.handle(new Event.BossKilled(ANA, LootTier.GOLD, 0, 0, List.of()));
        engine.handle(new Event.StatPointsSpent(ANA, "wits", 2));
        assertEquals(5 * 1.05, last(engine.handle(new Event.SpellCastAsked(ANA)), Effect.CastSpell.class).orElseThrow()
                .strength().power(), 1e-9);
    }

    @Test
    void cyclingGoesThroughTheKnownSpellsBothWaysAndRound() {
        CrawlEngine engine = anaKnows(ZAP, HUM, ICE);
        assertEquals(HUM, book(engine.handle(new Event.SpellsCycled(ANA, 1))).selected().orElseThrow().id());
        assertEquals(ZAP, book(engine.handle(new Event.SpellsCycled(ANA, -1))).selected().orElseThrow().id());
        assertEquals(ICE, book(engine.handle(new Event.SpellsCycled(ANA, -1))).selected().orElseThrow().id());
        assertEquals(ZAP, book(engine.handle(new Event.SpellsCycled(ANA, 1))).selected().orElseThrow().id());
    }

    @Test
    void aSpellIsChosenByItsName() {
        CrawlEngine engine = anaKnows(ZAP, HUM, ICE);
        assertEquals(ICE, book(engine.handle(new Event.SpellChosen(ANA, ICE))).selected().orElseThrow().id());
        assertEquals(ICE, last(engine.handle(new Event.SpellCastAsked(ANA)), Effect.CastSpell.class).orElseThrow().spell());
    }

    @Test
    void anUnknownSpellCannotBeChosen() {
        CrawlEngine engine = anaKnows(ZAP, HUM);
        assertEquals(List.of(), engine.handle(new Event.SpellChosen(ANA, ICE)));
        assertEquals(List.of(), engine.handle(new Event.SpellChosen(BEN, ZAP)));
        assertEquals(ZAP, last(engine.handle(new Event.SpellCastAsked(ANA)), Effect.CastSpell.class).orElseThrow().spell());
    }

    @Test
    void aSpellForTheCrowdGrowsWithTheAudience() {
        CrawlEngine engine = waiting(EliminationConfig.DEFAULT, ANA).withAudience(
                AudienceRules.load(new StringReader(DataFile.read("/data/crawlmode/audience/audience.txt").text())));
        engine.handle(new Event.ApocalypseCommanded());
        engine.handle(new Event.SpellTomeRead(ANA, BOW));
        assertEquals(5, last(engine.handle(new Event.SpellCastAsked(ANA)), Effect.CastSpell.class).orElseThrow().strength().power(), 1e-9);
        clock.advance(ZAP_COOLDOWN);
        engine.handle(new Event.BossKilled(ANA, LootTier.GOLD, 0, 0, List.of()));
        assertEquals(9.474, last(engine.handle(new Event.SpellCastAsked(ANA)), Effect.CastSpell.class).orElseThrow().strength().power(), 1e-3);
    }

    @Test
    void spellsBelongToOneCrawler() {
        CrawlEngine engine = crawl(EliminationConfig.DEFAULT, ANA, BEN);
        engine.handle(new Event.SpellTomeRead(ANA, ZAP));
        assertEquals(Optional.of(Refusal.NO_SPELL), refusal(engine.handle(new Event.SpellCastAsked(BEN))));
    }

    @Test
    void theNumberOfCastsPerSpellIsKept() {
        CrawlEngine engine = anaKnows(ZAP, HUM);
        castAndHit(engine);
        castAndHit(engine);
        engine.handle(new Event.SpellsCycled(ANA, 1));
        castAndHit(engine);
        assertEquals(Map.of(ZAP, 2, HUM, 1), engine.spellCasts(ANA));
    }

    @Test
    void eliminationTakesTheSpellsAway() {
        CrawlEngine engine = anaKnows(ZAP);
        List<Effect> effects = engine.handle(new Event.CrawlerDied(ANA));
        assertTrue(last(effects, Effect.ClearSpellbook.class).isPresent());
        assertTrue(last(engine.handle(new Event.SpellCastAsked(ANA)), Effect.CastSpell.class).isEmpty());
    }

    @Test
    void aRespawningCrawlerKeepsTheSpells() {
        CrawlEngine engine = crawl(RESPAWN, ANA);
        engine.handle(new Event.SpellTomeRead(ANA, ZAP));
        assertEquals(ZAP, book(engine.handle(new Event.CrawlerDied(ANA))).selected().orElseThrow().id());
    }

    @Test
    void rejoiningShowsTheSpellsAndTheRestOfTheCooldownAgain() {
        CrawlEngine engine = anaKnows(ZAP);
        engine.handle(new Event.SpellCastAsked(ANA));
        engine.handle(new Event.CrawlerLeft(ANA));
        clock.advance(15);
        assertEquals(ZAP_COOLDOWN - 15,
                book(engine.handle(new Event.CrawlerJoined(ANA))).selected().orElseThrow().cooldownLeft());
    }

    @Test
    void descendingKeepsTheSpells() {
        CrawlEngine engine = anaKnows(ZAP);
        engine.handle(new Event.FloorSkipped(OptionalInt.empty()));
        engine.tick();
        engine.handle(new Event.StairwellUsed(ANA));
        assertTrue(last(engine.handle(new Event.SpellCastAsked(ANA)), Effect.CastSpell.class).isPresent());
    }

    @Test
    void aFreshCrawlStartsWithoutSpells() {
        CrawlEngine engine = crawl(SINGLE_PLAYER, ANA);
        engine.handle(new Event.SpellTomeRead(ANA, ZAP));
        engine.handle(new Event.CrawlerDied(ANA));
        engine.handle(new Event.FreshCrawlChosen(ANA));
        List<Effect> effects = engine.handle(new Event.ApocalypseCommanded());
        assertTrue(book(effects).spells().isEmpty());
        assertEquals(Map.of(), engine.spellCasts(ANA));
    }
}
