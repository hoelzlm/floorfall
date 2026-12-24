package dev.crawlmode.engine.map;

import dev.crawlmode.engine.floorgen.Cell;
import dev.crawlmode.engine.floorgen.FloorTemplate;
import dev.crawlmode.engine.floorgen.Side;
import dev.crawlmode.engine.floorgen.TemplateBlock;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.function.Function;

public final class MapSurvey {
    private static final int SIZE = FloorTemplate.SIZE;
    private static final int GROUND = 1;
    private static final int HIGHEST_STAND = 3;
    private static final int LINTEL = 3;

    private record Stand(int x, int y, int z) {}

    private final Cell cell;
    private final Function<String, Material> materials;
    private final boolean[][][] reached = new boolean[HIGHEST_STAND + 1][SIZE][SIZE];

    private MapSurvey(Cell cell, Function<String, Material> materials) {
        this.cell = cell;
        this.materials = materials;
    }

    public static MapTile of(Cell cell, Function<String, Material> materials) {
        MapSurvey survey = new MapSurvey(cell, materials);
        survey.walkInFromTheEdges();
        Terrain[] terrain = new Terrain[MapTile.COLUMNS];
        for (int z = 0; z < SIZE; z++) {
            for (int x = 0; x < SIZE; x++) {
                terrain[z * SIZE + x] = survey.terrainAt(x, z);
            }
        }
        survey.hideStairwell(terrain);
        return new MapTile(cell.pos(), List.of(terrain));
    }

    private Material at(int x, int y, int z) {
        if (y == 0 && cell.template().isTide(x, y, z)) {
            return Material.WATER;
        }
        return cell.template().blockAt(x, y, z, cell.open()).map(TemplateBlock::blockId).map(materials).orElse(Material.OPEN);
    }

    private boolean standable(int x, int y, int z) {
        return inside(x, z) && y >= GROUND && y <= HIGHEST_STAND && at(x, y - 1, z) != Material.OPEN
                && at(x, y, z) == Material.OPEN && at(x, y + 1, z) == Material.OPEN;
    }

    private static boolean inside(int x, int z) {
        return x >= 0 && x < SIZE && z >= 0 && z < SIZE;
    }

    private void walkInFromTheEdges() {
        Deque<Stand> next = new ArrayDeque<>();
        for (int i = 0; i < SIZE; i++) {
            for (Stand edge : List.of(new Stand(i, GROUND, 0), new Stand(i, GROUND, SIZE - 1),
                    new Stand(0, GROUND, i), new Stand(SIZE - 1, GROUND, i))) {
                reach(edge, next);
            }
        }
        while (!next.isEmpty()) {
            Stand from = next.remove();
            for (Side side : Side.values()) {
                int x = from.x() + side.dx;
                int z = from.z() + side.dz;
                for (int y = from.y() + 1; y >= GROUND; y--) {
                    boolean climbs = y > from.y();
                    if (!climbs || inside(x, z) && at(x, y - 1, z) == Material.STEP) {
                        reach(new Stand(x, y, z), next);
                    }
                }
            }
        }
    }

    private void reach(Stand stand, Deque<Stand> next) {
        if (standable(stand.x(), stand.y(), stand.z()) && !reached[stand.y()][stand.z()][stand.x()]) {
            reached[stand.y()][stand.z()][stand.x()] = true;
            next.add(stand);
        }
    }

    private boolean isReached(int x, int z) {
        for (int y = GROUND; y <= HIGHEST_STAND; y++) {
            if (reached[y][z][x]) {
                return true;
            }
        }
        return false;
    }

    private boolean isWadedThrough(int x, int z) {
        for (int y = GROUND; y <= HIGHEST_STAND; y++) {
            if (reached[y][z][x] && at(x, y - 1, z) == Material.WATER) {
                return true;
            }
        }
        return false;
    }

    private Terrain terrainAt(int x, int z) {
        if (at(x, 0, z) == Material.WATER || at(x, GROUND, z) == Material.WATER || isWadedThrough(x, z)) {
            return Terrain.WATER;
        }
        if (!isReached(x, z) && !standable(x, GROUND, z)) {
            return blockedUpTo(x, LINTEL, z) ? Terrain.WALL : Terrain.OBSTACLE;
        }
        boolean gate = cell.template().role() != FloorTemplate.Role.CORRIDOR && cell.template().isGate(x, GROUND, z);
        boolean underLintel = standable(x, GROUND, z) && at(x, LINTEL, z) != Material.OPEN;
        if (gate || underLintel) {
            return Terrain.DOORWAY;
        }
        return at(x, 0, z) == Material.TURF && !roofed(x, z) ? Terrain.TURF : Terrain.FLOOR;
    }

    private boolean blockedUpTo(int x, int top, int z) {
        for (int y = GROUND; y <= top; y++) {
            if (at(x, y, z) == Material.OPEN) {
                return false;
            }
        }
        return true;
    }

    private boolean roofed(int x, int z) {
        for (int y = GROUND; y < cell.template().height(); y++) {
            if (at(x, y, z) != Material.OPEN) {
                return true;
            }
        }
        return false;
    }

    private void hideStairwell(Terrain[] terrain) {
        cell.template().stairwellMarker().ifPresent(marker -> {
            boolean[][] seen = new boolean[SIZE][SIZE];
            List<int[]> shaft = new ArrayList<>(List.of(new int[] {marker.x(), marker.z()}));
            seen[marker.z()][marker.x()] = true;
            for (int i = 0; i < shaft.size(); i++) {
                for (Side side : Side.values()) {
                    int x = shaft.get(i)[0] + side.dx;
                    int z = shaft.get(i)[1] + side.dz;
                    if (inside(x, z) && !seen[z][x] && !isReached(x, z) && opensSomewhere(x, z)) {
                        seen[z][x] = true;
                        shaft.add(new int[] {x, z});
                    }
                }
            }
            for (int[] column : shaft) {
                for (int z = Math.max(1, column[1] - 1); z <= Math.min(SIZE - 2, column[1] + 1); z++) {
                    for (int x = Math.max(1, column[0] - 1); x <= Math.min(SIZE - 2, column[0] + 1); x++) {
                        terrain[z * SIZE + x] = Terrain.FLOOR;
                    }
                }
            }
        });
    }

    private boolean opensSomewhere(int x, int z) {
        for (int y = GROUND; y <= HIGHEST_STAND; y++) {
            if (standable(x, y, z)) {
                return true;
            }
        }
        return false;
    }
}
