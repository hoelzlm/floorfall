package dev.crawlmode.engine.backlot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.crawlmode.engine.boss.Lair;
import dev.crawlmode.engine.boss.Lane;
import dev.crawlmode.engine.floorgen.Side;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class StageCraftTest {
    private static final Lair LAIR = new Lair(0, 0, 16, 16);
    private static final Facade.Solid OPEN = (x, up, z) -> false;

    @Test
    void aPerformerFakesItsDeathOnceAndOnlyOnce() {
        PlayDead act = new PlayDead();
        assertEquals(4, act.admit(4, 10));
        assertFalse(act.isDown());
        assertEquals(9, act.admit(50, 10));
        assertTrue(act.isDown());
        assertEquals(1, act.admit(1, 1));
        assertEquals(50, act.admit(50, 10));
    }

    @Test
    void whoeverIsNotFinishedGetsUpWithHalfItsHealthAfterThreeAndAHalfSeconds() {
        PlayDead act = new PlayDead();
        act.admit(50, 10);
        for (int tick = 1; tick < 70; tick++) {
            assertFalse(act.getsUp());
        }
        assertTrue(act.getsUp());
        assertFalse(act.isDown());
        assertFalse(act.getsUp());
        assertEquals(40, PlayDead.healthAfter(80));
    }

    @Test
    void anEncoreCallsUpOnlyWhoeverIsDown() {
        PlayDead act = new PlayDead();
        assertFalse(act.encore());
        act.admit(50, 10);
        assertTrue(act.encore());
        assertFalse(act.isDown());
    }

    @Test
    void aSwingGoesOutToItsEndAndBackAgain() {
        assertEquals(0, Swing.along(0, 40), 1e-9);
        assertEquals(1, Swing.along(20, 40), 1e-9);
        assertEquals(0, Swing.along(40, 40), 1e-9);
        assertEquals(Swing.along(10, 40), Swing.along(30, 40), 1e-9);
        assertTrue(Swing.turnsBackAt(20, 40));
        assertTrue(Swing.lift(20, 40) > Swing.lift(7, 40));
    }

    @Test
    void whoeverStepsOntoTheSquibThatJustWentOffIsClearOfTheNext() {
        double radius = 1.4;
        assertTrue(Squibs.goesOff(0, 0));
        assertFalse(Squibs.goesOff(1, 0));
        assertTrue(Squibs.goesOff(3, 24));
        assertTrue(Squibs.distance(1, radius) - Squibs.distance(0, radius) > radius + 0.3);
        assertTrue(Squibs.distance(1, radius) - Squibs.distance(0, radius) < 2 * radius);
    }

    @Test
    void thePianoStrikesEveryOtherKeySoThatOneStepAsideIsAlwaysEnough() {
        List<Lane> keys = Keyboard.keys(new Lane(0, 0, 0, 1, 9, 0.7), 7);
        assertEquals(7, keys.size());
        assertEquals(4, IntStream.range(0, 7).filter(Keyboard::isWhite).count());
        for (int key = 0; key + 1 < keys.size(); key++) {
            assertEquals(1.4, Math.hypot(keys.get(key).x() - keys.get(key + 1).x(), keys.get(key).z() - keys.get(key + 1).z()), 1e-9);
        }
        assertEquals(1, keys.stream().filter(key -> key.covers(0, 5, 0)).count());
    }

    @Test
    void theLimelightCountsForWhoeverStrikesAndForWhoeverIsStruck() {
        assertEquals(1, Limelight.share(false, false));
        assertEquals(1.5, Limelight.share(true, false));
        assertEquals(1.5, Limelight.share(false, true));
        assertEquals(2.25, Limelight.share(true, true));
        assertEquals(0.25, Limelight.step(4, 1));
        assertEquals(1, Limelight.step(0.5, 1));
    }

    @Test
    void theFlashMissesWhoeverLooksAway() {
        assertTrue(Flash.blinds(1));
        assertTrue(Flash.blinds(Math.cos(Math.toRadians(50))));
        assertFalse(Flash.blinds(Math.cos(Math.toRadians(90))));
        assertFalse(Flash.blinds(-1));
    }

    @Test
    void theStandInMirrorsEveryStepThroughTheMiddleOfTheLair() {
        assertEquals(12, StandIn.x(LAIR, 4));
        assertEquals(5, StandIn.z(LAIR, 11));
        assertEquals(1.5, StandIn.x(LAIR, 15.7));
    }

    @Test
    void theHouseFrontFallsOverTheHalfWhereTheCrawlerStandsAndNowhereElse() {
        Facade facade = Facade.over(LAIR, 7, 3, OPEN);
        assertEquals(Side.NORTH, facade.from());
        assertTrue(facade.strikes(5.7, 4));
        assertTrue(facade.strikes(14.5, 1.5));
        assertFalse(facade.strikes(8, 9));
        assertEquals(Side.EAST, Facade.over(LAIR, 14, 6, OPEN).from());
    }

    @Test
    void aFrontNeverComesFromASideWhereTheSetWouldHideIt() {
        Facade.Solid castle = (x, up, z) -> z == 3 && up >= 2;
        assertEquals(Side.WEST, Facade.over(LAIR, 7, 3, castle).from());
        assertEquals(Side.EAST, Facade.over(LAIR, 9, 3, castle).from());
    }

    @Test
    void aFewPropsDoNotBlockASide() {
        Facade.Solid lampPosts = (x, up, z) -> z == 3 && x % 4 == 0;
        assertEquals(Side.NORTH, Facade.over(LAIR, 7, 3, lampPosts).from());
    }

    @Test
    void whenNoSideStandsFreeTheFreestOneIsTaken() {
        Facade.Solid crowded = (x, up, z) -> z == 3 || z == 13 || x == 13 || x == 3 && up < 5;
        assertEquals(Side.WEST, Facade.over(LAIR, 7, 3, crowded).from());
    }

    @Test
    void aFacadeHasThreeOpeningsAndWhoeverStandsInOneIsSpared() {
        for (Side side : Side.values()) {
            Facade facade = new Facade(LAIR, side);
            assertEquals(3, facade.openings().size());
            for (Facade.Opening opening : facade.openings()) {
                assertTrue(facade.falls().covers(opening.x(), opening.z(), -1), side + " " + opening);
                assertFalse(facade.strikes(opening.x(), opening.z()));
                assertFalse(facade.strikes(opening.x() + 1.2, opening.z() - 1.2));
                assertTrue(facade.strikes(opening.x() + 1.5, opening.z()));
            }
        }
    }

    @Test
    void theShotListNamesThreeQuartersAndLeavesOneWithRoomToStand() {
        for (long seed = 0; seed < 50; seed++) {
            ShotList list = ShotList.of(List.of(20, 2, 30, 0), new Random(seed)::nextInt);
            assertEquals(3, Set.copyOf(list.shots()).size());
            Set<Integer> spare = new HashSet<>(Set.of(0, 1, 2, 3));
            list.shots().forEach(spare::remove);
            assertTrue(Set.of(0, 2).containsAll(spare), "spared " + spare);
        }
    }

    @Test
    void theShotsAreTakenInTheOrderInWhichTheyWereShown() {
        ShotList list = new ShotList(List.of(3, 0, 2));
        assertTrue(list.isShown(0, 0, 60) && list.isShown(1, 20, 60) && list.isShown(2, 40, 60));
        assertEquals(0, list.shotAt(0));
        assertEquals(-1, list.shotAt(5));
        assertEquals(1, list.shotAt(24));
        assertEquals(-1, list.shotAt(72));
    }

    @Test
    void everyQuarterHasItsFrame() {
        for (int quarter = 0; quarter < 4; quarter++) {
            double x = quarter % 2 == 0 ? 3 : 13;
            double z = quarter < 2 ? 3 : 13;
            assertEquals(quarter, ShotList.quarter(LAIR, x, z));
            assertTrue(ShotList.frame(LAIR, quarter).covers(x, z, 0));
            assertFalse(ShotList.frame(LAIR, quarter).covers(16 - x, z, 0));
        }
    }
}
