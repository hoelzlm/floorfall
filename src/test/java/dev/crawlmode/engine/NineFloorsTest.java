package dev.crawlmode.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.crawlmode.engine.content.DataFile;
import dev.crawlmode.engine.content.DataFormatException;
import dev.crawlmode.engine.faction.Rank;
import dev.crawlmode.engine.floorgen.FloorFile;
import dev.crawlmode.engine.floorgen.FloorSpec;
import dev.crawlmode.engine.progression.ProgressionRules;
import java.io.StringReader;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

class NineFloorsTest {
    private static final UUID ANA = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final UUID BEN = UUID.fromString("00000000-0000-0000-0000-000000000002");
    private static final int LAST = FloorSpec.last().floor();

    private final FakeClock clock = new FakeClock();

    private CrawlEngine crawl(String achievements, UUID... crawlers) {
        CrawlEngine engine = new CrawlEngine(clock, new CrawlConfig(72_000), topic -> Optional.of(new HostLine(topic, topic)),
                LootTables.load(new DataFile("tables.txt", """
                        copper rolls 1
                        silver rolls 1
                        gold rolls 1
                        radiant rolls 1
                        midnight rolls 1
                        jackpot rolls 1
                        copper gear minecraft:stick weight=1
                        silver gear minecraft:stick weight=1
                        gold gear minecraft:stick weight=1
                        radiant gear minecraft:stick weight=1
                        midnight gear minecraft:stick weight=1
                        jackpot gear minecraft:stick weight=1
                        """), spec -> new DataFile("loot.txt", spec.floor() == 2 ? "copper gear minecraft:cake weight=1" : "")),
                bound -> bound - 1)
                .withProgression(ProgressionRules.load(new StringReader(DataFile.read("/data/crawlmode/progression/progression.txt").text())))
                .withAchievements(Achievements.load(new StringReader(achievements)));
        for (UUID crawler : crawlers) {
            engine.handle(new Event.CrawlerJoined(crawler));
        }
        engine.handle(new Event.ApocalypseCommanded());
        return engine;
    }

    private List<Effect> descend(CrawlEngine engine, UUID crawler) {
        engine.handle(new Event.FloorSkipped(OptionalInt.empty()));
        engine.tick();
        return engine.handle(new Event.StairwellUsed(crawler));
    }

    private static boolean saysTo(List<Effect> effects, UUID crawler, String topic) {
        return effects.contains(new Effect.HostSays(crawler, new HostLine(topic, topic)));
    }

    @Test
    void aCrawlIsPlayedFromTheFirstFloorToTheLastAndWonThere() {
        CrawlEngine engine = crawl("", ANA);
        for (int floor = 2; floor <= LAST; floor++) {
            List<Effect> effects = descend(engine, ANA);
            assertTrue(effects.contains(new Effect.PullToFloor(ANA, floor)), effects.toString());
            assertTrue(saysTo(effects, ANA, "arrival." + floor), effects.toString());
            assertTrue(effects.stream().noneMatch(Effect.ShowWinScreen.class::isInstance));
        }
        List<Effect> won = descend(engine, ANA);
        assertTrue(won.stream().anyMatch(Effect.ShowWinScreen.class::isInstance));
        assertTrue(won.stream().noneMatch(Effect.PullToFloor.class::isInstance));
    }

    @Test
    void anOperatorTakesACrawlerStraightToAFloorAtItsLevelWithAFreshTimer() {
        CrawlEngine engine = crawl("", ANA);
        engine.handle(new Event.FloorSkipped(OptionalInt.of(5)));
        engine.tick();

        List<Effect> effects = engine.handle(new Event.FloorChosen(ANA, 7));

        assertTrue(effects.contains(new Effect.PullToFloor(ANA, 7)));
        assertTrue(effects.contains(new Effect.SealStairwells(7)));
        assertEquals(FloorSpec.nearest(7).fromLevel(), engine.characterSheet(ANA).orElseThrow().level());
        assertTrue(engine.handle(new Event.StairwellUsed(ANA)).getFirst() instanceof Effect.StairwellSealed);
        assertTrue(descend(engine, ANA).contains(new Effect.PullToFloor(ANA, 8)));
    }

    @Test
    void anOperatorCanTakeACrawlerBackUp() {
        CrawlEngine engine = crawl("", ANA);
        engine.handle(new Event.FloorChosen(ANA, LAST));

        assertTrue(engine.handle(new Event.FloorChosen(ANA, 1)).contains(new Effect.PullToFloor(ANA, 1)));

        clock.advance(CrawlConfig.DEFAULT_FLOOR_TIMER_TICKS - 1);
        engine.tick();
        assertFalse(engine.isEliminated(ANA));
        clock.advance(1);
        assertTrue(engine.tick().contains(new Effect.Collapse(ANA, 1)));
    }

    @Test
    void theFloorTimerKeepsRunningForWhoeverStaysBehind() {
        CrawlEngine engine = crawl("", ANA, BEN);
        clock.advance(CrawlConfig.DEFAULT_FLOOR_TIMER_TICKS / 2);
        engine.tick();
        engine.handle(new Event.FloorChosen(ANA, 5));

        clock.advance(CrawlConfig.DEFAULT_FLOOR_TIMER_TICKS / 2);
        List<Effect> effects = engine.tick();

        assertTrue(effects.contains(new Effect.Collapse(BEN, 1)));
        assertFalse(engine.isEliminated(ANA));
    }

    @Test
    void leavingForAFloorEndsTheVisitToTheSafeRoom() {
        CrawlEngine engine = crawl("", ANA);
        DoorPos door = new DoorPos(1, 1, 64, 1, DoorFacing.NORTH);
        engine.handle(new Event.SafeRoomDoorUsed(ANA, door));

        List<Effect> effects = engine.handle(new Event.FloorChosen(ANA, 4));

        assertFalse(engine.isInSafeRoom(ANA));
        assertTrue(effects.indexOf(new Effect.ExitSafeRoom(ANA, door)) < effects.indexOf(new Effect.PullToFloor(ANA, 4)));
    }

    @Test
    void nobodyIsTakenToAFloorThatDoesNotExistOrOutsideACrawl() {
        CrawlEngine engine = crawl("", ANA);
        assertEquals(List.of(), engine.handle(new Event.FloorChosen(ANA, LAST + 1)));
        assertEquals(List.of(), engine.handle(new Event.FloorChosen(ANA, 0)));
        assertEquals(List.of(), engine.handle(new Event.FloorChosen(BEN, 2)));
    }

    @Test
    void achievementsPayNoBoxBelowTheLeastOfTheirFloor() {
        CrawlEngine engine = crawl("one | kill.grunt | copper | One.\ntwo | kill.elite | copper | Two.", ANA);
        assertTrue(engine.handle(new Event.MobKilled(ANA, Rank.GRUNT)).contains(new Effect.GiveLootBox(ANA, LootTier.COPPER)));

        engine.handle(new Event.FloorChosen(ANA, LAST));

        assertTrue(engine.handle(new Event.MobKilled(ANA, Rank.ELITE))
                .contains(new Effect.GiveLootBox(ANA, FloorSpec.last().leastBox())));
    }

    @Test
    void whatAFloorAddsToTheBoxesIsFoundFromThatFloorOn() {
        CrawlEngine engine = crawl("", ANA);
        List<String> found = new ArrayList<>();
        for (int floor : new int[] {1, 2, 3}) {
            engine.handle(new Event.FloorChosen(ANA, floor));
            engine.handle(new Event.SafeRoomDoorUsed(ANA, new DoorPos(floor, 1, 64, 1, DoorFacing.NORTH)));
            engine.handle(new Event.LootBoxOpened(ANA, LootTier.COPPER));
            engine.handle(new Event.SafeRoomExited(ANA)).stream().filter(Effect.HandOutPrizes.class::isInstance)
                    .forEach(effect -> found.add(((Effect.HandOutPrizes) effect).prizes().getFirst().id()));
        }
        assertEquals(List.of("minecraft:stick", "minecraft:cake", "minecraft:cake"), found);
    }

    @Test
    void reachingAFloorCanBeAnAchievement() {
        CrawlEngine engine = crawl("deep | reach.floor.2 | silver | Deeper!", ANA);
        assertTrue(descend(engine, ANA).contains(new Effect.GiveLootBox(ANA, LootTier.SILVER)));
    }

    @Test
    void noBossPaysABoxItsFloorDoesNotKnowAndEveryTierHasItsBosses() {
        LootTables loot = LootTables.shipped();
        Set<LootTier> paid = EnumSet.noneOf(LootTier.class);
        for (FloorSpec spec : FloorSpec.ALL) {
            Matcher tier = Pattern.compile("(?m)^boss .* tier=(\\w+)").matcher(FloorFile.BOSSES.of(spec).text());
            while (tier.find()) {
                LootTier box = LootTier.valueOf(tier.group(1).toUpperCase(Locale.ROOT));
                assertEquals(box, loot.mostOn(spec.floor(), box), "a Boss of Floor " + spec.floor());
                paid.add(box);
            }
        }
        assertEquals(EnumSet.range(LootTier.GOLD, LootTier.JACKPOT), paid);
    }

    @Test
    void aFloorCannotChangeWhereATierBegins() {
        DataFile common = DataFile.read("/data/crawlmode/loot/tables.txt");
        assertThrows(DataFormatException.class,
                () -> LootTables.load(common, spec -> new DataFile("loot.txt", "jackpot from-floor " + spec.floor())));
    }

    @Test
    void theTwoBestTiersAreEarnedAndNeverTheLeastAFloorPays() {
        for (FloorSpec spec : FloorSpec.ALL) {
            assertTrue(spec.leastBox().compareTo(LootTier.RADIANT) <= 0, "Floor " + spec.floor() + " pays " + spec.leastBox());
        }
        assertEquals(LootTier.RADIANT, FloorSpec.last().leastBox());
    }
}
