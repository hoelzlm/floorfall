package dev.crawlmode.engine.rail;

public final class CarriageDoor {
    public static final double TURNS = 2.6;
    private static final double COVERS = Math.cos(Math.toRadians(65));

    private CarriageDoor() {}

    public static boolean stops(double yaw, double fromX, double fromZ) {
        double distance = Math.hypot(fromX, fromZ);
        double turn = Math.toRadians(yaw);
        return distance == 0 || (fromX * -Math.sin(turn) + fromZ * Math.cos(turn)) / distance >= COVERS;
    }

    public static double turn(double yaw, double wanted) {
        double way = ((wanted - yaw) % 360 + 540) % 360 - 180;
        return yaw + Math.clamp(way, -TURNS, TURNS);
    }
}
