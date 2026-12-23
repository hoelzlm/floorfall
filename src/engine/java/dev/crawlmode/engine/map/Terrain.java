package dev.crawlmode.engine.map;

public enum Terrain {
    WALL,
    FLOOR,
    DOORWAY,
    OBSTACLE,
    TURF,
    WATER;

    public boolean walkable() {
        return this == FLOOR || this == DOORWAY || this == TURF;
    }
}
