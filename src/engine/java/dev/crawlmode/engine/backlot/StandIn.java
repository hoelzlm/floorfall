package dev.crawlmode.engine.backlot;

import dev.crawlmode.engine.boss.Lair;

public final class StandIn {
    private static final double KEEPS_OFF_THE_WALL = 1.5;

    private StandIn() {}

    public static double x(Lair lair, double crawlerX) {
        return Math.clamp(2 * lair.centreX() - crawlerX, lair.minX() + KEEPS_OFF_THE_WALL, lair.maxX() - KEEPS_OFF_THE_WALL);
    }

    public static double z(Lair lair, double crawlerZ) {
        return Math.clamp(2 * lair.centreZ() - crawlerZ, lair.minZ() + KEEPS_OFF_THE_WALL, lair.maxZ() - KEEPS_OFF_THE_WALL);
    }
}
