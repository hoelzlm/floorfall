package dev.crawlmode.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.crawlmode.client.FloorMapSettings.Corner;
import java.util.List;
import org.junit.jupiter.api.Test;

class FloorMapPlacementTest {
    private record Window(int width, int height) {}

    private static final List<Window> WINDOWS = List.of(new Window(640, 360), new Window(427, 240), new Window(320, 180),
            new Window(320, 240), new Window(960, 540), new Window(480, 270));

    private static boolean overlaps(FloorMapPlacement map, int left, int top, int right, int bottom) {
        return map.left() < right && map.right() > left && map.top() < bottom && map.bottom() > top;
    }

    @Test
    void aWideScreenShowsTheConfiguredSizeInItsCorner() {
        FloorMapPlacement map = FloorMapPlacement.of(640, 360, 128, Corner.TOP_RIGHT);

        assertEquals(new FloorMapPlacement(508, 4, 128), map);
    }

    @Test
    void theMapNeverTouchesTheFloorTimerBarOrLeavesTheScreen() {
        for (Window window : WINDOWS) {
            for (Corner corner : Corner.values()) {
                FloorMapPlacement map = FloorMapPlacement.of(window.width(), window.height(), 128, corner);
                String where = window + " " + corner + " " + map;

                assertFalse(overlaps(map, window.width() / 2 - 91, 0, window.width() / 2 + 91, 19), where);
                assertTrue(map.left() >= 0 && map.top() >= 0 && map.right() <= window.width()
                        && map.bottom() <= window.height(), where);
            }
        }
    }

    @Test
    void theMapNeverTouchesTheHotbarOrTheCrosshair() {
        for (Window window : WINDOWS) {
            for (Corner corner : Corner.values()) {
                FloorMapPlacement map = FloorMapPlacement.of(window.width(), window.height(), 128, corner);
                int middleX = window.width() / 2;
                int middleY = window.height() / 2;
                String where = window + " " + corner + " " + map;

                assertFalse(overlaps(map, middleX - 91, window.height() - 40, middleX + 91, window.height()), where);
                assertFalse(overlaps(map, middleX - 8, middleY - 8, middleX + 8, middleY + 8), where);
            }
        }
    }

    @Test
    void theMapStaysLargeEnoughToRead() {
        for (Window window : WINDOWS) {
            assertTrue(FloorMapPlacement.of(window.width(), window.height(), 128, Corner.TOP_RIGHT).size() >= 90, window.toString());
        }
    }
}
