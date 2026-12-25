package dev.crawlmode.engine.cold;

public record IceBlock(long meltsAt, double shell, double healsPerTick) {
    public static final double BRITTLE = 1.5;
    public static final int DAZED_FOR = 50;

    public static IceBlock bare(long now, int ticks) {
        return new IceBlock(now + ticks, 0, 0);
    }

    public static IceBlock keepingFresh(long now, int ticks, double shell, double missingHealth) {
        return new IceBlock(now + ticks, shell, missingHealth / ticks);
    }

    public boolean isKeepingFresh() {
        return shell > 0;
    }

    public boolean lasts(long now) {
        return now < meltsAt;
    }

    public IceBlock struck(long now, double damage) {
        return damage < shell ? new IceBlock(meltsAt, shell - damage, healsPerTick) : bare(now, DAZED_FOR);
    }

    public double passesOn(double damage) {
        return isKeepingFresh() ? 0 : damage * BRITTLE;
    }
}
