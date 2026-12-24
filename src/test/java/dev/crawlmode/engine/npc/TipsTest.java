package dev.crawlmode.engine.npc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.crawlmode.engine.content.DataFile;
import dev.crawlmode.engine.content.DataFormatException;
import dev.crawlmode.engine.floorgen.FloorSpec;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class TipsTest {
    private static final UUID ANA = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final UUID BEN = UUID.fromString("00000000-0000-0000-0000-000000000002");
    private static final int MINUTE = 20 * 60;
    private static final Situation QUIET = situation(1, 0, Belongings.NONE, Situation.Companion.NONE);

    private static Tips load(String text) {
        return load(text, Map.of());
    }

    private static Tips load(String text, Map<Integer, String> perFloor) {
        return Tips.load(new DataFile("tips.txt", text), spec -> new DataFile("floor.txt", perFloor.getOrDefault(spec.floor(), "")));
    }

    private static Situation situation(int floor, int points, Belongings belongings, Situation.Companion companion) {
        return new Situation(floor, 90 * MINUTE, 80 * MINUTE, points, belongings, companion);
    }

    private static Situation untilWindow(long ticks) {
        return new Situation(1, ticks + 10 * MINUTE, ticks, 0, Belongings.NONE, Situation.Companion.NONE);
    }

    @Test
    void theFirstTipThatFitsTheSituationIsTold() {
        Tips tips = load("stat-points | Spend your {points} points.\nloot-box | Open it.\nalways | Hello.");
        assertEquals("Spend your 3 points.", tips.next(ANA, situation(1, 3, new Belongings(0, 1, 0), Situation.Companion.NONE)));
        assertEquals("Open it.", tips.next(BEN, situation(1, 0, new Belongings(0, 1, 0), Situation.Companion.NONE)));
    }

    @Test
    void askingAgainGivesTheNextTipAndStartsOverAtTheEnd() {
        Tips tips = load("floors\nalways | Two.", Map.of(1, "always | One.", 2, "always | Not here."));
        assertEquals("One.", tips.next(ANA, QUIET));
        assertEquals("Two.", tips.next(ANA, QUIET));
        assertEquals("One.", tips.next(ANA, QUIET));
        assertEquals("One.", tips.next(BEN, QUIET));
    }

    @Test
    void theGreetingComesOnlyOnce() {
        Tips tips = load("first-talk | Welcome.\nalways | Hm?");
        assertEquals("Welcome.", tips.next(ANA, QUIET));
        assertEquals("Hm?", tips.next(ANA, QUIET));
        assertEquals("Hm?", tips.next(ANA, QUIET));
    }

    @Test
    void everyConditionOfATipMustHold() {
        Tips tips = load("floors\nalways | No.", Map.of(3, "window-closed coins | Go shopping with {coins}."));
        assertEquals("No.", tips.next(ANA, situation(3, 0, Belongings.NONE, Situation.Companion.NONE)));
        assertEquals("Go shopping with 5.", tips.next(BEN, situation(3, 0, new Belongings(5, 0, 0), Situation.Companion.NONE)));
    }

    @Test
    void theDescentWindowIsAnnouncedBeforeAndWhileItIsOpen() {
        Tips tips = load("window-soon | {minutes-until-window} to go.\nwindow-open | Run, {minutes-left} left.\nalways | Rest.");
        assertEquals("Rest.", tips.next(ANA, untilWindow(16 * MINUTE)));
        assertEquals("15 minutes to go.", tips.next(ANA, untilWindow(14 * MINUTE + 1)));
        assertEquals("Run, 10 minutes left.", tips.next(BEN, untilWindow(0)));
    }

    @Test
    void oneMinuteIsNotOneMinutes() {
        Tips tips = load("window-soon | {minutes-until-window} to go.\nwindow-open | {minutes-left} left.\nalways | Rest.");
        assertEquals("1 minute to go.", tips.next(ANA, untilWindow(MINUTE)));
        assertEquals("1 minute left.", tips.next(BEN, new Situation(1, MINUTE, 0, 0, Belongings.NONE, Situation.Companion.NONE)));
    }

    @Test
    void aMistakeNamesItsLine() {
        for (String bad : new String[] {"hungry | Eat.", "always | {mood}", "always", "always |  "}) {
            DataFormatException e = assertThrows(DataFormatException.class, () -> load("always | Hi.\n" + bad));
            assertTrue(e.getMessage().startsWith("tips.txt line 2: "), e.getMessage());
        }
        assertThrows(DataFormatException.class, () -> load("coins | Rich."));
        assertThrows(DataFormatException.class, () -> load("floors\ncoins | Rich.", Map.of(1, "always | Only here.")));
    }

    @Test
    void theShippedTipsAnswerInEverySituation() {
        Tips tips = Tips.shipped();
        for (FloorSpec spec : FloorSpec.ALL) {
            for (Situation.Companion companion : Situation.Companion.values()) {
                for (int talk = 0; talk < 20; talk++) {
                    String text = tips.next(ANA, situation(spec.floor(), talk % 3, new Belongings(talk, talk % 2, talk % 4), companion));
                    assertFalse(text.isBlank() || text.contains("{") || text.contains("minutes minutes"), text);
                }
            }
        }
    }
}
