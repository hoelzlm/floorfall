package dev.crawlmode.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.crawlmode.engine.content.DataFile;
import dev.crawlmode.engine.pet.PetForm;
import dev.crawlmode.engine.pet.PetRules;
import dev.crawlmode.engine.pet.PetState;
import dev.crawlmode.engine.progression.ProgressionRules;
import java.io.StringReader;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class PetInTheCrawlTest {
    private static final UUID ANA = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final UUID BEN = UUID.fromString("00000000-0000-0000-0000-000000000002");
    private static final DoorPos DOOR = new DoorPos(1, 5, 65, 7, DoorFacing.SOUTH);
    private static final long REST_TICKS = 60 * 20;
    private static final PetRules RULES = PetRules.load(new DataFile("pet.txt", "pet cub width=0.8 height=0.8 eye=0.5 speed=0.3"
            + " voice=minecraft:entity.wolf health=10 health-per-level=2 damage=3 damage-per-level=0.5 size=60-118 grown=30 rest=60"));
    private static final PetForm YOUNG = new PetForm(10, 3, 0.6);
    private static final PetState WELL = new PetState(YOUNG, false);
    private static final PetState RESTING = new PetState(YOUNG, true);

    private final FakeClock clock = new FakeClock();

    private CrawlEngine waiting(EliminationConfig elimination, UUID... crawlers) {
        CrawlEngine engine = new CrawlEngine(clock, new CrawlConfig(72_000),
                topic -> topic.startsWith("pet.") ? Optional.of(new HostLine(topic, topic)) : Optional.empty(), elimination)
                .withProgression(ProgressionRules.load(new StringReader(
                        DataFile.read("/data/crawlmode/progression/progression.txt").text())))
                .withPets(RULES);
        for (UUID crawler : crawlers) {
            engine.handle(new Event.CrawlerJoined(crawler));
        }
        return engine;
    }

    private CrawlEngine withPet(EliminationConfig elimination, UUID... crawlers) {
        CrawlEngine engine = waiting(elimination, crawlers);
        engine.handle(new Event.ApocalypseCommanded());
        engine.handle(new Event.PetEggUsed(ANA));
        return engine;
    }

    private static List<PetState> shown(List<Effect> effects) {
        return effects.stream().filter(Effect.ShowPet.class::isInstance).map(e -> ((Effect.ShowPet) e).pet()).toList();
    }

    private static Effect says(String topic) {
        return new Effect.HostSays(ANA, new HostLine(topic, topic));
    }

    @Test
    void anEggHatchesAPet() {
        CrawlEngine engine = waiting(EliminationConfig.DEFAULT, ANA);
        engine.handle(new Event.ApocalypseCommanded());
        assertEquals(List.of(new Effect.ConsumePetEgg(ANA), says("pet.hatched"), new Effect.ShowPet(ANA, WELL)),
                engine.handle(new Event.PetEggUsed(ANA)));
    }

    @Test
    void aSecondEggIsKept() {
        assertEquals(List.of(says("pet.enough")),
                withPet(EliminationConfig.DEFAULT, ANA).handle(new Event.PetEggUsed(ANA)));
    }

    @Test
    void anEggOutsideTheCrawlOnlyGetsAnAnswer() {
        assertEquals(List.of(says("pet.not-yet")), waiting(EliminationConfig.DEFAULT, ANA).handle(new Event.PetEggUsed(ANA)));
    }

    @Test
    void thePetGrowsWithTheLevelOfItsCrawler() {
        CrawlEngine engine = withPet(EliminationConfig.DEFAULT, ANA);
        PetForm grown = shown(engine.handle(new Event.BossKilled(ANA, LootTier.GOLD, 0, 0, List.of()))).getFirst().form();
        assertEquals(12, grown.health());
        assertEquals(3.5, grown.damage());
        assertEquals(0.62, grown.size(), 1e-9);
    }

    @Test
    void aBeatenPetRestsAndComesBack() {
        CrawlEngine engine = withPet(EliminationConfig.DEFAULT, ANA);
        assertEquals(List.of(says("pet.rests"), new Effect.ShowPet(ANA, RESTING)), engine.handle(new Event.PetDowned(ANA)));
        assertEquals(List.of(), engine.handle(new Event.PetDowned(ANA)));
        clock.advance(REST_TICKS - 1);
        assertEquals(List.of(), shown(engine.tick()));
        clock.advance(1);
        List<Effect> effects = engine.tick();
        assertEquals(List.of(WELL), shown(effects));
        assertTrue(effects.contains(says("pet.awake")));
    }

    @Test
    void thePetComesAlongWhereverItsCrawlerArrives() {
        CrawlEngine engine = withPet(EliminationConfig.DEFAULT, ANA, BEN);
        assertEquals(List.of(WELL), shown(engine.handle(new Event.CrawlerArrived(ANA))));
        assertEquals(List.of(), engine.handle(new Event.CrawlerArrived(BEN)));
    }

    @Test
    void thePetFollowsDownAStairwell() {
        CrawlEngine engine = withPet(EliminationConfig.DEFAULT, ANA);
        engine.handle(new Event.FloorSkipped(OptionalInt.empty()));
        engine.tick();
        List<Effect> effects = engine.handle(new Event.StairwellUsed(ANA));
        assertTrue(effects.contains(new Effect.PullToFloor(ANA, 2)));
        assertEquals(1, shown(effects).size());
        assertTrue(effects.getLast() instanceof Effect.ShowPet, "the pet must come after its Crawler");
    }

    @Test
    void aPetIsWaitingForACrawlerWhoRejoinsAndRestsMeanwhile() {
        CrawlEngine engine = withPet(EliminationConfig.DEFAULT, ANA, BEN);
        engine.handle(new Event.PetDowned(ANA));
        engine.handle(new Event.CrawlerLeft(ANA));
        clock.advance(REST_TICKS);
        assertEquals(List.of(), shown(engine.tick()));
        assertEquals(List.of(WELL), shown(engine.handle(new Event.CrawlerJoined(ANA))));
    }

    @Test
    void aRespawnedCrawlerKeepsThePet() {
        CrawlEngine engine = withPet(new EliminationConfig(EliminationConfig.Mode.RESPAWN, false), ANA);
        assertEquals(List.of(WELL), shown(engine.handle(new Event.CrawlerDied(ANA))));
    }

    @Test
    void thePetLeavesWithAnEliminatedCrawler() {
        CrawlEngine engine = withPet(EliminationConfig.DEFAULT, ANA, BEN);
        assertTrue(engine.handle(new Event.CrawlerDied(ANA)).contains(new Effect.DismissPet(ANA)));
        assertEquals(List.of(), engine.handle(new Event.CrawlerArrived(ANA)));
    }

    @Test
    void aFreshCrawlBeginsWithoutAPet() {
        CrawlEngine engine = withPet(new EliminationConfig(EliminationConfig.Mode.PERMANENT, true), ANA, BEN);
        engine.handle(new Event.CrawlerDied(BEN));
        assertTrue(engine.handle(new Event.FreshCrawlChosen(BEN)).contains(new Effect.DismissPet(ANA)));
        assertEquals(List.of(), shown(engine.handle(new Event.ApocalypseCommanded())));
    }

    @Test
    void aCrawlerWhoRejoinsInsideTheirSafeRoomIsStillInside() {
        CrawlEngine engine = withPet(EliminationConfig.DEFAULT, ANA, BEN);
        engine.handle(new Event.SafeRoomDoorUsed(ANA, DOOR));
        engine.handle(new Event.CrawlerLeft(ANA));
        List<Effect> effects = engine.handle(new Event.CrawlerJoined(ANA));
        assertTrue(effects.contains(new Effect.EnterSafeRoom(ANA, false, List.of())));
        assertFalse(effects.stream().anyMatch(Effect.PullToFloor.class::isInstance));
        assertEquals(List.of(WELL), shown(effects));
        assertTrue(engine.handle(new Event.SafeRoomExited(ANA)).contains(new Effect.ExitSafeRoom(ANA, DOOR)));
    }

    @Test
    void aCrawlerWhoseFloorCollapsedWhileTheyWereAwayLosesTheirPetAndTheirSafeRoom() {
        CrawlEngine engine = withPet(EliminationConfig.DEFAULT, ANA, BEN);
        engine.handle(new Event.SafeRoomDoorUsed(ANA, DOOR));
        engine.handle(new Event.CrawlerLeft(ANA));
        clock.advance(CrawlConfig.DEFAULT_FLOOR_TIMER_TICKS);
        engine.tick();
        assertTrue(engine.handle(new Event.CrawlerJoined(ANA)).contains(new Effect.DismissPet(ANA)));
        assertFalse(engine.isInSafeRoom(ANA));
    }
}
