package dev.crawlmode.engine.faction;

public record Leap(double distance, double rise, int ticks) {
    public static final double PEAK = 1.2;

    public double forward() {
        return distance / ticks;
    }

    public double up(int tick) {
        return height(tick + 1) - height(tick);
    }

    private double height(int tick) {
        double share = (double) tick / ticks;
        return rise * share + 4 * PEAK * share * (1 - share);
    }
}
