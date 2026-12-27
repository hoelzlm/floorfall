package dev.crawlmode.engine.floorgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.crawlmode.engine.DoorPos;
import dev.crawlmode.engine.boss.BossPlacement;
import dev.crawlmode.engine.boss.BossPlan;
import dev.crawlmode.engine.boss.Bosses;
import dev.crawlmode.engine.faction.Bodies;
import dev.crawlmode.engine.faction.FactionAreas;
import dev.crawlmode.engine.faction.Factions;
import dev.crawlmode.engine.faction.PlannedSpawn;
import dev.crawlmode.engine.faction.SpawnPlanner;
import dev.crawlmode.engine.train.TrainLine;
import dev.crawlmode.engine.train.TrainLines;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class FloorFourTest {
    private static final FloorSpec SPEC = FloorSpec.forFloor(4).orElseThrow();
    private static final TemplateLibrary LIBRARY = TemplateLibrary.shipped(SPEC);
    private static final Factions FACTIONS = Factions.shipped();
    private static final Bosses BOSSES = Bosses.shipped(FACTIONS);
    private static final int LAIR_PLANE = 8;
    private static final int SEEDS = 100;
    private static final int STEPS_TO_SAFETY = 7;

    @Test
    void theNightLineHasSeventeenTemplatesOfItsOwnAndBorrowsNothing() {
        assertFalse(SPEC.borrowed());
        assertEquals(17, Stream.of(LIBRARY.villages(), LIBRARY.rooms(), LIBRARY.corridors()).mapToInt(List::size).sum());
        assertTrue(LIBRARY.villages().size() >= 3 && LIBRARY.rooms().size() >= 6);
        assertTrue(LIBRARY.corridors().size() >= 3);
    }

    @Test
    void noMonsterLivesInAStationOrOnTheArrivalPlatform() {
        for (long seed = 0; seed < SEEDS; seed++) {
            FloorLayout layout = FloorLayout.generate(seed, LIBRARY, SPEC);
            assertTrue(layout.isVillage(layout.spawn().x(), layout.spawn().z()));
            FactionAreas areas = FactionAreas.assign(FACTIONS.forFloor(4), layout.areaCount());
            Set<String> holders = new HashSet<>();
            for (Cell cell : layout.cells()) {
                List<PlannedSpawn> spawns = SpawnPlanner.forCell(cell, areas, Bodies::of, seed);
                assertTrue(cell.template().role() != FloorTemplate.Role.VILLAGE || spawns.isEmpty(), "seed " + seed + " " + cell);
                spawns.forEach(spawn -> holders.add(spawn.mob().factionId()));
            }
            assertEquals(FACTIONS.forFloor(4).size(), holders.size(), "seed " + seed);
        }
    }

    @Test
    void whoStandsOnATrackIsAlwaysAFewStepsFromAPlaceBesideIt() {
        List<String> trapped = new ArrayList<>();
        int lines = 0;
        for (long seed = 0; seed < SEEDS; seed++) {
            FloorLayout bare = FloorLayout.generate(seed, LIBRARY, SPEC);
            FloorLayout layout = bare.with(SafeRoomDoorPlanner.plan(4, bare, Set.of()), FloorStyle.shipped(SPEC));
            Set<List<Integer>> reached = FootWalk.fromSpawn(layout);
            for (TrainLine line : TrainLines.through(layout.cells(), Set.of())) {
                lines++;
                Set<List<Integer>> safe = reached.stream().filter(at -> layout.cellAt(at.get(0), at.get(2)).map(Cell::pos).filter(line.cells()::contains)
                        .isPresent() && !line.isOnTrack(at.get(0) + 0.5, at.get(2) + 0.5)).collect(Collectors.toSet());
                String where = "seed " + seed + " ";
                reached.stream().filter(at -> line.isOnTrack(at.get(0) + 0.5, at.get(2) + 0.5) && at.get(1) == FloorLayout.FLOOR_Y + 1)
                        .filter(at -> safe.stream().noneMatch(to -> Math.abs(to.get(0) - at.get(0)) + Math.abs(to.get(2) - at.get(2)) <= STEPS_TO_SAFETY))
                        .forEach(at -> trapped.add(where + at + " " + layout.cellAt(at.get(0), at.get(2)).orElseThrow().template().name()));
            }
        }
        assertTrue(lines > SEEDS, "only " + lines + " lines on " + SEEDS + " Floors");
        assertEquals(List.of(), trapped.stream().limit(40).toList());
    }

    @Test
    void trainsKeepOutOfEveryLairAndRunOnNineSectionsWhileTheGatesAreShut() {
        for (long seed = 0; seed < SEEDS; seed++) {
            FloorLayout layout = FloorLayout.generate(seed, LIBRARY, SPEC);
            FactionAreas areas = FactionAreas.assign(FACTIONS.forFloor(4), layout.areaCount());
            BossPlan plan = BossPlan.generate(layout, areas, FACTIONS.forFloor(4), BOSSES, Bodies::of, seed);
            Set<CellPos> lairs = plan.placements().stream().map(boss -> CellPos.containing(boss.x(), boss.z()))
                    .collect(Collectors.toSet());
            assertEquals(FACTIONS.forFloor(4).size() + BOSSES.domainsOn(4).size(), lairs.size(), "seed " + seed);
            List<TrainLine> lines = TrainLines.through(layout.cells(), lairs);
            assertFalse(lines.isEmpty(), "seed " + seed + " has no train");
            assertTrue(lines.stream().flatMap(line -> line.cells().stream()).noneMatch(lairs::contains), "seed " + seed);
            Set<CellPos> gated = layout.gates().stream().map(Gate::cell).collect(Collectors.toSet());
            assertTrue(lines.stream().anyMatch(line -> line.cells().stream().noneMatch(gated::contains)),
                    "seed " + seed + " has no line that runs while the gates are shut");
        }
    }

    private static boolean comesOut(FloorLayout layout, Set<List<Integer>> reached, List<Integer> from) {
        Set<List<Integer>> seen = new HashSet<>();
        Deque<List<Integer>> todo = new ArrayDeque<>(List.of(from));
        while (!todo.isEmpty()) {
            List<Integer> at = todo.poll();
            if (reached.contains(at)) {
                return true;
            }
            if (seen.add(at) && layout.blockAt(at.get(0), at.get(1), at.get(2)).isEmpty()) {
                Stream.of(Side.values()).forEach(side -> todo.add(List.of(at.get(0) + side.dx, at.get(1), at.get(2) + side.dz)));
            }
        }
        return false;
    }

    @Test
    void everyRoomStairwellGateBossMonsterDoorAndTraderCanBeReachedOnFoot() {
        List<String> unreached = new ArrayList<>();
        for (long seed = 0; seed < SEEDS; seed++) {
            FloorLayout layout = FloorLayout.generate(seed, LIBRARY, SPEC);
            Set<List<Integer>> reached = FootWalk.fromSpawn(layout);
            Set<CellPos> cells = reached.stream().map(at -> CellPos.containing(at.get(0), at.get(2))).collect(Collectors.toSet());
            String where = "seed " + seed + " ";
            layout.cells().stream().filter(cell -> !cells.contains(cell.pos())).forEach(cell -> unreached.add(where + cell));
            layout.stairwells().stream().filter(well -> !reached.contains(List.of(well.x(), well.y(), well.z())))
                    .forEach(well -> unreached.add(where + well));
            for (Gate gate : layout.gates()) {
                int x = gate.cell().originX() + LAIR_PLANE;
                int z = gate.cell().originZ() + LAIR_PLANE;
                if (!reached.contains(List.of(x, FloorLayout.FLOOR_Y + 1, z))) {
                    unreached.add(where + gate);
                }
            }
            FactionAreas areas = FactionAreas.assign(FACTIONS.forFloor(4), layout.areaCount());
            BossPlan plan = BossPlan.generate(layout, areas, FACTIONS.forFloor(4), BOSSES, Bodies::of, seed);
            plan.placements().stream().filter(boss -> !reached.contains(List.of(boss.x(), boss.y(), boss.z())))
                    .forEach(boss -> unreached.add(where + boss.def().name() + " in " + layout.cellAt(boss.x(), boss.z()).orElseThrow()));
            for (Cell cell : layout.cells()) {
                for (PlannedSpawn spawn : SpawnPlanner.forCell(cell, areas, Bodies::of, seed)) {
                    if (!comesOut(layout, reached, List.of(spawn.x(), spawn.y(), spawn.z()))) {
                        unreached.add(where + spawn.mob().name() + " at " + Math.floorMod(spawn.x(), 16) + " " + spawn.y() + " "
                                + Math.floorMod(spawn.z(), 16) + " in " + cell.template().name());
                    }
                }
            }
            Set<CellPos> bosses = plan.placements().stream().map((BossPlacement at) -> CellPos.containing(at.x(), at.z()))
                    .collect(Collectors.toSet());
            for (DoorPos door : SafeRoomDoorPlanner.plan(4, layout, bosses).stream().map(Entrance::door).toList()) {
                if (!reached.contains(List.of(door.frontX(), door.y(), door.frontZ()))) {
                    unreached.add(where + door + " " + Math.floorMod(door.x(), 16) + " " + Math.floorMod(door.z(), 16) + " in " + layout.cellAt(door.x(), door.z()).orElseThrow().template().name());
                }
            }
            for (TraderSpot trader : TraderPlanner.plan(layout, List.of("trader"))) {
                if (Stream.of(Side.values()).noneMatch(side -> Stream.of(1, 2).anyMatch(steps -> reached.contains(
                        List.of(trader.x() + steps * side.dx, trader.y(), trader.z() + steps * side.dz))))) {
                    unreached.add(where + trader);
                }
            }
        }
        assertEquals(List.of(), unreached.stream().limit(40).toList());
    }
}
