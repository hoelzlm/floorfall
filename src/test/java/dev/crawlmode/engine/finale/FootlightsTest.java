package dev.crawlmode.engine.finale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.crawlmode.engine.finale.Footlights.Light;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class FootlightsTest {
    private static long burning(int row) {
        return IntStream.range(0, Footlights.CYCLE).filter(tick -> Footlights.at(tick, row) == Light.BURNING).count();
    }

    @Test
    void theTwoRowsBurnByTurnsAndNeverTogether() {
        for (int tick = 0; tick < Footlights.CYCLE; tick++) {
            assertFalse(Footlights.at(tick, 0) == Light.BURNING && Footlights.at(tick, 1) == Light.BURNING, "both burn at " + tick);
        }
        assertEquals(burning(0), burning(1));
        assertTrue(burning(0) > 0 && burning(0) <= Footlights.CYCLE / 3);
    }

    @Test
    void everyFlameGlowsForASecondBeforeItRises() {
        for (int row = 0; row < 2; row++) {
            for (int tick = Footlights.CYCLE; tick < 3 * Footlights.CYCLE; tick++) {
                if (Footlights.at(tick, row) == Light.BURNING && Footlights.at(tick - 1, row) != Light.BURNING) {
                    for (int before = 1; before <= 20; before++) {
                        assertEquals(Light.GLOWING, Footlights.at(tick - before, row));
                    }
                }
            }
        }
    }

    @Test
    void aFlameTakesAShareOfTheHealthAndNeverTheLastHeart() {
        assertEquals(10, Footlights.burn(100, 100));
        assertEquals(4, Footlights.burn(40, 20));
        assertEquals(1, Footlights.burn(100, 3));
        assertEquals(0, Footlights.burn(100, 2));
        assertEquals(0, Footlights.burn(100, 0.5));
    }
}
