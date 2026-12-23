package dev.crawlmode.engine.faction;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class VeilTest {
    private final Veil veil = new Veil();

    private void pass(int ticks) {
        for (int i = 0; i < ticks; i++) {
            veil.tick();
        }
    }

    @Test
    void aSolidGhostCanBeHitAndCanHit() {
        assertFalse(veil.isFaded());
        assertTrue(veil.mayHit());
    }

    @Test
    void aFadedGhostNeitherTakesNorDealsAHit() {
        veil.fade(40);
        pass(39);

        assertTrue(veil.isFaded());
        assertFalse(veil.mayHit());
    }

    @Test
    void aGhostCanBeHitAgainForAWhileBeforeItMayHit() {
        veil.fade(40);
        pass(40);
        int open = 0;
        while (!veil.mayHit()) {
            assertFalse(veil.isFaded());
            veil.tick();
            open++;
        }

        assertEquals(15, open);
    }

    @Test
    void noAbilityIsReadyBeforeAReturningGhostMayHit() {
        assertTrue(AbilityRoutine.BREATHER > Veil.OPENING);
    }
}
