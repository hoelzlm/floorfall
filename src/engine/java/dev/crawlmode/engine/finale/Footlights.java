package dev.crawlmode.engine.finale;

public final class Footlights {
    public enum Light { DARK, GLOWING, BURNING }

    public static final int CYCLE = 160;
    private static final int TURN = CYCLE / 2;
    private static final int GLOWS = 30;
    private static final int BURNS = 40;
    private static final double SHARE = 0.1;
    private static final double A_HEART = 2;

    private Footlights() {}

    public static Light at(long time, int row) {
        long into = Math.floorMod(time + (long) row * TURN, CYCLE);
        return into < GLOWS ? Light.GLOWING : into < GLOWS + BURNS ? Light.BURNING : Light.DARK;
    }

    public static double burn(double maxHealth, double health) {
        return Math.max(0, Math.min(maxHealth * SHARE, health - A_HEART));
    }
}
