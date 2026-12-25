package dev.crawlmode.engine.ending;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class QuakeTest {
    private static Show crumbling(long secondsLeft) {
        return new Show(Scene.CRUMBLING, 1, secondsLeft * 20, 1200);
    }

    @Test
    void theShakeGrowsFromStageToStage() {
        List<Double> stages = List.of(55L, 32L, 11L, 0L).stream().map(left -> Quake.shake(crumbling(left))).toList();

        assertEquals(stages.stream().sorted().toList(), stages);
        assertTrue(stages.getFirst() < 0.25 && stages.getLast() >= 1);
    }

    @Test
    void joltsComeThreeTimesAsOftenInTheLastTenSeconds() {
        assertTrue(jolts(0, 10) / 10.0 > 3 * jolts(10, 60) / 50.0);
    }

    private static long jolts(long from, long to) {
        long count = 0;
        for (long left = from * 20; left < to * 20; left++) {
            count += Quake.jolts(new Show(Scene.CRUMBLING, 1, left, 1200)) ? 1 : 0;
        }
        return count;
    }

    @Test
    void theShakeNeverLeavesItsRange() {
        for (Scene scene : Scene.values()) {
            for (long left = 0; left <= 200; left++) {
                double shake = Quake.shake(new Show(scene, 1, left, 200));
                assertTrue(shake >= 0 && shake <= 1, scene + " " + left);
            }
        }
    }

    @Test
    void theShortUpheavalHasEveryJoltOfTheLongOne() {
        for (long lasts : List.of(Endings.UPHEAVAL_TICKS, Endings.SHORT_UPHEAVAL_TICKS)) {
            long count = 0;
            for (long left = 0; left <= lasts; left++) {
                count += Quake.jolts(new Show(Scene.UPHEAVAL, 0, left, lasts)) ? 1 : 0;
            }
            assertEquals(7, count);
        }
    }

    @Test
    void aSafeRoomNeverShakes() {
        assertEquals(0, Quake.shake(new Show(Scene.FAR_RUMBLE, 1, 0, 300)));
    }
}
