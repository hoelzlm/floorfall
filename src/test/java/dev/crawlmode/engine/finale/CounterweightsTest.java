package dev.crawlmode.engine.finale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.crawlmode.engine.boss.Lair;
import dev.crawlmode.engine.boss.Lane;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class CounterweightsTest {
    private static final int SWING = 32;
    private static final Counterweights BAGS = new Counterweights(new Lair(0, 0, 16, 16), 5, SWING, 1.25, true, 0);

    @Test
    void aBagSwingsToTheFarWallAndBack() {
        assertEquals(1, BAGS.along(0, 0), 1e-9);
        assertEquals(15, BAGS.along(0, SWING), 1e-9);
        assertEquals(1, BAGS.along(0, 2 * SWING), 1e-9);
    }

    @Test
    void noTwoBagsSwingInStep() {
        assertEquals(5, IntStream.range(0, 5).mapToDouble(lane -> BAGS.along(lane, 3)).distinct().count());
    }

    @Test
    void theBagHitsWhereItIsAndNotAtTheFarEndOfItsLane() {
        double z = BAGS.bagZ(0, 0);

        assertTrue(BAGS.hits(0, 0, 1.5, z));
        assertFalse(BAGS.hits(0, 0, 14, z));
    }

    @Test
    void noSpotOfTheFloorIsNeverHit() {
        for (double z = 1.3; z < 14.8; z += 0.1) {
            double at = z;
            assertTrue(IntStream.range(0, 2 * SWING).anyMatch(tick -> IntStream.range(0, 5)
                    .anyMatch(lane -> BAGS.hits(lane, tick, BAGS.along(lane, tick), at))), "z " + z);
        }
    }

    @Test
    void noSpotIsHitByTwoBagsAtOnce() {
        for (int tick = 0; tick < 2 * SWING; tick++) {
            for (int across = 20; across <= 300; across++) {
                for (int along = 20; along <= 300; along++) {
                    int now = tick;
                    double x = along * 0.05;
                    double z = across * 0.05;

                    assertTrue(IntStream.range(0, 5).filter(lane -> BAGS.hits(lane, now, x, z)).count() <= 1,
                            "tick " + tick + " at " + x + " " + z);
                }
            }
        }
    }

    @Test
    void theMiddleOfTheStretchBehindABagStaysSafeForAWhile() {
        for (int tick = 0; tick < 2 * SWING; tick++) {
            int now = tick;
            int lane = IntStream.range(0, 5).boxed()
                    .max((a, b) -> Double.compare(BAGS.behind(a, now).length(), BAGS.behind(b, now).length())).orElseThrow();
            Lane wake = BAGS.behind(lane, now);
            double x = wake.x() + wake.towardsX() * wake.length() / 2;

            assertFalse(IntStream.range(0, 5).anyMatch(other -> BAGS.hits(other, now, x, wake.z())), "tick " + tick);
        }
    }

    @Test
    void theStretchAheadAndTheStretchBehindMakeUpTheLane() {
        assertEquals(14, BAGS.ahead(2, 17).length() + BAGS.behind(2, 17).length(), 1e-9);
    }
}
