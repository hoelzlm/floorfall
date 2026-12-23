package dev.crawlmode.engine.progression;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.crawlmode.engine.content.DataFormatException;
import java.io.IOException;
import java.io.InputStream;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class ProgressionRulesTest {
    static String shippedText() {
        try (InputStream in = ProgressionRulesTest.class.getResourceAsStream(
                "/data/crawlmode/progression/progression.txt")) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new AssertionError(e);
        }
    }

    private static String problemWith(String text) {
        return assertThrows(DataFormatException.class, () -> ProgressionRules.load(new StringReader(text)))
                .getMessage();
    }

    private static int lineOf(String text, String line) {
        return text.lines().toList().indexOf(line) + 1;
    }

    private static void assertRefused(String line, String replacement, String reason) {
        String shipped = shippedText();
        assertTrue(shipped.contains(line), line);
        String problem = problemWith(shipped.replace(line, replacement));
        assertTrue(problem.startsWith("progression.txt line " + lineOf(shipped, line) + ": "), problem);
        assertTrue(problem.contains(reason), problem);
    }

    @Test
    void shippedFileLoads() {
        ProgressionRules.load(new StringReader(shippedText()));
    }

    @Test
    void malformedLinesAreRefusedWithTheirLineNumber() {
        assertRefused("max-level | 30", "max-levle | 30", "unknown key 'max-levle'");
        assertRefused("max-level | 30", "max-level | many", "not a number 'many'");
        assertRefused("max-level | 30", "max-level | 1", "at least 2");
        assertRefused("points-per-level | 3", "points-per-level", "expected 2 fields");
        assertRefused("curve | 90 | 25", "curve | 0 | 25", "at least 1");
        assertRefused("award | kill.grunt | 11", "award | kill.grnut | 11", "unknown award 'kill.grnut'");
        assertRefused("award | kill.grunt | 11", "award | kill.grunt | -8", "at least 0");
        assertRefused("floor | 2 | 3", "floor | 9 | 3", "unknown Floor 9");
        assertRefused("per-point | max-mana | 1.5", "per-point | max-manna | 1.5", "unknown bonus 'max-manna'");
        assertRefused("mana | 40 | 1", "mana | 40 | NaN", "not a number 'NaN'");
        assertRefused("award | kill.elite | 24", "award | kill.grunt | 24", "'kill.grunt' is already set");
    }

    @Test
    void missingEntriesAreNamed() {
        String shipped = shippedText();
        assertEquals("missing 'max-stat'", problemWith(shipped.replace("max-stat | 40", "")));
        assertEquals("missing 'award | descent'", problemWith(shipped.replace("award | descent | 150", "")));
        assertEquals("missing 'floor | 3'", problemWith(shipped.replace("floor | 3 | 5", "")));
        assertEquals("missing 'per-point | spell-power'",
                problemWith(shipped.replace("per-point | spell-power | 0.025", "")));
    }
}
