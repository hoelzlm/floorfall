package dev.crawlmode.engine.faction;

public record Leap(double forward, double up, int ticks) {
    private static final double GRAVITY = 0.05;
    private static final int SHORTEST = 8;

    public static Leap to(double distance, double rise, double speed, int longest) {
        int ticks = Math.min(longest, Math.max(SHORTEST, (int) Math.ceil(distance / speed)));
        return new Leap(distance / ticks, rise / ticks + GRAVITY * (ticks - 1) / 2, ticks);
    }

    public double riseAt(int tick) {
        return up - GRAVITY * tick;
    }
}
