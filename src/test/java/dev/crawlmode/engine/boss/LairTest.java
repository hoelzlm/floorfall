package dev.crawlmode.engine.boss;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class LairTest {
    private static final Lair LAIR = new Lair(0, 0, 16, 16);

    @Test
    void aLairEndsAtItsDoorway() {
        assertTrue(LAIR.contains(0, 64, 8, 64));
        assertFalse(LAIR.contains(-0.1, 64, 8, 64));
        assertFalse(LAIR.contains(16, 64, 8, 64));
    }

    @Test
    void aLairIsOneRoomHigh() {
        assertTrue(LAIR.contains(8, 63.5, 8, 64));
        assertTrue(LAIR.contains(8, 75, 8, 64));
        assertFalse(LAIR.contains(8, 62, 8, 64));
        assertFalse(LAIR.contains(8, 77, 8, 64));
    }
}
