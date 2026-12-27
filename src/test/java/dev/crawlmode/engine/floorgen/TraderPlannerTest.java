package dev.crawlmode.engine.floorgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.crawlmode.engine.DoorPos;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

class TraderPlannerTest {
    private static final String VILLAGES = FloorFile.TEMPLATES.of(FloorSpec.forFloor(3).orElseThrow()).text();
    private static final TemplateLibrary LIBRARY = TemplateLibrary.shipped(FloorSpec.forFloor(3).orElseThrow());

    @Test
    void everyVillageHasOneTraderAndTheFirstStandsWhereCrawlersArrive() {
        for (long seed = 0; seed < 40; seed++) {
            FloorLayout layout = VillageRuinsLayout.generate(seed, LIBRARY, FloorSpec.forFloor(3).orElseThrow());
            List<TraderSpot> spots = TraderPlanner.plan(layout, List.of("one", "two"));
            assertEquals(layout.areaCount(), spots.size());
            Set<Integer> areas = new HashSet<>();
            for (TraderSpot spot : spots) {
                Cell cell = layout.cell(spot.cell()).orElseThrow();
                assertEquals(FloorTemplate.Role.VILLAGE, cell.template().role());
                assertTrue(areas.add(cell.area()));
                assertEquals(spot.cell(), CellPos.containing(spot.x(), spot.z()));
            }
            assertEquals(CellPos.containing(layout.spawn().x(), layout.spawn().z()), spots.getFirst().cell());
            assertEquals(Set.of("one", "two"), spots.stream().map(TraderSpot::trader).collect(Collectors.toSet()));
        }
    }

    @Test
    void aTraderHasGroundBelowRoomToStandAndNoDoorOnTheSpot() {
        for (long seed = 0; seed < 40; seed++) {
            FloorLayout layout = VillageRuinsLayout.generate(seed, LIBRARY, FloorSpec.forFloor(3).orElseThrow());
            List<DoorPos> doors = SafeRoomDoorPlanner.plan(3, layout, Set.of()).stream().map(Entrance::door).toList();
            for (TraderSpot spot : TraderPlanner.plan(layout, List.of("one"))) {
                assertTrue(layout.blockAt(spot.x(), spot.y() - 1, spot.z()).isPresent());
                assertEquals(Optional.empty(), layout.blockAt(spot.x(), spot.y(), spot.z()));
                assertEquals(Optional.empty(), layout.blockAt(spot.x(), spot.y() + 1, spot.z()));
                assertTrue(doors.stream().noneMatch(d -> d.occupies(spot.x(), spot.y(), spot.z())
                        || Math.abs(d.x() - spot.x()) <= 1 && Math.abs(d.z() - spot.z()) <= 1), "seed " + seed + " " + spot);
            }
        }
    }

    @Test
    void floorsWithoutVillagesHaveNoTraders() {
        TemplateLibrary library = TemplateLibrary.shipped(FloorSpec.forFloor(1).orElseThrow());
        assertEquals(List.of(), TraderPlanner.plan(FloorLayout.generate(1, library), List.of("one")));
    }

    @Test
    void aVillageTemplateWithoutATraderSpotIsRefused() {
        String square = VILLAGES.substring(VILLAGES.indexOf("name village_square"));
        square = square.substring(0, square.indexOf("---"));
        String empty = square.replace("f.t....", "f......");
        assertThrows(FloorTemplateFormatException.class, () -> FloorTemplate.parse(empty));
    }
}
