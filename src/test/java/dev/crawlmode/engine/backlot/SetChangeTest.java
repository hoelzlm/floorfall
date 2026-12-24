package dev.crawlmode.engine.backlot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.crawlmode.engine.floorgen.CellPos;
import dev.crawlmode.engine.floorgen.FloorTemplate;
import dev.crawlmode.engine.floorgen.FloorTemplateFormatException;
import java.util.List;
import java.util.Set;
import java.util.stream.LongStream;
import org.junit.jupiter.api.Test;

class SetChangeTest {
    private static final String EDGE = "################\n";
    private static final String BARE = "#..............#\n";
    private static final String FLAT = "#...B..........#\n";
    private static final String SHIP = "#.........C....#\n";

    private static String layer(String range, String row) {
        return "layer " + range + "\n" + EDGE + BARE.repeat(6) + row + BARE.repeat(7) + EDGE;
    }

    private static FloorTemplate room(String role, String second) {
        return FloorTemplate.parse("name stage\nrole " + role + "\nheight 5\npalette # minecraft:stone\npalette B minecraft:oak_planks\n"
                + "palette C minecraft:iron_block\nlayer 0\n" + EDGE.repeat(16) + layer("1-2", FLAT) + layer("3-4", BARE) + second);
    }

    private static final FloorTemplate STAGE = room("room", "scene\n" + layer("1-2", SHIP));

    private static void play(SetChange change) {
        change.toClear().forEach(change::cleared);
        change.toSet().forEach(change::set);
    }

    @Test
    void aRoomKeepsItsWallsAndChangesWhatStandsInIt() {
        FloorTemplate other = STAGE.otherScene().orElseThrow();

        assertEquals("minecraft:oak_planks", STAGE.blockAt(4, 1, 7, Set.of()).orElseThrow().blockId());
        assertTrue(other.blockAt(4, 1, 7, Set.of()).isEmpty());
        assertEquals("minecraft:iron_block", other.blockAt(10, 2, 7, Set.of()).orElseThrow().blockId());
        assertEquals(4, STAGE.changing().size());
        assertFalse(STAGE.changes(0, 1, 7));
    }

    @Test
    void onlyRoomsChangeAndNeitherTheirGroundNorTheirWalls() {
        assertThrows(FloorTemplateFormatException.class, () -> room("corridor", "scene\n" + layer("1-2", SHIP)));
        assertThrows(FloorTemplateFormatException.class, () -> room("room", "scene\n" + layer("1-2", "...............#\n")));
        assertThrows(FloorTemplateFormatException.class, () -> room("room", "scene\n" + layer("0", SHIP)));
    }

    @Test
    void nothingMovesBeforeTheNoticeIsOver() {
        SetChange change = new SetChange(STAGE, false);

        for (int i = 0; i < SetChange.NOTICE; i++) {
            change.tick();
        }

        assertEquals(0, change.ticksOfNoticeLeft());
        assertTrue(change.toClear().isEmpty() && change.toSet().isEmpty() && !change.isOver());
    }

    @Test
    void theOldSetIsGoneBeforeTheNewOneComesDown() {
        SetChange change = new SetChange(STAGE, false);
        boolean clearedAll = false;
        for (int i = 0; i < SetChange.NOTICE + 60 && !change.isOver(); i++) {
            change.tick();
            assertTrue(change.toSet().isEmpty() || change.toClear().isEmpty());
            clearedAll |= change.toClear().stream().anyMatch(at -> at.y() == 2);
            assertTrue(change.toSet().isEmpty() || clearedAll);
            play(change);
        }
        assertTrue(change.isOver());
    }

    @Test
    void aBlockInWhoseWaySomebodyStandsIsStillToBeSet() {
        SetChange change = new SetChange(STAGE, false);

        for (int i = 0; i < SetChange.NOTICE + 60; i++) {
            change.tick();
        }

        assertFalse(change.isOver());
        assertEquals(2, change.toSet().size());
        play(change);
        assertTrue(change.isOver());
    }

    @Test
    void theMarksShowWhereTheNewSetWillStand() {
        assertEquals(List.of(new FloorTemplate.Marker(10, 1, 7)), new SetChange(STAGE, false).footprint());
        assertEquals(List.of(new FloorTemplate.Marker(4, 1, 7)), new SetChange(STAGE, true).footprint());
    }

    @Test
    void everyStageIsCalledAboutEveryMinuteAndAHalf() {
        CellPos cell = new CellPos(-7, 1);
        List<Long> calls = LongStream.range(0, 24_000).filter(now -> CallSheet.isCalledAt(cell, now)).boxed().toList();

        assertTrue(calls.size() >= 11 && calls.size() <= 16, calls.toString());
        assertTrue(calls.get(1) - calls.get(0) >= 1500);
    }
}
