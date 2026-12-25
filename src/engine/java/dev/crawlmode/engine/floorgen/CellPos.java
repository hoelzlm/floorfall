package dev.crawlmode.engine.floorgen;

public record CellPos(int x, int z) {
    public static CellPos containing(int blockX, int blockZ) {
        return new CellPos(Math.floorDiv(blockX, FloorTemplate.SIZE), Math.floorDiv(blockZ, FloorTemplate.SIZE));
    }

    public int originX() {
        return x * FloorTemplate.SIZE;
    }

    public int originZ() {
        return z * FloorTemplate.SIZE;
    }

    public double middleX() {
        return originX() + FloorTemplate.SIZE / 2.0;
    }

    public double middleZ() {
        return originZ() + FloorTemplate.SIZE / 2.0;
    }

    public double distanceFromMiddle(double atX, double atZ) {
        return Math.max(Math.abs(atX - middleX()), Math.abs(atZ - middleZ()));
    }
}
