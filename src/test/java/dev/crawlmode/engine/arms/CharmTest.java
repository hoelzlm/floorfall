package dev.crawlmode.engine.arms;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.crawlmode.engine.content.DataFormatException;
import dev.crawlmode.engine.space.Vector;
import java.io.StringReader;
import java.util.List;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

class CharmTest {
    private static final Vector NORTH = new Vector(0, 0, -1);

    @Test
    void theShippedArsenalHasTwelveTrinketsThatEachDoSomethingElse() {
        List<Trinket> trinkets = Arsenal.shipped().trinkets();

        assertEquals(12, trinkets.size());
        assertEquals(12, trinkets.stream().map(trinket -> trinket.charm().getClass()).collect(Collectors.toSet()).size());
    }

    @Test
    void theMirrorCoversTheBackOnlyWhereverOneLooksUpOrDown() {
        Charm.Mirror mirror = new Charm.Mirror(50, 12);

        assertTrue(mirror.isBehind(NORTH, new Vector(1, 5, 4)));
        assertTrue(mirror.isBehind(new Vector(0, -0.99, -0.1), new Vector(0, 0, 4)));
        assertFalse(mirror.isBehind(NORTH, new Vector(4, 0, 0)));
        assertFalse(mirror.isBehind(NORTH, new Vector(0, 0, -4)));
        assertFalse(mirror.isBehind(NORTH, new Vector(0, 3, 0)));
        assertEquals(5, mirror.taken(10), 1e-9);
    }

    @Test
    void theInsurancePaysAShareAsLongAsThereAreCoins() {
        Charm.Insurance policy = new Charm.Insurance(25, 2);

        assertEquals(new Charm.Insurance.Claim(4, 6), policy.settle(8, 100));
        assertEquals(new Charm.Insurance.Claim(1, 7.5), policy.settle(8, 1));
        assertEquals(new Charm.Insurance.Claim(0, 8), policy.settle(8, 0));
        assertEquals(1, policy.settle(0.4, 100).coins());
    }

    @Test
    void noTrinketTakesAllHarmAway() {
        assertThrows(DataFormatException.class, () -> Arsenal.load(new StringReader("trinket halo gives=mirror softer=100 reach=5")));
        assertThrows(DataFormatException.class, () -> Arsenal.load(new StringReader("trinket halo gives=insurance share=100 coins=1")));
    }

    @Test
    void aRecordGrowsOnlySoFar() {
        Charm.Record record = new Charm.Record(5, 40);

        assertEquals(1, record.times(0), 1e-9);
        assertEquals(1.15, record.times(3), 1e-9);
        assertEquals(1.4, record.times(1000), 1e-9);
    }

    @Test
    void aStompGrowsWithTheFallButOnlySoFar() {
        Charm.Spring spring = new Charm.Spring(7, 14, 0.85, 1);

        assertEquals(9, spring.stomp(2), 1e-9);
        assertEquals(14, spring.stomp(80), 1e-9);
    }
}
