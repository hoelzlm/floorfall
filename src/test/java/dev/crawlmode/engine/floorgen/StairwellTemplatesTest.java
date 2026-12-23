package dev.crawlmode.engine.floorgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

class StairwellTemplatesTest {
    private static TemplateLibrary library(FloorSpec spec) {
        try (InputStream in = StairwellTemplatesTest.class.getResourceAsStream(spec.templatesResource())) {
            return TemplateLibrary.parse(new String(in.readAllBytes(), StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    private static boolean hasBlock(FloorTemplate t, String part) {
        for (int y = 0; y < t.height(); y++) {
            for (int z = 0; z < FloorTemplate.SIZE; z++) {
                for (int x = 0; x < FloorTemplate.SIZE; x++) {
                    if (t.blockAt(x, y, z, Set.of()).map(b -> b.blockId().contains(part)).orElse(false)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    @Test
    void everyFloorHasAStairwellRoomWithoutASecretWall() {
        for (FloorSpec spec : FloorSpec.ALL) {
            List<FloorTemplate> rooms = library(spec).stairwellRooms();
            assertFalse(rooms.isEmpty(), "floor " + spec.floor());
            for (FloorTemplate t : rooms) {
                for (int y = 0; y < t.height(); y++) {
                    for (int z = 0; z < FloorTemplate.SIZE; z++) {
                        for (int x = 0; x < FloorTemplate.SIZE; x++) {
                            assertFalse(t.blockAt(x, y, z, Set.of()).map(TemplateBlock::secret).orElse(false), t.name());
                        }
                    }
                }
            }
        }
    }

    @Test
    void everyFloorsStairwellRoomHasAStoneStairwayAndASealThatIsNotIronBars() {
        for (FloorSpec spec : FloorSpec.ALL) {
            for (FloorTemplate t : library(spec).stairwellRooms()) {
                assertTrue(hasBlock(t, "stone_brick_stairs"), t.name() + " has no stone stairway");
                assertFalse(t.sealMarkers().isEmpty(), t.name());
                for (FloorTemplate.Marker m : t.sealMarkers()) {
                    String id = t.blockAt(m.x(), m.y(), m.z(), Set.of()).orElseThrow().blockId();
                    assertFalse(id.contains("iron_bars"), id);
                }
            }
        }
    }

    @Test
    void everyStairwellOnEveryFloorIsReachableOnFootFromTheStartArea() {
        for (FloorSpec spec : FloorSpec.ALL) {
            TemplateLibrary lib = library(spec);
            for (long seed = 0; seed < 8; seed++) {
                FloorLayout layout = FloorLayout.generate(seed, lib, spec);
                Set<List<Integer>> reached = FootWalk.fromStartArea(layout);
                assertFalse(layout.stairwells().isEmpty());
                for (Stairwell w : layout.stairwells()) {
                    assertTrue(reached.contains(List.of(w.x(), w.y(), w.z())),
                            "floor " + spec.floor() + " seed " + seed + " cannot reach " + w);
                    assertEquals(Optional.empty(), layout.blockAt(w.x(), w.y(), w.z()));
                }
            }
        }
    }
}
