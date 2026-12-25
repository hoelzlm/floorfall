package dev.crawlmode.engine.calling;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.crawlmode.engine.content.DataFile;
import dev.crawlmode.engine.content.DataFormatException;
import dev.crawlmode.engine.magic.SpellRules;
import dev.crawlmode.engine.progression.Stat;
import java.io.StringReader;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class CallingRulesTest {
    private static final String HEAD = """
            floor | 3
            grows | 6
            seconds | 60
            close-call | 0.25 | 10
            ranged | minecraft:bow
            late | you came late
            luck | the wheel stopped there
            """;
    private static final String BOOM =
            "calling | boom | Boom | ff8800 | own-blast=3 | you blew up {count} times | vigor+5 might+2 | minecraft:tnt*4 "
                    + "| cannonball throw=1 power=3 radius=4 most=18 | Goes far.\n";
    private static final String ZAP =
            "calling | zap | Zap | ff8800 | spell-cast=9 | you cast {count} Spells | wits+5 | spell=zap | encore mana=8 | Again.\n";
    private static final String HIT =
            "calling | hit | Hit | ff8800 | bare-kill=4 | you hit {count} | might+5 | minecraft:apple | combo power=5 every=4 seconds=3 finish=2 | Hits.\n";
    private static final String HIGHER = "improvement | boom | higher | Higher | lift=2 most=30 | Goes up.\n";
    private static final String FURTHER = "improvement | boom | further | Further | throw=2 | Goes on.\n";
    private static final String GROWTH = HIGHER + FURTHER
            + "improvement | zap | rich | Rich | mana=20 | Pays.\nimprovement | zap | any | Any | after=4 | Any.\n"
            + "improvement | hit | long | Long | every=9 | Nine.\nimprovement | hit | round | Round | sweep=3 | Round.\n";
    private static final String STARTERS = GROWTH + "newcomers | boom zap hit\n";

    private static CallingRules load(String text) {
        return CallingRules.load(new StringReader(text));
    }

    private static String complaint(String text) {
        return assertThrows(DataFormatException.class, () -> load(text)).getMessage();
    }

    @Test
    void aCallingHasStatsAGiftAndAPassive() {
        CallingRules rules = load(HEAD + BOOM + ZAP + HIT + STARTERS);
        Calling boom = rules.find("boom").orElseThrow();
        assertEquals(Map.of(Stat.VIGOR, 5, Stat.MIGHT, 2), boom.stats());
        assertEquals(new Passive.Cannonball(1, 0.85, 3, 4, 18, 0), boom.passive());
        assertEquals("minecraft:tnt", ((Gift.Items) boom.gift()).items().getFirst().id());
        assertEquals(4, ((Gift.Items) boom.gift()).items().getFirst().count());
        assertEquals(new Gift.Spell("zap"), rules.find("zap").orElseThrow().gift());
    }

    @Test
    void aBadLineIsNamedByItsNumber() {
        assertTrue(complaint(HEAD + BOOM.replace("vigor+5", "luck+5")).startsWith("callings.txt line 8: "));
        assertTrue(complaint(HEAD + BOOM.replace("own-blast", "yawning")).startsWith("callings.txt line 8: "));
        assertTrue(complaint(HEAD + BOOM.replace("cannonball", "teapot")).startsWith("callings.txt line 8: "));
        assertTrue(complaint(HEAD + BOOM.replace(" most=18", "")).contains("missing 'most'"));
        assertTrue(complaint(HEAD + BOOM.replace("most=18", "most=18 tea=1")).contains("unknown option 'tea'"));
        assertTrue(complaint(HEAD + BOOM + BOOM).contains("duplicate"));
        assertTrue(complaint(HEAD + BOOM.replace("{count}", "many")).contains("{count}"));
    }

    @Test
    void aFileNeedsItsGeneralLinesAndThreeKnownNewcomers() {
        assertTrue(complaint(BOOM + ZAP + HIT + STARTERS).contains("missing"));
        assertTrue(complaint(HEAD + BOOM + ZAP + HIT).contains("newcomers"));
        assertTrue(complaint(HEAD + BOOM + ZAP + HIT + GROWTH + "newcomers | boom zap\n").contains("three"));
        assertTrue(complaint(HEAD + BOOM + ZAP + HIT + GROWTH + "newcomers | boom zap nobody\n").contains("nobody"));
    }

    @Test
    void anImprovementChangesSomeMeasuresAndKeepsTheRest() {
        Calling boom = load(HEAD + BOOM + ZAP + HIT + STARTERS).find("boom").orElseThrow();
        assertEquals(new Passive.Cannonball(1, 2, 3, 4, 30, 0), boom.improvement("higher").orElseThrow().passive());
        assertEquals(new Passive.Cannonball(2, 0.85, 3, 4, 18, 0), boom.improvement("further").orElseThrow().passive());
    }

    @Test
    void everyCallingNeedsTwoDifferentImprovementsOfItsOwnKind() {
        String all = HEAD + BOOM + ZAP + HIT + STARTERS;
        assertTrue(complaint(all.replace(FURTHER, "")).contains("boom needs exactly two improvements"));
        assertTrue(complaint(all.replace("| further |", "| higher |")).contains("duplicate"));
        assertTrue(complaint(all.replace("| further |", "| zap |")).contains("duplicate"));
        assertTrue(complaint(all.replace("throw=2", "mana=2")).contains("unknown option 'mana'"));
        assertTrue(complaint(all.replace("throw=2", "throw=1")).contains("changes nothing"));
        assertTrue(complaint(all.replace("improvement | boom | higher", "improvement | nobody | higher")).contains("nobody"));
        assertTrue(complaint(all.replace("grows | 6", "grows | 3")).contains("grows"));
    }

    @Test
    void theShippedCallingsAreManyAndEachPlaysInItsOwnWay() {
        List<Calling> callings = CallingRules.shipped().all();
        assertEquals(30, callings.size());
        assertEquals(callings.size(), callings.stream().map(calling -> calling.passive().getClass()).distinct().count());
        assertEquals(callings.size(), callings.stream().map(Calling::deed).distinct().count());
    }

    @Test
    void aStartingSpellMustExist() {
        CallingRules.shipped().requireSpells(SpellRules.shipped());
        CallingRules rules = load(HEAD + BOOM + ZAP + HIT + STARTERS);
        assertTrue(assertThrows(DataFormatException.class, () -> rules.requireSpells(SpellRules.shipped())).getMessage()
                .contains("zap"));
    }

    @Test
    void noLinePutsAnArticleBeforeANameThatMayStartWithAVowel() {
        List<String> wrong = DataFile.read("/data/crawlmode/host/lines.txt").text().lines()
                .filter(line -> line.matches("(?i).*\\ban? \\{calling}.*")).toList();
        assertEquals(List.of(), wrong);
    }
}
