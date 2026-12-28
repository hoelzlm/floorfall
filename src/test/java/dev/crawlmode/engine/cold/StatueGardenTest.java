package dev.crawlmode.engine.cold;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.crawlmode.engine.boss.Lair;
import dev.crawlmode.engine.boss.Lane;
import dev.crawlmode.engine.floorgen.StandingRoom;
import java.util.List;
import org.junit.jupiter.api.Test;

class StatueGardenTest {
    private static final Lair LAIR = new Lair(0, 0, 16, 16);
    private static final StatueGarden GARDEN = new StatueGarden(LAIR,
            List.of(new StandingRoom.Spot(4, 4), new StandingRoom.Spot(11, 6), new StandingRoom.Spot(5, 11), new StandingRoom.Spot(12, 12)),
            48, 108);
    private static final double HALF_WIDTH = 0.9;
    private static final double BODY = 0.2;

    @Test
    void theStatuesStandUpOneByOneAndShatterInTheSameOrder() {
        for (int statue = 1; statue < 4; statue++) {
            assertTrue(GARDEN.risesAt(statue) > GARDEN.risesAt(statue - 1));
            assertTrue(GARDEN.shattersAt(statue) > GARDEN.shattersAt(statue - 1));
        }
    }

    @Test
    void everyShatterIsAtLeastASecondAfterTheOneBefore() {
        assertTrue(GARDEN.every() >= 20, "only " + GARDEN.every());
        assertTrue(GARDEN.shattersAt(3) < 108);
    }

    @Test
    void theShardsFlyInFourStraightLinesToTheWalls() {
        assertTrue(GARDEN.hits(0, HALF_WIDTH, 14.5, 4.5, BODY));
        assertTrue(GARDEN.hits(0, HALF_WIDTH, 1.5, 4.5, BODY));
        assertTrue(GARDEN.hits(0, HALF_WIDTH, 4.5, 14.5, BODY));
        assertTrue(GARDEN.hits(0, HALF_WIDTH, 4.5, 1.5, BODY));
    }

    @Test
    void whoStandsDiagonalFromAStatueIsMissed() {
        for (int statue = 0; statue < 4; statue++) {
            for (Lane.Point refuge : GARDEN.refuges(statue)) {
                assertFalse(GARDEN.hits(statue, HALF_WIDTH, refuge.x(), refuge.z(), BODY), statue + " " + refuge);
            }
        }
        assertEquals(4, GARDEN.refuges(0).size());
    }

    @Test
    void aRefugeNeverLiesInAWall() {
        StatueGarden cornered = new StatueGarden(LAIR, List.of(new StandingRoom.Spot(1, 1)), 48, 108);
        assertEquals(List.of(new Lane.Point(3.5, 3.5)), cornered.refuges(0));
    }
}
