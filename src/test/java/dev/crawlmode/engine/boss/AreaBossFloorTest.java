package dev.crawlmode.engine.boss;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.crawlmode.engine.faction.Bodies;
import dev.crawlmode.engine.faction.Domain;
import dev.crawlmode.engine.faction.FactionAreas;
import dev.crawlmode.engine.faction.PlannedSpawn;
import dev.crawlmode.engine.faction.Rank;
import dev.crawlmode.engine.faction.SpawnPlanner;
import dev.crawlmode.engine.floorgen.ArrivalPlanner;
import dev.crawlmode.engine.floorgen.Cell;
import dev.crawlmode.engine.floorgen.CellPos;
import dev.crawlmode.engine.floorgen.Entrance;
import dev.crawlmode.engine.floorgen.FloorLayout;
import dev.crawlmode.engine.floorgen.FloorSpec;
import dev.crawlmode.engine.floorgen.FloorTemplate;
import dev.crawlmode.engine.floorgen.Gate;
import dev.crawlmode.engine.floorgen.SafeRoomDoorPlanner;
import dev.crawlmode.engine.floorgen.TemplateLibrary;
import java.time.Duration;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.LongStream;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class AreaBossFloorTest {
    private static final int SEEDS = 60;
    private static final UUID CRAWLER = UUID.randomUUID();
    private static final Bosses BOSSES = DomainFixture.bosses();

    private record Planned(FloorLayout layout, FactionAreas areas, BossPlan plan) {
        Set<CellPos> bossCells() {
            return plan.placements().stream().map(p -> CellPos.containing(p.x(), p.z())).collect(Collectors.toSet());
        }

        BossEncounter encounter() {
            return new BossEncounter(layout, areas, plan);
        }
    }

    private static List<Planned> floors(int templatesOfFloor, int stairwells, int most) {
        FloorSpec spec = DomainFixture.spec(stairwells, most);
        TemplateLibrary library = TemplateLibrary.shipped(FloorSpec.forFloor(templatesOfFloor).orElseThrow());
        return LongStream.range(0, SEEDS).mapToObj(seed -> planned(seed, library, spec)).toList();
    }

    private static Planned planned(long seed, TemplateLibrary library, FloorSpec spec) {
        FloorLayout layout = FloorLayout.generate(seed, library, spec, DomainFixture.seatParents());
        FactionAreas areas = DomainFixture.areas();
        return new Planned(layout, areas,
                BossPlan.generate(layout, areas, DomainFixture.factions(), BOSSES, Bodies::of, seed));
    }

    private static final List<Planned> HALLS = floors(1, 5, 6);
    private static final List<Planned> RUINS = floors(3, 3, 3);

    private static List<Planned> both() {
        return Stream.concat(HALLS.stream(), RUINS.stream()).toList();
    }

    @Test
    void theSeatsAreLeavesBehindASectionOfAVassal() {
        for (Planned floor : both()) {
            assertEquals(DomainFixture.SECTIONS, floor.layout().areaCount());
            for (Domain domain : floor.areas().domains()) {
                int seat = floor.areas().seatOf(domain);
                Gate gate = floor.layout().gates().stream().filter(g -> g.area() == seat).findFirst().orElseThrow();
                assertTrue(floor.layout().gates().stream().noneMatch(g -> g.parentArea() == seat));
                assertTrue(domain.factions().contains(floor.areas().factionOf(gate.parentArea()).orElseThrow().id()));
            }
        }
    }

    @Test
    void threeWaysAreOpenFromTheStartAndNoSectionIsFarFromIt() {
        for (Planned floor : both()) {
            long gated = floor.layout().gates().size();
            assertTrue(DomainFixture.SECTIONS - 1 - gated >= 3);
            assertTrue(gated > floor.areas().domains().size());
            assertTrue(floor.layout().cells().stream()
                    .allMatch(cell -> Math.abs(cell.pos().x()) <= 22 && Math.abs(cell.pos().z()) <= 22));
        }
    }

    @Test
    void aSeatOpensOnlyAfterItsLastVassalAndEveryBossCanBeBeaten() {
        for (Planned floor : both()) {
            BossEncounter encounter = floor.encounter();
            Set<String> dead = new HashSet<>();
            boolean progress = true;
            while (progress) {
                progress = false;
                for (BossPlacement boss : floor.plan().placements()) {
                    if (!dead.contains(boss.def().id()) && encounter.reachableAreas().contains(boss.area())) {
                        assertTrue(boss.def().kind() == BossKind.FACTION || dead.containsAll(boss.def().factions()));
                        encounter.onBossKilled(boss.def().id(), CRAWLER);
                        dead.add(boss.def().id());
                        progress = true;
                    }
                }
            }
            assertEquals(7, dead.size());
        }
    }

    @Test
    void theAreaBossStandsInARoomOfItsSeatAndNoFactionBossDoes() {
        for (Planned floor : both()) {
            for (BossPlacement boss : floor.plan().placements()) {
                Cell cell = floor.layout().cell(CellPos.containing(boss.x(), boss.z())).orElseThrow();
                assertEquals(FloorTemplate.Role.ROOM, cell.template().role());
                assertEquals(boss.def().kind() == BossKind.AREA, floor.areas().domainOf(cell.area()).isPresent());
            }
        }
    }

    @Test
    void noStairwellStandsInASeat() {
        for (Planned floor : both()) {
            assertTrue(floor.layout().stairwells().stream()
                    .allMatch(well -> floor.areas().domainOf(floor.layout().cell(well.cell()).orElseThrow().area()).isEmpty()));
            assertTrue(floor.layout().stairwells().stream()
                    .anyMatch(well -> floor.layout().cell(well.cell()).orElseThrow().area() == 0));
        }
    }

    @Test
    void oneDoorPerSectionButOneAndTwoOfThemWithoutAGate() {
        for (Planned floor : both()) {
            List<Entrance> doors = SafeRoomDoorPlanner.plan(1, floor.layout(), floor.bossCells());
            Set<CellPos> open = reachedWithoutAGate(floor.layout());
            assertEquals(8, doors.size());
            assertTrue(doors.stream().filter(door -> open.contains(door.door().cell())).count() >= 2);
        }
    }

    private static Set<CellPos> reachedWithoutAGate(FloorLayout layout) {
        Set<CellPos> gates = layout.gates().stream().map(Gate::cell).collect(Collectors.toSet());
        Set<CellPos> reached = new HashSet<>();
        Deque<CellPos> edge = new ArrayDeque<>(List.of(layout.spawn().cell()));
        while (!edge.isEmpty()) {
            CellPos at = edge.pop();
            if (!gates.contains(at) && reached.add(at)) {
                layout.cell(at).orElseThrow().open().forEach(side -> edge.push(new CellPos(at.x() + side.dx, at.z() + side.dz)));
            }
        }
        return reached;
    }

    @Test
    void theRoomsOfASeatMixTheElitesAndShamansOfItsDomain() {
        Set<String> heldTheWilds = new HashSet<>();
        int elites = 0;
        int shamans = 0;
        for (Planned floor : HALLS) {
            Domain wilds = floor.areas().domains().get(1);
            for (Cell cell : floor.layout().cells()) {
                if (cell.area() == floor.areas().seatOf(wilds)) {
                    for (PlannedSpawn spawn : SpawnPlanner.forCell(cell, floor.areas(), Bodies::of, 7)) {
                        heldTheWilds.add(spawn.mob().factionId());
                        elites += spawn.mob().rank() == Rank.ELITE ? 1 : 0;
                        shamans += spawn.mob().rank() == Rank.SHAMAN ? 1 : 0;
                        assertFalse(spawn.mob().rank() == Rank.GRUNT);
                    }
                }
            }
        }
        assertEquals(Set.of("sour_llamas", "mash_grubs", "dune_dingoes"), heldTheWilds);
        assertEquals(3, (double) elites / shamans, 0.4);
    }

    @Test
    void theSameSeedGivesTheSameFloorAndPlanningIsQuick() {
        FloorSpec spec = DomainFixture.spec(5, 6);
        TemplateLibrary library = TemplateLibrary.shipped(FloorSpec.forFloor(1).orElseThrow());
        assertEquals(planned(3, library, spec).plan().placements(), planned(3, library, spec).plan().placements());
        long start = System.nanoTime();
        for (long seed = 100; seed < 110; seed++) {
            Planned floor = planned(seed, library, spec);
            SafeRoomDoorPlanner.plan(1, floor.layout(), floor.bossCells());
            ArrivalPlanner.plan(floor.layout(), floor.bossCells(), Set.of());
        }
        Duration each = Duration.ofNanos((System.nanoTime() - start) / 10);
        System.out.println("planning nine Sections takes " + each.toMillis() + " ms");
        assertTrue(each.toMillis() < 1000, each.toString());
    }

    @Test
    void theEncounterTellsWhoStillGuardsASeatAndOnlyOnce() {
        Planned floor = HALLS.getFirst();
        BossEncounter encounter = floor.encounter();
        Gate seat = floor.layout().gates().stream().filter(g -> floor.areas().domainOf(g.area()).isPresent()).findFirst().orElseThrow();
        List<String> vassals = floor.areas().domainOf(seat.area()).orElseThrow().factions();

        assertEquals(vassals.size(), encounter.approaches(CRAWLER, seat.cell()).orElseThrow().standing().size());
        assertTrue(encounter.approaches(CRAWLER, seat.cell()).isEmpty());
        BossEncounter restored = floor.encounter();
        restored.restore(encounter.snapshot());
        assertTrue(restored.approaches(CRAWLER, seat.cell()).isEmpty());

        for (int i = 0; i < vassals.size(); i++) {
            BossKill kill = encounter.onBossKilled(vassals.get(i), CRAWLER).orElseThrow();
            boolean last = i == vassals.size() - 1;
            assertEquals(vassals.size() - 1 - i, kill.seat().orElseThrow().standing().size());
            assertEquals(last, kill.openedGates().contains(seat));
            assertEquals(!last, encounter.isGateClosed(seat));
        }
        restored.restore(encounter.snapshot());
        assertFalse(restored.isGateClosed(seat));
    }
}
