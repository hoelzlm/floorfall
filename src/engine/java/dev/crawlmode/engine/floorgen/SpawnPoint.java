package dev.crawlmode.engine.floorgen;

public record SpawnPoint(int x, int y, int z) {
    static final SpawnPoint ARRIVAL = new SpawnPoint(FloorTemplate.SIZE / 2, FloorLayout.FLOOR_Y + 1, FloorTemplate.SIZE / 2);
    static final CellPos ARRIVAL_CELL = CellPos.containing(ARRIVAL.x(), ARRIVAL.z());

    public CellPos cell() {
        return CellPos.containing(x, z);
    }

    double distanceTo(SpawnPoint other) {
        return Math.hypot(x - other.x, z - other.z);
    }
}
