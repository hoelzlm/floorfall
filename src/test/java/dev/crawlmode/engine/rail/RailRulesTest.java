package dev.crawlmode.engine.rail;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.Test;

class RailRulesTest {
    private static final double WALK = 0.2;
    private static final double SNEAK = 0.06;

    @Test
    void aWalkingCrawlerIsHeardAStandingOrSneakingOneIsNot() {
        Hearing hearing = new Hearing();
        assertFalse(hearing.hears(0));

        hearing.listen(10, WALK, false, false);
        assertTrue(hearing.hears(10));
        hearing.listen(11, SNEAK, true, false);
        hearing.listen(12, 0, false, false);
        assertTrue(hearing.hears(12), "the last step still echoes");
        assertFalse(hearing.hears(10 + Hearing.ECHOES + 1));
    }

    @Test
    void aBlowIsHeardEvenFromWhoSneaks() {
        Hearing hearing = new Hearing();
        hearing.listen(5, 0, true, true);
        assertTrue(hearing.hears(5));
    }

    @Test
    void aTeleportIsNoStep() {
        assertEquals(0, Hearing.step(40, 3), 1e-9);
        assertEquals(0.5, Hearing.step(0.3, 0.4), 1e-9);
    }

    @Test
    void aRedSignalCatchesWhoWalksButNotWhoIsPushedOrStands() {
        assertTrue(RedSignal.catches(WALK, 100));
        assertFalse(RedSignal.catches(0.01, 100));
        assertFalse(RedSignal.catches(WALK, 3), "thrown by a blow");
    }

    @Test
    void aDoorHeldInFrontStopsBlowsFromTheFrontOnly() {
        assertTrue(CarriageDoor.stops(0, 0, 5));
        assertTrue(CarriageDoor.stops(0, 3, 4));
        assertFalse(CarriageDoor.stops(0, 5, 0));
        assertFalse(CarriageDoor.stops(0, 0, -5));
        assertTrue(CarriageDoor.stops(-90, 5, 0), "facing east");
    }

    @Test
    void whoWalksAroundADoorKeeperIsFasterThanTheDoor() {
        double circled = Math.toDegrees(WALK / 2.5);
        assertTrue(circled > 1.2 * CarriageDoor.TURNS, circled + " degrees a tick at arm's length");
        assertEquals(CarriageDoor.TURNS, CarriageDoor.turn(0, 90), 1e-6);
        assertEquals(-CarriageDoor.TURNS, CarriageDoor.turn(170, 100) - 170, 1e-6);
        assertEquals(1, CarriageDoor.turn(359, 0) - 359, 1e-6);
    }

    @Test
    void aWireHurtsWhoStandsBetweenItsEndsOnly() {
        assertTrue(LiveWire.touches(0, 0, 10, 0, 5, 0.3));
        assertFalse(LiveWire.touches(0, 0, 10, 0, 5, 1.5));
        assertFalse(LiveWire.touches(0, 0, 10, 0, 12, 0));
        assertTrue(LiveWire.touches(3, 3, 3, 3, 3.1, 3));
    }

    @Test
    void aBurrowerShowsWhereItComesUpBeforeItDoes() {
        Burrow burrow = new Burrow(50);
        assertTrue(burrow.isUnder(0) && burrow.isUnder(48));
        assertFalse(burrow.isUnder(49));
        assertTrue(burrow.travels(0) && !burrow.travels(burrow.settlesAt()));
        assertTrue(49 - burrow.settlesAt() >= 16, "time to step aside");
        assertEquals(1, burrow.depth(0.5F), 1e-6);
        assertEquals(0, burrow.depth(1F), 1e-6);
    }

    @Test
    void anExpressWarnsASecondAheadAndLeavesALaneFree() {
        for (int seed = 0; seed < 200; seed++) {
            Express express = Express.of(4, 6, 28, 22, new Random(seed)::nextInt);
            for (int run = 0; run < 6; run++) {
                assertTrue(express.departsAt(run) - express.showsAt(run) >= 20);
                assertTrue(express.showsAt(run) >= 0);
            }
            for (int tick = 0; tick < express.departsAt(5) + Express.PASSES; tick++) {
                Set<Integer> taken = new HashSet<>(express.dangerousAt(tick));
                assertTrue(taken.size() <= 3, "no lane free at " + tick + ": " + taken);
            }
            List<Integer> lanes = express.lanes();
            for (int i = 1; i < lanes.size(); i++) {
                assertFalse(lanes.get(i).equals(lanes.get(i - 1)));
            }
        }
    }

    @Test
    void aTurntableIsWalkedWithCloseInAndJumpedFartherOut() {
        Turntable table = new Turntable(0, 1, 2.4, 0.5, 7);
        assertTrue(table.sweeps(0, 0, 4, 0));
        assertTrue(table.sweeps(0, 0, -4, 0), "the other arm");
        assertFalse(table.sweeps(0, 4, 0, 0));
        assertFalse(table.sweeps(0, 0, 9, 0), "out of reach");
        assertFalse(table.sweeps(0, 0, 4, 1), "jumped over");
        assertTrue(Math.toRadians(2.4) * 4 < WALK, "one can walk ahead of it at four blocks");
        assertTrue(table.yaw(10) == 24 && new Turntable(0, -1, 2.4, 0.5, 7).yaw(10) == -24);
    }
}
