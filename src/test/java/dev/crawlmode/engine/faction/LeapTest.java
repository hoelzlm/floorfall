package dev.crawlmode.engine.faction;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class LeapTest {
    @Test
    void aLeapLandsOnItsMark() {
        Leap leap = Leap.to(6, 1, 0.6, 20);
        double height = 0;
        for (int tick = 0; tick < leap.ticks(); tick++) {
            height += leap.riseAt(tick);
        }

        assertEquals(6, leap.forward() * leap.ticks(), 0.001);
        assertEquals(1, height, 0.001);
    }

    @Test
    void aLeapStaysTooLowToClearAWall() {
        for (double distance = 3; distance <= 10; distance++) {
            Leap leap = Leap.to(distance, 0, 0.6, 20);
            double height = 0;
            double top = 0;
            for (int tick = 0; tick < leap.ticks(); tick++) {
                height += leap.riseAt(tick);
                top = Math.max(top, height);
            }
            assertTrue(top > 0.3 && top < 2, distance + " blocks leaps " + top + " high");
        }
    }

    @Test
    void aFarLeapIsOverWhenItsTimeIsUp() {
        assertEquals(14, Leap.to(30, 0, 0.6, 14).ticks());
    }
}
