package dev.crawlmode.engine.audience;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.crawlmode.engine.content.DataFile;
import dev.crawlmode.engine.content.DataFormatException;
import java.io.StringReader;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

class AudienceRulesTest {
    static String shippedText() {
        return DataFile.read("/data/crawlmode/audience/audience.txt").text();
    }

    static AudienceRules shipped() {
        return AudienceRules.load(new StringReader(shippedText()));
    }

    private static String failure(String text) {
        return assertThrows(DataFormatException.class, () -> AudienceRules.load(new StringReader(text))).getMessage();
    }

    @Test
    void theShippedSponsorsLoveExplosionsSpellsAndNearDeathAmongOthers() {
        List<Set<Moment>> tastes = shipped().sponsors().stream().map(Sponsor::loves).toList();

        for (Moment taste : List.of(Moment.EXPLOSION_KILL, Moment.SPELL_KILL, Moment.CLOSE_KILL)) {
            assertEquals(1, tastes.stream().filter(loves -> loves.contains(taste)).count(), taste.key());
        }
    }

    @Test
    void everySponsorHasASloganForItsCrate() {
        String lines = DataFile.read("/data/crawlmode/host/lines.txt").text();

        assertEquals(List.of(), shipped().sponsors().stream().map(Sponsor::topic)
                .filter(topic -> !lines.contains(topic + ":")).toList());
    }

    @Test
    void badLinesAreRejectedWithTheirLineNumber() {
        for (String bad : List.of("applause | 3", "moment | juggling | 5", "moment | kill | many", "moment | kill | 0",
                "on-floor | 9 | 2", "repeat | 1.5 | 20", "boredom | 60", "crate | 9 | 3 | 3 | 12", "milestone | 500 | wooden",
                "sponsor | a | A | red | kill | minecraft:cake | 1", "sponsor | a | A | FF0000 | juggling | minecraft:cake | 1",
                "sponsor | a | A | FF0000 | kill | minecraft:cake | 1.5")) {
            assertTrue(failure("# ok\n" + bad).startsWith("audience.txt line 2: "), bad);
        }
    }

    @Test
    void nothingMayBeSetTwice() {
        assertTrue(failure("start | 5\nstart | 6").startsWith("audience.txt line 2: "));
        assertTrue(failure("milestone | 500 | copper\nmilestone | 500 | silver").startsWith("audience.txt line 2: "));
    }

    @Test
    void everySettingIsRequired() {
        for (String key : List.of("start", "moment | silly", "on-floor | 2", "low-health", "multi-kill", "repeat", "boredom",
                "rising", "chatter", "crate", "milestone", "sponsor")) {
            String without = Arrays.stream(shippedText().split("\n")).filter(line -> !line.startsWith(key + " |"))
                    .collect(Collectors.joining("\n"));
            assertTrue(failure(without).contains(key.replace(" |", "")), key);
        }
    }
}
