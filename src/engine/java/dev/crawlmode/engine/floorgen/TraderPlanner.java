package dev.crawlmode.engine.floorgen;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

public final class TraderPlanner {
    private TraderPlanner() {}

    public static List<TraderSpot> plan(FloorLayout layout, List<String> traders) {
        Map<Integer, Cell> villages = new TreeMap<>();
        for (Cell cell : layout.cells()) {
            if (cell.template().role() == FloorTemplate.Role.VILLAGE) {
                villages.merge(cell.area(), cell, (known, next) -> next.pos().equals(SpawnPoint.ARRIVAL_CELL) ? next : known);
            }
        }
        List<TraderSpot> spots = new ArrayList<>();
        for (Cell cell : villages.values()) {
            FloorTemplate.Marker marker = cell.template().markers(FloorTemplate.Furniture.TRADER).getFirst();
            spots.add(new TraderSpot(traders.get(spots.size() % traders.size()), cell.pos(), cell.pos().originX() + marker.x(),
                    FloorLayout.FLOOR_Y + marker.y(), cell.pos().originZ() + marker.z()));
        }
        return List.copyOf(spots);
    }
}
