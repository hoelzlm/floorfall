package dev.crawlmode.engine.map;

import dev.crawlmode.engine.floorgen.CellPos;
import dev.crawlmode.engine.floorgen.FloorTemplate;
import java.util.List;

public record MapTile(CellPos pos, List<Terrain> terrain) {
    public static final int COLUMNS = FloorTemplate.SIZE * FloorTemplate.SIZE;

    public MapTile {
        terrain = List.copyOf(terrain);
        if (terrain.size() != COLUMNS) {
            throw new IllegalArgumentException("A map tile has " + COLUMNS + " columns, not " + terrain.size());
        }
    }

    public Terrain at(int x, int z) {
        return terrain.get(z * FloorTemplate.SIZE + x);
    }
}
