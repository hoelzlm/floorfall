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

    private static TemplateLibrary library(FloorSpec spec) {
        try (InputStream in = FloorLayoutTest.class.getResourceAsStream(spec.templatesResource())) {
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
    void arrivalSpotHasGroundAndHeadroomOnEveryFloor() {
        for (FloorSpec spec : FloorSpec.ALL) {
            TemplateLibrary library = library(spec);
            for (long seed = 0; seed < 100; seed++) {
                FloorLayout layout = FloorLayout.generate(seed, library, spec);
                SpawnPoint spawn = layout.spawn();
                Cell arrival = layout.cell(CellPos.containing(spawn.x(), spawn.z())).orElseThrow();
                int x = Math.floorMod(spawn.x(), FloorTemplate.SIZE);
                int y = spawn.y() - FloorLayout.FLOOR_Y;
                int z = Math.floorMod(spawn.z(), FloorTemplate.SIZE);
                String where = "floor " + spec.floor() + " seed " + seed + " " + arrival.template().name();

                assertTrue(arrival.template().blockAt(x, y - 1, z, arrival.open()).isPresent(), where);
                assertTrue(arrival.template().blockAt(x, y, z, arrival.open()).isEmpty(), where);
                assertTrue(arrival.template().blockAt(x, y + 1, z, arrival.open()).isEmpty(), where);
            }
        }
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
            Set<List<Integer>> reached = FootWalk.fromSpawn(layout);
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
