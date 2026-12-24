package dev.crawlmode.engine.boss;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class ArcadeSignaturesTest {
    private static final Sweep SWEEP = new Sweep(0, 8, 0.5, 80);

    @Test
    void theChainComesRoundOnceAndHitsWhoeverStandsInItsWay() {
        assertTrue(SWEEP.hits(0, 0, 5, 0));
        assertFalse(SWEEP.hits(0, 5, 0, 0));
        assertEquals(1, IntStream.range(0, 80).filter(tick -> SWEEP.hits(tick, 5, 0, 0)).boxed()
                .filter(tick -> !SWEEP.hits(tick - 1, 5, 0, 0)).count());
        assertTrue(IntStream.range(0, 80).noneMatch(tick -> SWEEP.hits(tick, 9, 0, 0)), "out of reach");
    }

    @Test
    void theChainPassesUnderAJumpAndOverADive() {
        assertFalse(SWEEP.hits(0, 0, 5, 0.6));
        assertFalse(SWEEP.hits(0, 0, 5, -0.9));
        assertTrue(SWEEP.hits(0, 0, 5, -0.4), "ankle-deep water is no cover");
    }

    @Test
    void theChainMissesNobodyBetweenTwoTicks() {
        for (int degrees = 0; degrees < 360; degrees++) {
            double turn = Math.toRadians(degrees);
            assertTrue(IntStream.range(0, 80).anyMatch(tick -> SWEEP.hits(tick, 7.5 * Math.sin(turn), 7.5 * Math.cos(turn), 0)), degrees + " degrees");
        }
    }

    @Test
    void aSlideReboundsFromEveryWallAndEndsWhenItsReboundsAreUsedUp() {
        Carom carom = Carom.slide((x, z) -> x > 1 && x < 9 && z > 1 && z < 9, new Lane(5, 5, 1, 0, 40, 1), 2);

        assertEquals(3, carom.lanes().size());
        assertEquals(9, carom.at(4).x(), 0.3);
        assertEquals(5, carom.at(8).x(), 0.6);
        assertEquals(1, carom.lanes().get(1).towardsX() * -1, 1.0e-9);
        for (double way = 0; way < carom.length(); way += 0.1) {
            double x = carom.at(way).x();
            assertTrue(x > 0.7 && x < 9.3, "through a wall at " + x);
        }
    }

    @Test
    void aSlantedSlideKeepsItsWayAlongTheWall() {
        Carom carom = Carom.slide((x, z) -> x > 1 && x < 9 && z > 1 && z < 19, new Lane(5, 3, 0.6, 0.8, 12, 1), 5);

        assertEquals(12, carom.length(), 0.3);
        assertTrue(carom.lanes().stream().allMatch(lane -> lane.towardsZ() > 0));
        assertTrue(carom.lanes().size() >= 2);
    }

    @Test
    void aWaveCrossesTheLairAndSparesItsGaps() {
        Lair lair = new Lair(0, 0, 16, 16);
        Breaker breaker = Breaker.over(lair, true, true, List.of(2), 40);

        double gap = breaker.gapCentre(2);
        assertTrue(IntStream.range(0, 40).noneMatch(tick -> IntStream.range(1, 15).anyMatch(x -> breaker.hits(tick, x, gap))));
        for (double x = 1; x <= 15; x += 0.5) {
            double at = x;
            assertTrue(IntStream.range(0, 40).anyMatch(tick -> breaker.hits(tick, at, 1.5)), "dry at " + x);
        }
        assertFalse(breaker.hits(0, 14, 1.5));
        assertTrue(breaker.dangers().stream().allMatch(lane -> !lane.covers(8, gap, 0)));
        assertEquals(Breaker.STRIPS - 1, breaker.dangers().size());
    }
}
