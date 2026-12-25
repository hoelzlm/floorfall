package dev.crawlmode.engine.floorgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.crawlmode.engine.DoorFacing;
import dev.crawlmode.engine.DoorPos;
import dev.crawlmode.engine.boss.BossPlacement;
import dev.crawlmode.engine.boss.BossPlan;
import dev.crawlmode.engine.boss.Bosses;
import dev.crawlmode.engine.faction.Bodies;
import dev.crawlmode.engine.faction.FactionAreas;
import dev.crawlmode.engine.faction.Factions;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class SafeRoomDoorPlannerTest {
    private static final Factions FACTIONS = Factions.shipped();
    private static final Bosses BOSSES = Bosses.shipped(FACTIONS);

    private static final Map<List<Number>, Floor> PLANNED = new HashMap<>();

    private record Floor(FloorSpec spec, FloorLayout layout, Set<CellPos> bossCells, List<Entrance> entrances) {}

    private static Floor floor(FloorSpec spec, long seed) {
        return PLANNED.computeIfAbsent(List.of(spec.floor(), seed), ignored -> planned(spec, seed));
    }

    private static Floor planned(FloorSpec spec, long seed) {
        TemplateLibrary library = TemplateLibrary.shipped(spec);
        FloorLayout layout = FloorLayout.generate(seed, library, spec);
        FactionAreas areas = FactionAreas.assign(FACTIONS.forFloor(spec.floor()), layout.areaCount());
        BossPlan plan = BossPlan.generate(layout, areas, FACTIONS.forFloor(spec.floor()), BOSSES, Bodies::of, seed);
        Set<CellPos> bossCells = plan.placements().stream()
                .map((BossPlacement p) -> CellPos.containing(p.x(), p.z()))
                .collect(Collectors.toSet());
        return new Floor(spec, layout, bossCells, SafeRoomDoorPlanner.plan(spec.floor(), layout, bossCells));
    }

    private static List<DoorPos> doors(Floor f) {
        return doors(f.entrances());
    }

    private static List<DoorPos> doors(List<Entrance> entrances) {
        return entrances.stream().map(Entrance::door).toList();
    }

    private static int distance(CellPos a, CellPos b) {
        return Math.max(Math.abs(a.x() - b.x()), Math.abs(a.z() - b.z()));
    }

    @Test
    void everyFloorGetsAtLeastFourDoorsForEverySeed() {
        for (FloorSpec spec : FloorSpec.ALL) {
            for (long seed = 0; seed < 60; seed++) {
                List<DoorPos> doors = doors(floor(spec, seed));
                assertTrue(doors.size() >= 4, "floor " + spec.floor() + " seed " + seed + " has " + doors.size());
                assertTrue(doors.stream().allMatch(d -> d.floor() == spec.floor()));
            }
        }
    }

    @Test
    void doorsKeepMinimumSpacingSoTheyAreNotClustered() {
        for (FloorSpec spec : FloorSpec.ALL) {
            for (long seed = 0; seed < 60; seed++) {
                List<DoorPos> doors = doors(floor(spec, seed));
                for (int i = 0; i < doors.size(); i++) {
                    for (int j = i + 1; j < doors.size(); j++) {
                        int apart = distance(doors.get(i).cell(), doors.get(j).cell());
                        assertTrue(apart >= SafeRoomDoorPlanner.MIN_SPACING_CELLS,
                                "floor " + spec.floor() + " seed " + seed + " doors " + apart + " cells apart");
                    }
                }
            }
        }
    }

    @Test
    void doorsAreNeverInOrNearABossArea() {
        for (FloorSpec spec : FloorSpec.ALL) {
            for (long seed = 0; seed < 60; seed++) {
                Floor f = floor(spec, seed);
                for (DoorPos d : doors(f)) {
                    for (CellPos boss : f.bossCells()) {
                        assertTrue(distance(d.cell(), boss) > SafeRoomDoorPlanner.BOSS_CLEARANCE_CELLS,
                                "floor " + spec.floor() + " seed " + seed + " door near boss");
                    }
                }
            }
        }
    }

    @Test
    void everyFrontStandsOnFreeGroundWithASolidWallBehindIt() {
        for (FloorSpec spec : FloorSpec.ALL) {
            for (long seed = 0; seed < 20; seed++) {
                Floor f = floor(spec, seed);
                for (Entrance entrance : f.entrances()) {
                    DoorPos d = entrance.door();
                    assertEquals(FloorLayout.FLOOR_Y + 1, d.y());
                    for (int side = -entrance.front().half(); side <= entrance.front().half(); side++) {
                        int behindX = d.sideX(side) - d.facing().dx();
                        int behindZ = d.sideZ(side) - d.facing().dz();
                        for (int up = 0; up < 3; up++) {
                            assertTrue(f.layout().isProtected(behindX, d.y() + up, behindZ), "wall behind the front");
                            assertFalse(f.layout().isGate(behindX, d.y() + up, behindZ), "no gate behind the front");
                        }
                        for (int up = 0; up < 4; up++) {
                            assertTrue(f.layout().blockAt(d.sideX(side), d.y() + up, d.sideZ(side)).isEmpty(), "room for the front");
                        }
                    }
                }
            }
        }
    }

    @Test
    void noFrontStandsInAStairwellRoomOrOnTheTrack() {
        for (FloorSpec spec : FloorSpec.ALL) {
            for (long seed = 0; seed < 60; seed++) {
                Floor f = floor(spec, seed);
                for (DoorPos d : doors(f)) {
                    assertTrue(f.layout().stairwells().stream().noneMatch(well -> well.cell().equals(d.cell())), "floor " + spec.floor() + " seed " + seed);
                }
            }
        }
    }

    @Test
    void theFrontsLeaveEveryOtherSpotOfTheFloorReachableAndTheirOwnDoorsToo() {
        for (FloorSpec spec : FloorSpec.ALL) {
            for (long seed = 0; seed < 25; seed++) {
                Floor f = floor(spec, seed);
                List<Entrance> entrances = f.entrances();
                FloorLayout built = f.layout().with(entrances, FloorStyle.shipped(spec));
                Set<List<Integer>> reached = FootWalk.fromStartArea(built);
                for (List<Integer> spot : FootWalk.fromStartArea(f.layout())) {
                    if (spot.get(1) == FloorLayout.FLOOR_Y + 1 && built.blockAt(spot.get(0), spot.get(1), spot.get(2)).isEmpty()) {
                        assertTrue(reached.contains(spot), "floor " + spec.floor() + " seed " + seed + " cut off " + spot);
                    }
                }
                for (DoorPos d : doors(entrances)) {
                    assertTrue(FootWalk.reaches(built, reached, d.frontX(), d.y(), d.frontZ()), "floor " + spec.floor() + " seed " + seed + " " + d);
                    assertTrue(built.blockAt(d.x(), d.y(), d.z()).orElseThrow().blockId().contains("_door["));
                    assertTrue(built.isProtected(d.x(), d.y(), d.z()), "nobody digs the door away");
                }
            }
        }
    }

    @Test
    void noWaterReachesAStairwellOrASafeRoomFront() {
        for (FloorSpec spec : FloorSpec.ALL) {
            for (long seed = 0; seed < 25; seed++) {
                assertDry(spec, seed);
            }
        }
    }

    private static void assertDry(FloorSpec spec, long seed) {
        Floor f = floor(spec, seed);
        FloorLayout layout = f.layout();
        String where = "floor " + spec.floor() + " seed " + seed + " ";
        for (Stairwell well : layout.stairwells()) {
            for (int x = -1; x <= FloorTemplate.SIZE; x++) {
                for (int z = -1; z <= FloorTemplate.SIZE; z++) {
                    for (int y = FloorLayout.FLOOR_Y - 8; y < FloorLayout.FLOOR_Y + 12; y++) {
                        assertFalse(layout.isWet(well.cell().originX() + x, y, well.cell().originZ() + z), where + well);
                    }
                }
            }
        }
        for (Entrance entrance : f.entrances()) {
            DoorPos door = entrance.door();
            for (int side = -entrance.front().half() - 1; side <= entrance.front().half() + 1; side++) {
                for (int out = -1; out <= 2; out++) {
                    for (int y = door.y() - 1; y < door.y() + 4; y++) {
                        assertFalse(layout.isWet(door.sideX(side) + out * door.facing().dx(), y, door.sideZ(side) + out * door.facing().dz()), where + door);
                    }
                }
            }
        }
    }

    @Test
    void twoFrontsInOneRoomBothKeepTheirBlocks() {
        FloorSpec spec = FloorSpec.forFloor(1).orElseThrow();
        FloorLayout layout = floor(spec, 0).layout();
        CellPos cell = layout.cells().getFirst().pos();
        Front front = Front.ALL.getLast();
        List<DoorPos> pair = List.of(
                new DoorPos(1, cell.originX() + 3, FloorLayout.FLOOR_Y + 1, cell.originZ() + 1, DoorFacing.SOUTH),
                new DoorPos(1, cell.originX() + 12, FloorLayout.FLOOR_Y + 1, cell.originZ() + 14, DoorFacing.NORTH));
        FloorLayout built = layout.with(pair.stream().map(door -> new Entrance(door, front)).toList(), FloorStyle.shipped(spec));
        for (DoorPos d : pair) {
            assertTrue(built.blockAt(d.x(), d.y(), d.z()).orElseThrow().blockId().contains("_door["), d + " has its door");
            assertTrue(built.blockAt(d.frontX(), d.y(), d.frontZ()).orElseThrow().blockId().contains("doormat"), d + " has its mat");
        }
    }

    @Test
    void facingsPointTheWayAnObserverWouldLookAwayFromTheDoor() {
        assertEquals(0, DoorFacing.SOUTH.yawDegrees());
        assertEquals(90, DoorFacing.WEST.yawDegrees());
        assertEquals(180, DoorFacing.NORTH.yawDegrees());
        assertEquals(270, DoorFacing.EAST.yawDegrees());
        assertEquals(1, DoorFacing.SOUTH.dz());
        assertEquals(-1, DoorFacing.WEST.dx());
    }

    private record Flat(Set<List<Integer>> wallColumns, Set<List<Integer>> lanes) implements DoorTerrain {
        private Flat(Set<List<Integer>> wallColumns) {
            this(wallColumns, Set.of());
        }

        @Override
        public boolean solid(int x, int y, int z) {
            return y <= FloorLayout.FLOOR_Y || wall(x, y, z);
        }

        @Override
        public boolean wall(int x, int y, int z) {
            return y > FloorLayout.FLOOR_Y && y <= FloorLayout.FLOOR_Y + 4 && wallColumns.contains(List.of(x, z));
        }

        @Override
        public boolean gate(int x, int y, int z) {
            return false;
        }

        @Override
        public boolean stairwell(int x, int y, int z) {
            return false;
        }

        @Override
        public boolean keptFree(int x, int z) {
            return lanes.contains(List.of(x, z));
        }
    }

    private static List<CellPos> row(int length) {
        return IntStream.range(0, length).mapToObj(x -> new CellPos(x, 0)).toList();
    }

    private static Set<List<Integer>> columns(int[]... xz) {
        Set<List<Integer>> all = new HashSet<>();
        for (int[] c : xz) {
            all.add(List.of(c[0], c[1]));
        }
        return all;
    }

    private static Set<List<Integer>> wallAlongX(int[]... segments) {
        Set<List<Integer>> all = new HashSet<>();
        for (int[] segment : segments) {
            for (int x = segment[0]; x <= segment[1]; x++) {
                all.add(List.of(x, segment[2]));
            }
        }
        return all;
    }

    private static List<Entrance> candidates(Flat terrain) {
        return SafeRoomDoorPlanner.candidates(1, terrain, new CellPos(0, 0));
    }

    @Test
    void aWallOffersItsWidestFrontFirstOnEachSideAndTheDoorStandsBeforeTheWall() {
        List<Entrance> entrances = candidates(new Flat(wallAlongX(new int[] {6, 10, 8})));

        assertEquals(Set.of(new DoorPos(1, 8, 61, 9, DoorFacing.SOUTH), new DoorPos(1, 8, 61, 7, DoorFacing.NORTH)), Set.copyOf(doors(entrances.subList(0, 2))));
        assertEquals(List.of("house", "house", "booth"), entrances.stream().limit(3).map(entrance -> entrance.front().name()).toList());
    }

    @Test
    void aNarrowWallTakesTheSmallFront() {
        List<Entrance> entrances = candidates(new Flat(wallAlongX(new int[] {7, 9, 8})));

        assertEquals(List.of("booth", "booth"), entrances.stream().map(entrance -> entrance.front().name()).toList());
    }

    @Test
    void aWallTooNarrowForAnyFrontOffersNoDoor() {
        assertEquals(List.of(), candidates(new Flat(wallAlongX(new int[] {7, 8, 8}))));
    }

    @Test
    void aFrontStaysInsideItsOwnCell() {
        assertEquals(List.of(), candidates(new Flat(wallAlongX(new int[] {14, 16, 8}))));
    }

    @Test
    void aFrontKeepsOutOfWhatMustStayFree() {
        assertEquals(List.of(DoorFacing.NORTH),
                doors(candidates(new Flat(wallAlongX(new int[] {7, 9, 8}), Set.of(List.of(9, 10))))).stream().map(DoorPos::facing).toList());
    }

    @Test
    void aCellWithoutAWallSpotBorrowsOneFromANeighbouringCell() {
        Flat terrain = new Flat(wallAlongX(new int[] {7, 9, 8}, new int[] {18, 20, 8}, new int[] {28, 30, 8}, new int[] {55, 57, 8}));

        List<DoorPos> doors = doors(SafeRoomDoorPlanner.plan(1, terrain, row(4), Set.of()));

        assertEquals(4, doors.size());
        assertEquals(2, doors.stream().filter(d -> d.cell().equals(new CellPos(1, 0))).count());
    }

    @Test
    void borrowedSpotsMayShareACellButStayEightBlocksApart() {
        Flat terrain = new Flat(wallAlongX(new int[] {7, 9, 8}, new int[] {18, 20, 8}, new int[] {28, 30, 8}, new int[] {55, 57, 8}));

        List<DoorPos> shared = doors(SafeRoomDoorPlanner.plan(1, terrain, row(4), Set.of())).stream()
                .filter(d -> d.cell().equals(new CellPos(1, 0))).toList();

        assertEquals(2, shared.size());
        assertTrue(Math.abs(shared.get(0).x() - shared.get(1).x()) >= SafeRoomDoorPlanner.BORROWED_SPACING_BLOCKS);
    }

    @Test
    void aFloorWithoutAnyWallSpotFailsLoudly() {
        Flat terrain = new Flat(columns());

        assertThrows(IllegalStateException.class, () -> SafeRoomDoorPlanner.plan(1, terrain, row(6), Set.of()));
    }

    @Test
    void theSamePlanComesOutForTheSameLayout() {
        Floor f = floor(FloorSpec.ALL.get(0), 7);
        assertEquals(f.entrances(), planned(f.spec(), 7).entrances());
    }

    @Test
    void whenBossClearanceLeavesFewRoomsDoorsRelaxTheirSpacingInsteadOfComingUpShort() {
        for (FloorSpec spec : FloorSpec.ALL) {
            for (long seed = 0; seed < 60; seed++) {
                Floor f = floor(spec, seed);
                Set<CellPos> crowded = f.layout().cells().stream().limit(1).map(Cell::pos).collect(Collectors.toSet());
                assertTrue(SafeRoomDoorPlanner.plan(spec.floor(), f.layout(), crowded).size() >= 4);
            }
        }
    }

    @Test
    void aFloorWithNoRoomForFourDoorsFailsLoudly() {
        Floor f = floor(FloorSpec.ALL.get(0), 1);
        Set<CellPos> everywhere = f.layout().cells().stream().map(Cell::pos).collect(Collectors.toSet());

        assertThrows(IllegalStateException.class,
                () -> SafeRoomDoorPlanner.plan(f.spec().floor(), f.layout(), everywhere));
    }

    @Test
    void doorCellsAreTheCellsContainingThem() {
        assertEquals(new CellPos(-1, 1), new DoorPos(1, -1, 65, 16, DoorFacing.NORTH).cell());
    }
}
