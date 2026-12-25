package dev.crawlmode.engine.floorgen;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class CellPosTest {
    private static final double HALF = FloorTemplate.SIZE / 2.0;

    @Test
    void theDistanceToACellIsTakenFromItsMiddleAlongTheLongerAxis() {
        CellPos cell = new CellPos(-2, 1);

        assertEquals(10, cell.distanceFromMiddle(cell.originX() + HALF + 3, cell.originZ() + HALF - 10), 1e-9);
    }
}
