package dev.crawlmode.engine.garden;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.crawlmode.engine.boss.Lane;
import java.util.List;
import org.junit.jupiter.api.Test;

class GardenTest {
    @Test
    void aClingingBugLetsGoAfterTwoJumpsOrWhenItsTimeIsUp() {
        Cling shaken = new Cling(80);
        assertTrue(shaken.holds());
        shaken.jump();
        assertTrue(shaken.holds());
        shaken.jump();
        assertFalse(shaken.holds());

        Cling patient = new Cling(80);
        for (int tick = 0; tick < 79; tick++) {
            patient.tick();
        }
        assertTrue(patient.holds());
        patient.tick();
        assertFalse(patient.holds());
    }

    @Test
    void aClingingBugBitesNowAndThenAndNotWhenItLands() {
        Cling cling = new Cling(80);
        int bites = 0;
        for (int tick = 0; tick < 80; tick++) {
            cling.tick();
            bites += cling.bites() ? 1 : 0;
        }
        assertEquals(4, bites);
    }

    @Test
    void aThreadIsCutByWhoeverStandsBetweenItsEnds() {
        Thread thread = new Thread(0, 0, 10, 0);
        assertTrue(thread.isCutBy(5, 0.4));
        assertFalse(thread.isCutBy(5, 1.5));
        assertFalse(thread.isCutBy(12, 0));
        assertFalse(thread.isCutBy(0.3, 0), "standing next to its end cuts nothing");
    }

    @Test
    void shearsMissWhoeverStepsInsideThem() {
        assertFalse(Shears.cut(1.2, 1, 4.5));
        assertTrue(Shears.cut(3, 1, 4.5));
        assertFalse(Shears.cut(3, -0.5, 4.5));
        assertFalse(Shears.cut(5, 1, 4.5));
    }

    @Test
    void aCapShieldsFromTheFrontAndNotFromBehind() {
        assertEquals(0, Cap.share(1));
        assertEquals(0, Cap.share(0.5));
        assertEquals(1, Cap.share(0));
        assertTrue(Cap.share(-1) > 1);
    }

    @Test
    void everySecondWaveOfRunnersGrowsWhereTheFirstLeftRoom() {
        List<Lane> first = Runners.wave(0, 8, 8, 14, 0.9);
        List<Lane> second = Runners.wave(1, 8, 8, 14, 0.9);
        assertEquals(4, first.size());
        assertTrue(first.stream().anyMatch(lane -> lane.covers(12, 8, 0)));
        assertTrue(second.stream().noneMatch(lane -> lane.covers(12, 8, 0)));
        assertTrue(second.stream().anyMatch(lane -> lane.covers(11, 11, 0)));
        assertTrue(first.stream().noneMatch(lane -> lane.covers(11, 11, 0)));
        assertEquals(first, Runners.wave(2, 8, 8, 14, 0.9));
    }

    @Test
    void aDeepBreathPullsLessThanACrawlerRuns() {
        double walks = 0.098;
        double sprints = 0.127;
        assertTrue(Breath.pull(3) > walks);
        assertTrue(Breath.pull(3) < sprints);
        assertTrue(Breath.pull(12) < Breath.pull(3));
        assertTrue(Breath.pull(12) > 0);
    }

    @Test
    void onlyFullDaylightWithersAStub() {
        assertTrue(Daylight.withers(15));
        assertFalse(Daylight.withers(14));
    }
}
