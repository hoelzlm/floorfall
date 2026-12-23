package dev.crawlmode.engine.faction;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class LeapTest {
    private static final double CLOSE = 1e-9;

    @Test
    void aLeapEndsWhereItWasAimed() {
        Leap leap = new Leap(6, 1, 12);
        double forward = 0;
        double up = 0;
        for (int tick = 0; tick < 12; tick++) {
            forward += leap.forward();
            up += leap.up(tick);
        }
        assertEquals(6, forward, CLOSE);
        assertEquals(1, up, CLOSE);
    }

    @Test
    void aLeapPeaksInTheMiddleAndStaysUnderARoomsCeiling() {
        Leap leap = new Leap(6, 0, 12);
        double up = 0;
        double peak = 0;
        for (int tick = 0; tick < 12; tick++) {
            up += leap.up(tick);
            peak = Math.max(peak, up);
        }
        assertEquals(Leap.PEAK, peak, CLOSE);
        assertTrue(Leap.PEAK + 2.3 < 4, "a jumping creature hits the ceiling");
    }
}
