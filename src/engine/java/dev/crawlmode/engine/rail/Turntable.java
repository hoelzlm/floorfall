package dev.crawlmode.engine.rail;

public record Turntable(double start, int way, double speed, double halfWidth, double reach) {
    private static final double KNEE_HIGH = 0.5;

    public double yaw(int tick) {
        return start + way * speed * tick;
    }

    public boolean sweeps(int tick, double x, double z, double above) {
        double turn = Math.toRadians(yaw(tick));
        double aside = Math.abs(x * Math.cos(turn) + z * Math.sin(turn));
        return above < KNEE_HIGH && Math.hypot(x, z) <= reach && aside <= halfWidth;
    }
}
