package dev.crawlmode.engine.cold;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.crawlmode.engine.boss.Lair;
import dev.crawlmode.engine.boss.Lane;
import java.util.List;
import java.util.OptionalInt;
import java.util.Random;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class ColdRulesTest {
    @Test
    void anIceBlockTakesTheHarmUntilItCracksAndLeavesADazedMonster() {
        IceBlock block = IceBlock.keepingFresh(0, 100, 20, 60);

        assertEquals(0, block.passesOn(12));
        IceBlock cracked = block.struck(10, 12);
        assertTrue(cracked.isKeepingFresh());
        IceBlock broken = cracked.struck(20, 8);
        assertFalse(broken.isKeepingFresh());
        assertEquals(15, broken.passesOn(10));
        assertTrue(broken.lasts(20 + IceBlock.DAZED_FOR - 1) && !broken.lasts(20 + IceBlock.DAZED_FOR));
    }

    @Test
    void anUnbrokenIceBlockGivesBackAllHealthByTheTimeItMelts() {
        assertEquals(60, IceBlock.keepingFresh(0, 100, 20, 60).healsPerTick() * 100, 1e-9);
    }

    @Test
    void theThreeCutsFallOneAfterTheOtherFromOneSideToTheOther() {
        Carving carving = new Carving(3, 10, true);

        assertEquals(List.of(0, 1, 2), IntStream.range(0, 40).mapToObj(carving::cutAt).filter(OptionalInt::isPresent)
                .map(OptionalInt::getAsInt).toList());
        assertEquals(List.of(-40.0, 0.0, 40.0), IntStream.range(0, 3).mapToObj(carving::turn).toList());
        assertEquals(-40, new Carving(3, 10, false).turn(2));
    }

    @Test
    void aCleaverFliesOutAndComesBackToTheHand() {
        CleaverFlight flight = new CleaverFlight(40);

        assertEquals(0, flight.shareOfTheWay(0), 1e-9);
        assertEquals(1, flight.shareOfTheWay(20), 1e-9);
        assertEquals(0, flight.shareOfTheWay(40), 1e-9);
        assertFalse(flight.comesBack(20));
        assertTrue(flight.comesBack(21));
    }

    @Test
    void aSnowballIsHarmlessCloseByAndHeavyFarAway() {
        Snowball ball = new Snowball(12, 1.5);

        assertTrue(ball.damage(1, 20) < 9);
        assertEquals(20, ball.damage(12, 20), 1e-9);
        assertEquals(1.5, ball.radius(30), 1e-9);
    }

    @Test
    void aHoundHoldsBackWhileWatchedButNotForever() {
        assertTrue(Gaze.isOn(0, 1, 2, 3));
        assertFalse(Gaze.isOn(0, 1, 3, 1));
        assertFalse(Gaze.isOn(0, 1, 0, -1));
        assertFalse(Gaze.holdsBack(0));
        assertTrue(Gaze.holdsBack(60));
        assertFalse(Gaze.holdsBack(200));
    }

    @Test
    void everyBeatOfTheChoppingBoardLeavesHalfTheTilesAndNeverTheSameOnesThreeTimes() {
        Lair lair = new Lair(0, 0, 16, 16);
        for (int seed = 0; seed < 200; seed++) {
            ChoppingBoard board = ChoppingBoard.of(6, 20, new Random(seed)::nextInt);
            for (int beat = 0; beat < 6; beat++) {
                List<Lane> tiles = board.marked(beat, lair);
                assertEquals(8, tiles.size());
                assertNotEquals(tiles.stream().anyMatch(tile -> tile.covers(2, 2, 0)), tiles.stream().anyMatch(tile -> tile.covers(6, 2, 0)));
                assertFalse(beat >= 2 && board.beats().get(beat) == board.beats().get(beat - 1) && board.beats().get(beat) == board.beats().get(beat - 2));
            }
        }
    }

    @Test
    void parcelsAreAddressedOneAfterTheOtherAndEachLandsAfterItsNotice() {
        Misdelivery round = Misdelivery.within(121, 5, 24);

        assertEquals(0, round.addressedAt(0).orElseThrow());
        assertEquals(1, round.addressedAt(24).orElseThrow());
        assertEquals(0, round.landsAt(24).orElseThrow());
        assertEquals(4, round.landsAt(120).orElseThrow());
        assertTrue(round.landsAt(23).isEmpty() && round.addressedAt(120).isEmpty());
        assertTrue(Misdelivery.returnsToSender(2, 1.6, 2.8));
        assertFalse(Misdelivery.returnsToSender(2.5, 1.6, 2.8));
    }

    @Test
    void theAvalancheClosesInAndLeavesTheOutsideFree() {
        SnowSpiral spiral = SnowSpiral.around(8, 8, 2, true, 1.4, 0.8);

        assertEquals(12, spiral.sides().size());
        SnowSpiral.Spot start = spiral.at(0);
        assertEquals(5.6, Math.abs(start.x() - 8), 1e-9);
        for (int tick = 1; tick <= spiral.ticks(); tick++) {
            SnowSpiral.Spot now = spiral.at(tick);
            if (now.side() >= 4) {
                assertTrue(Math.max(Math.abs(now.x() - 8), Math.abs(now.z() - 8)) + spiral.sides().get(now.side()).halfWidth() < 5);
            }
            assertEquals(now.side() == 0 ? 0 : spiral.reachesAt(now.side()), Math.min(tick, spiral.reachesAt(now.side())));
        }
        assertEquals(1.2, Math.abs(spiral.at(spiral.ticks()).x() - 8), 1e-9);
    }
}
