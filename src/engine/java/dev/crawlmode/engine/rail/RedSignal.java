package dev.crawlmode.engine.rail;

public final class RedSignal {
    private static final double STANDS_STILL = 0.04;
    private static final int THROWN_FOR = 12;

    private RedSignal() {}

    public static boolean catches(double step, int ticksSinceHurt) {
        return step > STANDS_STILL && ticksSinceHurt > THROWN_FOR;
    }
}
