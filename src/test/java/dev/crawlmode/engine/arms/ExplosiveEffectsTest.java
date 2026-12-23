package dev.crawlmode.engine.arms;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ExplosiveEffectsTest {
    @Test
    void aGroupHugPullsOnlyShortlyBeforeItGoesOff() {
        Payload.Implode hug = new Payload.Implode(1.5);

        assertFalse(hug.pullsAt(14));
        assertTrue(hug.pullsAt(15));
        assertTrue(hug.pullsAt(30));
    }

    @Test
    void fireAndSmokeThrowNobodyBack() {
        assertTrue(new Payload.Blast(2).throwsBack());
        assertTrue(new Payload.Mine(2, 1.5, 90).throwsBack());
        assertTrue(new Payload.Implode(1.5).throwsBack());
        assertFalse(new Payload.Burn(6).throwsBack());
        assertFalse(new Payload.Smoke(8).throwsBack());
    }
}
