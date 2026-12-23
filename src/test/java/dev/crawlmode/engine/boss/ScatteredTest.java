package dev.crawlmode.engine.boss;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.crawlmode.engine.floorgen.StandingRoom;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ScatteredTest {
    private static List<StandingRoom.Spot> room(int size) {
        List<StandingRoom.Spot> spots = new ArrayList<>();
        for (int x = 0; x < size; x++) {
            for (int z = 0; z < size; z++) {
                spots.add(new StandingRoom.Spot(x, z));
            }
        }
        return spots;
    }

    @Test
    void theChosenSpotsKeepTheirDistance() {
        for (long seed = 0; seed < 50; seed++) {
            List<StandingRoom.Spot> chosen = Scattered.over(room(14), 5, 4, new Random(seed)::nextInt);
            assertEquals(5, chosen.size());
            for (StandingRoom.Spot one : chosen) {
                assertTrue(chosen.stream().allMatch(other -> other.equals(one)
                        || Math.hypot(one.x() - other.x(), one.z() - other.z()) >= 4), chosen.toString());
            }
        }
    }

    @Test
    void aWalledOffCornerIsNotReachable() {
        Set<StandingRoom.Spot> open = new HashSet<>(room(6));
        open.removeIf(spot -> spot.x() == 4);

        List<StandingRoom.Spot> reachable = Scattered.reachable(open, new StandingRoom.Spot(4, 0));

        assertEquals(24, reachable.size());
        assertTrue(reachable.stream().allMatch(spot -> spot.x() < 4));
    }

    @Test
    void aSmallRoomGivesFewerSpotsButNeverNone() {
        assertEquals(1, Scattered.over(room(2), 5, 4, bound -> 0).size());
    }
}
