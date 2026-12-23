package dev.crawlmode.engine.faction;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class RippleTest {
    private static final Ripple RIPPLE = new Ripple(9, 36);

    @Test
    void theRingRunsFromTheCasterToItsRadius() {
        assertEquals(0, RIPPLE.radiusAt(0));
        assertEquals(4.5, RIPPLE.radiusAt(18));
        assertEquals(9, RIPPLE.radiusAt(36));
    }

    @Test
    void theRingHitsOnlyWhereItIsAtTheMoment() {
        assertTrue(RIPPLE.hits(18, 4.5, 0));
        assertFalse(RIPPLE.hits(18, 2.5, 0));
        assertFalse(RIPPLE.hits(18, 6.5, 0));
    }

    @Test
    void aCrawlerWhoJumpsAsItComesIsMissed() {
        assertFalse(RIPPLE.hits(18, 4.5, 0.8));
    }

    @Test
    void theRingDoesNotSkipAnyoneBetweenTwoTicks() {
        for (double distance = 0.5; distance < 9; distance += 0.1) {
            int hits = 0;
            for (int tick = 0; tick <= 36; tick++) {
                hits += RIPPLE.hits(tick, distance, 0) ? 1 : 0;
            }
            assertTrue(hits > 0 && hits <= 5, distance + " was hit in " + hits + " ticks");
        }
    }
}
