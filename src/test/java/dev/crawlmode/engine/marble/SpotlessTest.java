package dev.crawlmode.engine.marble;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class SpotlessTest {
    private static final Spotless MOP = new Spotless(60, 30, 1.1);
    private static final double WALKS = 0.215;

    @Test
    void aPrintIsTakenEverySixTicksOfTheWindup() {
        assertEquals(MOP.prints(), IntStream.range(0, 200).filter(MOP::printsAt).count());
    }

    @Test
    void thePrintsAreScrubbedFromTheOldestToTheNewest() {
        for (int print = 1; print < MOP.prints(); print++) {
            assertTrue(MOP.scrubbedAt(print) > MOP.scrubbedAt(print - 1));
        }
        assertEquals(MOP.windup(), MOP.scrubbedAt(0));
        assertTrue(MOP.scrubbedAt(MOP.prints() - 1) < MOP.windup() + MOP.active());
    }

    @Test
    void whoStandsStillIsScrubbedWithTheFirstPrint() {
        assertTrue(MOP.catches(0, 0, 0, 0, 0.2));
    }

    @Test
    void whoWalksOnInOneLineIsNeverOnAPrintWhenItIsScrubbed() {
        for (int print = 0; print < MOP.prints(); print++) {
            double printed = print * Spotless.PRINT_EVERY * WALKS;
            assertFalse(MOP.catches(printed, 0, MOP.scrubbedAt(print) * WALKS, 0, 0.2), "print " + print);
        }
    }
}
