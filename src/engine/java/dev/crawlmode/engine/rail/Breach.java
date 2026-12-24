package dev.crawlmode.engine.rail;

public record Breach(int cycle) {
    private static final int STAYS_UP = 14;

    public static Breach of(int active, int count) {
        return new Breach(active / count);
    }

    public boolean picksAPlaceAt(int tick) {
        return tick % cycle == 0;
    }

    public int notice() {
        return cycle - STAYS_UP;
    }

    public boolean burstsAt(int tick) {
        return tick % cycle == notice();
    }

    public boolean isUnder(int tick) {
        return tick % cycle < notice();
    }
}
