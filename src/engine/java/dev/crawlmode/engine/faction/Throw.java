package dev.crawlmode.engine.faction;

public record Throw(double forward, double up) {
    public static final double GRAVITY = 0.05;
    private static final int SHORTEST_FLIGHT = 8;

    public static Throw arc(double distance, double rise, double speed) {
        double ticks = Math.max(SHORTEST_FLIGHT, distance / speed);
        return new Throw(distance / ticks, rise / ticks + GRAVITY * (ticks + 1) / 2);
    }
}
