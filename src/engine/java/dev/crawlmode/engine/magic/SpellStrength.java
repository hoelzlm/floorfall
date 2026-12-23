package dev.crawlmode.engine.magic;

public record SpellStrength(double power, double range, double radius, double seconds, int count,
        double bossShare) {
    static final int TICKS_PER_SECOND = 20;

    public int ticks() {
        return ticks(seconds);
    }

    public int powerTicks() {
        return ticks(power);
    }

    public double holdOn(boolean boss) {
        return boss ? bossShare : 1;
    }

    static int ticks(double seconds) {
        return (int) Math.round(seconds * TICKS_PER_SECOND);
    }
}
