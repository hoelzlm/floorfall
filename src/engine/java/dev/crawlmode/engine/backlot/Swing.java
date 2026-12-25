package dev.crawlmode.engine.backlot;

public final class Swing {
    private static final double LOWEST = 0.15;
    private static final double LIFT = 1.6;

    private Swing() {}

    public static double along(int tick, int ticks) {
        return Math.sin(Math.PI * Math.clamp((double) tick / ticks, 0, 1));
    }

    public static double lift(int tick, int ticks) {
        double fromTheMiddle = Math.abs(along(tick, ticks) - 0.5) * 2;
        return LOWEST + LIFT * fromTheMiddle * fromTheMiddle * Math.min(1, 4.0 * Math.min(tick, ticks - tick) / ticks);
    }

    public static boolean turnsBackAt(int tick, int ticks) {
        return tick == ticks / 2;
    }
}
