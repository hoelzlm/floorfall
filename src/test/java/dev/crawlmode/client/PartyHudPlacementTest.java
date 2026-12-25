package dev.crawlmode.client;

import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.crawlmode.client.FloorMapSettings.Corner;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class PartyHudPlacementTest {
    private static final int GUI_WIDTH = 426;
    private static final int GUI_HEIGHT = 240;
    private static final int NINE_ROWS = 9 * 13;

    @Test
    void theListStaysOnTheSideAwayFromTheFloorMap() {
        for (Corner corner : Corner.values()) {
            PartyHudPlacement list = PartyHudPlacement.of(GUI_WIDTH, GUI_HEIGHT, Optional.of(corner));
            FloorMapPlacement map = FloorMapPlacement.of(GUI_WIDTH, GUI_HEIGHT, FloorMapSettings.DEFAULT_SIZE, corner);

            assertTrue(list.right() <= map.left() || list.left() >= map.right(), corner.name());
        }
    }

    @Test
    void nineMatesFitAtTheLargestScale() {
        PartyHudPlacement list = PartyHudPlacement.of(GUI_WIDTH, GUI_HEIGHT, Optional.of(Corner.TOP_LEFT));

        assertTrue(list.bottom() - list.top() >= NINE_ROWS);
    }
}
