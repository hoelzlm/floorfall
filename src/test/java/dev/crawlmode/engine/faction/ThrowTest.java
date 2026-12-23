package dev.crawlmode.engine.faction;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ThrowTest {
    private static double heightWhenReaching(Throw thrown, double distance) {
        double travelled = 0;
        double height = 0;
        double up = thrown.up();
        while (travelled < distance - 1.0e-6) {
            up -= Throw.GRAVITY;
            height += up;
            travelled += thrown.forward();
        }
        return height;
    }

    @Test
    void aThrowComesDownOnItsTarget() {
        assertEquals(0, heightWhenReaching(Throw.arc(10, 0, 0.5), 10), 0.1);
        assertEquals(-1.2, heightWhenReaching(Throw.arc(6, -1.2, 0.5), 6), 0.1);
    }

    @Test
    void aThrowAtCloseRangeStillGoesUpFirst() {
        assertTrue(Throw.arc(1, 0, 0.8).up() > 0.1);
    }
}
