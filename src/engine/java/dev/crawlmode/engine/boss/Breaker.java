package dev.crawlmode.engine.boss;

import java.util.List;
import java.util.stream.IntStream;

public record Breaker(double fromX, double fromZ, boolean alongX, boolean forward, double width, double way, List<Integer> gaps, int ticks) {
    public static final int STRIPS = 5;
    private static final double DEPTH = 0.9;

    public static Breaker over(Lair lair, boolean alongX, boolean forward, List<Integer> gaps, int ticks) {
        double wideX = lair.maxX() - lair.minX();
        double wideZ = lair.maxZ() - lair.minZ();
        return new Breaker(lair.minX(), lair.minZ(), alongX, forward, alongX ? wideZ : wideX, alongX ? wideX : wideZ, List.copyOf(gaps), ticks);
    }

    private double strip() {
        return width / STRIPS;
    }

    public double gapCentre(int strip) {
        return (alongX ? fromZ : fromX) + (strip + 0.5) * strip();
    }

    public double frontAt(int tick) {
        double share = (double) tick / Math.max(1, ticks - 1);
        return (alongX ? fromX : fromZ) + way * (forward ? share : 1 - share);
    }

    public boolean hits(int tick, double x, double z) {
        double across = (alongX ? z - fromZ : x - fromX) / strip();
        double along = alongX ? x : z;
        return across >= 0 && across < STRIPS && !gaps.contains((int) across) && Math.abs(along - frontAt(tick)) <= DEPTH;
    }

    public List<Lane> dangers() {
        return IntStream.range(0, STRIPS).filter(strip -> !gaps.contains(strip)).mapToObj(this::lane).toList();
    }

    private Lane lane(int strip) {
        double towards = forward ? 1 : -1;
        double start = (alongX ? fromX : fromZ) + (forward ? 0 : way);
        return alongX ? new Lane(start, gapCentre(strip), towards, 0, way, strip() / 2)
                : new Lane(gapCentre(strip), start, 0, towards, way, strip() / 2);
    }
}
