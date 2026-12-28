package dev.crawlmode.engine.floorgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

import java.time.Duration;
import java.util.Random;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class SectionsTest {
    @ParameterizedTest
    @ValueSource(ints = {8, 9})
    void aFloorOfManySectionsWithoutSeatsIsStillLaidOut(int areas) {
        assertTimeoutPreemptively(Duration.ofSeconds(20), () -> {
            for (long seed = 0; seed < 2000; seed++) {
                assertEquals(areas, Sections.grow(areas, new Random(seed)).centres().stream().distinct().count(), "seed " + seed);
            }
        });
    }
}
