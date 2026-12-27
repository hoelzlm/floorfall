package dev.crawlmode.engine.arcade;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.crawlmode.engine.boss.Lair;
import org.junit.jupiter.api.Test;

class CrosshairTest {
    private static final Lair LAIR = new Lair(0, 0, 16, 16);
    private static final Crosshair CLAW = new Crosshair(LAIR, 60, 0.35, 1);
    private static final Crosshair.Point MIDDLE = new Crosshair.Point(8, 8);
    private static final double WALKS = 0.215;
    private static final double BODY = 0.2;

    @Test
    void theLinesStandStillForMoreThanASecondBeforeTheClawComesDown() {
        assertTrue(CLAW.glides(35) && !CLAW.glides(36));
        assertTrue(CLAW.windup() - 36 >= 20);
    }

    @Test
    void theLinesGlideTowardsTheirVictimAndNoFasterThanTheirSpeed() {
        assertEquals(new Crosshair.Point(8.35, 7.65), CLAW.follow(MIDDLE, new Crosshair.Point(12, 3)));
        assertEquals(new Crosshair.Point(8.1, 8), CLAW.follow(MIDDLE, new Crosshair.Point(8.1, 8)));
    }

    @Test
    void theCrossingHurtsMoreThanOneLineAndOffBothNothingDoes() {
        assertEquals(Crosshair.Hit.CROSSING, CLAW.hits(MIDDLE, 8, 8, BODY));
        assertEquals(Crosshair.Hit.LINE, CLAW.hits(MIDDLE, 13, 8, BODY));
        assertEquals(Crosshair.Hit.LINE, CLAW.hits(MIDDLE, 8, 2, BODY));
        assertEquals(Crosshair.Hit.NONE, CLAW.hits(MIDDLE, 11, 5, BODY));
    }

    @Test
    void theSpotsBesideTheCrossingAreSafeAndAWalkAway() {
        assertEquals(4, CLAW.aside(MIDDLE).size());
        CLAW.aside(MIDDLE).forEach(spot -> {
            assertEquals(Crosshair.Hit.NONE, CLAW.hits(MIDDLE, spot.x(), spot.z(), BODY));
            assertTrue(Math.hypot(spot.x() - 8, spot.z() - 8) / WALKS < Crosshair.STANDS_STILL_FOR);
        });
    }

    @Test
    void inACornerOnlyTheSpotsInsideTheLairAreOffered() {
        assertEquals(1, CLAW.aside(new Crosshair.Point(1, 1)).size());
    }
}
