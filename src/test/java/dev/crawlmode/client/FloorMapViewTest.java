package dev.crawlmode.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.crawlmode.engine.floorgen.CellPos;
import dev.crawlmode.engine.floorgen.FloorTemplate;
import dev.crawlmode.engine.map.MapSpan;
import dev.crawlmode.engine.map.MapTile;
import dev.crawlmode.engine.map.Terrain;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class FloorMapViewTest {
    private static final int CLEARLY_APART = 60;

    private final FloorMapView view = new FloorMapView();

    private static List<MapSpan> square(int size) {
        return IntStream.range(0, size).mapToObj(z -> new MapSpan(z, 0, size - 1)).toList();
    }

    private static MapTile tileOf(Terrain fill, Terrain other, int at) {
        List<Terrain> terrain = new ArrayList<>(Collections.nCopies(MapTile.COLUMNS, fill));
        terrain.set(at, other);
        return new MapTile(new CellPos(0, 0), terrain);
    }

    private static int distance(int a, int b) {
        return Math.abs((a >> 16 & 0xFF) - (b >> 16 & 0xFF)) + Math.abs((a >> 8 & 0xFF) - (b >> 8 & 0xFF))
                + Math.abs((a & 0xFF) - (b & 0xFF));
    }

    @Test
    void anUnexploredCellIsTransparentEvenWhenItsTerrainIsKnown() {
        view.reveal(1, square(4));
        view.addTiles(1, List.of(tileOf(Terrain.FLOOR, Terrain.FLOOR, 0)));

        assertNotEquals(0, view.colourAt(3, 3));
        assertEquals(0, view.colourAt(4, 3));
    }

    @Test
    void everyKindOfTerrainAndTheVoidAreToldApart() {
        view.reveal(1, square(FloorTemplate.SIZE));
        List<Integer> colours = new ArrayList<>(List.of(FloorMapView.VOID, FloorMapView.UNEXPLORED));
        for (Terrain terrain : Terrain.values()) {
            view.addTiles(1, List.of(tileOf(terrain, terrain, 0)));
            colours.add(view.colourAt(8, 8));
        }
        for (int i = 0; i < colours.size(); i++) {
            for (int j = i + 1; j < colours.size(); j++) {
                boolean bothEmpty = j == 1;
                assertTrue(distance(colours.get(i), colours.get(j)) >= (bothEmpty ? CLEARLY_APART / 4 : CLEARLY_APART),
                        i + " and " + j + ": " + Integer.toHexString(colours.get(i)) + " " + Integer.toHexString(colours.get(j)));
            }
        }
    }

    @Test
    void aWallIsOutlinedWhereItMeetsOpenGround() {
        view.reveal(1, square(FloorTemplate.SIZE));
        view.addTiles(1, List.of(tileOf(Terrain.WALL, Terrain.FLOOR, 8 * FloorTemplate.SIZE + 8)));

        assertNotEquals(view.colourAt(2, 2), view.colourAt(8, 7));
    }

    @Test
    void changesAreHandedOutOnce() {
        view.reveal(1, square(4));

        assertTrue(view.takeChanges().isPresent());
        assertTrue(view.takeChanges().isEmpty());
    }

    @Test
    void newTerrainAlsoRepaintsTheCellsAroundIt() {
        view.reveal(1, square(4));
        view.takeChanges();
        view.addTiles(1, List.of(tileOf(Terrain.FLOOR, Terrain.WALL, 0)));

        assertEquals(new FloorMapView.Changes(-1, -1, 16, 16), view.takeChanges().orElseThrow());
    }

    @Test
    void anotherFloorStartsAnEmptyMap() {
        view.reveal(1, square(4));
        view.reveal(2, List.of(new MapSpan(9, 9, 9)));

        assertEquals(0, view.colourAt(1, 1));
        assertEquals(2, view.floor());
    }
}
