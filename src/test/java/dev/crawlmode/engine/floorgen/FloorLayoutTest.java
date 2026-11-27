package dev.crawlmode.engine.floorgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

class FloorLayoutTest {
    private static final TemplateLibrary LIBRARY = bundled();

    private static TemplateLibrary bundled() {
        try (InputStream in = FloorLayoutTest.class.getResourceAsStream("/data/crawlmode/floor/floor1_templates.txt")) {
            return TemplateLibrary.parse(new String(in.readAllBytes(), StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    private static FloorLayout layout(long seed) {
        return FloorLayout.generate(seed, LIBRARY);
    }

    @Test
    void bundledTemplatesCoverEveryRoleWithVariety() {
        assertTrue(LIBRARY.rooms().size() >= 3);
        assertTrue(LIBRARY.corridors().size() >= 2);
        assertFalse(LIBRARY.stairwellRooms().isEmpty());
    }

    @Test
    void hasFiveAreasOfNineRoomsEach() {
        FloorLayout layout = layout(1);

        assertEquals(5, layout.areaCount());
        for (int area = 0; area < 5; area++) {
            int a = area;
            assertEquals(9, layout.cells().stream().filter(c -> c.area() == a).count());
        }
    }

    @Test
    void everyCellIsReachableFromTheStartAndConnectionsAreMutual() {
        for (long seed = 0; seed < 50; seed++) {
            FloorLayout layout = layout(seed);
            Set<CellPos> seen = new HashSet<>();
            ArrayDeque<CellPos> todo = new ArrayDeque<>(List.of(new CellPos(0, 0)));
            while (!todo.isEmpty()) {
                CellPos p = todo.pop();
                if (!seen.add(p)) {
                    continue;
                }
                Cell cell = layout.cell(p).orElseThrow();
                for (Side side : cell.open()) {
                    CellPos next = new CellPos(p.x() + side.dx, p.z() + side.dz);
                    Cell other = layout.cell(next).orElseThrow(() -> new AssertionError("open into nothing at " + next));
                    assertTrue(other.open().contains(side.opposite()), "one-way door at " + p + " " + side);
                    todo.push(next);
                }
            }
            assertEquals(layout.cells().size(), seen.size(), "seed " + seed);
        }
    }

    @Test
    void sameSeedGivesSameFloorAndSeedsDiffer() {
        assertEquals(layout(42).cells(), layout(42).cells());
        Set<Set<Cell>> distinct = new HashSet<>();
        for (long seed = 0; seed < 10; seed++) {
            distinct.add(Set.copyOf(layout(seed).cells()));
        }
        assertTrue(distinct.size() > 5);
    }

    @Test
    void fiveOrSixDistinctStairwellsWithAtLeastOneInTheStartArea() {
        Set<Integer> counts = new HashSet<>();
        for (long seed = 0; seed < 200; seed++) {
            FloorLayout layout = layout(seed);
            List<Stairwell> wells = layout.stairwells();
            counts.add(wells.size());
            assertTrue(wells.size() == 5 || wells.size() == 6, "seed " + seed);
            assertEquals(wells.size(), Set.copyOf(wells).size());
            assertTrue(wells.stream().anyMatch(w -> layout.cell(w.cell()).orElseThrow().area() == 0), "seed " + seed);
            assertTrue(wells.stream().noneMatch(w -> w.cell().equals(new CellPos(0, 0))), "never on the spawn cell");
            for (Stairwell w : wells) {
                assertTrue(layout.isStairwell(w.x(), w.y(), w.z()));
                assertEquals(Optional.empty(), layout.blockAt(w.x(), w.y(), w.z()));
            }
        }
        assertEquals(Set.of(5, 6), counts);
    }

    @Test
    void everyStairwellIsReachableOnFootFromTheSpawnWithoutBreakingAnything() {
        for (long seed = 0; seed < 5; seed++) {
            FloorLayout layout = layout(seed);
            Set<List<Integer>> reached = walkFromSpawn(layout);
            for (Stairwell w : layout.stairwells()) {
                assertTrue(reached.contains(List.of(w.x(), w.y(), w.z())), "seed " + seed + " cannot reach " + w);
            }
        }
    }

    @Test
    void noStairwellRoomHasASecretWall() {
        for (FloorTemplate t : LIBRARY.stairwellRooms()) {
            for (int y = 0; y < t.height(); y++) {
                for (int z = 0; z < FloorTemplate.SIZE; z++) {
                    for (int x = 0; x < FloorTemplate.SIZE; x++) {
                        assertFalse(t.blockAt(x, y, z, Set.of()).map(TemplateBlock::secret).orElse(false), t.name());
                    }
                }
            }
        }
    }

    @Test
    void theStairwellMouthIsSealedWithABlockThatIsNotIronBars() {
        for (FloorTemplate t : LIBRARY.stairwellRooms()) {
            assertFalse(t.sealMarkers().isEmpty(), t.name());
            for (FloorTemplate.Marker m : t.sealMarkers()) {
                String id = t.blockAt(m.x(), m.y(), m.z(), Set.of()).orElseThrow().blockId();
                assertFalse(id.contains("iron_bars"), id);
            }
        }
    }

    private static Set<List<Integer>> walkFromSpawn(FloorLayout layout) {
        SpawnPoint spawn = layout.spawn();
        ArrayDeque<int[]> todo = new ArrayDeque<>();
        Set<List<Integer>> seen = new HashSet<>();
        todo.push(new int[] {spawn.x(), spawn.y(), spawn.z()});
        while (!todo.isEmpty()) {
            int[] p = todo.pop();
            if (!seen.add(List.of(p[0], p[1], p[2]))) {
                continue;
            }
            int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
            for (int[] d : dirs) {
                for (int dy = 1; dy >= -2; dy--) {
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

    @Test
    void spawnPointIsOpenAirAboveSolidFloorInTheStartArea() {
        for (long seed = 0; seed < 50; seed++) {
            FloorLayout layout = layout(seed);
            SpawnPoint s = layout.spawn();

            assertEquals(Optional.empty(), layout.blockAt(s.x(), s.y(), s.z()));
            assertEquals(Optional.empty(), layout.blockAt(s.x(), s.y() + 1, s.z()));
            assertTrue(layout.blockAt(s.x(), s.y() - 1, s.z()).isPresent());
            assertEquals(0, layout.cell(new CellPos(Math.floorDiv(s.x(), 16), Math.floorDiv(s.z(), 16))).orElseThrow().area());
        }
    }

    @Test
    void structureIsProtectedButAirSecretsAndEmptySpaceAreNot() {
        FloorLayout layout = layout(3);
        int y = FloorLayout.FLOOR_Y;

        assertTrue(layout.isProtected(8, y, 8), "floor");
        assertTrue(layout.isProtected(0, y + 2, 0), "wall");
        assertFalse(layout.isProtected(8, y + 1, 8), "air a player may fill and then break");
        assertFalse(layout.isProtected(100_000, y, 100_000), "outside the floor");
        assertFalse(layout.isProtected(8, y + 100, 8), "far above");
    }

    @Test
    void differentSeedsPlaceStairwellsDifferently() {
        assertNotEquals(layout(1).stairwells(), layout(2).stairwells());
    }
}
