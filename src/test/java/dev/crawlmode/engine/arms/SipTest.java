package dev.crawlmode.engine.arms;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class SipTest {
    @Test
    void aRestoringPotionNeverFillsAboveTheTop() {
        assertEquals(10, Sip.restored(50, 4, 20), 1e-9);
        assertEquals(5, Sip.restored(50, 15, 20), 1e-9);
        assertEquals(2, Sip.restored(50, 18, 20), 1e-9);
        assertEquals(0, Sip.restored(50, 20, 20), 1e-9);
    }

    @Test
    void courageGrowsWithTheCrowdButOnlySoFar() {
        Sip.Courage courage = new Sip.Courage(20, 8, 40, 6);

        assertEquals(1, courage.times(0), 1e-9);
        assertEquals(1.16, courage.times(2), 1e-9);
        assertEquals(1.4, courage.times(50), 1e-9);
    }

    @Test
    void aStatueStillTakesSomeOfEveryBlow() {
        assertEquals(2, new Sip.Statue(6, 80).taken(10), 1e-9);
    }
}
