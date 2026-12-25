package dev.crawlmode.engine.boss;

public record Sweep(double startYaw, double length, double halfWidth, int ticks) {
    private static final double JUMPED = 0.45;
    private static final double DUCKED = -0.7;

    public double yawAt(int tick) {
        return startYaw + 360.0 * tick / ticks;
    }

    public Lane laneAt(int tick, double x, double z) {
        double yaw = Math.toRadians(yawAt(tick));
        return new Lane(x, z, -Math.sin(yaw), Math.cos(yaw), length, halfWidth);
    }

    public boolean hits(int tick, double awayX, double awayZ, double aboveFloor) {
        return aboveFloor < JUMPED && aboveFloor > DUCKED && Math.hypot(awayX, awayZ) <= length
                && laneAt(tick, 0, 0).covers(awayX, awayZ, 0);
    }
}
