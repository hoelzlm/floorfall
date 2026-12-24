package dev.crawlmode.engine.garden;

public final class Cap {
    private static final double FRONT = 0.35;
    private static final double BACK = -0.35;
    private static final double BARE_BACK_SHARE = 1.5;

    private Cap() {}

    public static double share(double cosineToFront) {
        return cosineToFront >= FRONT ? 0 : cosineToFront <= BACK ? BARE_BACK_SHARE : 1;
    }
}
