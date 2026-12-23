package dev.crawlmode.engine.magic;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class SpellEffectsTest {
    private static final SpellStrength STRENGTH = new SpellStrength(10, 16, 5, 4, 3, 0.25);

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
        assertEquals(1, SpellEffects.frostLevel(new SpellStrength(10, 16, 5, 4, 3, 0), true));
    }

    @Test
    void theCurtainBurnsTwiceASecond() {
        long burns = IntStream.rangeClosed(1, 40).filter(SpellEffects::curtainBurns).count();

        assertEquals(4, burns);
    }
}
