package dev.crawlmode.engine.faction;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

import dev.crawlmode.engine.content.DataFormatException;
import java.io.StringReader;
import org.junit.jupiter.api.Test;

class FlightTest {
    private static final String WASP = "creature wasp width=0.8 height=1 eye=0.5 speed=0.3 voice=minecraft:entity.bee behaviour=flyer hover=2 grounded=80";

    private static Creature creature(String line) {
        return Creatures.load(new StringReader(line)).creature("wasp").orElseThrow();
    }

    @Test
    void aCreatureThatHoversFlies() {
        assertEquals(new Flight(2, 80), creature(WASP).flight());
        assertFalse(creature(WASP.replace(" behaviour=flyer hover=2 grounded=80", "")).flight().flies());
    }

    @Test
    void onlyAFlierCanBeGrounded() {
        assertThrows(DataFormatException.class, () -> creature(WASP.replace(" behaviour=flyer hover=2", "")));
    }

    @Test
    void aFlierHoversAboveTheGroundItsTargetStandsOn() {
        assertEquals(67, new Flight(2, 80).altitude(65, 75, 1));
    }

    @Test
    void aFlierStaysBelowTheCeiling() {
        assertEquals(65.75, new Flight(2, 80).altitude(65, 67, 1));
    }

    @Test
    void aFlierNeverSinksIntoTheGroundOfALowPassage() {
        assertEquals(65, new Flight(2, 80).altitude(65, 66, 1.5));
    }
}
