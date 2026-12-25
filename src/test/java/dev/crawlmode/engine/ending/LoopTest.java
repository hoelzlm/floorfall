package dev.crawlmode.engine.ending;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class LoopTest {
    @Test
    void aRumbleThatAChangeOfLevelCutOffIsPlayedAgain() {
        Loop loop = new Loop();

        assertTrue(loop.startsNow(0.5, false));
        assertFalse(IntStream.range(0, 100).anyMatch(tick -> loop.startsNow(0.5, true)));
        assertTrue(IntStream.range(0, 25).anyMatch(tick -> loop.startsNow(0.5, false)));
    }

    @Test
    void aSilentGameIsNotAskedEveryTick() {
        Loop loop = new Loop();

        assertEquals(5, IntStream.range(0, 100).filter(tick -> loop.startsNow(0.5, false)).count());
    }

    @Test
    void nothingStartsWithoutARumble() {
        assertFalse(new Loop().startsNow(0, false));
    }
}
