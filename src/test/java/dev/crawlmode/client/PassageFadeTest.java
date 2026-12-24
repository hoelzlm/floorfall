package dev.crawlmode.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class PassageFadeTest {
    private static final int TICKS = 10;

    @Test
    void theScreenIsClearUntilAPassageBegins() {
        assertEquals(0, new PassageFade().strength(0.5F));
    }

    @Test
    void lightGrowsUntilTheStepIsTakenAndThenLifts() {
        PassageFade fade = new PassageFade();
        fade.begin(0xFFD890, TICKS);
        double before = 0;
        for (int tick = 0; tick < TICKS; tick++) {
            assertTrue(fade.strength(0) >= before);
            before = fade.strength(0);
            fade.tick();
        }
        assertEquals(1, fade.strength(0));
        for (int tick = 0; tick < 40; tick++) {
            fade.tick();
        }
        assertEquals(0, fade.strength(0));
    }

    @Test
    void whoArrivesOutOfAStairwellStartsInTheLight() {
        PassageFade fade = new PassageFade();
        fade.begin(0xFFFFFF, 0);

        assertEquals(1, fade.strength(0));
    }

    @Test
    void theLightStaysForAsLongAsTheWorldIsStillLoading() {
        PassageFade fade = new PassageFade();
        fade.waitForTheWorld();
        assertFalse(fade.isUnderWay());
        fade.begin(0xFFD890, TICKS);
        for (int tick = 0; tick < 100; tick++) {
            fade.waitForTheWorld();
            fade.tick();
        }
        assertTrue(fade.isUnderWay());
        assertEquals(1, fade.strength(0));
    }
}
