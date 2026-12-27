package dev.crawlmode.engine.rail;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class FourBeatsTest {
    private static final FourBeats SONG = new FourBeats(80, 20, 4);
    private static final double[] JUMP = {0, 0.42, 0.75, 1.00, 1.17, 1.25, 1.25, 1.17, 1.02, 0.80, 0.52, 0.19};

    @Test
    void theCountInHasTheSamePaceAsTheBeats() {
        assertEquals(List.of(0, 20, 40, 60), IntStream.range(0, 200).filter(tick -> SONG.countedAt(tick).isPresent()).boxed().toList());
        assertEquals(List.of(80, 100, 120, 140), IntStream.range(0, 200).filter(tick -> SONG.beatAt(tick).isPresent()).boxed().toList());
    }

    @Test
    void whoStandsOnTheFloorIsHit() {
        assertFalse(FourBeats.isSpared(true, 0));
        assertFalse(FourBeats.isSpared(true, 0.5));
    }

    @Test
    void whoIsUpInAJumpIsSpared() {
        assertTrue(FourBeats.isSpared(false, 1.2));
    }

    @Test
    void holdingTheJumpKeyNeverClearsAllFourBeats() {
        for (int phase = 0; phase < JUMP.length; phase++) {
            int since = phase;
            assertTrue(IntStream.range(0, SONG.beats()).anyMatch(beat -> {
                double above = JUMP[(SONG.fallsAt(beat) + since) % JUMP.length];
                return !FourBeats.isSpared(above == 0, above);
            }), "phase " + phase);
        }
    }
}
