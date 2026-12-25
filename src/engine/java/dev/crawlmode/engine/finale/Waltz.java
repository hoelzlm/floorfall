package dev.crawlmode.engine.finale;

import dev.crawlmode.engine.space.Vector;

public final class Waltz {
    public static final int BEAT = 12;
    public static final int BAR = 3 * BEAT;
    private static final double TURN = Math.PI / 3;
    private static final int GLIDES = 2 * BEAT;

    private final double start;
    private final double reach;
    private final int way;

    public Waltz(double towardsX, double towardsZ, double reach, boolean clockwise) {
        this.start = Math.atan2(towardsZ, towardsX);
        this.reach = reach;
        this.way = clockwise ? 1 : -1;
    }

    public Vector floor(int tick) {
        double glided = Math.min(1, (double) (tick % BAR) / GLIDES);
        double turn = start + way * TURN * (tick / BAR + glided);
        return new Vector(Math.cos(turn) * reach, 0, Math.sin(turn) * reach);
    }

    public static boolean isBeat(int tick) {
        return tick % BEAT == 0;
    }

    public static boolean isLastOfTheBar(int tick) {
        return tick % BAR == BAR - 1;
    }

    public static boolean isOutOfStep(double fromThePair, double fromTheFloor, double range, double radius) {
        return fromThePair <= range && fromTheFloor > radius;
    }
}
