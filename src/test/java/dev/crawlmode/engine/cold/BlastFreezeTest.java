package dev.crawlmode.engine.cold;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.crawlmode.engine.floorgen.CellPos;
import dev.crawlmode.engine.floorgen.FloorTemplate;
import java.util.List;
import org.junit.jupiter.api.Test;

class BlastFreezeTest {
    @Test
    void aRoomIsFrozenOnceEveryMinuteOrSo() {
        for (int x = -9; x < 9; x++) {
            CellPos cell = new CellPos(x, 3 - x);
            int last = -1;
            for (int time = 0; time < 5000; time++) {
                if (BlastFreeze.ticksUntilNext(cell, time) == 0) {
                    assertTrue(last < 0 || time - last >= 1300 && time - last < 1700, cell + " after " + (time - last));
                    last = time;
                }
            }
            assertTrue(last > 0);
        }
    }

    @Test
    void theCountRunsDownTickByTick() {
        CellPos cell = new CellPos(2, -5);
        for (int time = 0; time < 4000; time++) {
            int left = BlastFreeze.ticksUntilNext(cell, time);
            if (left > 0) {
                assertEquals(left - 1, BlastFreeze.ticksUntilNext(cell, time + 1));
            }
        }
    }

    @Test
    void aHeaterWarmsWhoStandsBesideItAndNobodyOnTheShelves() {
        CellPos cell = new CellPos(-1, 2);
        List<FloorTemplate.Marker> heaters = List.of(new FloorTemplate.Marker(4, 1, 4));

        assertTrue(BlastFreeze.isWarm(cell, heaters, -16 + 6.5, 1, 32 + 4.5));
        assertFalse(BlastFreeze.isWarm(cell, heaters, -16 + 7.5, 1, 32 + 4.5));
        assertFalse(BlastFreeze.isWarm(cell, heaters, -16 + 4.5, 5, 32 + 4.5));
    }

    @Test
    void theColdTakesAShareOfFullHealth() {
        assertEquals(4, BlastFreeze.harm(20, 20), 1e-9);
    }

    @Test
    void theColdLeavesTheLastPointOfHealth() {
        assertEquals(1.5, BlastFreeze.harm(20, 2.5), 1e-9);
    }

    @Test
    void theColdNeverHeals() {
        assertEquals(0, BlastFreeze.harm(20, 0.5), 1e-9);
    }
}
