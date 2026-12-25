package dev.crawlmode.engine.finale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.crawlmode.engine.space.Vector;
import org.junit.jupiter.api.Test;

class FireRulesTest {
    @Test
    void aFollowSpotFlaresOnlyOnWhoeverStaysInIt() {
        HotLight light = new HotLight();
        for (int i = 1; i < HotLight.FLARES_AT; i++) {
            assertFalse(light.shine(true));
        }
        assertTrue(light.shine(true));
        assertEquals(0, light.heat());
        for (int i = 0; i < 200; i++) {
            assertFalse(light.shine(i % 3 == 0), "a Crawler who keeps crossing it is safe");
        }
    }

    @Test
    void theLightCreepsAfterItsTargetAndStopsOnIt() {
        Vector light = HotLight.follow(new Vector(0, 0, 0), new Vector(4, 0, 0), 0.15);
        assertEquals(0.15, light.x(), 1e-9);
        assertEquals(new Vector(4, 0, 0), HotLight.follow(new Vector(3.9, 0, 0), new Vector(4, 0, 0), 0.15));
    }

    @Test
    void theCandleKeepsItsFuseWhoeverHoldsIt() {
        HotPotato<String> candle = new HotPotato<>("crawler", 80);
        for (int i = 0; i < 40; i++) {
            assertFalse(candle.burnsDown());
        }
        assertFalse(candle.pass("somebody", "monster"));
        assertTrue(candle.pass("crawler", "monster"));
        assertFalse(candle.pass("monster", "crawler"), "nobody gets it back at once");
        assertEquals("monster", candle.holder());
        int left = 0;
        while (!candle.burnsDown()) {
            left++;
        }
        assertEquals(39, left);
        assertEquals(0, candle.left());
    }

    @Test
    void theCandleTicksFasterTowardsItsEnd() {
        HotPotato<String> candle = new HotPotato<>("crawler", 120);
        int early = 0;
        int late = 0;
        for (int i = 0; i < 119; i++) {
            candle.burnsDown();
            if (candle.ticksNow()) {
                if (i < 60) {
                    early++;
                } else {
                    late++;
                }
            }
        }
        assertTrue(late > early, early + " then " + late);
    }

    @Test
    void aSparkRunsToItsKegUnlessSomebodyStampsItOut() {
        PowderTrail trail = new PowderTrail(new Vector(0, 5, 0), new Vector(8, 5, 0));
        assertEquals(new Vector(4, 5, 0), trail.spark(0.5));
        assertEquals(trail.keg(), trail.spark(1.2));
        assertFalse(trail.stamp(new Vector(0, 5, 0), 0), "the spark leaves the Boss first");
        assertFalse(trail.stamp(new Vector(4, 5, 2), 0.5));
        assertTrue(trail.stamp(new Vector(4, 5, 1), 0.5));
        assertTrue(trail.isOut());
        assertFalse(trail.stamp(new Vector(4, 5, 1), 0.5));
    }
}
