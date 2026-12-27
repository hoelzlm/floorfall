package dev.crawlmode.engine.garden;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.crawlmode.engine.boss.Lair;
import dev.crawlmode.engine.boss.Lane;
import java.util.List;
import java.util.function.BiPredicate;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class DeadEndTest {
    private static final Lair LAIR = new Lair(0, 0, 16, 16);
    private static final double RADIUS = 3.2;
    private static final BiPredicate<Double, Double> OPEN = (x, z) -> true;

    private static DeadEnd alone(double x, double z, int turn) {
        return DeadEnd.around(LAIR, List.of(new DeadEnd.Spot(x, z)), RADIUS, turn, OPEN).getFirst();
    }

    private static boolean walksOut(DeadEnd ring) {
        Lane path = ring.path();
        return IntStream.range(0, 100).mapToDouble(step -> path.length() * step / 100)
                .noneMatch(along -> ring.pricks(ring.x() + path.towardsX() * along, ring.z() + path.towardsZ() * along));
    }

    @Test
    void theGapLetsItsVictimOutWithoutAScratch() {
        for (int turn = 0; turn < 16; turn++) {
            assertTrue(walksOut(alone(8, 8, turn)), "turn " + turn);
        }
    }

    @Test
    void whoeverStaysInsideIsCrushed() {
        DeadEnd ring = alone(8, 8, 0);

        assertTrue(ring.crushes(8, 8));
        assertFalse(ring.crushes(ring.exit().x(), ring.exit().z()));
    }

    @Test
    void theThornsPrickEverywhereButInTheGap() {
        DeadEnd ring = new DeadEnd(8, 8, RADIUS, 0);

        assertTrue(ring.pricks(8, 8 - RADIUS));
        assertTrue(ring.pricks(8 + RADIUS, 8));
        assertFalse(ring.pricks(8, 8 + RADIUS));
    }

    @Test
    void theGapNeverOpensIntoAWall() {
        for (int turn = 0; turn < 16; turn++) {
            DeadEnd ring = alone(2, 2, turn);
            assertTrue(LAIR.holds(ring.exit().x(), ring.exit().z(), 0.3), "turn " + turn);
        }
    }

    @Test
    void theGapNeverOpensOntoSomethingInTheWay() {
        DeadEnd ring = DeadEnd.around(LAIR, List.of(new DeadEnd.Spot(8, 8)), RADIUS, 0, (x, z) -> x < 9).getFirst();

        assertTrue(ring.exit().x() < 9);
    }

    @Test
    void twoCrawlersApartGetARingEachAndNeitherGapRunsIntoTheOther() {
        for (int turn = 0; turn < 16; turn++) {
            List<DeadEnd> rings = DeadEnd.around(LAIR, List.of(new DeadEnd.Spot(5, 8), new DeadEnd.Spot(10, 8)), RADIUS, turn, OPEN);

            assertEquals(2, rings.size());
            DeadEnd first = rings.getFirst();
            DeadEnd second = rings.getLast();
            assertFalse(second.crushes(first.exit().x(), first.exit().z()) || second.pricks(first.exit().x(), first.exit().z()), "turn " + turn);
            assertFalse(first.crushes(second.exit().x(), second.exit().z()) || first.pricks(second.exit().x(), second.exit().z()), "turn " + turn);
        }
    }

    @Test
    void twoCrawlersSideBySideShareOneRing() {
        assertEquals(1, DeadEnd.around(LAIR, List.of(new DeadEnd.Spot(8, 8), new DeadEnd.Spot(9, 9)), RADIUS, 0, OPEN).size());
    }
}
