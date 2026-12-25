package dev.crawlmode.engine.finale;

import dev.crawlmode.engine.space.Vector;

public final class HotLight {
    public static final int FLARES_AT = 22;
    private static final int COOLS = 2;

    private int heat;

    public boolean shine(boolean onSomeone) {
        heat = onSomeone ? heat + 1 : Math.max(0, heat - COOLS);
        if (heat < FLARES_AT) {
            return false;
        }
        heat = 0;
        return true;
    }

    public double heat() {
        return (double) heat / FLARES_AT;
    }

    public static Vector follow(Vector light, Vector target, double speed) {
        Vector way = target.minus(light);
        return way.length() <= speed ? target : light.plus(way.times(speed / way.length()));
    }
}
