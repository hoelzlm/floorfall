package dev.crawlmode.engine.arms;

public record Sight(double degrees, double slack) {
    public static final Sight WEAPON = new Sight(12, 0);
    public static final Sight SPELL = new Sight(20, 0.3);
}
