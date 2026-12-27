package dev.crawlmode.engine.village;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.crawlmode.engine.faction.Ability;
import dev.crawlmode.engine.faction.OptionLine;
import org.junit.jupiter.api.Test;

class HighWaterTest {
    private static final HighWater WATER = HighWater.of(Ability.parse(OptionLine.parse("ability flood high_water cooldown=200"
            + " windup=44 active=34 damage=20 radius=5 particle=minecraft:splash sound=minecraft:ambient.underwater.enter")), 8, 8);

    @Test
    void theOutsideFloodsFirstAndTheCircleStaysDry() {
        assertTrue(WATER.floodsFirst(14, 8));
        assertFalse(WATER.floodsFirst(12, 8));
    }

    @Test
    void theCircleFloodsSecondAndTheOutsideStaysDry() {
        assertTrue(WATER.floodsSecond(12, 8));
        assertFalse(WATER.floodsSecond(14, 8));
    }

    @Test
    void noPlaceIsSafeFromBothFloods() {
        for (double x = 0; x < 16; x += 0.3) {
            assertNotEquals(WATER.floodsFirst(x, 6), WATER.floodsSecond(x, 6), "at " + x);
        }
    }

    @Test
    void theSecondFloodLeavesMoreThanASecondForTheStep() {
        assertTrue(WATER.second() >= 20);
    }
}
