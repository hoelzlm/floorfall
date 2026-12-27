package dev.crawlmode.engine.backlot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.crawlmode.engine.boss.Lair;
import dev.crawlmode.engine.boss.Lane;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class RecastAndArcWebTest {
    private static final Lair LAIR = new Lair(0, 0, 16, 16);
    private static final double BODY = 0.3;

    private static List<ArcWeb.Spot> floor() {
        List<ArcWeb.Spot> open = new ArrayList<>();
        for (double x = 1.25; x < 15; x += 0.5) {
            for (double z = 1.25; z < 15; z += 0.5) {
                open.add(new ArcWeb.Spot(x, z));
            }
        }
        return open;
    }

    @Test
    void theOldPlaceStrikesWhoeverIsStillThereAndSparesWhoeverIsOut() {
        Recast recast = new Recast(LAIR, 8, 8, 4.5);
        assertTrue(recast.strikes(8, 8, BODY));
        assertTrue(recast.strikes(12.6, 8, BODY));
        assertFalse(recast.strikes(13.2, 8, BODY));
    }

    @Test
    void everyWayOutShownIsOutOfTheBlastAndInsideTheLairAlsoFromACorner() {
        for (Recast recast : List.of(new Recast(LAIR, 8, 8, 4.5), new Recast(LAIR, 2, 2, 5.5), new Recast(LAIR, 14, 3, 5.5))) {
            assertFalse(recast.wayOut().isEmpty(), recast.toString());
            recast.wayOut().forEach(spot -> {
                assertFalse(recast.strikes(spot.x(), spot.z(), BODY));
                assertTrue(LAIR.contains(spot.x(), spot.z()));
            });
        }
    }

    @Test
    void everyPairOfRodsIsJoined() {
        assertEquals(10, ArcWeb.raise(LAIR, 5, 0.55, 0).arcs().size());
        assertEquals(15, ArcWeb.raise(LAIR, 6, 0.55, 0).arcs().size());
    }

    @Test
    void anArcStrikesWhoeverStandsOnItsLine() {
        ArcWeb web = ArcWeb.raise(LAIR, 5, 0.55, 0.4);
        for (Lane arc : web.arcs()) {
            assertTrue(web.strikes(arc.x() + arc.towardsX() * arc.length() / 2, arc.z() + arc.towardsZ() * arc.length() / 2, BODY));
        }
    }

    @Test
    void theMiddleMeshIsSafeHoweverTheRodsAreTurned() {
        IntStream.range(0, 72).forEach(step -> assertFalse(ArcWeb.raise(LAIR, 5, 0.55, step * 0.1).strikes(8, 8, BODY), "turn " + step));
    }

    @Test
    void fromAnywhereASafeMeshIsNoMoreThanAFewBlocksAway() {
        for (ArcWeb web : List.of(ArcWeb.raise(LAIR, 5, 0.55, 0), ArcWeb.raise(LAIR, 6, 0.4, 0))) {
            for (int step = 0; step < 24; step++) {
                ArcWeb turned = ArcWeb.raise(LAIR, web.rods().size(), web.halfWidth(), step * 0.3);
                for (ArcWeb.Spot from : floor()) {
                    ArcWeb.Spot nearest = turned.meshes(floor(), from.x(), from.z(), BODY, 1).getFirst();
                    assertTrue(Math.hypot(nearest.x() - from.x(), nearest.z() - from.z()) <= 3, web.rods().size() + " rods from " + from);
                }
            }
        }
    }

    @Test
    void theMeshesShownAreSafeAndApart() {
        ArcWeb web = ArcWeb.raise(LAIR, 5, 0.55, 1);
        List<ArcWeb.Spot> shown = web.meshes(floor(), 3, 3, BODY, 4);
        assertEquals(4, shown.size());
        shown.forEach(spot -> assertFalse(web.strikes(spot.x(), spot.z(), BODY)));
    }
}
