package dev.crawlmode.engine.arms;

public record Point(double x, double y, double z) {
    public double distanceTo(Point other) {
        return minus(other).length();
    }

    Point minus(Point other) {
        return new Point(x - other.x, y - other.y, z - other.z);
    }

    double length() {
        return Math.sqrt(dot(this));
    }

    double dot(Point other) {
        return x * other.x + y * other.y + z * other.z;
    }
}
