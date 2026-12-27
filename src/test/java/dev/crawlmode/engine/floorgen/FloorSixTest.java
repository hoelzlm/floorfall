package dev.crawlmode.engine.floorgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.crawlmode.engine.boss.BossEncounter;
import dev.crawlmode.engine.boss.BossPlacement;
import dev.crawlmode.engine.boss.BossPlan;
import dev.crawlmode.engine.boss.Bosses;
import dev.crawlmode.engine.faction.Bodies;
import dev.crawlmode.engine.faction.FactionAreas;
import dev.crawlmode.engine.faction.Factions;
import dev.crawlmode.engine.faction.SpawnPlanner;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class FloorSixTest {
    private static final int FLOOR = 6;
    private static final int SEEDS = 60;
    private static final FloorSpec SPEC = FloorSpec.forFloor(FLOOR).orElseThrow();
    private static final TemplateLibrary LIBRARY = TemplateLibrary.shipped(SPEC);
    private static final Factions FACTIONS = Factions.shipped();
    private static final Bosses BOSSES = Bosses.shipped(FACTIONS);

    private static List<FloorTemplate> templates() {
        return Stream.of(LIBRARY.rooms(), LIBRARY.corridors(), LIBRARY.villages()).flatMap(List::stream).toList();
    }

    @Test
    void theHothouseHasRoomsOfItsOwnInFourRoles() {
        assertTrue(templates().size() >= 14, "templates " + templates().size());
        assertTrue(LIBRARY.rooms().size() >= 6);
        assertTrue(LIBRARY.corridors().size() >= 2);
        assertTrue(LIBRARY.villages().size() >= 3);
        assertTrue(LIBRARY.stairwellRooms().size() >= 2);
        templates().forEach(template -> assertTrue(template.name().startsWith("hothouse_"), template.name()));
    }

    @Test
    void everyRoomOfAnyHothouseIsReachableOnFoot() {
        for (long seed = 0; seed < SEEDS; seed++) {
            FloorLayout layout = FloorLayout.generate(seed, LIBRARY, SPEC);
            Set<List<Integer>> reached = FootWalk.fromSpawn(layout);
            Set<CellPos> cells = new HashSet<>();
            reached.forEach(spot -> cells.add(CellPos.containing(spot.get(0), spot.get(2))));
            for (Cell cell : layout.cells()) {
                assertTrue(cells.contains(cell.pos()), "seed " + seed + " cannot reach " + cell.template().name() + " at " + cell.pos());
            }
            for (Stairwell well : layout.stairwells()) {
                assertTrue(reached.contains(List.of(well.x(), well.y(), well.z())), "seed " + seed + " cannot reach " + well);
            }
        }
    }

    @Test
    void everyBossGateOpensInTurnAndOneBossRevealsAStairwell() {
        for (long seed = 0; seed < SEEDS; seed++) {
            FloorLayout layout = FloorLayout.generate(seed, LIBRARY, SPEC);
            FactionAreas areas = FactionAreas.assign(FACTIONS.forFloor(FLOOR), layout.areaCount());
            BossPlan plan = BossPlan.generate(layout, areas, FACTIONS.forFloor(FLOOR), BOSSES, Bodies::of, seed);
            assertEquals(FACTIONS.forFloor(FLOOR).size() + areas.domains().size(), plan.placements().size());
            BossEncounter encounter = new BossEncounter(layout, areas, plan);
            Set<String> killed = new HashSet<>();
            for (int turn = 0; turn < plan.placements().size(); turn++) {
                plan.placements().stream().map(BossPlacement::def).filter(def -> !killed.contains(def.id()))
                        .filter(def -> encounter.reachableAreas().contains(plan.of(def.id()).orElseThrow().area()))
                        .findFirst().ifPresent(def -> {
                            encounter.onBossKilled(def.id(), UUID.randomUUID());
                            killed.add(def.id());
                        });
            }
            assertEquals(plan.placements().size(), killed.size(), "seed " + seed);
            assertTrue(layout.gates().stream().noneMatch(encounter::isGateClosed));
            assertEquals(plan.placements().stream().filter(placement -> placement.def().revealsStairwell()).count(),
                    plan.placements().stream().filter(placement -> placement.reveals().isPresent()).count());
        }
    }

    @Test
    void everyRoomHoldsItsMonstersAndTheTradersPlacesHoldNone() {
        for (long seed = 0; seed < SEEDS; seed++) {
            FloorLayout layout = FloorLayout.generate(seed, LIBRARY, SPEC);
            FactionAreas areas = FactionAreas.assign(FACTIONS.forFloor(FLOOR), layout.areaCount());
            for (Cell cell : layout.cells()) {
                int spawns = SpawnPlanner.forCell(cell, areas, Bodies::of, seed).size();
                if (cell.template().role() == FloorTemplate.Role.VILLAGE) {
                    assertEquals(0, spawns, cell.template().name());
                } else if (cell.template().role() == FloorTemplate.Role.ROOM) {
                    assertEquals(SpawnPlanner.MOBS_PER_ROOM, spawns, cell.template().name());
                }
            }
        }
    }

    @Test
    void everyBossAndEverySeatGateCanBeWalkedTo() {
        for (long seed = 0; seed < SEEDS; seed++) {
            FloorLayout layout = FloorLayout.generate(seed, LIBRARY, SPEC);
            FactionAreas areas = FactionAreas.assign(FACTIONS.forFloor(FLOOR), layout.areaCount());
            BossPlan plan = BossPlan.generate(layout, areas, FACTIONS.forFloor(FLOOR), BOSSES, Bodies::of, seed);
            Set<List<Integer>> reached = FootWalk.fromSpawn(layout);
            assertEquals(2, areas.domains().size());
            for (BossPlacement boss : plan.placements()) {
                assertTrue(FootWalk.reaches(layout, reached, boss.x(), boss.y(), boss.z()), "seed " + seed + " " + boss.def().id());
            }
        }
    }

    @Test
    void waterNeverStandsDeeperThanAWadingCrawler() {
        for (FloorTemplate template : templates()) {
            for (int y = 0; y + 1 < template.height(); y++) {
                for (int z = 0; z < FloorTemplate.SIZE; z++) {
                    for (int x = 0; x < FloorTemplate.SIZE; x++) {
                        assertFalse(isWater(template, x, y, z) && isWater(template, x, y + 1, z), template.name() + " at " + x + "," + z);
                    }
                }
            }
        }
    }

    private static boolean isWater(FloorTemplate template, int x, int y, int z) {
        return template.blockAt(x, y, z, Set.of()).filter(block -> block.blockId().equals("minecraft:water")).isPresent();
    }
}
