package dev.crawlmode.engine.arms;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class BlastRuleTest {
    private static final Explosive STICK = new Explosive("stick", 20, 4, 0.5, new Payload.Blast(2));

    @Test
    void aMonsterAtTheCentreTakesFullPowerAndHalfAtTheEdge() {
        assertEquals(20, STICK.damageTo(Casualty.MONSTER, 0, 1), 1e-9);
        assertEquals(15, STICK.damageTo(Casualty.MONSTER, 2, 1), 1e-9);
        assertEquals(10, STICK.damageTo(Casualty.MONSTER, 4, 1), 1e-9);
    }

    @Test
    void nothingIsHurtBeyondTheRadius() {
        assertEquals(0, STICK.damageTo(Casualty.MONSTER, 4.01, 1), 1e-9);
    }

    @Test
    void theThrowerTakesTheirShare() {
        assertEquals(10, STICK.damageTo(Casualty.THROWER, 0, 1), 1e-9);
    }

    @Test
    void otherCrawlersAndBystandersAreNeverHurt() {
        assertEquals(0, STICK.damageTo(Casualty.CRAWLER, 0, 1), 1e-9);
        assertEquals(0, STICK.damageTo(Casualty.BYSTANDER, 0, 1), 1e-9);
    }

    @Test
    void coverReducesTheDamage() {
        assertEquals(5, STICK.damageTo(Casualty.MONSTER, 0, 0.25), 1e-9);
    }
}
