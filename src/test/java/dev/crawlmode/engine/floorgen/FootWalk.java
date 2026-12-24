package dev.crawlmode.engine.floorgen;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

final class FootWalk {
    private static final int DROP = 2;

    private FootWalk() {}

    static Set<List<Integer>> fromSpawn(FloorLayout layout) {
        SpawnPoint spawn = layout.spawn();
        return from(layout, spawn.x(), spawn.y(), spawn.z(), DROP);
    }

    static Set<List<Integer>> fromStartArea(FloorLayout layout) {
        SpawnPoint spawn = layout.spawn();
        for (int z = 1; z < 15; z++) {
            for (int x = 1; x < 15; x++) {
                if (standable(layout, x, spawn.y(), z)) {
                    return from(layout, x, spawn.y(), z, DROP);
                }
            }
        }
        throw new IllegalStateException("no standable block in the start cell");
    }

    static Set<List<Integer>> from(FloorLayout layout, List<Integer> start, int drop) {
        return from(layout, start.get(0), start.get(1), start.get(2), drop);
    }

    private static Set<List<Integer>> from(FloorLayout layout, int startX, int startY, int startZ, int drop) {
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
                    boolean headroom = dy < 1 || open(layout, p[0], p[1] + 2, p[2]);
                    if (headroom && standable(layout, x, y, z)
                            && (dy >= 0 || open(layout, x, p[1], z) && open(layout, x, p[1] + 1, z))) {
                        todo.push(new int[] {x, y, z});
                    }
                }
            }
        }
        return seen;
    }

    private static boolean standable(FloorLayout layout, int x, int y, int z) {
        return open(layout, x, y, z) && open(layout, x, y + 1, z) && layout.blockAt(x, y - 1, z).isPresent();
    }

    private static boolean open(FloorLayout layout, int x, int y, int z) {
        Optional<TemplateBlock> b = layout.blockAt(x, y, z);
        if (b.isEmpty()) {
            return true;
        }
        CellPos cell = new CellPos(Math.floorDiv(x, 16), Math.floorDiv(z, 16));
        return layout.cell(cell).map(c -> c.template().isSeal(Math.floorMod(x, 16), y - FloorLayout.FLOOR_Y, Math.floorMod(z, 16)))
                .orElse(false) || b.get().blockId().endsWith("_stairs");
    }
}
