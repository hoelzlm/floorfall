package dev.crawlmode.engine.village;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.crawlmode.engine.boss.Lair;
import dev.crawlmode.engine.faction.Ability;
import dev.crawlmode.engine.faction.OptionLine;
import org.junit.jupiter.api.Test;

class ReapingTest {
    private static final Ability ABILITY = Ability.parse(OptionLine.parse("ability reap reaping cooldown=200 windup=40 active=30"
            + " damage=20 count=5 particle=minecraft:sweep_attack sound=minecraft:item.hoe.till"));
    private static final Lair LAIR = new Lair(0, 0, 16, 16);

    @Test
    void theRowsFillTheFloorOfTheLairAndAlternate() {
        Reaping reaping = Reaping.of(ABILITY, LAIR, true);

        assertEquals(3, reaping.lanes(0).size());
        assertEquals(2, reaping.lanes(1).size());
        assertEquals(2.8, reaping.width(), 1e-9);
    }

    @Test
    void everyPlaceIsCutExactlyOnce() {
        Reaping reaping = Reaping.of(ABILITY, LAIR, false);

        for (double x = 0; x < 16; x += 0.3) {
            assertNotEquals(reaping.cuts(0, x, 8), reaping.cuts(1, x, 8), "at " + x);
        }
    }

    @Test
    void aStepIntoTheNextRowEscapesBothCuts() {
        Reaping reaping = Reaping.of(ABILITY, LAIR, false);
        double inTheSecondRow = 1 + 2.8 * 1.5;
        double inTheThirdRow = 1 + 2.8 * 2.5;

        assertTrue(!reaping.cuts(0, inTheSecondRow, 8) && !reaping.cuts(1, inTheThirdRow, 8));
    }

    @Test
    void aMarkedRowHoldsExactlyWhatItsCutHits() {
        Reaping reaping = Reaping.of(ABILITY, LAIR, true);

        for (int cut = 0; cut < Reaping.CUTS; cut++) {
            int of = cut;
            assertTrue(reaping.lanes(cut).stream().allMatch(lane -> reaping.cuts(of, lane.x() + 3, lane.z())));
        }
    }

    @Test
    void theSecondCutLeavesMoreThanASecondForTheStep() {
        assertTrue(Reaping.of(ABILITY, LAIR, true).second() >= 20);
    }
}
