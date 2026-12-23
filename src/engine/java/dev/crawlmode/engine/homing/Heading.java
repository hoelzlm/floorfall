package dev.crawlmode.engine.homing;

public record Heading(double x, double y, double z) {
    Heading minus(Heading other) {
        return new Heading(x - other.x, y - other.y, z - other.z);
    }

    Heading plus(Heading other) {
        return new Heading(x + other.x, y + other.y, z + other.z);
    }

    Heading times(double factor) {
        return new Heading(x * factor, y * factor, z * factor);
    }

    double dot(Heading other) {
        return x * other.x + y * other.y + z * other.z;
    }

    double length() {
        return Math.sqrt(dot(this));
    }
}
