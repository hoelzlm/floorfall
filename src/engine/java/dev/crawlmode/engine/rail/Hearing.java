package dev.crawlmode.engine.rail;

public final class Hearing {
    public static final int ECHOES = 40;
    private static final double FAINTEST_STEP = 0.03;
    private static final double LONGEST_STEP = 1.5;
    private static final long NEVER = Long.MIN_VALUE / 2;

    private long lastNoise = NEVER;

    public static double step(double x, double z) {
        double step = Math.hypot(x, z);
        return step > LONGEST_STEP ? 0 : step;
    }

    public void listen(long now, double step, boolean sneaks, boolean strikes) {
        if (strikes || !sneaks && step > FAINTEST_STEP) {
            lastNoise = now;
        }
    }

    public boolean hears(long now) {
        return now - lastNoise <= ECHOES;
    }

    public boolean isLoudNow(long now) {
        return now - lastNoise <= 1;
    }
}
