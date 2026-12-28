package dev.crawlmode.engine.floorgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.crawlmode.engine.DataFileHostLineSource;
import dev.crawlmode.engine.HostLineSource;
import dev.crawlmode.engine.LootTier;
import dev.crawlmode.engine.content.DataFile;
import dev.crawlmode.engine.content.DataFormatException;
import dev.crawlmode.engine.faction.Domains;
import dev.crawlmode.engine.faction.Faction;
import dev.crawlmode.engine.faction.FactionAreas;
import dev.crawlmode.engine.faction.Factions;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class FloorSpecTest {
    private static TemplateLibrary library(FloorSpec spec) throws Exception {
        return TemplateLibrary.shipped(spec);
    }

    private static final String FLOOR = """
            name | The Attic
            areas | 4
            stairwells | 2 | 3
            levels | 5 | 9
            experience | 1.5
            coins | 2
            audience | 3
            least-box | silver
            """;

    private static String refusal(String text) {
        return assertThrows(DataFormatException.class, () -> FloorSpec.load(7, new DataFile("floor.txt", text))).getMessage();
    }

    @Test
    void aFloorIsReadFromItsFile() {
        assertEquals(new FloorSpec(7, "The Attic", 4, 2, 3, 5, 9, 1.5, 2, 3, LootTier.SILVER, false, false),
                FloorSpec.load(7, new DataFile("floor.txt", FLOOR)));
        assertTrue(FloorSpec.load(7, new DataFile("floor.txt", FLOOR + "borrowed")).borrowed());
        assertTrue(FloorSpec.load(7, new DataFile("floor.txt", FLOOR + "house")).house());
    }

    @Test
    void aMistakeInAFloorFileNamesItsLine() {
        assertEquals("floor.txt line 2: not a whole number of at least 1: 'four'", refusal(FLOOR.replace("areas | 4", "areas | four")));
        assertEquals("floor.txt line 3: the first number must not be above the second", refusal(FLOOR.replace("2 | 3", "3 | 2")));
        assertEquals("floor.txt line 5: not a number above 0: '0'", refusal(FLOOR.replace("1.5", "0")));
        assertEquals("floor.txt line 8: unknown tier 'wooden'", refusal(FLOOR.replace("silver", "wooden")));
        assertEquals("floor.txt line 9: 'areas' is already set", refusal(FLOOR + "areas | 3"));
        assertEquals("floor.txt line 9: unknown key 'mood'", refusal(FLOOR + "mood | grim"));
        assertEquals("floor.txt: missing 'coins'", refusal(FLOOR.replace("coins | 2\n", "")));
    }

    @Test
    void theCrawlHasNineFloorsWithNamesOfTheirOwn() {
        assertEquals(9, FloorSpec.ALL.size());
        assertEquals(9, FloorSpec.last().floor());
        assertEquals(9, FloorSpec.ALL.stream().map(FloorSpec::name).distinct().count());
    }

    @Test
    void everyFloorHasTwoDomainsFiveFactionsAndNineSections() {
        Factions factions = Factions.shipped();
        for (FloorSpec spec : FloorSpec.ALL) {
            List<Faction> onFloor = factions.forFloor(spec.floor());
            assertEquals(List.of(2, 5, 9), List.of(FactionAreas.assign(onFloor, spec.areas()).domains().size(), onFloor.size(),
                    spec.areas()), spec.name());
        }
    }

    @Test
    void deeperFloorsPayAtLeastAsWellAsTheOnesAbove() {
        for (int i = 1; i < FloorSpec.ALL.size(); i++) {
            FloorSpec above = FloorSpec.ALL.get(i - 1);
            FloorSpec here = FloorSpec.ALL.get(i);
            assertTrue(here.experienceFactor() >= above.experienceFactor() && here.coinsFactor() >= above.coinsFactor()
                    && here.audienceFactor() >= above.audienceFactor() && here.leastBox().compareTo(above.leastBox()) >= 0, here.name());
        }
    }

    @Test
    void everyFloorHasAllItsFilesAndItsOwnDimension() {
        for (FloorSpec spec : FloorSpec.ALL) {
            for (FloorFile file : FloorFile.values()) {
                assertFalse(file.of(spec).text().isBlank(), file + " of Floor " + spec.floor());
            }
            assertNotNull(FloorSpecTest.class.getResource("/data/crawlmode/dimension/floor_" + spec.floor() + ".json"), spec.name());
        }
    }

    @Test
    void theHostGreetsEveryArrivalBelowTheFirstFloor() {
        HostLineSource host = DataFileHostLineSource.shipped(bound -> 0);
        for (FloorSpec spec : FloorSpec.ALL.subList(1, FloorSpec.ALL.size())) {
            assertTrue(host.lineFor("arrival." + spec.floor()).isPresent(), spec.name());
        }
    }

    @Test
    void everyFloorHasRoomForItsStartItsFactionsAndItsSeats() {
        Factions factions = Factions.shipped();
        for (FloorSpec spec : FloorSpec.ALL) {
            assertTrue(spec.areas() >= 1 + factions.forFloor(spec.floor()).size() + Domains.shippedOn(spec.floor()).all().size(), spec.name());
        }
    }

    @Test
    void floorTwoHasTheAreasAndStairwellsOfItsData() throws Exception {
        FloorSpec two = FloorSpec.forFloor(2).orElseThrow();
        TemplateLibrary lib = library(two);
        for (long seed = 0; seed < 60; seed++) {
            FloorLayout layout = FloorLayout.generate(seed, lib, two);
            assertEquals(two.areas(), layout.areaCount());
            int wells = layout.stairwells().size();
            assertTrue(wells >= two.minStairwells() && wells <= two.maxStairwells(), "wells " + wells);
            assertTrue(layout.stairwells().stream().anyMatch(w -> layout.cell(w.cell()).orElseThrow().area() == 0),
                    "a Stairwell in the start area");
        }
    }

    @Test
    void floorSeedsAreOffsetFromTheWorldSeedAndFloorOneUsesItDirectly() {
        long world = 123_456_789L;
        assertEquals(world, FloorSpec.forFloor(1).orElseThrow().seedFor(world));
        assertEquals(world + FloorSpec.SEED_STRIDE, FloorSpec.forFloor(2).orElseThrow().seedFor(world));
        assertEquals(world + 2 * FloorSpec.SEED_STRIDE, FloorSpec.forFloor(3).orElseThrow().seedFor(world));
    }

    @Test
    void floorTwoIsBuiltOfIndustrialTemplatesNotMarble() throws Exception {
        TemplateLibrary two = library(FloorSpec.forFloor(2).orElseThrow());
        assertTrue(two.rooms().size() >= 3);
        assertTrue(two.corridors().size() >= 2);
        assertFalse(two.stairwellRooms().isEmpty());
        for (FloorTemplate t : two.rooms()) {
            String floor = t.blockAt(0, 0, 0, Set.of()).orElseThrow().blockId();
            assertFalse(floor.contains("diorite") || floor.contains("quartz"), floor);
        }
    }

    private static boolean walkable(FloorTemplate t, int x, int z) {
        for (int y = 1; y < t.height() - 1; y++) {
            if (passable(t, x, y, z) && passable(t, x, y + 1, z) && t.blockAt(x, y - 1, z, EnumSet.allOf(Side.class)).isPresent()) {
                return true;
            }
        }
        return false;
    }

    private static boolean passable(FloorTemplate t, int x, int y, int z) {
        return t.blockAt(x, y, z, EnumSet.allOf(Side.class))
                .map(b -> b.secret() || t.isSeal(x, y, z) || b.blockId().contains("_stairs")).orElse(true);
    }

    private static Set<Integer> reach(FloorTemplate t, int sx, int sz) {
        Set<Integer> seen = new HashSet<>();
        ArrayDeque<int[]> todo = new ArrayDeque<>();
        todo.add(new int[] {sx, sz});
        while (!todo.isEmpty()) {
            int[] p = todo.pop();
            if (p[0] < 0 || p[0] > 15 || p[1] < 0 || p[1] > 15 || !walkable(t, p[0], p[1]) || !seen.add(p[1] * 16 + p[0])) {
                continue;
            }
            todo.add(new int[] {p[0] + 1, p[1]});
            todo.add(new int[] {p[0] - 1, p[1]});
            todo.add(new int[] {p[0], p[1] + 1});
            todo.add(new int[] {p[0], p[1] - 1});
        }
        return seen;
    }

    @Test
    void everyTemplateJoinsAllItsDoors() throws Exception {
        for (FloorSpec spec : FloorSpec.ALL) {
            TemplateLibrary lib = library(spec);
            List<FloorTemplate> all = new ArrayList<>(lib.rooms());
            all.addAll(lib.corridors());
            all.addAll(lib.stairwellRooms());
            for (FloorTemplate t : all) {
                Set<Side> through = EnumSet.of(Side.NORTH, Side.SOUTH);
                boolean leadsOneWay = lib.corridors().contains(t) && t.lyingAlong(through) != t;
                Map<Side, int[]> doors = new EnumMap<>(Map.of(Side.NORTH, new int[] {7, 0}, Side.SOUTH, new int[] {7, 15}, Side.WEST, new int[] {0, 7},
                        Side.EAST, new int[] {15, 7}));
                if (leadsOneWay) {
                    assertTrue(reach(t.lyingAlong(through), 7, 0).contains(15 * 16 + 7), t.name() + " turned");
                    doors.keySet().removeAll(through);
                }
                if (t.standsAtTheHead()) {
                    doors.remove(t.front().opposite());
                }
                int[] first = doors.values().iterator().next();
                Set<Integer> seen = reach(t, first[0], first[1]);
                doors.forEach((side, door) -> assertTrue(seen.contains(door[1] * 16 + door[0]), t.name() + " door " + side));
            }
        }
    }

    @Test
    void nobodyCanWalkOffTheEdgeOfAFloor() throws Exception {
        for (FloorSpec spec : FloorSpec.ALL) {
            for (long seed = 0; seed < 10; seed++) {
                FloorLayout layout = FloorLayout.generate(seed, library(spec), spec);
                for (List<Integer> spot : FootWalk.fromSpawn(layout)) {
                    for (Side side : Side.values()) {
                        int x = spot.get(0) + side.dx;
                        int z = spot.get(2) + side.dz;
                        assertTrue(layout.cellAt(x, z).isPresent(), "Floor " + spec.floor() + " seed " + seed + " ends at " + spot);
                    }
                }
            }
        }
    }
}
