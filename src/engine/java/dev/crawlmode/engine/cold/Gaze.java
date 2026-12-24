package dev.crawlmode.engine.cold;

public final class Gaze {
    private static final int PATIENCE = 120;
    private static final double SIDES = 0.5;

    private Gaze() {}

    public static boolean isOn(double lookX, double lookZ, double towardsX, double towardsZ) {
        double look = Math.hypot(lookX, lookZ);
        double way = Math.hypot(towardsX, towardsZ);
        return look > 0 && way > 0 && (lookX * towardsX + lookZ * towardsZ) / (look * way) >= SIDES;
    }

    public static boolean holdsBack(int watchedFor) {
        return watchedFor > 0 && watchedFor <= PATIENCE;
    }
}
