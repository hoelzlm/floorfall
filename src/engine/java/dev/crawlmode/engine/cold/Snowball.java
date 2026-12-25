package dev.crawlmode.engine.cold;

public record Snowball(double range, double fullRadius) {
    private static final double STARTS_WITH = 0.35;

    private double grown(double rolled) {
        return STARTS_WITH + (1 - STARTS_WITH) * Math.clamp(rolled / range, 0, 1);
    }

    public double radius(double rolled) {
        return fullRadius * grown(rolled);
    }

    public double damage(double rolled, double fullDamage) {
        return fullDamage * grown(rolled);
    }
}
