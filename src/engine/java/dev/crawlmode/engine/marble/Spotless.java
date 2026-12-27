package dev.crawlmode.engine.marble;

import dev.crawlmode.engine.faction.Ability;

public record Spotless(int windup, int active, double radius) {
    public static final int PRINT_EVERY = 6;

    public static Spotless of(Ability ability) {
        return new Spotless(ability.windup(), ability.active(), ability.radius());
    }

    public boolean printsAt(int tick) {
        return tick >= 0 && tick < windup && tick % PRINT_EVERY == 0;
    }

    public int prints() {
        return (windup + PRINT_EVERY - 1) / PRINT_EVERY;
    }

    public int scrubbedAt(int print) {
        return windup + print * active / prints();
    }

    public boolean catches(double printX, double printZ, double atX, double atZ, double reach) {
        return Math.hypot(atX - printX, atZ - printZ) <= radius + reach;
    }
}
