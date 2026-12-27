package dev.crawlmode.engine.village;

import dev.crawlmode.engine.faction.Ability;

public record HighWater(double centreX, double centreZ, double radius, int second) {
    private static final int SETTLES = 4;

    public static HighWater of(Ability ability, double centreX, double centreZ) {
        return new HighWater(centreX, centreZ, ability.radius(), ability.active() - SETTLES);
    }

    private boolean isInside(double x, double z) {
        return Math.hypot(x - centreX, z - centreZ) <= radius;
    }

    public boolean floodsFirst(double x, double z) {
        return !isInside(x, z);
    }

    public boolean floodsSecond(double x, double z) {
        return isInside(x, z);
    }
}
