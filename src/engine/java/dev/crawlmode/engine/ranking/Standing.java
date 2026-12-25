package dev.crawlmode.engine.ranking;

public record Standing(int floor, int level, int bosses, long viewers) {
    public static final Standing NONE = new Standing(0, 1, 0, 0);
    private static final int PER_FLOOR = 1000;
    private static final int PER_LEVEL = 100;
    private static final int PER_BOSS = 150;
    private static final int PER_TENFOLD_VIEWERS = 100;

    public long points() {
        return (long) PER_FLOOR * floor + (long) PER_LEVEL * level + (long) PER_BOSS * bosses
                + Math.round(PER_TENFOLD_VIEWERS * Math.log10(1 + viewers));
    }

    public Standing best(int reachedFloor, int reachedLevel, long watching) {
        return new Standing(Math.max(floor, reachedFloor), Math.max(level, reachedLevel), bosses, Math.max(viewers, watching));
    }

    public Standing withBoss() {
        return new Standing(floor, level, bosses + 1, viewers);
    }
}
