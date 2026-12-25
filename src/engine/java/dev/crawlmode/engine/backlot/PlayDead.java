package dev.crawlmode.engine.backlot;

public final class PlayDead {
    public static final int LIES_TICKS = 70;
    private static final double UP_AGAIN_SHARE = 0.5;
    private static final double LAST_BREATH = 1;

    private boolean performed;
    private int left;

    public double admit(double damage, double health) {
        if (performed || damage < health) {
            return damage;
        }
        performed = true;
        left = LIES_TICKS;
        return Math.max(0, health - LAST_BREATH);
    }

    public boolean isDown() {
        return left > 0;
    }

    public boolean getsUp() {
        return left > 0 && --left == 0;
    }

    public boolean encore() {
        boolean called = isDown();
        left = 0;
        return called;
    }

    public static double healthAfter(double most) {
        return most * UP_AGAIN_SHARE;
    }
}
