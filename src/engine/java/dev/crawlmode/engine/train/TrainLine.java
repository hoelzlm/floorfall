package dev.crawlmode.engine.train;

import dev.crawlmode.engine.floorgen.CellPos;
import dev.crawlmode.engine.floorgen.Side;
import java.util.List;

public record TrainLine(Side towards, double x, double z, double length, double halfWidth, List<CellPos> cells) {
    public record Point(double x, double z) {}

    double along(double atX, double atZ) {
        return (atX - x) * towards.dx + (atZ - z) * towards.dz;
    }

    private double across(double atX, double atZ) {
        return (atX - x) * towards.dz + (atZ - z) * towards.dx;
    }

    boolean isBeside(double atX, double atZ) {
        return Math.abs(across(atX, atZ)) >= halfWidth;
    }

    public boolean isOnTrack(double atX, double atZ) {
        double along = along(atX, atZ);
        return along >= 0 && along <= length && !isBeside(atX, atZ);
    }

    public Point at(double along) {
        return new Point(x + towards.dx * along, z + towards.dz * along);
    }

    public Point nearestPoint(double atX, double atZ) {
        return at(Math.clamp(along(atX, atZ), 0, length));
    }

    public Point aside(double atX, double atZ) {
        double side = across(atX, atZ) < 0 ? -1 : 1;
        return new Point(towards.dz * side, towards.dx * side);
    }
}
