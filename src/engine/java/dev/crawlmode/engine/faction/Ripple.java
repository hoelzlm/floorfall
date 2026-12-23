package dev.crawlmode.engine.faction;

public record Ripple(double reach, int ticks) {
    private static final double HALF_WIDTH = 0.5;
    private static final double CLEARED_AT = 0.6;

    public double radiusAt(int tick) {
        return reach * tick / ticks;
    }

    public boolean hits(int tick, double distance, double height) {
        return Math.abs(distance - radiusAt(tick)) <= HALF_WIDTH && height < CLEARED_AT;
    }
}
