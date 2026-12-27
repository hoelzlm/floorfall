package dev.crawlmode.engine.floorgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.crawlmode.engine.boss.BossPlan;
import dev.crawlmode.engine.boss.Bosses;
import dev.crawlmode.engine.faction.Bodies;
import dev.crawlmode.engine.faction.FactionAreas;
import dev.crawlmode.engine.faction.Factions;
import dev.crawlmode.engine.faction.PlannedSpawn;
import dev.crawlmode.engine.faction.SpawnPlanner;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.LongStream;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

class ArrivalPlannerTest {
    private static final int SEEDS = 100;
    private static final Factions FACTIONS = Factions.shipped();
    private static final Map<FloorSpec, List<Planned>> PLANS = new HashMap<>();

    private record Planned(long seed, FloorLayout layout, FactionAreas areas, Set<CellPos> lairs, Set<CellPos> doors, List<SpawnPoint> slots) {
        Cell cellOf(SpawnPoint slot) {
            return layout.cell(slot.cell()).orElseThrow();
        }
    }

    static Stream<FloorSpec> floors() {
        return FloorSpec.ALL.stream();
    }

    private static List<Planned> plans(FloorSpec spec) {
        return PLANS.computeIfAbsent(spec, ArrivalPlannerTest::planned);
    }

    private static List<Planned> planned(FloorSpec spec) {
        TemplateLibrary library = TemplateLibrary.shipped(spec);
        return LongStream.range(0, SEEDS).mapToObj(seed -> plan(spec, library, seed)).toList();
    }

    private static Planned plan(FloorSpec spec, TemplateLibrary library, long seed) {
        FloorLayout layout = FloorLayout.generate(seed, library, spec);
        FactionAreas areas = FactionAreas.assign(FACTIONS.forFloor(spec.floor()), layout.areaCount());
        Set<CellPos> lairs = BossPlan.generate(layout, areas, FACTIONS.forFloor(spec.floor()), Bosses.shipped(FACTIONS), Bodies::of, seed)
                .placements().stream().map(boss -> CellPos.containing(boss.x(), boss.z())).collect(Collectors.toSet());
        Set<CellPos> doors = SafeRoomDoorPlanner.plan(spec.floor(), layout, lairs).stream().map(entrance -> entrance.door().cell())
                .collect(Collectors.toSet());
        return new Planned(seed, layout, areas, lairs, doors, ArrivalPlanner.plan(layout, lairs, doors));
    }

    @ParameterizedTest
    @MethodSource("floors")
    void tenPartiesNeverShareARoom(FloorSpec spec) {
        for (Planned planned : plans(spec)) {
            assertEquals(10, planned.slots().stream().map(SpawnPoint::cell).distinct().count(), "seed " + planned.seed());
        }
    }

    @ParameterizedTest
    @MethodSource("floors")
    void theFirstThreePartiesStandInThreeSectionsWellApart(FloorSpec spec) {
        for (Planned planned : plans(spec)) {
            List<SpawnPoint> first = planned.slots().subList(0, 3);
            assertEquals(3, first.stream().map(slot -> planned.cellOf(slot).area()).distinct().count(), "seed " + planned.seed());
            for (SpawnPoint one : first) {
                for (SpawnPoint other : first) {
                    assertTrue(one.equals(other) || Math.hypot(one.x() - other.x(), one.z() - other.z()) >= 112, "seed " + planned.seed());
                }
            }
        }
    }

    @ParameterizedTest
    @MethodSource("floors")
    void aPartyArrivesOnDryFirmGroundWithoutStageMachineryOrTrains(FloorSpec spec) {
        for (Planned planned : plans(spec)) {
            for (SpawnPoint slot : planned.slots()) {
                Cell cell = planned.cellOf(slot);
                FloorTemplate room = cell.template();
                String where = "seed " + planned.seed() + " " + room.name();
                TemplateBlock ground = planned.layout().blockAt(slot.x(), slot.y() - 1, slot.z()).orElseThrow();
                assertFalse(ground.isWater() || ground.isHarmful(), where);
                assertTrue(planned.layout().blockAt(slot.x(), slot.y(), slot.z()).isEmpty(), where);
                assertTrue(planned.layout().blockAt(slot.x(), slot.y() + 1, slot.z()).isEmpty(), where);
                assertTrue(room.track().isEmpty() && room.heaters().isEmpty() && room.tide().isEmpty() && room.otherScene().isEmpty()
                        && room.props(Prop.FOOTLIGHT_FIRST).isEmpty() && room.props(Prop.FOOTLIGHT_SECOND).isEmpty(), where);
            }
        }
    }

    @ParameterizedTest
    @MethodSource("floors")
    void anArrivalIsNoStairwellNoLairAndHasNoSafeRoomDoor(FloorSpec spec) {
        for (Planned planned : plans(spec)) {
            for (SpawnPoint slot : planned.slots()) {
                assertFalse(planned.cellOf(slot).template().role() == FloorTemplate.Role.STAIRWELL_ROOM
                        || planned.lairs().contains(slot.cell()) || planned.doors().contains(slot.cell()), "seed " + planned.seed());
            }
        }
    }

    @ParameterizedTest
    @MethodSource("floors")
    void everyArrivalLeadsToAStairwellWithoutAGate(FloorSpec spec) {
        for (Planned planned : plans(spec)) {
            Set<Integer> gated = planned.layout().gates().stream().map(Gate::area).collect(Collectors.toSet());
            SpawnPoint start = planned.slots().getFirst();
            Set<List<Integer>> walked = FootWalk.from(planned.layout(), List.of(start.x(), start.y(), start.z()), 1);
            Stairwell well = planned.layout().stairwells().stream()
                    .filter(found -> planned.layout().cell(found.cell()).orElseThrow().area() == 0).findFirst().orElseThrow();
            Set<List<Integer>> down = FootWalk.fromSpawn(planned.layout());
            assertTrue(FootWalk.reaches(planned.layout(), down, well.x(), well.y(), well.z()), "seed " + planned.seed());
            for (SpawnPoint slot : planned.slots()) {
                assertFalse(gated.contains(planned.cellOf(slot).area()), "seed " + planned.seed());
                assertTrue(walked.contains(List.of(slot.x(), slot.y(), slot.z())), "seed " + planned.seed() + " " + slot);
            }
        }
    }

    @ParameterizedTest
    @MethodSource("floors")
    void tenMatesFindTenDryPlacesInTheRoomTheyArriveIn(FloorSpec spec) {
        for (Planned planned : plans(spec).subList(0, 30)) {
            for (SpawnPoint slot : planned.slots()) {
                List<SpawnPoint> places = ArrivalPlanner.placesAround(planned.layout(), slot);
                Set<List<Integer>> walked = FootWalk.from(planned.layout(), List.of(slot.x(), slot.y(), slot.z()), 1);
                String where = "seed " + planned.seed() + " " + slot + " " + planned.cellOf(slot).template().name();
                assertEquals(slot, places.getFirst(), where);
                assertEquals(10, Set.copyOf(places).size(), where);
                for (SpawnPoint place : places) {
                    assertEquals(slot.cell(), place.cell(), where);
                    assertFalse(planned.layout().isWet(place.x(), place.y() - 1, place.z()), where);
                    assertTrue(walked.contains(List.of(place.x(), place.y(), place.z())), where);
                }
            }
        }
    }

    @ParameterizedTest
    @MethodSource("floors")
    void noMonsterStandsInOrInSightOfATakenArrival(FloorSpec spec) {
        for (Planned planned : plans(spec).subList(0, 20)) {
            ArrivalGuard guard = new ArrivalGuard(planned.layout(), planned.slots());
            for (Cell cell : planned.layout().cells()) {
                for (PlannedSpawn spawn : SpawnPlanner.forCell(cell, planned.areas(), planned.lairs(), guard, Bodies::of, planned.seed())) {
                    assertFalse(planned.slots().stream().anyMatch(slot -> slot.cell().equals(cell.pos())), "seed " + planned.seed());
                    assertFalse(guard.isSeenFrom(spawn.x(), spawn.z()), "seed " + planned.seed());
                }
            }
        }
    }

    @ParameterizedTest
    @MethodSource("floors")
    void theRoomsNextToATakenArrivalAreEmptyUnlessItIsAVillage(FloorSpec spec) {
        for (Planned planned : plans(spec).subList(0, 20)) {
            ArrivalGuard guard = new ArrivalGuard(planned.layout(), planned.slots());
            for (SpawnPoint slot : planned.slots()) {
                Cell room = planned.cellOf(slot);
                for (Side side : room.template().role() == FloorTemplate.Role.VILLAGE ? Set.<Side>of() : room.open()) {
                    Cell next = planned.layout().cell(new CellPos(room.pos().x() + side.dx, room.pos().z() + side.dz)).orElseThrow();
                    assertEquals(List.of(), SpawnPlanner.forCell(next, planned.areas(), planned.lairs(), guard, Bodies::of, planned.seed()));
                }
            }
        }
    }

    @ParameterizedTest
    @MethodSource("floors")
    void threePartiesFindNineInTenOfTheMonsters(FloorSpec spec) {
        for (Planned planned : plans(spec)) {
            assertTrue(10 * monsters(planned, 3) >= 9 * monsters(planned, 1), "seed " + planned.seed());
        }
    }

    private static int monsters(Planned planned, int parties) {
        ArrivalGuard guard = new ArrivalGuard(planned.layout(), planned.slots().subList(0, parties));
        return planned.layout().cells().stream().mapToInt(cell -> SpawnPlanner.forCell(cell, planned.areas(), planned.lairs(), guard,
                Bodies::of, planned.seed()).size()).sum();
    }

    @ParameterizedTest
    @MethodSource("floors")
    void aCrawlerAloneMeetsTheSameMonstersAsEver(FloorSpec spec) {
        for (Planned planned : plans(spec).subList(0, 20)) {
            ArrivalGuard guard = new ArrivalGuard(planned.layout(), planned.slots().subList(0, 1));
            for (Cell cell : planned.layout().cells()) {
                assertEquals(SpawnPlanner.forCell(cell, planned.areas(), planned.lairs(), Bodies::of, planned.seed()),
                        SpawnPlanner.forCell(cell, planned.areas(), planned.lairs(), guard, Bodies::of, planned.seed()));
            }
        }
    }

    @ParameterizedTest
    @MethodSource("floors")
    void aBossAlwaysKeepsASectionBehindAGate(FloorSpec spec) {
        TemplateLibrary library = TemplateLibrary.shipped(spec);
        for (long seed = 0; seed < SEEDS; seed++) {
            assertFalse(FloorLayout.generate(seed, library, spec).gates().isEmpty(), "seed " + seed);
        }
    }

    @ParameterizedTest
    @MethodSource("floors")
    void everyArrivalKeepsHalfARoomFromEveryLair(FloorSpec spec) {
        for (Planned planned : plans(spec)) {
            for (SpawnPoint slot : planned.slots()) {
                for (CellPos lair : planned.lairs()) {
                    double across = Math.max(0, Math.max(lair.originX() - slot.x(), slot.x() + 1 - lair.originX() - FloorTemplate.SIZE));
                    double along = Math.max(0, Math.max(lair.originZ() - slot.z(), slot.z() + 1 - lair.originZ() - FloorTemplate.SIZE));
                    assertTrue(Math.hypot(across, along) >= 8, "seed " + planned.seed() + " " + slot + " near the Lair in " + lair);
                }
            }
        }
    }

    @Test
    void theFirstArrivalIsTheMiddleOfTheStart() {
        FloorSpec spec = FloorSpec.ALL.getFirst();
        assertEquals(new SpawnPoint(8, FloorLayout.FLOOR_Y + 1, 8), plan(spec, TemplateLibrary.shipped(spec), 7).slots().getFirst());
    }
}
