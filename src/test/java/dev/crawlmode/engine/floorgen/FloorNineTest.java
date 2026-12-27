package dev.crawlmode.engine.floorgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.crawlmode.engine.DoorPos;
import dev.crawlmode.engine.boss.BossEncounter;
import dev.crawlmode.engine.boss.BossPlacement;
import dev.crawlmode.engine.boss.BossPlan;
import dev.crawlmode.engine.boss.Bosses;
import dev.crawlmode.engine.faction.Bodies;
import dev.crawlmode.engine.faction.FactionAreas;
import dev.crawlmode.engine.faction.Factions;
import dev.crawlmode.engine.faction.PlannedSpawn;
import dev.crawlmode.engine.faction.SpawnPlanner;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class FloorNineTest {
    private static final FloorSpec SPEC = FloorSpec.forFloor(9).orElseThrow();
    private static final TemplateLibrary LIBRARY = TemplateLibrary.shipped(SPEC);
    private static final Factions FACTIONS = Factions.shipped();
    private static final Bosses BOSSES = Bosses.shipped(FACTIONS);
    private static final Set<Side> ALL_SIDES = Set.of(Side.values());
    private static final int LAIR_PLANE = 8;
    private static final int SEEDS = 150;

    private static List<FloorTemplate> templates() {
        return Stream.of(LIBRARY.villages(), LIBRARY.rooms(), LIBRARY.corridors(), LIBRARY.stairwellRooms()).flatMap(List::stream).toList();
    }

    @Test
    void theFinaleHasAtLeastFourteenTemplatesOfEveryKind() {
        assertTrue(templates().size() >= 14);
        assertTrue(LIBRARY.villages().size() >= 3);
        assertTrue(LIBRARY.rooms().size() >= 6);
        assertTrue(LIBRARY.corridors().size() >= 3);
    }

    @Test
    void theFireUnderTheFloorIsClosedInOnEverySide() {
        List<String> leaks = new ArrayList<>();
        for (FloorTemplate template : templates()) {
            for (int y = -template.depth(); y < template.height(); y++) {
                for (int z = 0; z < FloorTemplate.SIZE; z++) {
                    for (int x = 0; x < FloorTemplate.SIZE; x++) {
                        if (isLava(template, x, y, z) && !isClosedIn(template, x, y, z)) {
                            leaks.add(template.name() + " " + x + " " + y + " " + z);
                        }
                    }
                }
            }
        }
        assertEquals(List.of(), leaks);
    }

    private static boolean isLava(FloorTemplate template, int x, int y, int z) {
        return template.blockAt(x, y, z, ALL_SIDES).filter(block -> block.blockId().startsWith("minecraft:lava")).isPresent();
    }

    private static boolean isClosedIn(FloorTemplate template, int x, int y, int z) {
        return template.blockAt(x, y - 1, z, ALL_SIDES).isPresent() && template.blockAt(x, y + 1, z, ALL_SIDES).isPresent()
                && Stream.of(Side.values()).allMatch(side -> template.blockAt(x + side.dx, y, z + side.dz, ALL_SIDES).isPresent());
    }

    @Test
    void theCrowdSitsInTheRoomsAndCorridors() {
        List<FloorTemplate> seated = templates().stream().filter(template -> !template.props(Prop.SPECTATOR).isEmpty()).toList();

        assertTrue(seated.size() >= 6, seated.size() + " places with a crowd");
        for (FloorTemplate template : seated) {
            for (FloorTemplate.Marker seat : template.props(Prop.SPECTATOR)) {
                assertTrue(template.blockAt(seat.x(), seat.y(), seat.z(), ALL_SIDES).isEmpty(), template.name() + " " + seat);
                assertTrue(template.blockAt(seat.x(), seat.y() - 1, seat.z(), ALL_SIDES).isPresent(), template.name() + " " + seat);
            }
        }
    }

    @Test
    void theFootlightsNeverBurnAcrossAWholeRoomAtOnce() {
        List<FloorTemplate> lit = templates().stream().filter(template -> !template.props(Prop.FOOTLIGHT_FIRST).isEmpty()).toList();

        assertTrue(lit.size() >= 2);
        for (FloorTemplate template : lit) {
            Set<Integer> first = rowsWithoutAGap(template, Prop.FOOTLIGHT_FIRST);
            Set<Integer> second = rowsWithoutAGap(template, Prop.FOOTLIGHT_SECOND);
            assertTrue(first.isEmpty() && second.isEmpty(), template.name());
        }
    }

    private static Set<Integer> rowsWithoutAGap(FloorTemplate template, Prop prop) {
        return template.props(prop).stream().map(FloorTemplate.Marker::z).filter(z -> template.props(prop).stream()
                .filter(marker -> marker.z() == z).count() > FloorTemplate.SIZE / 2 - 2).collect(Collectors.toSet());
    }

    @Test
    void crawlersArriveWhereNoMonsterLives() {
        for (long seed = 0; seed < SEEDS; seed++) {
            SpawnPoint spawn = FloorLayout.generate(seed, LIBRARY, SPEC).spawn();
            assertTrue(FloorLayout.generate(seed, LIBRARY, SPEC).isVillage(spawn.x(), spawn.z()));
        }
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
            FactionAreas areas = FactionAreas.assign(FACTIONS.forFloor(9), layout.areaCount());
            BossPlan plan = BossPlan.generate(layout, areas, FACTIONS.forFloor(9), BOSSES, Bodies::of, seed);
            plan.placements().stream().filter(boss -> !reached.contains(List.of(boss.x(), boss.y(), boss.z())))
                    .forEach(boss -> unreached.add(where + boss.def().name() + " in " + layout.cellAt(boss.x(), boss.z()).orElseThrow()));
            for (Cell cell : layout.cells()) {
                for (PlannedSpawn spawn : SpawnPlanner.forCell(cell, areas, Bodies::of, seed)) {
                    if (!reached.contains(List.of(spawn.x(), spawn.y(), spawn.z()))) {
                        unreached.add(where + spawn.mob().name() + " in " + cell);
                    }
                }
            }
            Set<CellPos> bosses = plan.placements().stream().map((BossPlacement at) -> CellPos.containing(at.x(), at.z()))
                    .collect(Collectors.toSet());
            for (DoorPos door : SafeRoomDoorPlanner.plan(9, layout, bosses).stream().map(Entrance::door).toList()) {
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

    @Test
    void everyBossGateOpensInTurnAndOneBossRevealsAStairwell() {
        for (long seed = 0; seed < SEEDS; seed++) {
            FloorLayout layout = FloorLayout.generate(seed, LIBRARY, SPEC);
            FactionAreas areas = FactionAreas.assign(FACTIONS.forFloor(SPEC.floor()), layout.areaCount());
            BossPlan plan = BossPlan.generate(layout, areas, FACTIONS.forFloor(SPEC.floor()), BOSSES, Bodies::of, seed);
            assertEquals(FACTIONS.forFloor(SPEC.floor()).size() + areas.domains().size(), plan.placements().size());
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
    void theLastStairwellNeverHidesBehindAnAreaBoss() {
        for (long seed = 0; seed < SEEDS; seed++) {
            FloorLayout layout = FloorLayout.generate(seed, LIBRARY, SPEC);
            FactionAreas areas = FactionAreas.assign(FACTIONS.forFloor(SPEC.floor()), layout.areaCount());
            Set<Integer> seats = areas.domains().stream().map(areas::seatOf).collect(Collectors.toSet());

            assertEquals(2, seats.size());
            assertTrue(layout.stairwells().stream().noneMatch(well -> seats.contains(layout.cell(well.cell()).orElseThrow().area())),
                    "seed " + seed);
        }
    }

    @Test
    void aSeatOpensOnlyForTheDeathsOfItsOwnDomainAndItsAreaBossRevealsAStairwell() {
        for (long seed = 0; seed < SEEDS; seed++) {
            FloorLayout layout = FloorLayout.generate(seed, LIBRARY, SPEC);
            FactionAreas areas = FactionAreas.assign(FACTIONS.forFloor(SPEC.floor()), layout.areaCount());
            BossPlan plan = BossPlan.generate(layout, areas, FACTIONS.forFloor(SPEC.floor()), BOSSES, Bodies::of, seed);
            BossEncounter encounter = new BossEncounter(layout, areas, plan);
            var first = areas.domains().getFirst();
            var second = areas.domains().getLast();

            first.factions().forEach(faction -> encounter.onBossKilled(faction, UUID.randomUUID()));

            assertTrue(layout.gates().stream().filter(gate -> gate.area() == areas.seatOf(first))
                    .noneMatch(encounter::isGateClosed), "seed " + seed);
            assertTrue(layout.gates().stream().filter(gate -> gate.area() == areas.seatOf(second))
                    .allMatch(encounter::isGateClosed), "seed " + seed);
            assertTrue(encounter.onBossKilled(first.id(), UUID.randomUUID()).orElseThrow().revealedStairwell().isPresent(), "seed " + seed);
        }
    }

    @Test
    void everyRoomHoldsItsMonstersAndTheTradersPlacesHoldNone() {
        for (long seed = 0; seed < SEEDS; seed++) {
            FloorLayout layout = FloorLayout.generate(seed, LIBRARY, SPEC);
            FactionAreas areas = FactionAreas.assign(FACTIONS.forFloor(SPEC.floor()), layout.areaCount());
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
}
