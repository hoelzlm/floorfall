package dev.crawlmode.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.crawlmode.engine.arms.Arsenal;
import dev.crawlmode.engine.arms.SetPower;
import dev.crawlmode.engine.audience.KillStyle;
import dev.crawlmode.engine.calling.CallingOffer;
import dev.crawlmode.engine.calling.CallingRules;
import dev.crawlmode.engine.calling.CallingView;
import dev.crawlmode.engine.calling.Passive;
import dev.crawlmode.engine.calling.Punch;
import dev.crawlmode.engine.content.DataFile;
import dev.crawlmode.engine.floorgen.FloorSpec;
import dev.crawlmode.engine.magic.KnownSpell;
import dev.crawlmode.engine.magic.Refusal;
import dev.crawlmode.engine.magic.SpellRules;
import dev.crawlmode.engine.progression.CharacterSheet;
import dev.crawlmode.engine.progression.ProgressionRules;
import dev.crawlmode.engine.progression.Stat;
import java.io.StringReader;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class CallingsInTheCrawlTest {
    private static final UUID ANA = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final UUID BEN = UUID.fromString("00000000-0000-0000-0000-000000000002");
    private static final EliminationConfig SINGLE_PLAYER = new EliminationConfig(EliminationConfig.Mode.PERMANENT, true);
    private static final EliminationConfig RESPAWN = new EliminationConfig(EliminationConfig.Mode.RESPAWN, false);
    private static final int SECOND = 20;
    private static final int MINUTE = 60 * SECOND;
    private static final String SPELLS = """
            ranks | 3 | 5
            tome | 2
            bosses | 0.25
            spell | zap | Zap | bolt | ff8800 | cost=10 cooldown=20 power=5 range=30 count=1 | Goes zap.
            """;
    private static final String CALLINGS = """
            floor | 3
            seconds | 60
            close-call | 0.25 | 10
            ranged | minecraft:bow
            late | you came late
            luck | the wheel stopped there
            newcomers | fists scholar crowd
            calling | boom | Boom | ff8800 | own-blast=3 | you blew yourself up {count} times | vigor+5 might+2 | minecraft:tnt*4 | cannonball throw=1 power=3 radius=4 most=18 | Goes far.
            calling | burst | Burst | ff8800 | explosion-kill=2 | you blew up {count} | vigor+5 | minecraft:tnt | chain-burst share=0.5 least=4 most=20 radius=4 | Pops.
            calling | scholar | Scholar | ff8800 | spell-cast=2 | you cast {count} Spells | wits+5 | spell=zap | encore mana=8 | Again.
            calling | fists | Fists | ff8800 | bare-kill=2 | you hit {count} | might+5 | minecraft:apple | combo power=5 every=3 seconds=3 finish=2 | Hits.
            calling | snoop | Snoop | ff8800 | room=2 | you saw {count} rooms | agility+5 | minecraft:apple | unseen notice=5 sneaking=2 surprise=3 | Hides.
            calling | dogs | Dogs | ff8800 | kill=2 | you killed {count} | might+5 | minecraft:apple | pack power=4 seconds=10 most=3 | Barks.
            calling | patient | Patient | ff8800 | close-call=2 | you nearly died {count} times | vigor+5 | minecraft:apple | defiance below=0.4 share=0.5 | Heals.
            calling | uncle | Uncle | ff8800 | ranged-kill=2 | you shot {count} | agility+5 | minecraft:bow | ricochet jumps=2 range=10 keeps=0.8 | Bounces.
            calling | crowd | Crowd | ff8800 | silly=1 | you did {count} silly thing | presence+5 | minecraft:apple | showtime kills=3 within=6 radius=10 seconds=5 bosses=0.25 | Shines.
            calling | eater | Eater | ff8800 | meal=2 | you ate {count} meals | vigor+5 | minecraft:apple | belch power=6 radius=5 heal=2 | Burps.
            """;

    private final FakeClock clock = new FakeClock();

    private CrawlEngine crawl(EliminationConfig elimination, UUID... crawlers) {
        CrawlEngine engine = new CrawlEngine(clock, new CrawlConfig(72_000),
                topic -> Optional.of(new HostLine(topic, topic + " {calling} {reason}")), elimination)
                .withProgression(ProgressionRules.load(new StringReader(DataFile.read("/data/crawlmode/progression/progression.txt").text())))
                .withSpells(SpellRules.load(new StringReader(SPELLS)))
                .withAchievements(Achievements.load(new StringReader("fall | death.fall | copper | Splat.\nbat | kill.bat | copper | Bat.\n")))
                .withCallings(CallingRules.load(new StringReader(CALLINGS)));
        for (UUID crawler : crawlers) {
            engine.handle(new Event.CrawlerJoined(crawler));
        }
        engine.handle(new Event.ApocalypseCommanded());
        return engine;
    }

    private CrawlEngine crawl() {
        return crawl(EliminationConfig.DEFAULT, ANA);
    }

    private List<Effect> descend(CrawlEngine engine, UUID crawler) {
        engine.handle(new Event.FloorSkipped(OptionalInt.empty()));
        engine.tick();
        return engine.handle(new Event.StairwellUsed(crawler));
    }

    private void collapse(CrawlEngine engine) {
        clock.advance(10 * MINUTE);
        engine.tick();
    }

    private List<Effect> walkToFloorThree(CrawlEngine engine) {
        descend(engine, ANA);
        collapse(engine);
        return descend(engine, ANA);
    }

    @Test
    void nobodyCastsWhileChoosingACalling() {
        CrawlEngine engine = crawl();
        engine.handle(new Event.SpellTomeRead(ANA, "zap"));
        walkToFloorThree(engine);
        assertEquals(Refusal.TRUCE, last(engine.handle(new Event.SpellCastAsked(ANA)), Effect.SpellRefused.class).orElseThrow().reason());
        engine.handle(new Event.CallingChosen(ANA, "fists"));
        assertTrue(last(engine.handle(new Event.SpellCastAsked(ANA)), Effect.CastSpell.class).isPresent());
    }

    private static Optional<CallingView> view(List<Effect> effects, UUID crawler) {
        return effects.stream().filter(Effect.ShowCalling.class::isInstance).map(Effect.ShowCalling.class::cast)
                .filter(show -> show.crawler().equals(crawler)).map(Effect.ShowCalling::view).reduce((first, last) -> last);
    }

    private static CallingView.Choosing choosing(List<Effect> effects) {
        return assertInstanceOf(CallingView.Choosing.class, view(effects, ANA).orElseThrow());
    }

    private static <T extends Effect> Optional<T> last(List<Effect> effects, Class<T> type) {
        return effects.stream().filter(type::isInstance).map(type::cast).reduce((first, last) -> last);
    }

    private static List<String> ids(CallingView.Choosing choosing) {
        return choosing.offers().stream().map(CallingOffer::calling).toList();
    }

    private static CallingOffer best(CallingView.Choosing choosing) {
        return choosing.offers().getFirst();
    }

    private void repeat(int times, Runnable deed) {
        for (int i = 0; i < times; i++) {
            deed.run();
        }
    }

    private CrawlEngine called(String calling) {
        CrawlEngine engine = crawl();
        String deed = CALLINGS.lines().filter(line -> line.startsWith("calling | " + calling + " ")).findFirst().orElseThrow()
                .split("\\s*\\|\\s*")[4].split("=")[0];
        repeat(40, () -> film(engine, deed));
        walkToFloorThree(engine);
        engine.handle(new Event.CallingChosen(ANA, calling));
        return engine;
    }

    private void film(CrawlEngine engine, String deed) {
        switch (deed) {
            case "own-blast" -> engine.handle(new Event.CrawlerHurt(ANA, 0.9, true));
            case "explosion-kill" -> engine.handle(new Event.KillSeen(ANA, KillStyle.EXPLOSION, 1));
            case "bare-kill" -> engine.handle(new Event.KillSeen(ANA, KillStyle.BARE_HANDS, 1));
            case "kill" -> engine.handle(new Event.KillSeen(ANA, KillStyle.WEAPON, 1));
            case "ranged-kill" -> engine.handle(new Event.KilledWith(ANA, "minecraft:bow"));
            case "meal" -> engine.handle(new Event.Counted(ANA, "meal"));
            case "silly" -> engine.handle(new Event.Triggered(ANA, "kill.bat"));
            case "spell-cast" -> {
                engine.handle(new Event.SpellTomeRead(ANA, "zap"));
                engine.handle(new Event.SpellCastAsked(ANA));
                engine.handle(new Event.SpellResolved(ANA, "zap", true));
                clock.advance(30 * SECOND);
                engine.tick();
            }
            default -> throw new IllegalArgumentException(deed);
        }
    }

    @Test
    void theOffersAnswerTheFootageAndSayWhy() {
        CrawlEngine engine = crawl();
        repeat(9, () -> film(engine, "own-blast"));
        repeat(4, () -> film(engine, "bare-kill"));
        repeat(3, () -> film(engine, "meal"));
        List<CallingOffer> offers = choosing(walkToFloorThree(engine)).offers();
        assertEquals(List.of(new CallingOffer("boom", "you blew yourself up nine times"), new CallingOffer("fists", "you hit four"),
                new CallingOffer("dogs", "you killed four")), offers);
    }

    @Test
    void everyDeedOnFilmCanEarnItsCalling() {
        for (String[] pair : new String[][] {{"own-blast", "boom"}, {"explosion-kill", "burst"}, {"spell-cast", "scholar"},
                {"bare-kill", "fists"}, {"kill", "dogs"}, {"ranged-kill", "uncle"}, {"meal", "eater"}}) {
            CrawlEngine engine = crawl();
            repeat(6, () -> film(engine, pair[0]));
            assertTrue(ids(choosing(walkToFloorThree(engine))).contains(pair[1]), pair[1]);
        }
    }

    @Test
    void roomsCountOnceEachAndPerFloor() {
        CrawlEngine engine = crawl();
        repeat(5, () -> engine.handle(new Event.CrawlerMoved(ANA, 3, 3)));
        engine.handle(new Event.CrawlerMoved(ANA, 20, 3));
        descend(engine, ANA);
        engine.handle(new Event.CrawlerMoved(ANA, 3, 3));
        collapse(engine);
        assertEquals(new CallingOffer("snoop", "you saw three rooms"), best(choosing(descend(engine, ANA))));
    }

    @Test
    void theSafeRoomIsNoRoomToSnoopIn() {
        CrawlEngine engine = crawl();
        engine.handle(new Event.SafeRoomDoorUsed(ANA, new DoorPos(1, 0, 64, 0, DoorFacing.NORTH)));
        engine.handle(new Event.CrawlerMoved(ANA, 3, 3));
        engine.handle(new Event.CrawlerMoved(ANA, 40, 3));
        engine.handle(new Event.SafeRoomExited(ANA));
        assertFalse(ids(choosing(walkToFloorThree(engine))).contains("snoop"));
    }

    @Test
    void hitsInOneFightAreOneCloseCall() {
        CrawlEngine engine = crawl();
        repeat(5, () -> engine.handle(new Event.CrawlerHurt(ANA, 0.1, false)));
        clock.advance(10 * SECOND);
        engine.handle(new Event.CrawlerHurt(ANA, 0.2, false));
        engine.handle(new Event.CrawlerHurt(ANA, 0.6, false));
        assertEquals(new CallingOffer("patient", "you nearly died two times"), best(choosing(walkToFloorThree(engine))));
    }

    @Test
    void aRescueIsACloseCallToo() {
        CrawlEngine engine = crawl().withRescue(Arsenal.shipped().power(SetPower.Rescue.class));
        assertTrue(engine.rescue(ANA, 4));
        assertFalse(engine.rescue(ANA, 4));
        clock.advance(10 * SECOND);
        engine.handle(new Event.CrawlerHurt(ANA, 0.2, false));
        assertEquals(new CallingOffer("patient", "you nearly died two times"), best(choosing(walkToFloorThree(engine))));
    }

    @Test
    void aSillyAchievementIsOnFilm() {
        CrawlEngine engine = crawl();
        film(engine, "silly");
        assertEquals(new CallingOffer("crowd", "you did one silly thing"), best(choosing(walkToFloorThree(engine))));
    }

    @Test
    void aLateCrawlerGetsThreeDifferentOffersForBeginners() {
        CrawlEngine engine = crawl();
        walkToFloorThree(engine);
        collapse(engine);
        CallingView.Choosing offers = assertInstanceOf(CallingView.Choosing.class,
                view(engine.handle(new Event.CrawlerJoined(BEN)), BEN).orElseThrow());
        assertEquals(List.of("crowd", "fists", "scholar"), ids(offers).stream().sorted().toList());
        assertEquals("you came late", best(offers).reason());
    }

    @Test
    void aDullCrawlerIsNotCalledLate() {
        CrawlEngine engine = crawl();
        film(engine, "meal");
        assertEquals("the wheel stopped there", best(choosing(walkToFloorThree(engine))).reason());
    }

    @Test
    void nobodyChoosesBeforeFloorThree() {
        CrawlEngine engine = crawl();
        List<Effect> effects = descend(engine, ANA);
        assertEquals(Optional.empty(), view(effects, ANA));
        assertFalse(engine.isChoosingCalling(ANA));
    }

    @Test
    void theHostNamesTheBestOfferAndItsReason() {
        CrawlEngine engine = crawl();
        repeat(9, () -> film(engine, "own-blast"));
        assertTrue(walkToFloorThree(engine).stream().anyMatch(effect -> effect instanceof Effect.HostSays says
                && says.line().text().equals("calling.offer Boom you blew yourself up nine times")));
    }

    @Test
    void choosingGivesTheStatsAndTheItems() {
        CrawlEngine engine = crawl();
        repeat(4, () -> film(engine, "own-blast"));
        walkToFloorThree(engine);
        int before = engine.characterSheet(ANA).map(sheet -> sheet.stat(Stat.VIGOR)).orElseThrow();
        List<Effect> effects = engine.handle(new Event.CallingChosen(ANA, "boom"));
        CharacterSheet sheet = last(effects, Effect.ShowCharacterSheet.class).orElseThrow().sheet();
        assertEquals(before + 5, sheet.stat(Stat.VIGOR));
        assertEquals(2, sheet.stat(Stat.MIGHT));
        LootItem gift = last(effects, Effect.GrantLoot.class).orElseThrow().items().getFirst();
        assertEquals("minecraft:tnt", gift.id());
        assertEquals(4, gift.count());
        assertEquals(new CallingView.Called("boom"), view(effects, ANA).orElseThrow());
        assertEquals("boom", last(effects, Effect.CallingBegins.class).orElseThrow().calling());
        assertInstanceOf(Passive.Cannonball.class, engine.passive(ANA).orElseThrow());
        assertFalse(engine.isChoosingCalling(ANA));
    }

    @Test
    void choosingAStartingSpellTeachesItWithoutATome() {
        CrawlEngine engine = crawl();
        walkToFloorThree(engine);
        List<Effect> effects = engine.handle(new Event.CallingChosen(ANA, "scholar"));
        assertEquals("zap", last(effects, Effect.ShowSpellbook.class).orElseThrow().book().spells().getFirst().id());
        assertTrue(last(effects, Effect.TomeStudied.class).isEmpty());
    }

    @Test
    void onlyAnOfferedCallingCanBeChosenAndOnlyOnce() {
        CrawlEngine engine = crawl();
        walkToFloorThree(engine);
        assertEquals(List.of(), engine.handle(new Event.CallingChosen(ANA, "boom")));
        assertTrue(engine.isChoosingCalling(ANA));
        engine.handle(new Event.CallingChosen(ANA, "fists"));
        assertEquals(List.of(), engine.handle(new Event.CallingChosen(ANA, "scholar")));
        assertInstanceOf(Passive.Combo.class, engine.passive(ANA).orElseThrow());
    }

    @Test
    void afterAMinuteTheHostPicksTheBestOffer() {
        CrawlEngine engine = crawl();
        repeat(9, () -> film(engine, "own-blast"));
        walkToFloorThree(engine);
        clock.advance(MINUTE - 1);
        engine.tick();
        assertTrue(engine.isChoosingCalling(ANA));
        clock.advance(1);
        List<Effect> effects = engine.tick();
        assertEquals(new CallingView.Called("boom"), view(effects, ANA).orElseThrow());
        assertTrue(effects.stream().anyMatch(effect -> effect instanceof Effect.HostSays says
                && says.line().topic().equals("calling.host-picked")));
        assertTrue(last(effects, Effect.GrantLoot.class).isPresent());
    }

    @Test
    void rejoiningShowsTheSameOffersAndTheTimeLeftWhenLeaving() {
        CrawlEngine engine = crawl(EliminationConfig.DEFAULT, ANA, BEN);
        descend(engine, ANA);
        engine.handle(new Event.StairwellUsed(BEN));
        collapse(engine);
        List<CallingOffer> offers = choosing(descend(engine, ANA)).offers();
        clock.advance(20 * SECOND);
        engine.tick();
        engine.handle(new Event.CrawlerLeft(ANA));
        clock.advance(3 * MINUTE);
        engine.tick();
        assertFalse(engine.isChoosingCalling(ANA));
        CallingView.Choosing again = choosing(engine.handle(new Event.CrawlerJoined(ANA)));
        assertEquals(offers, again.offers());
        assertEquals(40 * SECOND, again.ticksLeft());
        assertTrue(engine.isChoosingCalling(ANA));
    }

    @Test
    void rejoiningKeepsTheCalling() {
        CrawlEngine engine = called("boom");
        engine.handle(new Event.CrawlerLeft(ANA));
        assertEquals(new CallingView.Called("boom"), view(engine.handle(new Event.CrawlerJoined(ANA)), ANA).orElseThrow());
    }

    @Test
    void aRespawningCrawlerKeepsTheCalling() {
        CrawlEngine engine = crawl(RESPAWN, ANA);
        walkToFloorThree(engine);
        engine.handle(new Event.CallingChosen(ANA, "fists"));
        List<Effect> effects = engine.handle(new Event.CrawlerDied(ANA));
        assertEquals(new CallingView.Called("fists"), view(effects, ANA).orElseThrow());
        assertTrue(engine.passive(ANA).isPresent());
    }

    @Test
    void eliminationAndAFreshCrawlTakeCallingAndFootageAway() {
        CrawlEngine engine = crawl(SINGLE_PLAYER, ANA);
        repeat(9, () -> film(engine, "own-blast"));
        walkToFloorThree(engine);
        engine.handle(new Event.CallingChosen(ANA, "boom"));
        assertEquals(new CallingView.None(), view(engine.handle(new Event.CrawlerDied(ANA)), ANA).orElseThrow());
        assertTrue(engine.passive(ANA).isEmpty());
        engine.handle(new Event.FreshCrawlChosen(ANA));
        engine.handle(new Event.ApocalypseCommanded());
        assertEquals("you came late", best(choosing(walkToFloorThree(engine))).reason());
    }

    @Test
    void aSpellKillReadiesEverySpellOfAnEncoreAndGivesMana() {
        CrawlEngine engine = called("scholar");
        engine.handle(new Event.SpellCastAsked(ANA));
        engine.handle(new Event.SpellResolved(ANA, "zap", true));
        int mana = engine.characterSheet(ANA).orElseThrow().mana();
        List<Effect> effects = engine.handle(new Event.KillSeen(ANA, KillStyle.SPELL, 1));
        KnownSpell zap = last(effects, Effect.ShowSpellbook.class).orElseThrow().book().spells().getFirst();
        assertEquals(0, zap.cooldownLeft());
        assertEquals(mana + 8, engine.characterSheet(ANA).orElseThrow().mana());
        assertInstanceOf(Passive.Encore.class, last(effects, Effect.PassiveStrikes.class).orElseThrow().calling().passive());
        assertTrue(last(engine.handle(new Event.KillSeen(ANA, KillStyle.WEAPON, 1)), Effect.PassiveStrikes.class).isEmpty());
    }

    @Test
    void anOperatorGivesAnyCallingAtAnyTimeButOnlyOnce() {
        CrawlEngine engine = crawl();
        assertEquals(List.of(), engine.handle(new Event.CallingGranted(ANA, "nonsense")));
        assertEquals(new CallingView.Called("boom"), view(engine.handle(new Event.CallingGranted(ANA, "boom")), ANA).orElseThrow());
        assertEquals(List.of(), engine.handle(new Event.CallingGranted(ANA, "fists")));
        assertEquals(Optional.empty(), view(walkToFloorThree(engine), ANA));
    }

    @Test
    void everyKillCallsAHoundOfThePack() {
        assertInstanceOf(Passive.Pack.class, last(called("dogs").handle(new Event.KillSeen(ANA, KillStyle.WEAPON, 1)),
                Effect.PassiveStrikes.class).orElseThrow().calling().passive());
    }

    @Test
    void threeQuickKillsAreAShowAndThenTheCountStartsAgain() {
        CrawlEngine engine = called("crowd");
        Event kill = new Event.KillSeen(ANA, KillStyle.WEAPON, 1);
        engine.handle(kill);
        clock.advance(6 * SECOND + 1);
        engine.handle(kill);
        assertTrue(last(engine.handle(kill), Effect.PassiveStrikes.class).isEmpty());
        assertTrue(last(engine.handle(kill), Effect.PassiveStrikes.class).isPresent());
        assertTrue(last(engine.handle(kill), Effect.PassiveStrikes.class).isEmpty());
    }

    @Test
    void everyThirdPunchInARowFinishes() {
        CrawlEngine engine = called("fists");
        assertEquals(new Punch(1, 5, 1), engine.punch(ANA).orElseThrow());
        assertEquals(new Punch(2, 5, 1), engine.punch(ANA).orElseThrow());
        assertEquals(new Punch(3, 5, 2), engine.punch(ANA).orElseThrow());
        assertTrue(new Punch(3, 5, 2).finishes());
        assertEquals(1, engine.punch(ANA).orElseThrow().count());
        clock.advance(3 * SECOND + 1);
        assertEquals(1, engine.punch(ANA).orElseThrow().count());
        assertTrue(called("boom").punch(ANA).isEmpty());
    }

    @Test
    void winningEndsTheCalling() {
        CrawlEngine engine = called("fists");
        engine.handle(new Event.FloorChosen(ANA, FloorSpec.last().floor()));
        engine.handle(new Event.FloorSkipped(OptionalInt.empty()));
        engine.tick();
        assertEquals(new CallingView.None(), view(engine.handle(new Event.StairwellUsed(ANA)), ANA).orElseThrow());
    }

    @Test
    void anOpenChoiceEndsWithACollapseWhileAway() {
        CrawlEngine engine = crawl(EliminationConfig.DEFAULT, ANA, BEN);
        descend(engine, BEN);
        engine.handle(new Event.StairwellUsed(ANA));
        collapse(engine);
        descend(engine, BEN);
        engine.handle(new Event.StairwellUsed(ANA));
        assertTrue(engine.isChoosingCalling(ANA));
        engine.handle(new Event.CrawlerLeft(ANA));
        collapse(engine);
        engine.handle(new Event.FloorSkipped(OptionalInt.empty()));
        engine.tick();
        collapse(engine);

        List<Effect> back = engine.handle(new Event.CrawlerJoined(ANA));

        assertTrue(engine.isEliminated(ANA));
        assertFalse(engine.isChoosingCalling(ANA));
        assertEquals(new CallingView.None(), view(back, ANA).orElseThrow());
        assertEquals(List.of(), engine.handle(new Event.CallingChosen(ANA, "fists")));
    }

    @Test
    void anOpenChoiceEndsWithTheCrawl() {
        CrawlEngine engine = crawl();
        walkToFloorThree(engine);
        engine.handle(new Event.CrawlerDied(ANA));

        assertFalse(engine.isChoosingCalling(ANA));
        assertEquals(List.of(), engine.handle(new Event.CallingChosen(ANA, "fists")));
        clock.advance(2 * MINUTE);
        assertTrue(last(engine.tick(), Effect.CallingBegins.class).isEmpty());

        engine.handle(new Event.ApocalypseCommanded());
        engine.handle(new Event.ApocalypseCommanded());
        assertFalse(engine.isChoosingCalling(ANA));
        assertTrue(engine.passive(ANA).isEmpty());
    }
}
