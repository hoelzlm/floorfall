package dev.crawlmode.engine.magic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.crawlmode.engine.content.DataFormatException;
import java.io.StringReader;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

class SpellRulesTest {
    private static final String RANKS = "ranks | 10 | 20\ntome | 5\nbosses | 0.25\n";
    private static final String BOLT =
            "spell | zap | Zap | bolt | ff8800 | cost=4+0.5 cooldown=2-0.5 power=5+1.5 range=30 count=1+0.5 | Goes zap.\n";

    private static SpellRules load(String text) {
        return SpellRules.load(new StringReader(text));
    }

    private static String refusal(String text) {
        return assertThrows(DataFormatException.class, () -> load(text)).getMessage();
    }

    @Test
    void aSpellIsReadFromItsLine() {
        SpellDef zap = load(RANKS + BOLT).find("zap").orElseThrow();
        assertEquals("Zap", zap.name());
        assertEquals("Goes zap.", zap.text());
        assertEquals(SpellShape.BOLT, zap.shape());
        assertEquals(0xFF8800, zap.colour());
    }

    @Test
    void everyMeasureGrowsWithTheRank() {
        SpellDef zap = load(RANKS + BOLT).find("zap").orElseThrow();
        assertEquals(4, zap.cost(1));
        assertEquals(5, zap.cost(3));
        assertEquals(40, zap.cooldownTicks(1));
        assertEquals(20, zap.cooldownTicks(3));
        assertEquals(8, zap.strength(3, 0).power(), 1e-9);
        assertEquals(1, zap.strength(2, 0).count());
        assertEquals(2, zap.strength(3, 0).count());
    }

    @Test
    void spellPowerRaisesThePowerAlone() {
        SpellStrength strong = load(RANKS + BOLT).find("zap").orElseThrow().strength(1, 0.5);
        assertEquals(7.5, strong.power(), 1e-9);
        assertEquals(30, strong.range(), 1e-9);
    }

    @Test
    void aBossFeelsOnlyAShareOfTheControl() {
        SpellStrength strength = load(RANKS + BOLT).find("zap").orElseThrow().strength(1, 0);
        assertEquals(0.25, strength.holdOn(true), 1e-9);
        assertEquals(1, strength.holdOn(false), 1e-9);
    }

    @Test
    void aBadLineIsRefusedWithItsNumber() {
        assertTrue(refusal(RANKS + BOLT.replace("bolt", "bolts")).startsWith("spells.txt line 4: "));
        assertTrue(refusal(RANKS + BOLT.replace("power=5+1.5", "power=lots")).contains("power"));
        assertTrue(refusal(RANKS + BOLT.replace("ff8800", "orange")).contains("orange"));
        assertTrue(refusal(RANKS + BOLT.replace("zap |", "Zap! |")).contains("Zap!"));
        assertTrue(refusal(RANKS + BOLT + BOLT).startsWith("spells.txt line 5: "));
    }

    @Test
    void aShapeNeedsExactlyItsOwnMeasures() {
        assertTrue(refusal(RANKS + BOLT.replace(" range=30", "")).contains("range"));
        assertTrue(refusal(RANKS + BOLT.replace(" range=30", " range=30 radius=3")).contains("radius"));
    }

    @Test
    void aMeasureMustNotShrinkToNothing() {
        assertTrue(refusal(RANKS + BOLT.replace("cooldown=2-0.5", "cooldown=1-0.5")).contains("cooldown"));
    }

    @Test
    void theRulesForAllSpellsAreRequired() {
        assertTrue(refusal("bosses | 0\n" + BOLT).contains("ranks"));
        assertTrue(refusal("ranks | 10 | 20\nbosses | 0\n" + BOLT).contains("tome"));
        assertTrue(refusal("ranks | 10 | 20\ntome | 5\n" + BOLT).contains("bosses"));
        assertTrue(refusal("ranks | 10 | 20\ntome | 5\nbosses | 1.5\n" + BOLT).contains("bosses"));
        assertTrue(refusal(RANKS).contains("spell"));
    }

    @Test
    void theShippedSpellsCoverEveryShapeAndLookDifferent() {
        List<SpellDef> spells = SpellRules.shipped().spells();
        assertEquals(36, spells.size());
        assertEquals(EnumSet.allOf(SpellShape.class), spells.stream().map(SpellDef::shape).collect(Collectors.toSet()));
        Set<Integer> colours = new HashSet<>();
        spells.forEach(spell -> assertTrue(colours.add(spell.colour()), spell.id() + " shares its colour"));
        assertEquals(5, SpellRules.shipped().maxRank());
    }

    @Test
    void noSpellKeepsMonstersOutOfTheFightForGood() {
        double mostSpellPower = 1.25;
        for (SpellDef spell : SpellRules.shipped().spells()) {
            if (EnumSet.of(SpellShape.PAUSE, SpellShape.CRITTER, SpellShape.TURN, SpellShape.VEIL, SpellShape.GUM).contains(spell.shape())) {
                for (int rank = 1; rank <= SpellRules.shipped().maxRank(); rank++) {
                    assertTrue(spell.strength(rank, mostSpellPower).powerTicks() < spell.cooldownTicks(rank), spell.id() + " at rank " + rank);
                }
            }
        }
    }

    @Test
    void aNewCrawlerCanPayForEveryShippedSpell() {
        for (SpellDef spell : SpellRules.shipped().spells()) {
            assertTrue(spell.cost(1) <= 40, spell.id());
            assertTrue(Arrays.stream(new int[] {1, 2, 3, 4, 5}).allMatch(rank -> spell.cost(rank) <= 60), spell.id());
        }
    }
}
