package dev.crawlmode.engine.homing;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import dev.crawlmode.engine.space.Vector;
import java.util.List;
import org.junit.jupiter.api.Test;

class HomingTest {
    private static final Homing HOMING = new Homing(5, 45, 24);
    private static final Vector HERE = new Vector(0, 0, 0);
    private static final Vector EAST = new Vector(2, 0, 0);

    private static void assertHeading(double x, double y, double z, Vector actual) {
        assertEquals(x, actual.x(), 1e-6, "x");
        assertEquals(y, actual.y(), 1e-6, "y");
        assertEquals(z, actual.z(), 1e-6, "z");
    }

    @Test
    void aShotWithNoTargetKeepsItsCourse() {
        assertEquals(EAST, HOMING.steer(HERE, EAST, List.of()));
    }

    @Test
    void aTargetWithinTheTurnIsAimedAtWithoutLosingSpeed() {
        assertHeading(1.6, 0, 1.2, new Homing(20, 45, 24).steer(HERE, EAST, List.of(new Vector(8, 0, 6))));
    }

    @Test
    void theTurnIsLimitedByTheBlocksFlown() {
        double tenDegrees = Math.toRadians(10);
        assertHeading(2 * Math.cos(tenDegrees), 0, 2 * Math.sin(tenDegrees),
                HOMING.steer(HERE, EAST, List.of(new Vector(8, 0, 6))));
    }

    @Test
    void theTargetNearestTheLineOfFlightWinsOverACloserOne() {
        assertHeading(2 * 0.995037190, 2 * 0.0995037190, 0, new Homing(90, 45, 24).steer(HERE, EAST,
                List.of(new Vector(3, 0, 2), new Vector(20, 2, 0))));
    }

    @Test
    void aTargetFarOffTheLineOfFlightIsIgnored() {
        assertEquals(EAST, HOMING.steer(HERE, EAST, List.of(new Vector(3, 0, 4))));
    }

    @Test
    void aTargetBehindIsIgnored() {
        assertEquals(EAST, HOMING.steer(HERE, EAST, List.of(new Vector(-5, 0, 0))));
    }

    @Test
    void aTargetOutOfReachIsIgnored() {
        assertEquals(EAST, HOMING.steer(HERE, EAST, List.of(new Vector(25, 0, 1))));
    }

    @Test
    void aShotThatStandsStillIsNotMoved() {
        assertEquals(HERE, HOMING.steer(HERE, HERE, List.of(new Vector(5, 0, 0))));
    }

    @Test
    void strengthsThatCannotSteerAreRefused() {
        assertThrows(IllegalArgumentException.class, () -> new Homing(0, 45, 24));
        assertThrows(IllegalArgumentException.class, () -> new Homing(5, 180, 24));
        assertThrows(IllegalArgumentException.class, () -> new Homing(5, 45, 0));
    }
}
