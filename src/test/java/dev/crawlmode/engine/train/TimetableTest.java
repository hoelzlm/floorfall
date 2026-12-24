package dev.crawlmode.engine.train;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.crawlmode.engine.floorgen.CellPos;
import dev.crawlmode.engine.floorgen.Side;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class TimetableTest {
    private static final double WALKING = 0.2;
    private static final int NOTICE = 100;
    private static final TrainLine LINE = line(0);

    private static TrainLine line(int z) {
        return new TrainLine(Side.EAST, 0, z * 16 + 8, 64, 2, List.of(new CellPos(0, z)));
    }

    private static List<Long> calls(TrainLine line, long until) {
        List<Long> calls = new ArrayList<>();
        for (long now = 0; now < until; now++) {
            if (Timetable.isCalledAt(line, now)) {
                calls.add(now);
            }
        }
        return calls;
    }

    @Test
    void aLineHasATrainAboutOnceAMinuteForEver() {
        List<Long> calls = calls(LINE, 20 * 60 * 30);

        assertTrue(calls.size() >= 20 && calls.size() <= 40, calls.size() + " trains in half an hour");
        for (int i = 1; i < calls.size(); i++) {
            assertTrue(calls.get(i) - calls.get(i - 1) > new TrainRun(LINE, true).lastTick() + 200, "a quiet time between two trains");
        }
    }

    @Test
    void neighbouringLinesKeepDifferentTimes() {
        assertNotEquals(calls(line(0), 3000), calls(line(1), 3000));
    }

    @Test
    void aTrainIsAnnouncedLongEnoughToWalkOffTheTrackTwice() {
        double widest = 2 * LINE.halfWidth() + 1;

        assertTrue(NOTICE * WALKING >= 2 * widest);
        TrainRun run = new TrainRun(LINE, true);
        for (int tick = 0; tick < NOTICE; tick++) {
            assertTrue(run.isAnnounced(tick));
            assertFalse(run.strikes(tick, 1, 8, 0.3), "struck at " + tick);
        }
    }

    @Test
    void aTrainStrikesEveryPlaceOnTheTrackOnItsWayAndNoneBeside() {
        TrainRun run = new TrainRun(LINE, true);
        int first = firstStrike(run, 5);
        int later = firstStrike(run, 60);

        assertTrue(first >= NOTICE && later > first);
        for (int tick = 0; tick <= run.lastTick(); tick++) {
            assertFalse(run.strikes(tick, 30, 11, 0.3));
        }
        assertFalse(run.strikes(run.lastTick() + 1, 30, 8, 0.3));
    }

    @Test
    void aTrainTheOtherWayStrikesTheFarEndFirst() {
        TrainRun back = new TrainRun(LINE, false);

        assertTrue(firstStrike(back, 60) < firstStrike(back, 5));
    }

    @Test
    void nobodyDiesOfATrainFromFullHealth() {
        assertTrue(TrainRun.CRAWLER_SHARE < 0.6 && TrainRun.MONSTER_SHARE > TrainRun.CRAWLER_SHARE && TrainRun.MONSTER_SHARE < 1);
    }

    @Test
    void whoIsHitIsThrownToTheNearerSide() {
        assertEquals(1, LINE.aside(10, 8.4).z(), 1e-9);
        assertEquals(-1, LINE.aside(10, 7).z(), 1e-9);
    }

    private static int firstStrike(TrainRun run, double x) {
        for (int tick = 0; tick <= run.lastTick(); tick++) {
            if (run.strikes(tick, x, 8, 0.3)) {
                return tick;
            }
        }
        throw new AssertionError("nobody struck at " + x);
    }
}
