package dev.crawlmode.engine.stairwell;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.crawlmode.engine.floorgen.FloorSpec;
import dev.crawlmode.engine.floorgen.FloorTemplate;
import dev.crawlmode.engine.floorgen.TemplateLibrary;
import java.util.List;
import org.junit.jupiter.api.Test;

class OpeningShowTest {
    private static final List<FloorTemplate> ROOMS = TemplateLibrary.shipped(FloorSpec.ALL.getFirst()).stairwellRooms();

    private static int tickOf(List<OpeningShow.Step> steps, FloorTemplate.Marker at) {
        return steps.stream().filter(step -> step.at().equals(at)).findFirst().orElseThrow().tick();
    }

    @Test
    void aRisingGateFreesItsFootFirstAndAPartingOneItsMiddle() {
        assertTrue(Motion.RISES.frees(0, 0, 6, 6, 40));
        assertFalse(Motion.RISES.frees(0, 5, 6, 6, 40));
        assertTrue(Motion.PARTS.frees(2, 5, 6, 6, 40));
        assertFalse(Motion.PARTS.frees(0, 5, 6, 6, 40));
    }

    @Test
    void aGateIsShutAtFirstAndWhollyOpenAtTheEnd() {
        for (Motion motion : Motion.values()) {
            for (int column = 0; column < 6; column++) {
                for (int row = 0; row < 10; row++) {
                    assertFalse(motion.frees(column, row, 6, 10, 0));
                    assertTrue(motion.frees(column, row, 6, 10, Motion.TICKS));
                }
            }
        }
    }

    @Test
    void everyBlockThatDiffersChangesOnceWithinTheShowAndTheGateIsGoneWhenItStops() {
        for (FloorTemplate room : ROOMS) {
            for (Motion motion : Motion.values()) {
                List<OpeningShow.Step> steps = OpeningShow.steps(room, motion);

                assertEquals(room.openings().size(), steps.stream().map(OpeningShow.Step::at).distinct().count());
                assertTrue(steps.stream().allMatch(step -> step.tick() < OpeningShow.LASTS), room.name());
                assertTrue(room.sealMarkers().stream().allMatch(at -> tickOf(steps, at) <= Motion.TICKS), room.name());
            }
        }
    }

    @Test
    void theLampsTurnGreenFromTheGateUpwards() {
        FloorTemplate room = ROOMS.getFirst();
        List<OpeningShow.Step> lamps = OpeningShow.steps(room, Motion.RISES).stream().filter(step -> step.block().contains("signal_lamp")).toList();

        for (int i = 1; i < lamps.size(); i++) {
            assertTrue(lamps.get(i - 1).at().y() <= lamps.get(i).at().y());
        }
        assertTrue(lamps.getFirst().tick() < lamps.getLast().tick());
    }
}
