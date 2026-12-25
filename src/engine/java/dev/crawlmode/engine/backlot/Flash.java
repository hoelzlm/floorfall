package dev.crawlmode.engine.backlot;

public final class Flash {
    private static final double IN_VIEW = 0.4;

    private Flash() {}

    public static boolean blinds(double cosineOfLook) {
        return cosineOfLook >= IN_VIEW;
    }
}
