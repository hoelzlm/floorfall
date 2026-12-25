package dev.crawlmode.engine.finale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.crawlmode.engine.space.Vector;
import org.junit.jupiter.api.Test;

class CourtRulesTest {
    private static final double A_WALK = 0.2158;

    @Test
    void aCourtierGuardsLungesAndLosesTheirBalance() {
        Riposte riposte = new Riposte(80);
        int guards = 0;
        while (riposte.stance() == Riposte.Stance.GUARD) {
            assertEquals(1, riposte.admits());
            riposte.tick();
            guards++;
        }
        assertEquals(80 - Riposte.LUNGE - Riposte.OPEN, guards);
        assertTrue(riposte.startsToLunge());
        for (int i = 0; i < Riposte.LUNGE; i++) {
            assertEquals(Riposte.Stance.LUNGE, riposte.stance());
            riposte.tick();
        }
        assertTrue(riposte.thrusts());
        assertEquals(1.5, riposte.admits());
    }

    @Test
    void aParriedBladeBringsTheLungeAtOnceAndOnlyOnce() {
        Riposte riposte = new Riposte(80);
        riposte.tick();
        assertTrue(riposte.parry());
        assertTrue(riposte.startsToLunge());
        assertFalse(riposte.parry());
    }

    @Test
    void theDanceFloorMovesSlowerThanAWalkAndRestsBeforeItCounts() {
        Waltz waltz = new Waltz(1, 0, 3.2, true);
        assertEquals(0, waltz.floor(0).distanceTo(new Vector(3.2, 0, 0)), 1e-9);
        for (int tick = 0; tick < 4 * Waltz.BAR; tick++) {
            assertTrue(waltz.floor(tick).distanceTo(waltz.floor(tick + 1)) < A_WALK, "tick " + tick);
        }
        for (int bar = 1; bar < 4; bar++) {
            int last = bar * Waltz.BAR - 1;
            assertTrue(Waltz.isLastOfTheBar(last));
            assertEquals(0, waltz.floor(last).distanceTo(waltz.floor(last - Waltz.BEAT / 2)), 1e-9);
        }
    }

    @Test
    void onlyWhoIsNearAndOffTheDanceFloorIsOutOfStep() {
        assertTrue(Waltz.isOutOfStep(3, 2, 6, 1.7));
        assertFalse(Waltz.isOutOfStep(3, 1, 6, 1.7));
        assertFalse(Waltz.isOutOfStep(7, 5, 6, 1.7));
    }

    @Test
    void everyFigureLeavesASafeTileBesideEachBurningOne() {
        for (int beat = 0; beat < 8; beat++) {
            Quadrille.Figure figure = Quadrille.figure(beat);
            for (int x = 0; x < 5; x++) {
                for (int z = 0; z < 5; z++) {
                    if (figure.burns(x, z)) {
                        assertTrue(!figure.burns(x + 1, z) || !figure.burns(x, z + 1), figure + " at " + x + "," + z);
                    }
                }
            }
        }
        assertTrue(Quadrille.TILE / A_WALK < Quadrille.BEAT, "a tile can be crossed in a beat");
    }

    @Test
    void neighbouringFiguresNeverBurnTheSameFloor() {
        for (int beat = 0; beat < Quadrille.Figure.values().length; beat++) {
            assertFalse(Quadrille.figure(beat) == Quadrille.figure(beat + 1));
        }
        assertEquals(0, Quadrille.tile(1, 1));
        assertEquals(1, Quadrille.tile(4, 1));
        assertEquals(-1, Quadrille.tile(0.5, 1));
    }
}
