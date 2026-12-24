package dev.crawlmode.engine.faction;

import dev.crawlmode.engine.space.Vector;

public final class Facing {
    private static final double SHELL = 0.3;
    private static final double GAZE = 0.75;

    private Facing() {}

    public static boolean shields(double yaw, double strikerX, double strikerZ) {
        double away = Math.hypot(strikerX, strikerZ);
        double turn = Math.toRadians(yaw);
        return away == 0 || (-Math.sin(turn) * strikerX + Math.cos(turn) * strikerZ) / away >= SHELL;
    }

    public static boolean looksAt(Vector gaze, Vector towards) {
        return towards.length() == 0 || gaze.dot(towards) / towards.length() >= GAZE;
    }
}
