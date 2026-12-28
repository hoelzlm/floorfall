package dev.crawlmode.client;

import dev.crawlmode.engine.aids.Area;
import dev.crawlmode.engine.floorgen.CellPos;
import dev.crawlmode.engine.floorgen.FloorTemplate;
import dev.crawlmode.engine.map.DotKind;
import dev.crawlmode.engine.map.MapCell;
import dev.crawlmode.engine.map.MapDot;
import dev.crawlmode.engine.map.MapSpan;
import dev.crawlmode.engine.map.MapTile;
import dev.crawlmode.engine.map.Terrain;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

final class FloorMapView {
    static final int NOTHING = 0;
    static final int UNEXPLORED = 0xFF0C0A12;
    static final int VOID = 0xFF201C2A;
    static final int WALL = 0xFF514A68;
    static final int WALL_EDGE = 0xFF8D84AE;
    static final int FLOOR = 0xFFD3C39A;
    static final int DOORWAY = 0xFFB0602C;
    static final int OBSTACLE = 0xFF857350;
    static final int TURF = 0xFF7DA653;
    static final int WATER = 0xFF3F7BE0;
    private static final int SHADE_PERCENT = 84;
    private static final int NO_FLOOR = -1;

    record Changes(int fromX, int fromZ, int toX, int toZ) {
        Changes with(Changes other) {
            return new Changes(Math.min(fromX, other.fromX), Math.min(fromZ, other.fromZ),
                    Math.max(toX, other.toX), Math.max(toZ, other.toZ));
        }
    }

    private final Set<MapCell> revealed = new HashSet<>();
    private final Map<CellPos, MapTile> tiles = new HashMap<>();
    private final List<Area> painted = new ArrayList<>();
    private final Set<MapCell> doors = new HashSet<>();
    private final Set<Terrain> kinds = new HashSet<>();
    private List<MapDot> dots = List.of();
    private boolean metAnAreaBoss;
    private Changes changes;
    private int floor = NO_FLOOR;

    boolean isEmpty() {
        return floor == NO_FLOOR;
    }

    int floor() {
        return floor;
    }

    void clear() {
        switchTo(NO_FLOOR);
    }

    private void switchTo(int floor) {
        if (floor != this.floor) {
            revealed.clear();
            tiles.clear();
            painted.clear();
            doors.clear();
            kinds.clear();
            dots = List.of();
            metAnAreaBoss = false;
            changes = null;
            this.floor = floor;
        }
    }

    void reveal(int floor, List<MapSpan> spans) {
        switchTo(floor);
        for (MapSpan span : spans) {
            for (int x = span.fromX(); x <= span.toX(); x++) {
                revealed.add(new MapCell(x, span.z()));
            }
            changed(new Changes(span.fromX(), span.z(), span.toX(), span.z()));
        }
    }

    void addTiles(int floor, List<MapTile> added) {
        switchTo(floor);
        for (MapTile tile : added) {
            tiles.put(tile.pos(), tile);
            kinds.addAll(tile.terrain());
            int x = tile.pos().originX();
            int z = tile.pos().originZ();
            changed(new Changes(x - 1, z - 1, x + FloorTemplate.SIZE, z + FloorTemplate.SIZE));
        }
    }

    private void changed(Changes more) {
        changes = changes == null ? more : more.with(changes);
    }

    Optional<Changes> takeChanges() {
        Optional<Changes> taken = Optional.ofNullable(changes);
        changes = null;
        return taken;
    }

    void paint(int floor, Area area) {
        switchTo(floor);
        painted.add(area);
    }

    List<Area> painted() {
        return painted;
    }

    void showDoors(int floor, List<MapCell> shown) {
        if (floor == this.floor) {
            doors.addAll(shown);
        }
    }

    Set<MapCell> doors() {
        return doors;
    }

    void showDots(int floor, List<MapDot> dots) {
        if (floor == this.floor) {
            this.dots = List.copyOf(dots);
            metAnAreaBoss |= dots.stream().anyMatch(dot -> dot.kind() == DotKind.AREA_BOSS);
        }
    }

    boolean hasMetAnAreaBoss() {
        return metAnAreaBoss;
    }

    List<MapDot> dots() {
        return dots;
    }

    boolean has(Terrain kind) {
        return kinds.contains(kind);
    }

    int colourAt(int x, int z) {
        if (!revealed.contains(new MapCell(x, z))) {
            return NOTHING;
        }
        return terrainAt(x, z).map(terrain -> switch (terrain) {
            case WALL -> meetsOpenGround(x, z) ? WALL_EDGE : WALL;
            case FLOOR, DOORWAY, TURF -> terrainAt(x, z - 1).equals(Optional.of(Terrain.WALL)) ? shaded(colourOf(terrain)) : colourOf(terrain);
            case OBSTACLE, WATER -> colourOf(terrain);
        }).orElse(VOID);
    }

    static int colourOf(Terrain terrain) {
        return switch (terrain) {
            case WALL -> WALL;
            case FLOOR -> FLOOR;
            case DOORWAY -> DOORWAY;
            case OBSTACLE -> OBSTACLE;
            case TURF -> TURF;
            case WATER -> WATER;
        };
    }

    private Optional<Terrain> terrainAt(int x, int z) {
        CellPos pos = CellPos.containing(x, z);
        return Optional.ofNullable(tiles.get(pos)).map(tile -> tile.at(x - pos.originX(), z - pos.originZ()));
    }

    private boolean meetsOpenGround(int x, int z) {
        for (int dz = -1; dz <= 1; dz++) {
            for (int dx = -1; dx <= 1; dx++) {
                if (terrainAt(x + dx, z + dz).filter(terrain -> terrain != Terrain.WALL).isPresent()) {
                    return true;
                }
            }
        }
        return false;
    }

    private static int shaded(int argb) {
        int red = (argb >> 16 & 0xFF) * SHADE_PERCENT / 100;
        int green = (argb >> 8 & 0xFF) * SHADE_PERCENT / 100;
        int blue = (argb & 0xFF) * SHADE_PERCENT / 100;
        return 0xFF000000 | red << 16 | green << 8 | blue;
    }
}
