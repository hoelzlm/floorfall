package dev.crawlmode.engine.works;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class PressTest {
    private static final Press PRESS = new Press(40, 46, 1.8);
    private static final double WALKS = 0.215;

    @Test
    void theFirstSlamComesWithTwoSecondsOfWarning() {
        assertEquals(40, PRESS.fallsAt(0));
    }

    @Test
    void theSlamsComeQuickerEachTime() {
        assertTrue(PRESS.fallsAt(2) - PRESS.fallsAt(1) < PRESS.fallsAt(1) - PRESS.fallsAt(0));
        assertTrue(PRESS.fallsAt(1) - PRESS.fallsAt(0) < PRESS.fallsAt(0));
    }

    @Test
    void theLastSlamFallsWhileTheAttackLasts() {
        assertTrue(PRESS.fallsAt(Press.SLAMS - 1) < PRESS.windup() + PRESS.active());
    }

    @Test
    void whoStandsStillIsUnderEverySlam() {
        assertTrue(PRESS.crushes(3, 3, 3, 3, 0.2));
    }

    @Test
    void whoWalksOnIsNeverUnderASlam() {
        List<Double> walked = IntStream.range(0, 100).mapToObj(tick -> tick * WALKS).toList();
        for (int slam = 0; slam < Press.SLAMS; slam++) {
            double pressed = PRESS.followed(walked, PRESS.locksAt(slam));
            assertFalse(PRESS.crushes(pressed, 0, PRESS.fallsAt(slam) * WALKS, 0, 0.2), "slam " + slam);
        }
    }

    @Test
    void thePressFollowsBehindItsVictim() {
        assertEquals(12, PRESS.followed(IntStream.range(0, 40).boxed().toList(), 20));
    }
}
