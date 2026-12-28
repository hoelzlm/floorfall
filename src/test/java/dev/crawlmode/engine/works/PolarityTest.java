package dev.crawlmode.engine.works;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.crawlmode.engine.boss.Lair;
import org.junit.jupiter.api.Test;

class PolarityTest {
    private static final Lair LAIR = new Lair(0, 0, 16, 16);
    private static final Polarity SPLIT = new Polarity(LAIR, false, true);

    @Test
    void theLairIsSplitInTwoColours() {
        assertNotEquals(SPLIT.at(3, 8), SPLIT.at(13, 8));
    }

    @Test
    void whoStandsInTheHalfOfTheirOwnColourIsHurled() {
        assertTrue(SPLIT.hurls(Polarity.Pole.RED, 3, 8));
    }

    @Test
    void whoStandsInTheOtherHalfIsSpared() {
        assertFalse(SPLIT.hurls(Polarity.Pole.RED, 13, 8));
    }

    @Test
    void eachHalfIsPaintedWhereItsColourIs() {
        for (boolean alongX : new boolean[] {true, false}) {
            for (boolean redIsLow : new boolean[] {true, false}) {
                Polarity split = new Polarity(LAIR, alongX, redIsLow);
                for (Polarity.Pole pole : Polarity.Pole.values()) {
                    var half = split.half(pole);
                    double x = half.x() + half.towardsX() * half.length() / 2;
                    double z = half.z() + half.towardsZ() * half.length() / 2;
                    assertEquals(pole, split.at(x, z));
                }
            }
        }
    }
}
