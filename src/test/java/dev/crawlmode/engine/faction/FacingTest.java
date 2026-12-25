package dev.crawlmode.engine.faction;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.crawlmode.engine.space.Vector;
import org.junit.jupiter.api.Test;

class FacingTest {
    @Test
    void aShellShieldsTheFrontAndLeavesSidesAndBackOpen() {
        assertTrue(Facing.shields(0, 0, 3));
        assertTrue(Facing.shields(0, 2, 2));
        assertTrue(Facing.shields(-90, 3, 0));
        assertFalse(Facing.shields(0, 3, 0));
        assertFalse(Facing.shields(0, 0, -3));
    }

    @Test
    void whoLooksPastTheSingerDoesNotMeetItsGaze() {
        Vector ahead = new Vector(0, 0, 1);

        assertTrue(Facing.looksAt(ahead, new Vector(1, 0.5, 6)));
        assertFalse(Facing.looksAt(ahead, new Vector(6, 0, 1)));
        assertFalse(Facing.looksAt(ahead, new Vector(0, 0, -4)));
    }
}
