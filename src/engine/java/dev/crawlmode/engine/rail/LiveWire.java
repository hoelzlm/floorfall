package dev.crawlmode.engine.rail;

public final class LiveWire {
    private static final double THICK = 0.45;

    private LiveWire() {}

    public static boolean touches(double fromX, double fromZ, double toX, double toZ, double x, double z) {
        double wayX = toX - fromX;
        double wayZ = toZ - fromZ;
        double square = wayX * wayX + wayZ * wayZ;
        double share = square == 0 ? 0 : Math.clamp(((x - fromX) * wayX + (z - fromZ) * wayZ) / square, 0, 1);
        return Math.hypot(fromX + wayX * share - x, fromZ + wayZ * share - z) <= THICK;
    }
}
