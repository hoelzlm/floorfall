package dev.crawlmode.engine.rail;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.crawlmode.engine.floorgen.StandingRoom;
import java.util.List;
import java.util.Random;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class BaggageClaimTest {
    private static final List<StandingRoom.Spot> ROOM = IntStream.range(1, 15)
            .boxed().flatMap(x -> IntStream.range(1, 15).mapToObj(z -> new StandingRoom.Spot(x, z))).toList();

    private static BaggageClaim claim(long seed) {
        return BaggageClaim.of(ROOM, 4, 1.8, new Random(seed)::nextInt);
    }

    @Test
    void fourCirclesAreLaidOutThatDoNotOverlap() {
        for (long seed = 0; seed < 50; seed++) {
            List<StandingRoom.Spot> circles = claim(seed).circles();
            assertEquals(4, circles.size());
            for (int a = 0; a < 4; a++) {
                for (int b = a + 1; b < 4; b++) {
                    assertTrue(Math.hypot(circles.get(a).x() - circles.get(b).x(), circles.get(a).z() - circles.get(b).z()) >= 3.6);
                }
            }
        }
    }

    @Test
    void everyCircleKeepsOnlyItsOwnTag() {
        BaggageClaim claim = claim(3);
        for (int circle = 0; circle < 4; circle++) {
            StandingRoom.Spot spot = claim.circles().get(circle);
            for (LuggageTag tag : LuggageTag.values()) {
                assertEquals(tag.ordinal() == circle, claim.keeps(tag, spot.x() + 0.5, spot.z() + 0.5, 0.2));
            }
        }
    }

    @Test
    void outsideEveryCircleNothingIsKept() {
        BaggageClaim claim = new BaggageClaim(List.of(new StandingRoom.Spot(2, 2)), 1.8, 0);
        assertFalse(claim.keeps(LuggageTag.YELLOW, 10, 10, 0.2));
    }

    @Test
    void twoCrawlersGetDifferentTags() {
        BaggageClaim claim = claim(7);
        assertFalse(claim.tagOf(0) == claim.tagOf(1));
    }

    @Test
    void aSmallRoomGetsFewerCirclesAndStillTagsEverybody() {
        BaggageClaim claim = BaggageClaim.of(List.of(new StandingRoom.Spot(2, 2), new StandingRoom.Spot(3, 2)), 4, 1.8,
                new Random(1)::nextInt);
        assertEquals(2, claim.circles().size());
        assertTrue(claim.tagOf(5).ordinal() < 2);
    }
}
