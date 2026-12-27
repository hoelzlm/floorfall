package dev.crawlmode.engine.arcade;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.crawlmode.engine.boss.Lair;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class EightArmsTest {
    private static final Lair LAIR = new Lair(0, 0, 16, 16);
    private static final EightArms ARMS = new EightArms(LAIR, 8, 8, 0, 36, 66, 0.9);
    private static final double BODY = 0.2;

    private static boolean caught(int wave, double degrees, double away) {
        double angle = Math.toRadians(degrees);
        return ARMS.catches(wave, 8 + Math.cos(angle) * away, 8 + Math.sin(angle) * away, BODY);
    }

    @Test
    void fourArmsStrikeAndThenTheFourBetweenThem() {
        assertEquals(4, ARMS.wave(0).size());
        assertEquals(36, ARMS.strikesAt(0));
        assertTrue(ARMS.strikesAt(1) - ARMS.strikesAt(0) >= 20);
        IntStream.range(0, 4).forEach(arm -> {
            assertTrue(caught(0, arm * 90, 5) && caught(1, arm * 90 + 45, 5));
        });
    }

    @Test
    void whoStandsOnAnArmOfTheOtherFourIsSpared() {
        IntStream.range(0, 4).forEach(arm -> {
            assertFalse(caught(0, arm * 90 + 45, 4));
            assertFalse(caught(1, arm * 90, 4));
        });
    }

    @Test
    void everyArmEndsAtTheWallsOfTheLair() {
        EightArms askew = new EightArms(LAIR, 3, 12, 20, 36, 66, 0.9);
        askew.wave(0).forEach(arm -> assertTrue(LAIR.contains(arm.x() + arm.towardsX() * (arm.length() - 0.01),
                arm.z() + arm.towardsZ() * (arm.length() - 0.01))));
    }
}
