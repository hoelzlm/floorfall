package dev.crawlmode.engine.garden;

public final class Shears {
    public static final double SAFE_WITHIN = 1.9;
    private static final double ARC = 0.1;

    private Shears() {}

    public static boolean cut(double distance, double cosineToFront, double reach) {
        return distance > SAFE_WITHIN && distance <= reach && cosineToFront >= ARC;
    }
}
