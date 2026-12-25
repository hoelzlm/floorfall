package dev.crawlmode.engine.ending;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ShardsTest {
    private final Shards shards = new Shards(7, 5);

    @Test
    void theSameGroundBreaksTheSameWay() {
        assertEquals(shards.siteOf(-13, 40), new Shards(7, 5).siteOf(-13, 40));
    }

    @Test
    void noShardIsLargerThanItsNeighbourhood() {
        Map<Shards.Site, Integer> blocks = new HashMap<>();
        for (int x = -50; x < 50; x++) {
            for (int z = -50; z < 50; z++) {
                blocks.merge(shards.siteOf(x, z), 1, Integer::sum);
            }
        }
        assertTrue(blocks.values().stream().allMatch(count -> count <= 75), blocks.values().toString());
    }

    @Test
    void theColumnsOfAShardAreTheOnesThatBelongToIt() {
        Map<Shards.Site, Integer> blocks = new HashMap<>();
        for (int x = -40; x < 40; x++) {
            for (int z = -40; z < 40; z++) {
                blocks.merge(shards.siteOf(x, z), 1, Integer::sum);
            }
        }
        for (Shards.Site site : shards.sitesNear(0, 0, 15)) {
            assertEquals(blocks.getOrDefault(site, 0), shards.columnsOf(site).size(), site.toString());
        }
    }

    @Test
    void theGroundUnderTheCrawlerHoldsUntilTheFall() {
        for (int x = -20; x < 20; x++) {
            for (int z = -20; z < 20; z++) {
                Shards.Site site = shards.siteOf(x, z);
                double at = Breaking.near(shards, site, 0, 0, 200).at();
                boolean isIsland = site.distanceTo(0, 0) < Breaking.ISLAND;
                assertTrue(at == Breaking.fallBegins(200) || !isIsland && at < Breaking.fallBegins(200) + 0.05 && at > 0.1, site + " " + at);
            }
        }
    }

    @Test
    void theFallFitsBeforeTheEndOfAShortUpheaval() {
        assertTrue(Breaking.fallBegins(Endings.SHORT_UPHEAVAL_TICKS) > 0.7);
    }

    @Test
    void aSinkingShardOnlyGoesDown() {
        ShardMotion motion = new ShardMotion(ShardMotion.Way.SINK, 0, 20, 0);
        double before = 0;
        for (int age = 0; age < 60; age++) {
            double up = motion.at(age).up();
            assertTrue(up <= before);
            before = up;
        }
        assertTrue(before < -30);
    }

    @Test
    void everyShardStartsWhereTheGroundWas() {
        for (ShardMotion.Way way : ShardMotion.Way.values()) {
            assertEquals(new ShardMotion.Pose(0, 0, 0), new ShardMotion(way, 4, 20, 20).at(0));
        }
    }
}
