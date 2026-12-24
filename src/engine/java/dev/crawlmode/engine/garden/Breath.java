package dev.crawlmode.engine.garden;

public final class Breath {
    private static final double STRONGEST = 0.115;
    private static final double WEAKER_PER_BLOCK = 0.003;
    private static final double FULL_WITHIN = 4;

    private Breath() {}

    public static double pull(double distance) {
        return STRONGEST - WEAKER_PER_BLOCK * Math.clamp(distance - FULL_WITHIN, 0, 2 * FULL_WITHIN);
    }
}
