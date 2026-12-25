package dev.crawlmode.engine.finale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.crawlmode.engine.space.Vector;
import java.util.Random;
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
    void theMusicStopsAndLeavesMoreThanASecondToSitDown() {
        for (int seed = 0; seed < 50; seed++) {
            MusicalChairs game = MusicalChairs.play(3, new Random(seed)::nextInt);
            int stopped = 0;
            int sat = 0;
            for (int tick = 0; tick < MusicalChairs.longest(3); tick++) {
                switch (game.at(tick)) {
                    case STOP -> stopped = tick;
                    case SIT -> {
                        assertEquals(MusicalChairs.GRACE - 1, tick - stopped);
                        assertEquals(sat++, game.round(tick));
                    }
                    default -> { }
                }
            }
            assertEquals(3, sat);
            assertEquals(MusicalChairs.Call.OVER, game.at(MusicalChairs.longest(3)));
        }
    }

    @Test
    void everyRoundTakesAChairAwayButNeverTheLastOneOfACrawler() {
        MusicalChairs game = MusicalChairs.play(3, bound -> 0);
        assertEquals(5, game.chairs(0, 2));
        assertEquals(4, game.chairs(1, 2));
        assertEquals(3, game.chairs(2, 2));
        assertTrue(game.isLast(2));
        assertFalse(game.isLast(1));
        assertTrue(MusicalChairs.reels(true, 90) > MusicalChairs.reels(false, 90));
    }

    @Test
    void theChairsTurnSlowerThanAWalk() {
        double away = MusicalChairs.turn(0, 4, 1) - MusicalChairs.turn(0, 4, 0);
        assertTrue(away * 4.6 < A_WALK);
        assertEquals(Math.PI / 2, MusicalChairs.turn(1, 4, 7) - MusicalChairs.turn(0, 4, 7), 1e-9);
    }
}
