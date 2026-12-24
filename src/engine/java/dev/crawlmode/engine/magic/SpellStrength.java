package dev.crawlmode.engine.magic;

import dev.crawlmode.engine.Clock;

public record SpellStrength(double power, double range, double radius, double seconds, int count, double health,
        double bossShare) {
    public int ticks() {
        return Clock.ticks(seconds);
    }

    public int powerTicks() {
        return Clock.ticks(power);
    }

    public double holdOn(boolean boss) {
        return boss ? bossShare : 1;
    }
}
