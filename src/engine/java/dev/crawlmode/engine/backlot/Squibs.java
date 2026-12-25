package dev.crawlmode.engine.backlot;

public final class Squibs {
    public static final int TICKS_APART = 8;
    private static final double SPACING = 1.7;

    private Squibs() {}

    public static double distance(int squib, double radius) {
        return radius + squib * radius * SPACING;
    }

    public static boolean goesOff(int squib, int ticksSinceTheFirst) {
        return ticksSinceTheFirst == squib * TICKS_APART;
    }
}
