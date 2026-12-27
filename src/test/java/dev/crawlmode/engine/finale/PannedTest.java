package dev.crawlmode.engine.finale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.crawlmode.engine.boss.Lair;
import dev.crawlmode.engine.boss.Lane;
import org.junit.jupiter.api.Test;

class PannedTest {
    private static final Lair LAIR = new Lair(0, 0, 16, 16);
    private static final Panned PANNED = Panned.around(LAIR, 8, 8, 8, 0.5, 0);

    private static boolean isClear(Lane gap, double share) {
        double along = gap.length() * share;
        return !PANNED.hits(gap.x() + gap.towardsX() * along, gap.z() + gap.towardsZ() * along);
    }

    @Test
    void thePointWhereTheQuillsMeetIsHit() {
        assertTrue(PANNED.hits(PANNED.x(), PANNED.z()));
    }

    @Test
    void everyQuillStartsAtAWall() {
        PANNED.quills().forEach(quill -> assertTrue(Math.min(Math.min(quill.x(), quill.z()),
                Math.min(16 - quill.x(), 16 - quill.z())) <= 1 + 1e-9, quill.toString()));
    }

    @Test
    void everyMarkedGapIsSafeFromEndToEnd() {
        assertEquals(8, PANNED.gaps().size());
        PANNED.gaps().forEach(gap -> assertTrue(isClear(gap, 0) && isClear(gap, 0.5) && isClear(gap, 1), gap.toString()));
    }

    @Test
    void standingOnAQuillLaneIsHitFarFromThePoint() {
        assertTrue(PANNED.hits(PANNED.x() + 5, PANNED.z()));
    }

    @Test
    void aVictimAtTheWallStillLeavesRoomAroundThePoint() {
        Panned cornered = Panned.around(LAIR, 1.3, 1.3, 8, 0.5, 0);

        assertEquals(4, cornered.x(), 1e-9);
        assertFalse(cornered.gaps().isEmpty());
    }
}
