package dev.crawlmode.engine.finale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;

class ChampionRulesTest {
    private static final double A_WALK = 0.2158;
    private static final double NEAR = 4.5;

    @Test
    void aRivalReadsTheBlowTheyKnowUntilTheyMeetAnother() {
        Studied rival = new Studied(Studied.Style.BLADE);
        assertEquals(0.2, rival.admits(Studied.Style.BLADE));
        assertEquals(1, rival.admits(Studied.Style.SPELL));
        rival.learn(Studied.Style.SPELL);
        assertEquals(1, rival.admits(Studied.Style.BLADE));
        assertEquals(0.2, rival.admits(Studied.Style.SPELL));
    }

    @Test
    void aMedleyNeverPlaysTheSameHitTwiceInARow() {
        Random random = new Random(9);
        for (int i = 0; i < 200; i++) {
            List<Medley.Hit> hits = Medley.compose(5, random::nextInt);
            assertEquals(5, hits.size());
            for (int j = 1; j < hits.size(); j++) {
                assertFalse(hits.get(j) == hits.get(j - 1));
            }
        }
    }

    @Test
    void everyHitHasAPlaceOrAMomentThatIsSafe() {
        assertTrue(Medley.Hit.NEAR.strikes(2, NEAR, true));
        assertFalse(Medley.Hit.NEAR.strikes(6, NEAR, true));
        assertTrue(Medley.Hit.WIDE.strikes(6, NEAR, false));
        assertFalse(Medley.Hit.WIDE.strikes(2, NEAR, true));
        assertTrue(Medley.Hit.JUMP.strikes(2, NEAR, true));
        assertFalse(Medley.Hit.JUMP.strikes(2, NEAR, false));
        assertTrue(NEAR / A_WALK < Medley.BEAT, "one beat is enough to walk out from beside the Boss");
    }
}
