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
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class FloorFiveTest {
    private static final FloorSpec SPEC = FloorSpec.forFloor(5).orElseThrow();
    private static final TemplateLibrary LIBRARY = TemplateLibrary.shipped(SPEC);
    private static final Factions FACTIONS = Factions.shipped();
    private static final Bosses BOSSES = Bosses.shipped(FACTIONS);
    private static final Set<Side> ALL_SIDES = Set.of(Side.values());
    private static final int LAIR_PLANE = 8;
    private static final int SEEDS = 150;

    private static List<FloorTemplate> templates() {
        return Stream.of(LIBRARY.villages(), LIBRARY.rooms(), LIBRARY.corridors(), LIBRARY.stairwellRooms()).flatMap(List::stream).toList();
    }

    private static void wetCells(FloorTemplate template, WetCell check) {
        for (int y = -template.depth(); y < template.height(); y++) {
            for (int z = 0; z < FloorTemplate.SIZE; z++) {
                for (int x = 0; x < FloorTemplate.SIZE; x++) {
                    if (template.isWet(x, y, z)) {
                        check.at(x, y, z);
                    }
                }
            }
        }
    }

    private interface WetCell {
        void at(int x, int y, int z);
    }

    private static boolean holdsWater(FloorTemplate template, int x, int y, int z) {
        return template.isWet(x, y, z) || template.blockAt(x, y, z, ALL_SIDES).isPresent();
    }

    @Test
    void theArcadeHasAtLeastFourteenTemplatesOfEveryKind() {
        assertTrue(templates().size() >= 14);
        assertTrue(LIBRARY.villages().size() >= 3);
        assertTrue(LIBRARY.rooms().size() >= 6);
        assertTrue(LIBRARY.corridors().size() >= 3);
        assertTrue(LIBRARY.stairwellRooms().size() >= 2);
    }

    @Test
    void everyBasinTankAndTideHoldsItsWaterWithEverySideOpen() {
        List<String> leaks = new ArrayList<>();
        for (FloorTemplate template : templates()) {
            wetCells(template, (x, y, z) -> {
                boolean held = x > 0 && x < FloorTemplate.SIZE - 1 && z > 0 && z < FloorTemplate.SIZE - 1 && holdsWater(template, x, y - 1, z);
                for (Side side : Side.values()) {
                    held &= holdsWater(template, x + side.dx, y, z + side.dz);
                }
                if (!held) {
                    leaks.add(template.name() + " " + x + " " + y + " " + z);
                }
            });
        }
        assertEquals(List.of(), leaks);
    }

    @Test
    void nothingFallsOutFromUnderABasin() {
        List<String> loose = templates().stream().flatMap(template -> template.paletteBlocks().stream()
                .filter(id -> id.matches("minecraft:((red_)?sand|gravel|.*_concrete_powder)(\\[.*)?"))
                .map(id -> template.name() + " " + id)).toList();
        assertEquals(List.of(), loose);
    }

    @Test
    void nobodyWadesDeeperThanTheirWaist() {
        List<String> deep = new ArrayList<>();
        for (FloorTemplate template : templates()) {
            wetCells(template, (x, y, z) -> {
                boolean lift = template.isTide(x, y, z) && y > 0;
                boolean surface = template.blockAt(x, y + 1, z, ALL_SIDES).isEmpty() && !template.isTide(x, y + 1, z);
                if (!lift && surface && (template.isWet(x, y - 1, z) || template.blockAt(x, y - 1, z, ALL_SIDES).isEmpty())) {
                    deep.add(template.name() + " " + x + " " + y + " " + z);
                }
            });
        }
        assertEquals(List.of(), deep);
    }

    @Test
    void nobodyWadesUnderAClosedGate() {
        for (FloorTemplate corridor : LIBRARY.corridors()) {
            for (int i = 0; i < FloorTemplate.SIZE; i++) {
                for (int[] at : new int[][] {{LAIR_PLANE, i}, {i, LAIR_PLANE}}) {
                    Optional<TemplateBlock> ground = corridor.blockAt(at[0], 0, at[1], ALL_SIDES);
                    assertTrue(ground.isPresent() && !ground.orElseThrow().isWater(), corridor.name() + " " + at[0] + " " + at[1]);
                }
            }
        }
    }

    @Test
    void crawlersArriveOnDryGroundWhereNoMonsterLives() {
        for (long seed = 0; seed < SEEDS; seed++) {
            FloorLayout layout = FloorLayout.generate(seed, LIBRARY, SPEC);
            SpawnPoint spawn = layout.spawn();
            assertTrue(layout.isVillage(spawn.x(), spawn.z()));
            assertTrue(!layout.isWet(spawn.x(), spawn.y() - 1, spawn.z()) && !layout.isWet(spawn.x(), spawn.y(), spawn.z()));
        }
    }

    @Test
    void noWaterReachesAStairwellOrASafeRoomFront() {
        for (long seed = 0; seed < SEEDS; seed++) {
            FloorLayout layout = FloorLayout.generate(seed, LIBRARY, SPEC);
            for (Stairwell well : layout.stairwells()) {
                for (int x = -1; x <= FloorTemplate.SIZE; x++) {
                    for (int z = -1; z <= FloorTemplate.SIZE; z++) {
                        for (int y = FloorLayout.FLOOR_Y - 8; y < FloorLayout.FLOOR_Y + 12; y++) {
                            assertFalse(layout.isWet(well.cell().originX() + x, y, well.cell().originZ() + z), "seed " + seed + " " + well);
                        }
                    }
                }
            }
            for (Entrance entrance : SafeRoomDoorPlanner.plan(5, layout, Set.of())) {
                DoorPos door = entrance.door();
                for (int side = -entrance.front().half() - 1; side <= entrance.front().half() + 1; side++) {
                    for (int out = -1; out <= 2; out++) {
                        for (int y = door.y() - 1; y < door.y() + 4; y++) {
                            assertFalse(layout.isWet(door.sideX(side) + out * door.facing().dx(), y, door.sideZ(side) + out * door.facing().dz()), "seed " + seed + " " + door);
                        }
                    }
                }
            }
        }
    }

    private static boolean isReached(FloorLayout layout, Set<List<Integer>> reached, int x, int y, int z) {
        return reached.contains(List.of(x, y, z)) || layout.isWet(x, y - 1, z) && reached.contains(List.of(x, y - 1, z));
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
            FactionAreas areas = FactionAreas.assign(FACTIONS.forFloor(5), layout.areaCount());
            BossPlan plan = BossPlan.generate(layout, areas, FACTIONS.forFloor(5), BOSSES, Bodies::of, seed);
            plan.placements().stream().filter(boss -> !isReached(layout, reached, boss.x(), boss.y(), boss.z()))
                    .forEach(boss -> unreached.add(where + boss.def().name() + " in " + layout.cellAt(boss.x(), boss.z()).orElseThrow()));
            for (Cell cell : layout.cells()) {
                for (PlannedSpawn spawn : SpawnPlanner.forCell(cell, areas, Bodies::of, seed)) {
                    if (!isReached(layout, reached, spawn.x(), spawn.y(), spawn.z())) {
                        unreached.add(where + spawn.mob().name() + " in " + cell);
                    }
                }
            }
            Set<CellPos> bosses = plan.placements().stream().map((BossPlacement at) -> CellPos.containing(at.x(), at.z()))
                    .collect(Collectors.toSet());
            for (DoorPos door : SafeRoomDoorPlanner.plan(5, layout, bosses).stream().map(Entrance::door).toList()) {
                if (!reached.contains(List.of(door.frontX(), door.y(), door.frontZ()))) {
                    unreached.add(where + door + " in " + layout.cellAt(door.x(), door.z()).orElseThrow().template().name());
                }
            }
            for (TraderSpot trader : TraderPlanner.plan(layout, List.of("trader"))) {
                if (Stream.of(Side.values()).noneMatch(side -> Stream.of(1, 2).anyMatch(steps -> reached.contains(
                        List.of(trader.x() + steps * side.dx, trader.y(), trader.z() + steps * side.dz))))) {
                    unreached.add(where + trader);
                }
            }
        }
        assertEquals(List.of(), unreached.stream().limit(20).toList());
    }
}
