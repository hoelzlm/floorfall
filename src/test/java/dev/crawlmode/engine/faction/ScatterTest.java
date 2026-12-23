package dev.crawlmode.engine.faction;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.crawlmode.engine.space.Vector;
import java.util.List;
import org.junit.jupiter.api.Test;

class ScatterTest {
    private static final Vector EAST = new Vector(1, 0, 0);

    private static long hitsAManAt(double distance) {
        return Scatter.around(EAST).stream()
                .filter(way -> Math.abs(way.z() / way.x() * distance) < 0.45 && Math.abs(way.y() / way.x() * distance) < 0.9)
                .count();
    }

    @Test
    void everyPelletKeepsTheSpeedOfTheShot() {
        List<Vector> pellets = Scatter.around(new Vector(0, 0.3, -0.9));

        assertEquals(7, pellets.size());
        pellets.forEach(pellet -> assertEquals(Math.sqrt(0.9), pellet.length(), 1e-9));
    }

    @Test
    void theShotSpreadsSoDistanceSavesACrawler() {
        assertEquals(7, hitsAManAt(1.5));
        assertTrue(hitsAManAt(5) <= 3, "at 5 blocks " + hitsAManAt(5));
        assertEquals(1, hitsAManAt(12));
    }
}
