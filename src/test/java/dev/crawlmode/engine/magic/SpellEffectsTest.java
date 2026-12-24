package dev.crawlmode.engine.magic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class SpellEffectsTest {
    private static final SpellStrength STRENGTH = new SpellStrength(10, 16, 5, 4, 3, 6, 0.25);

    @Test
    void lightningFadesWithEveryJump() {
        assertEquals(10, SpellEffects.lightning(STRENGTH, 0), 1e-9);
        assertEquals(8.5, SpellEffects.lightning(STRENGTH, 1), 1e-9);
        assertEquals(7.225, SpellEffects.lightning(STRENGTH, 2), 1e-9);
    }

    @Test
    void mendingGivesOthersHalf() {
        assertEquals(10, SpellEffects.mending(STRENGTH, true), 1e-9);
        assertEquals(5, SpellEffects.mending(STRENGTH, false), 1e-9);
    }

    @Test
    void frostSlowsABossLess() {
        assertEquals(4, SpellEffects.frostLevel(STRENGTH, false));
        assertEquals(1, SpellEffects.frostLevel(STRENGTH, true));
        assertEquals(1, SpellEffects.frostLevel(new SpellStrength(10, 16, 5, 4, 3, 6, 0), true));
    }

    @Test
    void applauseGrowsWithTheAudienceUpToALimit() {
        assertEquals(1, SpellEffects.applause(0), 1e-9);
        assertEquals(1, SpellEffects.applause(1000), 1e-9);
        assertEquals(1.6, SpellEffects.applause(10_000), 1e-9);
        assertEquals(2.2, SpellEffects.applause(100_000), 1e-9);
        assertEquals(4, SpellEffects.applause(Long.MAX_VALUE), 1e-9);
    }

    @Test
    void aMarkAddsHarmUpToALimitAndHalfAsMuchOnABoss() {
        assertEquals(1.4, SpellEffects.markedHarm(withPower(40), false), 1e-9);
        assertEquals(1.2, SpellEffects.markedHarm(withPower(40), true), 1e-9);
        assertEquals(1.75, SpellEffects.markedHarm(withPower(200), false), 1e-9);
    }

    @Test
    void aGroupNeverSharesMoreThanMostOfTheHarm() {
        assertEquals(4, SpellEffects.sharedHarm(withPower(40), 10), 1e-9);
        assertEquals(7.5, SpellEffects.sharedHarm(withPower(200), 10), 1e-9);
    }

    @Test
    void theRubberBandGivesBackAShareOfWhatWasLostAndNeverMore() {
        assertEquals(4, SpellEffects.givenBack(withPower(40), 20, 10), 1e-9);
        assertEquals(10, SpellEffects.givenBack(withPower(200), 20, 10), 1e-9);
        assertEquals(0, SpellEffects.givenBack(withPower(40), 10, 20), 1e-9);
    }

    @Test
    void nobodyPaysASpellWithTheirLastHealth() {
        assertTrue(SpellEffects.canPay(STRENGTH, 6.5));
        assertFalse(SpellEffects.canPay(STRENGTH, 6));
    }

    private static SpellStrength withPower(double power) {
        return new SpellStrength(power, 16, 5, 4, 3, 6, 0.25);
    }

    @Test
    void theCurtainBurnsTwiceASecond() {
        long burns = IntStream.rangeClosed(1, 40).filter(SpellEffects::curtainBurns).count();

        assertEquals(4, burns);
    }
}
