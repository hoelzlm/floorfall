package dev.crawlmode.engine.ending;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.crawlmode.engine.floorgen.Cell;
import dev.crawlmode.engine.floorgen.CellPos;
import dev.crawlmode.engine.floorgen.FloorLayout;
import dev.crawlmode.engine.floorgen.FloorSpec;
import dev.crawlmode.engine.floorgen.Side;
import dev.crawlmode.engine.floorgen.Stairwell;
import dev.crawlmode.engine.floorgen.TemplateLibrary;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

class RuinPlanTest {
    static List<FloorSpec> floors() {
        return FloorSpec.ALL;
    }

    private static FloorLayout layout(FloorSpec spec) {
        return FloorLayout.generate(spec.seedFor(42), TemplateLibrary.shipped(spec), spec);
    }

    @ParameterizedTest
    @MethodSource("floors")
    void aWayFiveBlocksWideHoldsFromEveryRoomToEveryDoorway(FloorSpec spec) {
        FloorLayout layout = layout(spec);
        RuinPlan plan = RuinPlan.of(layout);

        for (Cell cell : layout.cells()) {
            for (Side side : cell.open()) {
                for (int step = 0; step < 8; step++) {
                    for (int beside = -2; beside <= 2; beside++) {
                        int x = cell.pos().originX() + 8 + side.dx * step + side.dz * beside - (side.dx < 0 ? 1 : 0);
                        int z = cell.pos().originZ() + 8 + side.dz * step + side.dx * beside - (side.dz < 0 ? 1 : 0);
                        assertTrue(plan.keepsTheGround(x, z), cell.pos() + " towards " + side + " at " + x + " " + z);
                    }
                }
            }
        }
    }

    @ParameterizedTest
    @MethodSource("floors")
    void aStairwellAndItsNeighboursNeverDrop(FloorSpec spec) {
        FloorLayout layout = layout(spec);
        RuinPlan plan = RuinPlan.of(layout);

        for (Stairwell well : layout.stairwells()) {
            assertTrue(plan.isCalm(well.x(), well.z()));
            for (Cell crawler : layout.cells()) {
                for (int dx = -1; dx <= 1; dx++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        assertFalse(plan.mayDrop(new CellPos(well.cell().x() + dx, well.cell().z() + dz), crawler.pos().middleX(), crawler.pos().middleZ(), 0));
                    }
                }
            }
        }
    }

    @ParameterizedTest
    @MethodSource("floors")
    void noRoomOnAShortestWayToAStairwellDrops(FloorSpec spec) {
        FloorLayout layout = layout(spec);
        RuinPlan plan = RuinPlan.of(layout);

        for (Cell crawler : layout.cells()) {
            for (Cell room : layout.cells()) {
                if (plan.stepsToAStairwell(room.pos()) <= plan.stepsToAStairwell(crawler.pos())) {
                    assertFalse(plan.mayDrop(room.pos(), crawler.pos().middleX(), crawler.pos().middleZ(), 0));
                }
            }
        }
    }

    @ParameterizedTest
    @MethodSource("floors")
    void roomsBehindTheCrawlerDoDrop(FloorSpec spec) {
        FloorLayout layout = layout(spec);
        RuinPlan plan = RuinPlan.of(layout);
        CellPos first = layout.stairwells().getFirst().cell();

        assertTrue(layout.cells().stream().anyMatch(room -> plan.mayDrop(room.pos(), first.middleX(), first.middleZ(), 9)));
    }

    @Test
    void aRoomDropsOnlyOnceTheCrawlerIsWellOutOfIt() {
        int bothWays = 1 << Side.EAST.ordinal() | 1 << Side.WEST.ordinal();
        RuinPlan plan = new RuinPlan(List.of(new RuinPlan.Room(new CellPos(0, 0), bothWays, false), new RuinPlan.Room(new CellPos(1, 0), bothWays, false),
                new RuinPlan.Room(new CellPos(2, 0), bothWays, false), new RuinPlan.Room(new CellPos(3, 0), bothWays, true)));

        assertFalse(plan.mayDrop(new CellPos(0, 0), 8, 8, 9));
        assertFalse(plan.mayDrop(new CellPos(0, 0), 24, 8, 9));
        assertTrue(plan.mayDrop(new CellPos(0, 0), 26, 8, 9));
    }

    @Test
    void aRoomWithSomebodyInItWithinSixteenBlocksHasToStand() {
        CellPos room = new CellPos(1, 0);

        assertTrue(RuinPlan.isMetIn(room, 4, 8, List.of(new RuinPlan.Being(19, 8))));
        assertTrue(RuinPlan.isMetIn(room, 4, 8, List.of(new RuinPlan.Being(50, 8), new RuinPlan.Being(16.5, 15))));
        assertFalse(RuinPlan.isMetIn(room, 4, 8, List.of(new RuinPlan.Being(21, 8))));
        assertFalse(RuinPlan.isMetIn(room, 4, 8, List.of(new RuinPlan.Being(6, 8))));
        assertFalse(RuinPlan.isMetIn(room, 4, 8, List.of()));
    }

    @Test
    void nothingFallsBetweenTheCrawlerAndAStairwell() {
        RuinPlan plan = new RuinPlan(List.of(new RuinPlan.Room(new CellPos(2, 0), 0, true), new RuinPlan.Room(new CellPos(0, 0), 0, false)));

        assertTrue(plan.hidesAStairwell(8, 8, 20, 9));
        assertFalse(plan.hidesAStairwell(8, 8, 20, 14));
        assertFalse(plan.hidesAStairwell(8, 8, 2, 8));
    }
}
