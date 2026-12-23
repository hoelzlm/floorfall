package dev.crawlmode.engine.settings;

import java.util.Locale;

public enum Difficulty {
    EASY(0.75, 0.6),
    NORMAL(1, 1),
    HARD(1.3, 1.2),
    BRUTAL(1.6, 1.4);

    private final double healthFactor;
    private final double damageFactor;

    Difficulty(double healthFactor, double damageFactor) {
        this.healthFactor = healthFactor;
        this.damageFactor = damageFactor;
    }

    public double healthFactor() {
        return healthFactor;
    }

    public double damageFactor() {
        return damageFactor;
    }

    public String describe() {
        return String.format(Locale.ROOT, "%s: monsters have %.0f%% health and deal %.0f%% damage",
                name().toLowerCase(Locale.ROOT), healthFactor * 100, damageFactor * 100);
    }
}
