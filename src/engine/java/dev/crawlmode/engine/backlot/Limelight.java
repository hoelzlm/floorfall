package dev.crawlmode.engine.backlot;

public final class Limelight {
    public static final double IN_THE_LIGHT = 1.5;

    private Limelight() {}

    public static double share(boolean attackerIsLit, boolean victimIsLit) {
        return (attackerIsLit ? IN_THE_LIGHT : 1) * (victimIsLit ? IN_THE_LIGHT : 1);
    }

    public static double step(double distance, double speed) {
        return distance <= speed ? 1 : speed / distance;
    }
}
