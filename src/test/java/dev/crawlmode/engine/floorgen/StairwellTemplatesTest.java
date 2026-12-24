package dev.crawlmode.engine.floorgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

class StairwellTemplatesTest {
    private static TemplateLibrary library(FloorSpec spec) {
        return TemplateLibrary.shipped(spec);
    }

    private static Optional<TemplateBlock> at(FloorTemplate t, int x, int y, int z) {
        return t.blockAt(x, y, z, Set.of());
    }

    @Test
    void everyFloorHasSixArrangementsWithAFrontToEachSide() {
        for (FloorSpec spec : FloorSpec.ALL) {
            List<FloorTemplate> rooms = library(spec).stairwellRooms();
            Set<String> names = rooms.stream().map(FloorTemplate::name).collect(Collectors.toSet());
            assertTrue(names.size() >= 6, "floor " + spec.floor() + " has " + names);
            for (String name : names) {
                assertEquals(Set.of(Side.values()), rooms.stream().filter(room -> room.name().equals(name)).map(FloorTemplate::front).collect(Collectors.toSet()));
            }
        }
    }

    @Test
    void theStairwaysGoDownAtLeastFiveBlocksAndAreAtLeastSixWide() {
        for (FloorTemplate room : library(FloorSpec.ALL.getFirst()).stairwellRooms()) {
            assertTrue(room.stairwellMarker().orElseThrow().y() <= -5, room.name());
            assertTrue(room.gateBox().width() >= 6 && room.gateBox().height() >= 5, room.name());
        }
    }

    @Test
    void theClosedGateFillsItsGatewaySoNobodySlipsPast() {
        for (FloorSpec spec : FloorSpec.ALL) {
            for (FloorTemplate room : library(spec).stairwellRooms()) {
                GateBox box = room.gateBox();
                assertEquals(box.width() * box.height(), room.sealMarkers().size(), room.name());
                assertTrue(room.sealMarkers().stream().allMatch(at -> at(room, at.x(), at.y(), at.z()).orElseThrow().blockId().equals("minecraft:barrier")));
            }
        }
    }

    @Test
    void theSealedAndTheOpenStateDifferInMoreThanTheGate() {
        for (FloorTemplate room : library(FloorSpec.ALL.getFirst()).stairwellRooms()) {
            List<FloorTemplate.Opening> lights = room.openings().stream().filter(opening -> !room.isSeal(opening.at().x(), opening.at().y(), opening.at().z())).toList();
            assertTrue(lights.stream().filter(opening -> opening.at().y() > 0 && opening.open().equals("crawlmode:signal_lamp[open=true]")).count() >= 2, room.name());
        }
    }

    @Test
    void aStyleGivesEveryFloorItsOwnStairs() {
        Set<String> seen = new HashSet<>();
        for (FloorSpec spec : FloorSpec.ALL) {
            FloorTemplate room = library(spec).stairwellRooms().getFirst();
            assertTrue(room.paletteBlocks().stream().anyMatch(block -> block.contains("_stairs[")), "floor " + spec.floor());
            assertTrue(seen.add(FloorStyle.shipped(spec).gate().picture()), "floor " + spec.floor() + " shares its gate");
        }
    }

    @Test
    void everyStairwellOnEveryFloorIsReachableOnFootFromTheStartAreaAndOnlyThroughItsGate() {
        for (FloorSpec spec : FloorSpec.ALL) {
            TemplateLibrary lib = library(spec);
            Set<String> met = new HashSet<>();
            for (long seed = 0; seed < 25; seed++) {
                FloorLayout layout = FloorLayout.generate(seed, lib, spec);
                Set<List<Integer>> reached = FootWalk.fromStartArea(layout);
                Set<List<Integer>> whileSealed = FootWalk.fromStartAreaPastClosedGates(layout);
                assertFalse(layout.stairwells().isEmpty());
                for (Stairwell w : layout.stairwells()) {
                    String at = "floor " + spec.floor() + " seed " + seed + " " + w;
                    assertTrue(reached.contains(List.of(w.x(), w.y(), w.z())), "cannot reach " + at);
                    assertFalse(whileSealed.contains(List.of(w.x(), w.y(), w.z())), "slips past the gate: " + at);
                    assertEquals(Optional.empty(), layout.blockAt(w.x(), w.y(), w.z()));
                    met.add(layout.cell(w.cell()).orElseThrow().template().name());
                }
            }
            assertTrue(met.size() >= 6, "floor " + spec.floor() + " shows only " + met);
        }
    }

    @Test
    void nobodyDigsAStairwellAway() {
        FloorSpec spec = FloorSpec.ALL.getFirst();
        FloorLayout layout = FloorLayout.generate(3, library(spec), spec);
        for (Stairwell w : layout.stairwells()) {
            Cell cell = layout.cell(w.cell()).orElseThrow();
            for (int y = -cell.template().depth(); y < cell.template().height(); y++) {
                for (int z = 0; z < FloorTemplate.SIZE; z++) {
                    for (int x = 0; x < FloorTemplate.SIZE; x++) {
                        int worldX = w.cell().originX() + x;
                        int worldY = FloorLayout.FLOOR_Y + y;
                        int worldZ = w.cell().originZ() + z;
                        assertEquals(layout.blockAt(worldX, worldY, worldZ).isPresent(), layout.isProtected(worldX, worldY, worldZ), x + " " + y + " " + z);
                    }
                }
            }
        }
    }
}
