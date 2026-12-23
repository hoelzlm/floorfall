package dev.crawlmode.engine.boss;

import dev.crawlmode.engine.floorgen.CellPos;
import dev.crawlmode.engine.floorgen.FloorTemplate;

public record Lair(int minX, int minZ, int maxX, int maxZ) {
    public static final int HEIGHT = 12;
    private static final int WALL = 1;
    private static final int SUNKEN = 1;

    public static Lair around(int x, int z) {
        CellPos cell = CellPos.containing(x, z);
        return new Lair(cell.originX(), cell.originZ(), cell.originX() + FloorTemplate.SIZE, cell.originZ() + FloorTemplate.SIZE);
    }

    public boolean contains(double x, double z) {
        return x >= minX && x < maxX && z >= minZ && z < maxZ;
    }

    public boolean contains(double x, double y, double z, double floor) {
        return contains(x, z) && y >= floor - SUNKEN && y < floor + HEIGHT;
    }

    public boolean holds(double x, double z, double halfWidth) {
        return x - halfWidth >= minX + WALL && x + halfWidth <= maxX - WALL
                && z - halfWidth >= minZ + WALL && z + halfWidth <= maxZ - WALL;
    }

    public double centreX() {
        return (minX + maxX) / 2.0;
    }

    public double centreZ() {
        return (minZ + maxZ) / 2.0;
    }
}
