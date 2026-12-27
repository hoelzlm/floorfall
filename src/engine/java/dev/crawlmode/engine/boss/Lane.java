package dev.crawlmode.engine.boss;

public record Lane(double x, double z, double towardsX, double towardsZ, double length, double halfWidth) {
    public record Point(double x, double z) {}

    public static Lane towards(double x, double z, double targetX, double targetZ, double length, double halfWidth) {
        double distance = Math.hypot(targetX - x, targetZ - z);
        return distance == 0 ? new Lane(x, z, 0, 1, length, halfWidth)
                : new Lane(x, z, (targetX - x) / distance, (targetZ - z) / distance, length, halfWidth);
    }

    public boolean covers(double atX, double atZ, double reach) {
        double along = (atX - x) * towardsX + (atZ - z) * towardsZ;
        double aside = Math.abs((atX - x) * towardsZ - (atZ - z) * towardsX);
        return along >= -reach && along <= length + reach && aside <= halfWidth + reach;
    }

    public double yaw() {
        return Math.toDegrees(Math.atan2(-towardsX, towardsZ));
    }
}
