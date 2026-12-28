package dev.crawlmode.engine.garden;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.crawlmode.engine.boss.Lair;
import dev.crawlmode.engine.boss.Lane;
import dev.crawlmode.engine.faction.Ability;
import dev.crawlmode.engine.faction.OptionLine;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class TurnoverTest {
    private static final Ability ABILITY = Ability.parse(OptionLine.parse("ability heap turnover cooldown=200 windup=36 active=94"
            + " damage=30 count=6 particle=minecraft:composter sound=minecraft:item.hoe.till"));
    private static final Lair LAIR = new Lair(0, 0, 16, 16);

    @Test
    void theDiggingStartsUnderTheVictim() {
        Turnover turnover = Turnover.of(ABILITY, LAIR, 12, 12);

        assertTrue(turnover.digs(0, 12, 12));
    }

    @Test
    void theQuartersAreDugAroundTheClock() {
        Turnover turnover = Turnover.of(ABILITY, LAIR, 3, 3);

        assertTrue(turnover.digs(1, 12, 3) && turnover.digs(2, 12, 12) && turnover.digs(3, 3, 12) && turnover.digs(4, 3, 3));
    }

    @Test
    void whoeverFollowsBehindTheForkIsNeverDugUp() {
        Turnover turnover = Turnover.of(ABILITY, LAIR, 3, 3);

        assertTrue(IntStream.range(0, turnover.digs()).noneMatch(dig -> {
            Lane behind = turnover.square(turnover.behind(dig));
            return turnover.digs(dig, behind.x(), behind.z() + behind.length() / 2);
        }));
    }

    @Test
    void theQuarterJustDugIsTheGreenOneOfTheNextBeat() {
        Turnover turnover = Turnover.of(ABILITY, LAIR, 3, 12);

        assertEquals(turnover.dug(1), turnover.behind(2));
    }

    @Test
    void whoeverStandsStillIsDugUp() {
        Turnover turnover = Turnover.of(ABILITY, LAIR, 3, 3);

        assertEquals(2, IntStream.range(0, turnover.digs()).filter(dig -> turnover.digs(dig, 3, 3)).count());
    }

    @Test
    void aMarkedSquareHoldsExactlyItsQuarter() {
        Turnover turnover = Turnover.of(ABILITY, LAIR, 3, 3);

        for (int quarter = 0; quarter < Turnover.QUARTERS; quarter++) {
            Lane square = turnover.square(quarter);
            assertEquals(quarter, turnover.quarterAt(square.x() - square.halfWidth() + 0.1, square.z() + 0.1));
            assertEquals(quarter, turnover.quarterAt(square.x() + square.halfWidth() - 0.1, square.z() + square.length() - 0.1));
        }
    }

    @Test
    void thereIsTimeToWalkOnBetweenTwoDigs() {
        assertTrue(Turnover.of(ABILITY, LAIR, 3, 3).beat() >= 16);
        assertFalse(Turnover.of(ABILITY, LAIR, 3, 3).beat() > 30);
    }
}
