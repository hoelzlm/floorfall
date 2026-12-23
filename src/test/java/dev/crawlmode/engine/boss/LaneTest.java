package dev.crawlmode.engine.boss;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class LaneTest {
    private static final Lane EAST = Lane.towards(0, 0, 5, 0, 10, 1.5);

    @Test
    void aLaneCoversWhatStandsInFrontAndNothingBeside() {
        assertTrue(EAST.covers(9, 1, 0));
        assertFalse(EAST.covers(9, 2, 0));
        assertFalse(EAST.covers(-1, 0, 0));
        assertFalse(EAST.covers(11, 0, 0));
        assertTrue(EAST.covers(9, 1.7, 0.3));
    }

    @Test
    void theYawIsTheOneAMobLooksAlong() {
        assertEquals(-90, EAST.yaw(), 1.0e-9);
        assertEquals(0, Lane.towards(0, 0, 0, 3, 1, 1).yaw(), 1.0e-9);
    }

    @Test
    void aTargetOnTheSameSpotStillGivesALane() {
        assertTrue(Lane.towards(2, 2, 2, 2, 5, 1).covers(2, 4, 0));
    }
}
