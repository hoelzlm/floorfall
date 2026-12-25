package dev.crawlmode.engine.unboxing;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.crawlmode.engine.CrawlConfig;
import dev.crawlmode.engine.CrawlEngine;
import dev.crawlmode.engine.DoorFacing;
import dev.crawlmode.engine.DoorPos;
import dev.crawlmode.engine.Effect;
import dev.crawlmode.engine.EliminationConfig;
import dev.crawlmode.engine.Event;
import dev.crawlmode.engine.HostLineSource;
import dev.crawlmode.engine.LootItem;
import dev.crawlmode.engine.LootTables;
import dev.crawlmode.engine.LootTier;
import dev.crawlmode.engine.content.DataFile;
import java.io.StringReader;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class UnboxingInTheCrawlTest {
    private static final UUID ANA = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final DoorPos DOOR = new DoorPos(1, 0, 64, 0, DoorFacing.NORTH);
    private static final LootTables TABLES =
            LootTables.load(new StringReader(DataFile.read("/data/crawlmode/loot/tables.txt").text()));
    private static final List<LootItem> PRIZES = TABLES.open(LootTier.GOLD, 1, bound -> 0);
    private static final int LONG_AFTER = 400;

    private long now;

    private CrawlEngine inTheSafeRoom(EliminationConfig.Mode mode) {
        CrawlEngine engine = new CrawlEngine(() -> now, new CrawlConfig(72_000), HostLineSource.SILENT, TABLES, bound -> 0,
                new EliminationConfig(mode, true));
        engine.handle(new Event.CrawlerJoined(ANA));
        engine.handle(new Event.ApocalypseCommanded());
        engine.handle(new Event.SafeRoomDoorUsed(ANA, DOOR));
        return engine;
    }

    private static CrawlEngine opening(CrawlEngine engine) {
        engine.handle(new Event.LootBoxOpened(ANA, LootTier.GOLD));
        return engine;
    }

    private List<Effect> pass(CrawlEngine engine, int ticks) {
        List<Effect> effects = new ArrayList<>();
        for (int i = 0; i < ticks; i++) {
            now++;
            effects.addAll(engine.tick());
        }
        return effects;
    }

    private static List<LootItem> prizes(List<Effect> effects) {
        return effects.stream().flatMap(effect -> switch (effect) {
            case Effect.RevealPrize reveal -> Stream.of(reveal.prize());
            case Effect.HandOutPrizes rest -> rest.prizes().stream();
            default -> Stream.<LootItem>empty();
        }).toList();
    }

    private void endsEarly(EliminationConfig.Mode mode, Event end) {
        CrawlEngine engine = opening(inTheSafeRoom(mode));
        List<Effect> effects = pass(engine, Unboxings.TICKS_TO_FIRST_PRIZE);
        assertEquals(1, prizes(effects).size());

        List<Effect> atTheEnd = engine.handle(end);
        assertEquals(PRIZES.subList(1, PRIZES.size()), prizes(atTheEnd));

        effects.addAll(atTheEnd);
        effects.addAll(pass(engine, LONG_AFTER));
        assertEquals(PRIZES, prizes(effects));
    }

    @Test
    void thePrizesComeOneAfterTheOtherAndTheLastOneIsMarked() {
        CrawlEngine engine = opening(inTheSafeRoom(EliminationConfig.Mode.PERMANENT));
        assertEquals(List.of(), prizes(pass(engine, Unboxings.TICKS_TO_FIRST_PRIZE - 1)));
        for (int i = 0; i < PRIZES.size(); i++) {
            Effect.RevealPrize expected = new Effect.RevealPrize(ANA, PRIZES.get(i), i == PRIZES.size() - 1);
            assertTrue(pass(engine, 1).contains(expected), "prize " + i);
            assertEquals(List.of(), prizes(pass(engine, Unboxings.TICKS_BETWEEN_PRIZES - 1)));
        }
        assertEquals(List.of(), prizes(pass(engine, LONG_AFTER)));
    }

    @Test
    void leavingTheSafeRoomHandsOutTheRestAtOnce() {
        endsEarly(EliminationConfig.Mode.PERMANENT, new Event.SafeRoomExited(ANA));
    }

    @Test
    void loggingOutHandsOutTheRestAtOnce() {
        endsEarly(EliminationConfig.Mode.PERMANENT, new Event.CrawlerLeft(ANA));
    }

    @Test
    void anEliminationHandsOutTheRestAtOnce() {
        endsEarly(EliminationConfig.Mode.PERMANENT, new Event.CrawlerDied(ANA));
    }

    @Test
    void aDeathWithRespawnHandsOutTheRestAtOnce() {
        endsEarly(EliminationConfig.Mode.RESPAWN, new Event.CrawlerDied(ANA));
    }

    @Test
    void theRestComesAfterTheWayOutSoThatNothingFallsInTheRoomLeftBehind() {
        List<Effect> effects = opening(inTheSafeRoom(EliminationConfig.Mode.PERMANENT)).handle(new Event.SafeRoomExited(ANA));
        assertTrue(effects.indexOf(new Effect.ExitSafeRoom(ANA, DOOR)) < effects.indexOf(new Effect.HandOutPrizes(ANA, PRIZES)));
    }

    @Test
    void aClickWithTheButtonStillHeldNeitherHurriesNorOpensAnotherBox() {
        CrawlEngine engine = opening(inTheSafeRoom(EliminationConfig.Mode.PERMANENT));
        pass(engine, Unboxings.TICKS_BEFORE_HURRY - 1);
        assertEquals(List.of(), engine.handle(new Event.LootBoxOpened(ANA, LootTier.GOLD)));
    }

    @Test
    void aSecondClickHandsOutTheRestAndOpensNoOtherBox() {
        CrawlEngine engine = opening(inTheSafeRoom(EliminationConfig.Mode.PERMANENT));
        pass(engine, Unboxings.TICKS_BEFORE_HURRY);
        assertEquals(List.of(new Effect.HandOutPrizes(ANA, PRIZES)), engine.handle(new Event.LootBoxOpened(ANA, LootTier.GOLD)));
        assertEquals(List.of(), prizes(pass(engine, LONG_AFTER)));
        assertFalse(engine.handle(new Event.LootBoxOpened(ANA, LootTier.GOLD)).isEmpty());
    }
}
