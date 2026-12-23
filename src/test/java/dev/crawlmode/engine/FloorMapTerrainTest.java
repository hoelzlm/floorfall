package dev.crawlmode.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.crawlmode.engine.floorgen.CellPos;
import dev.crawlmode.engine.map.FloorMapConfig;
import dev.crawlmode.engine.map.MapRect;
import dev.crawlmode.engine.map.MapTile;
import dev.crawlmode.engine.map.Terrain;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class FloorMapTerrainTest {
    private static final UUID CARL = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final DoorPos DOOR = new DoorPos(1, 10, 64, 20, DoorFacing.NORTH);
    private static final MapTile HERE = tile(0, 0);
    private static final MapTile NEXT = tile(1, 0);
    private static final MapTile FAR = tile(5, 5);

    private final CrawlEngine engine = crawl();

    private static MapTile tile(int x, int z) {
        return new MapTile(new CellPos(x, z), Collections.nCopies(MapTile.COLUMNS, Terrain.FLOOR));
    }

    private static CrawlEngine crawl() {
        CrawlEngine engine = new CrawlEngine(new FakeClock(), new CrawlConfig(72_000)).withFloorMap(new FloorMapConfig(3, 1, 1));
        engine.handle(new Event.FloorSurveyed(1, List.of(HERE, NEXT, FAR)));
        engine.handle(new Event.CrawlerJoined(CARL));
        engine.handle(new Event.ApocalypseCommanded());
        return engine;
    }

    private List<Effect> terrainAfter(Event event) {
        return engine.handle(event).stream().filter(e -> e instanceof Effect.ShowMapTerrain).toList();
    }

    private static List<Effect> shows(MapTile... tiles) {
        return List.of(new Effect.ShowMapTerrain(CARL, 1, List.of(tiles)));
    }

    @Test
    void walkingShowsTheTerrainOfTheTilesItReveals() {
        assertEquals(shows(HERE), terrainAfter(new Event.CrawlerMoved(CARL, 8, 8)));
    }

    @Test
    void aTileIsSentOnlyOnce() {
        engine.handle(new Event.CrawlerMoved(CARL, 8, 8));

        assertEquals(List.of(), terrainAfter(new Event.CrawlerMoved(CARL, 9, 8)));
        assertEquals(shows(NEXT), terrainAfter(new Event.CrawlerMoved(CARL, 14, 8)));
    }

    @Test
    void aBossKillShowsTheTerrainOfTheWholeAreaItOpens() {
        assertEquals(shows(FAR), terrainAfter(
                new Event.BossKilled(CARL, LootTier.GOLD, 300, 300, List.of(new MapRect(80, 80, 95, 95)))));
    }

    @Test
    void leavingTheSafeRoomShowsAllKnownTerrainAgain() {
        engine.handle(new Event.CrawlerMoved(CARL, 14, 8));
        engine.handle(new Event.SafeRoomDoorUsed(CARL, DOOR));

        List<Effect> shown = terrainAfter(new Event.SafeRoomExited(CARL));

        assertEquals(1, shown.size());
        List<MapTile> tiles = ((Effect.ShowMapTerrain) shown.getFirst()).tiles();
        assertEquals(2, tiles.size());
        assertTrue(tiles.containsAll(List.of(HERE, NEXT)));
    }
}
