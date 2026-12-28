package dev.crawlmode.engine.floorgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.crawlmode.engine.DoorPos;
import dev.crawlmode.engine.boss.BossPlacement;
import dev.crawlmode.engine.boss.BossPlan;
import dev.crawlmode.engine.boss.Bosses;
import dev.crawlmode.engine.cold.BlastFreeze;
import dev.crawlmode.engine.faction.Bodies;
import dev.crawlmode.engine.faction.Domain;
import dev.crawlmode.engine.faction.FactionAreas;
import dev.crawlmode.engine.faction.Factions;
import dev.crawlmode.engine.faction.PlannedSpawn;
import dev.crawlmode.engine.faction.SpawnPlanner;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class FloorSevenTest {
    private static final FloorSpec SPEC = FloorSpec.forFloor(7).orElseThrow();
    private static final TemplateLibrary LIBRARY = TemplateLibrary.shipped(SPEC);
    private static final Factions FACTIONS = Factions.shipped();
    private static final Bosses BOSSES = Bosses.shipped(FACTIONS);
    private static final int LAIR_PLANE = 8;
    private static final int SEEDS = 100;
    private static final int STEPS_TO_WARMTH = 12;

    @Test
    void theFloorBorrowsNothing() {
        assertFalse(SPEC.borrowed());
    }

    @Test
    void coldStorageHasEighteenTemplatesOfItsOwn() {
        assertEquals(18, Stream.of(LIBRARY.villages(), LIBRARY.rooms(), LIBRARY.corridors()).mapToInt(List::size).sum());
        assertTrue(LIBRARY.villages().size() >= 3 && LIBRARY.rooms().size() >= 6);
        assertTrue(LIBRARY.corridors().size() >= 3);
    }

    @Test
    void theFloorHasNineSectionsAndBothDomainsHaveASeat() {
        for (long seed = 0; seed < SEEDS; seed++) {
            FloorLayout layout = FloorLayout.generate(seed, LIBRARY, SPEC);
            FactionAreas areas = FactionAreas.assign(FACTIONS.forFloor(7), layout.areaCount());
            assertEquals(List.of("cold_walk_in", "cold_loading_dock"), areas.domains().stream().map(Domain::id).toList());
            BossPlan plan = BossPlan.generate(layout, areas, FACTIONS.forFloor(7), BOSSES, Bodies::of, seed);
            assertEquals(7, plan.placements().stream().map(boss -> CellPos.containing(boss.x(), boss.z())).distinct().count(), "seed " + seed);
        }
    }

    @Test
    void noMonsterLivesInAWarmHallOrOnTheLoadingDock() {
        for (long seed = 0; seed < SEEDS; seed++) {
            FloorLayout layout = FloorLayout.generate(seed, LIBRARY, SPEC);
            assertTrue(layout.isVillage(layout.spawn().x(), layout.spawn().z()));
            FactionAreas areas = FactionAreas.assign(FACTIONS.forFloor(7), layout.areaCount());
            Set<String> holders = new HashSet<>();
            for (Cell cell : layout.cells()) {
                List<PlannedSpawn> spawns = SpawnPlanner.forCell(cell, areas, Bodies::of, seed);
                assertTrue(cell.template().role() != FloorTemplate.Role.VILLAGE || spawns.isEmpty(), "seed " + seed + " " + cell);
                spawns.forEach(spawn -> holders.add(spawn.mob().factionId()));
            }
            assertEquals(FACTIONS.forFloor(7).size(), holders.size(), "seed " + seed);
        }
    }

    @Test
    void whoeverStandsInARoomThatFreezesReachesAHeaterInTime() {
        List<String> trapped = new ArrayList<>();
        assertTrue(LIBRARY.rooms().stream().allMatch(room -> room.heaters().size() >= 2));
        for (long seed = 0; seed < SEEDS; seed++) {
            FloorLayout bare = FloorLayout.generate(seed, LIBRARY, SPEC);
            FloorLayout layout = bare.with(SafeRoomDoorPlanner.plan(7, bare, Set.of()), FloorStyle.shipped(SPEC));
            Set<List<Integer>> reached = FootWalk.fromSpawn(layout);
            for (Cell cell : layout.cells()) {
                if (cell.template().heaters().isEmpty()) {
                    continue;
                }
                Set<List<Integer>> inside = reached.stream().filter(at -> CellPos.containing(at.get(0), at.get(2)).equals(cell.pos()))
                        .collect(Collectors.toSet());
                Set<List<Integer>> late = new HashSet<>(inside);
                late.removeAll(warmedUpWithin(STEPS_TO_WARMTH, cell, inside));
                String where = "seed " + seed + " " + cell.template().name() + " ";
                late.forEach(at -> trapped.add(where + Math.floorMod(at.get(0), 16) + " " + at.get(1) + " " + Math.floorMod(at.get(2), 16)));
            }
        }
        assertEquals(List.of(), trapped.stream().limit(40).toList());
    }

    private static Set<List<Integer>> warmedUpWithin(int steps, Cell cell, Set<List<Integer>> inside) {
        Set<List<Integer>> near = inside.stream().filter(at -> BlastFreeze.isWarm(cell.pos(), cell.template().heaters(),
                at.get(0) + 0.5, at.get(1) - FloorLayout.FLOOR_Y, at.get(2) + 0.5)).collect(Collectors.toSet());
        for (int step = 0; step < steps; step++) {
            Set<List<Integer>> next = new HashSet<>(near);
            for (List<Integer> at : near) {
                for (Side side : Side.values()) {
                    for (int up = -1; up <= 4; up++) {
                        List<Integer> from = List.of(at.get(0) + side.dx, at.get(1) + up, at.get(2) + side.dz);
                        if (inside.contains(from)) {
                            next.add(from);
                        }
                    }
                }
            }
            near = next;
        }
        return near;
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
            FactionAreas areas = FactionAreas.assign(FACTIONS.forFloor(7), layout.areaCount());
            BossPlan plan = BossPlan.generate(layout, areas, FACTIONS.forFloor(7), BOSSES, Bodies::of, seed);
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
            for (DoorPos door : SafeRoomDoorPlanner.plan(7, layout, bosses).stream().map(Entrance::door).toList()) {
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
