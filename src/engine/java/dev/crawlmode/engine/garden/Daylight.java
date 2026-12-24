package dev.crawlmode.engine.garden;

public final class Daylight {
    private static final int FULL = 15;

    private Daylight() {}

    public static boolean withers(int skyLight) {
        return skyLight >= FULL;
    }
}
