package dev.crawlmode.engine.floorgen;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

final class FootWalk {
    private static final int DROP = 2;

    private record Ways(boolean opened, boolean flooded) {}

    private FootWalk() {}

    static Set<List<Integer>> fromSpawn(FloorLayout layout) {
        SpawnPoint spawn = layout.spawn();
        return from(layout, spawn.x(), spawn.y(), spawn.z(), DROP, new Ways(true, false));
    }

    static Set<List<Integer>> fromSpawnAtHighTide(FloorLayout layout) {
        SpawnPoint spawn = layout.spawn();
        return from(layout, spawn.x(), spawn.y(), spawn.z(), DROP, new Ways(true, true));
    }

    static Set<List<Integer>> fromStartArea(FloorLayout layout) {
        return fromStartArea(layout, true);
    }

    static Set<List<Integer>> fromStartAreaPastClosedGates(FloorLayout layout) {
        return fromStartArea(layout, false);
    }

    private static Set<List<Integer>> fromStartArea(FloorLayout layout, boolean opened) {
        SpawnPoint spawn = layout.spawn();
        for (int z = 1; z < 15; z++) {
            for (int x = 1; x < 15; x++) {
                Ways ways = new Ways(opened, false);
                if (standable(layout, x, spawn.y(), z, ways)) {
                    return from(layout, x, spawn.y(), z, DROP, ways);
                }
            }
        }
        throw new IllegalStateException("no standable block in the start cell");
    }

    static Set<List<Integer>> from(FloorLayout layout, List<Integer> start, int drop) {
        return from(layout, start.get(0), start.get(1), start.get(2), drop, new Ways(true, false));
    }

    static boolean reaches(FloorLayout layout, Set<List<Integer>> reached, int x, int y, int z) {
        return reached.contains(List.of(x, y, z)) || layout.blockAt(x, y, z).filter(block -> block.blockId().contains("doormat")).isPresent()
                && List.of(List.of(x + 1, y, z), List.of(x - 1, y, z), List.of(x, y, z + 1), List.of(x, y, z - 1)).stream().anyMatch(reached::contains);
    }

    private static Set<List<Integer>> from(FloorLayout layout, int startX, int startY, int startZ, int drop, Ways ways) {
        ArrayDeque<int[]> todo = new ArrayDeque<>();
        Set<List<Integer>> seen = new HashSet<>();
        todo.push(new int[] {startX, startY, startZ});
        while (!todo.isEmpty()) {
            int[] p = todo.pop();
            if (!seen.add(List.of(p[0], p[1], p[2]))) {
                continue;
            }
            int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
            for (int[] d : dirs) {
                for (int dy = 1; dy >= -drop; dy--) {
                    int x = p[0] + d[0];
                    int y = p[1] + dy;
                    int z = p[2] + d[1];
                    boolean headroom = dy < 1 || open(layout, p[0], p[1] + 2, p[2], ways);
                    if (headroom && standable(layout, x, y, z, ways)
                            && (dy >= 0 || open(layout, x, p[1], z, ways) && open(layout, x, p[1] + 1, z, ways))) {
                        todo.push(new int[] {x, y, z});
                    }
                }
            }
        }
        return seen;
    }

    private static boolean standable(FloorLayout layout, int x, int y, int z, Ways ways) {
        return open(layout, x, y, z, ways) && open(layout, x, y + 1, z, ways) && layout.blockAt(x, y - 1, z).isPresent();
    }

    private static boolean open(FloorLayout layout, int x, int y, int z, Ways ways) {
        if (ways.flooded() && y > FloorLayout.FLOOR_Y && layout.cell(CellPos.containing(x, z)).filter(cell -> cell.template()
                .isTide(Math.floorMod(x, FloorTemplate.SIZE), y - FloorLayout.FLOOR_Y, Math.floorMod(z, FloorTemplate.SIZE))).isPresent()) {
            return false;
        }
        Optional<TemplateBlock> b = layout.blockAt(x, y, z);
        if (b.isEmpty()) {
            return true;
        }
        return layout.isStairwellGate(x, y, z) ? ways.opened() : b.get().blockId().contains("_stairs");
    }
}
