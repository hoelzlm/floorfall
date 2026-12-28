package dev.crawlmode.engine.cold;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.crawlmode.engine.boss.Lair;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class TiltTest {
    private static final Lair LAIR = new Lair(0, 0, 16, 16);
    private static final double WALKS = 0.216;

    private static Tilt tilt(Tilt.Edge edge) {
        return new Tilt(LAIR, edge, 3, 0.12, 110);
    }

    @Test
    void onlyTheEdgeTowardsWhichTheFloorTiltsIsOnTheBrink() {
        Tilt east = tilt(Tilt.Edge.EAST);
        assertTrue(east.isOnTheBrink(14.5, 8));
        assertTrue(east.isOnTheBrink(12.5, 2));
        assertFalse(east.isOnTheBrink(11.5, 8));
        assertFalse(east.isOnTheBrink(1.5, 8));
        assertTrue(tilt(Tilt.Edge.NORTH).isOnTheBrink(8, 1.5));
        assertFalse(tilt(Tilt.Edge.NORTH).isOnTheBrink(8, 14.5));
    }

    @Test
    void theRedLaneCoversTheBrinkAndNothingElse() {
        for (Tilt.Edge edge : Tilt.Edge.values()) {
            Tilt tilt = tilt(edge);
            for (double x = 1.25; x < 15; x += 0.5) {
                for (double z = 1.25; z < 15; z += 0.5) {
                    assertTrue(tilt.isOnTheBrink(x, z) == tilt.brink().covers(x, z, 0), edge + " " + x + " " + z);
                }
            }
        }
    }

    @Test
    void whoStandsStillSlidesToTheBrinkFromAnywhere() {
        Tilt tilt = tilt(Tilt.Edge.EAST);
        assertTrue(tilt.speed() * (tilt.active() - Tilt.GRACE - Tilt.BITES_EVERY) > tilt.width() - tilt.depth() - 4);
    }

    @Test
    void whoWalksAgainstTheTiltStillGetsAway() {
        assertTrue(tilt(Tilt.Edge.EAST).speed() < WALKS);
    }

    @Test
    void theSlideIsAsFastOnIceAsOnConcrete() {
        for (double friction : new double[] {0.6, 0.98, 0.989}) {
            double pull = Tilt.pull(0.12, friction);
            double speed = 0;
            for (int tick = 0; tick < 400; tick++) {
                speed = speed * friction * 0.91 + pull;
            }
            assertTrue(Math.abs(speed - 0.12) < 0.001, friction + " " + speed);
        }
    }

    @Test
    void theEdgeBitesOnlyAfterAMomentAndThenOnceASecond() {
        Tilt tilt = tilt(Tilt.Edge.EAST);
        assertFalse(IntStream.range(0, Tilt.GRACE).anyMatch(tilt::bites));
        assertTrue(tilt.bites(Tilt.GRACE) && tilt.bites(Tilt.GRACE + 20));
        assertFalse(tilt.bites(Tilt.GRACE + 1));
    }
}
