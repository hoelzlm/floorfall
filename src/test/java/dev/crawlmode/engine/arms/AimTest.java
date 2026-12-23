package dev.crawlmode.engine.arms;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.OptionalInt;
import org.junit.jupiter.api.Test;

class AimTest {
    private static final Point ORIGIN = new Point(0, 0, 0);

    @Test
    void aChainJumpsToTheNearestFreshTargetWithinReachUntilItsLimit() {
        List<Point> targets = List.of(new Point(20, 0, 0), new Point(9, 0, 0), new Point(5, 0, 0), new Point(13, 0, 0));

        assertEquals(List.of(2, 1, 3), Aim.chain(targets, 2, 5, 3));
        assertEquals(List.of(2, 1, 3), Aim.chain(targets, 2, 5, 10));
    }

    @Test
    void aConeCoversWhatIsAheadWithinReach() {
        Point ahead = new Point(0, 0, 1);

        assertTrue(Aim.inCone(ORIGIN, ahead, new Point(1, 0, 5), 7));
        assertFalse(Aim.inCone(ORIGIN, ahead, new Point(0, 0, 8), 7));
        assertFalse(Aim.inCone(ORIGIN, ahead, new Point(0, 0, -2), 7));
        assertFalse(Aim.inCone(ORIGIN, ahead, new Point(5, 0, 1), 7));
    }

    @Test
    void theSightedTargetIsTheOneClosestToTheCrosshairInsideANarrowCone() {
        Point ahead = new Point(0, 0, 1);

        assertEquals(OptionalInt.of(1), Aim.sighted(ORIGIN, ahead, List.of(new Point(1, 0, 8), new Point(0.5, 0, 12)), 16));
        assertEquals(OptionalInt.empty(), Aim.sighted(ORIGIN, ahead, List.of(new Point(4, 0, 8), new Point(0, 0, 17)), 16));
    }

    @Test
    void aTargetOnTopOfTheCrawlerIsInTheCone() {
        assertTrue(Aim.inCone(ORIGIN, new Point(0, 0, 1), ORIGIN, 7));
    }

    @Test
    void grudgesPileUpToTheirLimitAndDecideTheBlow() {
        WeaponAbility.Vent vent = new WeaponAbility.Vent(3, 4, 8);

        assertEquals(1, vent.afterHit(0));
        assertEquals(8, vent.afterHit(8));
        assertEquals(15, vent.blow(5), 1e-9);
        assertEquals(0, vent.blow(0), 1e-9);
    }

    @Test
    void reapingHealsPerMonsterUpToItsLimit() {
        WeaponAbility.Reap reap = new WeaponAbility.Reap(7, 4, 1.5, 5);

        assertEquals(3, reap.healed(2), 1e-9);
        assertEquals(7.5, reap.healed(9), 1e-9);
    }

    @Test
    void aPotionRestoresItsShareWithoutOverfilling() {
        Draught half = new Draught("red", Draught.Restores.HEALTH, 50);

        assertEquals(10, half.amount(4, 20), 1e-9);
        assertEquals(5, half.amount(15, 20), 1e-9);
        assertEquals(0, half.amount(20, 20), 1e-9);
    }
}
