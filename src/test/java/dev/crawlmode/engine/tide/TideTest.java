package dev.crawlmode.engine.tide;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class TideTest {
    @Test
    void theWaterRisesAndFallsOnceInACycleAndRestsInBetween() {
        assertEquals(0, Tide.height(0));
        assertEquals(Tide.HIGHEST, IntStream.range(0, Tide.CYCLE).map(Tide::height).max().orElseThrow());
        assertEquals(Tide.height(17), Tide.height(17 + 3L * Tide.CYCLE));
        List<Integer> changes = IntStream.rangeClosed(1, Tide.CYCLE).map(tick -> Tide.height(tick) - Tide.height(tick - 1)).filter(step -> step != 0)
                .boxed().toList();
        assertTrue(changes.stream().allMatch(step -> Math.abs(step) == 1), "it never jumps");
        assertEquals(2 * Tide.HIGHEST, changes.size());
    }

    @Test
    void everyTurnIsAnnouncedAtLeastTwoSecondsBeforeTheWaterMoves() {
        int announcements = 0;
        for (int tick = 0; tick < Tide.CYCLE; tick++) {
            if (Tide.announced(tick).isPresent()) {
                announcements++;
                int still = Tide.height(tick);
                for (int later = tick; later < tick + 40; later++) {
                    assertEquals(still, Tide.height(later), "moves at once");
                }
                assertEquals(Tide.announced(tick).orElseThrow() == Tide.Turn.RISING ? 0 : Tide.HIGHEST, still);
            }
        }
        assertEquals(2, announcements);
    }

    @Test
    void aLayerFillsBeforeTheOneAboveIt() {
        assertEquals(0, Tide.filling(0, 0));
        assertEquals(5, Tide.filling(5, 0));
        assertEquals(0, Tide.filling(5, 1));
        assertEquals(8, Tide.filling(11, 0));
        assertEquals(3, Tide.filling(11, 1));
    }
}
