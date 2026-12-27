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
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class FloorEightTest {
    private static final FloorSpec SPEC = FloorSpec.forFloor(8).orElseThrow();
    private static final TemplateLibrary LIBRARY = TemplateLibrary.shipped(SPEC);
    private static final Factions FACTIONS = Factions.shipped();
    private static final Bosses BOSSES = Bosses.shipped(FACTIONS);
    private static final int LAIR_PLANE = 8;
    private static final int SEEDS = 100;
    private static final int JUMP = 12;
    private static final List<List<Integer>> DOORS = Stream.of(List.of(8, 0), List.of(8, 15), List.of(0, 8), List.of(15, 8))
            .map(door -> List.of(door.get(0), FloorLayout.FLOOR_Y + 1, door.get(1))).toList();

    @Test
    void theBacklotHasSeventeenTemplatesOfItsOwnAndBorrowsNothing() {
        assertFalse(SPEC.borrowed());
        assertEquals(17, Stream.of(LIBRARY.villages(), LIBRARY.rooms(), LIBRARY.corridors()).mapToInt(List::size).sum());
        assertTrue(LIBRARY.villages().size() >= 3 && LIBRARY.rooms().size() >= 6);
        assertTrue(LIBRARY.corridors().size() >= 3);
    }

    @Test
    void noMonsterLivesOnTheStudioLot() {
        for (long seed = 0; seed < SEEDS; seed++) {
            FloorLayout layout = FloorLayout.generate(seed, LIBRARY, SPEC);
            assertTrue(layout.isVillage(layout.spawn().x(), layout.spawn().z()));
            FactionAreas areas = FactionAreas.assign(FACTIONS.forFloor(8), layout.areaCount());
            Set<String> holders = new HashSet<>();
            for (Cell cell : layout.cells()) {
                List<PlannedSpawn> spawns = SpawnPlanner.forCell(cell, areas, Bodies::of, seed);
                assertTrue(cell.template().role() != FloorTemplate.Role.VILLAGE || spawns.isEmpty(), "seed " + seed + " " + cell);
                spawns.forEach(spawn -> holders.add(spawn.mob().factionId()));
            }
            assertEquals(FACTIONS.forFloor(8).size(), holders.size(), "seed " + seed);
        }
    }

    private static FloorLayout alone(FloorTemplate room) {
        CellPos pos = new CellPos(0, 0);
        return FloorLayout.assemble(1, Map.of(pos, new Cell(pos, 0, EnumSet.allOf(Side.class), room)), List.of(), List.of());
    }

    private static List<FloorTemplate> stages() {
        return LIBRARY.rooms().stream().filter(room -> room.otherScene().isPresent()).toList();
    }

    @Test
    void noPropFallsIntoTheVoidOrTurnsIntoAGolem() {
        List<String> loose = Stream.of(LIBRARY.villages(), LIBRARY.rooms(), LIBRARY.corridors(), LIBRARY.stairwellRooms()).flatMap(List::stream)
                .flatMap(template -> template.paletteBlocks().stream()
                        .filter(id -> id.matches("minecraft:((red_)?sand|gravel|anvil|carved_pumpkin|jack_o_lantern|.*_concrete_powder)(\\[.*)?"))
                        .map(id -> template.name() + " " + id)).toList();
        assertEquals(List.of(), loose);
    }

    private static FloorLayout withEverySetChanged(FloorLayout layout) {
        Map<CellPos, Cell> cells = layout.cells().stream().collect(Collectors.toMap(Cell::pos,
                cell -> new Cell(cell.pos(), cell.area(), cell.open(), cell.template().otherScene().orElse(cell.template()))));
        return FloorLayout.assemble(layout.areaCount(), cells, layout.stairwells(), layout.gates());
    }

    @Test
    void aStageIsCrossedOnFootFromDoorToDoorInBothOfItsScenes() {
        assertEquals(3, stages().size());
        for (FloorTemplate stage : stages()) {
            for (FloorTemplate scene : List.of(stage, stage.otherScene().orElseThrow())) {
                FloorLayout room = alone(scene);
                assertTrue(FootWalk.from(room, DOORS.getFirst(), 2).containsAll(DOORS), stage.name());
            }
        }
    }

    @Test
    void whoeverIsInAStageWhenItsSceneChangesWalksOutOfItFromWhereTheyStand() {
        List<String> trapped = new ArrayList<>();
        for (FloorTemplate stage : stages()) {
            FloorTemplate other = stage.otherScene().orElseThrow();
            for (List<FloorTemplate> change : List.of(List.of(stage, other), List.of(other, stage))) {
                FloorLayout after = alone(change.get(1));
                for (List<Integer> at : FootWalk.from(alone(change.get(0)), DOORS.getFirst(), 2)) {
                    int y = at.get(1);
                    while (after.blockAt(at.get(0), y - 1, at.get(2)).isEmpty()) {
                        y--;
                    }
                    if (!FootWalk.from(after, List.of(at.get(0), y, at.get(2)), JUMP).containsAll(DOORS)) {
                        trapped.add(stage.name() + " " + at);
                    }
                }
            }
        }
        assertEquals(List.of(), trapped.stream().limit(40).toList());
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
            FloorLayout bare = FloorLayout.generate(seed, LIBRARY, SPEC);
            FactionAreas areas = FactionAreas.assign(FACTIONS.forFloor(8), bare.areaCount());
            BossPlan plan = BossPlan.generate(bare, areas, FACTIONS.forFloor(8), BOSSES, Bodies::of, seed);
            Set<CellPos> bosses = plan.placements().stream().map((BossPlacement at) -> CellPos.containing(at.x(), at.z()))
                    .collect(Collectors.toSet());
            List<Entrance> entrances = SafeRoomDoorPlanner.plan(8, bare, bosses);
            FloorLayout layout = bare.with(entrances, FloorStyle.shipped(SPEC));
            Set<List<Integer>> reached = FootWalk.fromSpawn(layout);
            Set<List<Integer>> later = FootWalk.fromSpawn(withEverySetChanged(layout));
            Set<CellPos> cells = reached.stream().map(at -> CellPos.containing(at.get(0), at.get(2))).collect(Collectors.toSet());
            String where = "seed " + seed + " ";
            layout.cells().stream().filter(cell -> !cells.contains(cell.pos())).forEach(cell -> unreached.add(where + cell));
            layout.stairwells().stream().filter(well -> !reached.contains(List.of(well.x(), well.y(), well.z())) || !later.contains(List.of(well.x(), well.y(), well.z())))
                    .forEach(well -> unreached.add(where + well));
            for (Gate gate : layout.gates()) {
                int x = gate.cell().originX() + LAIR_PLANE;
                int z = gate.cell().originZ() + LAIR_PLANE;
                List<Integer> lair = List.of(x, FloorLayout.FLOOR_Y + 1, z);
                if (!reached.contains(lair) || !later.contains(lair)) {
                    unreached.add(where + gate);
                }
            }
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
            for (DoorPos door : entrances.stream().map(Entrance::door).toList()) {
                if (!FootWalk.reaches(layout, reached, door.frontX(), door.y(), door.frontZ())
                        || !FootWalk.reaches(layout, later, door.frontX(), door.y(), door.frontZ())) {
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
