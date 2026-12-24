package dev.crawlmode.engine.cold;

public record CleaverFlight(int ticks) {
    public double shareOfTheWay(int tick) {
        return Math.sin(Math.PI * Math.clamp((double) tick / ticks, 0, 1));
    }

    public boolean comesBack(int tick) {
        return 2 * tick > ticks;
    }
}
