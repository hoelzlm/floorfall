package dev.crawlmode.engine.garden;

import dev.crawlmode.engine.boss.Lane;
import java.util.List;
import java.util.stream.IntStream;

public final class Runners {
    public static final int WAVE_TICKS = 24;
    private static final int LANES = 4;

    private Runners() {}

    public static List<Lane> wave(int wave, double x, double z, double length, double halfWidth) {
        double turn = wave % 2 * Math.PI / LANES;
        return IntStream.range(0, LANES).mapToDouble(lane -> turn + lane * 2 * Math.PI / LANES)
                .mapToObj(angle -> new Lane(x, z, Math.cos(angle), Math.sin(angle), length, halfWidth)).toList();
    }
}
