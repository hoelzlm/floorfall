package dev.crawlmode.engine.floorgen;

import java.util.List;

public record ArrivalGuard(FloorLayout layout, List<SpawnPoint> arrivals) {
    public static final int SIGHT = 32;
    private static final int EYES = FloorLayout.FLOOR_Y + 2;
    private static final double CENTRE = 0.5;
    private static final double STEP = 0.2;

    public ArrivalGuard {
        arrivals = List.copyOf(arrivals);
    }

    public boolean keepsFree(CellPos cell) {
        return arrivals.stream().map(SpawnPoint::cell).anyMatch(arrival -> cell.equals(arrival)
                || !isVillage(arrival) && isJoined(layout.cell(arrival).orElseThrow(), cell));
    }

    private boolean isVillage(CellPos cell) {
        return layout.cell(cell).orElseThrow().template().role() == FloorTemplate.Role.VILLAGE;
    }

    private static boolean isJoined(Cell cell, CellPos other) {
        return cell.open().stream().anyMatch(side -> other.equals(cell.pos().next(side)));
    }

    public boolean isSeenFrom(int x, int z) {
        return arrivals.stream().anyMatch(arrival -> sees(x, z, arrival));
    }

    private boolean sees(int x, int z, SpawnPoint arrival) {
        double dx = arrival.x() - x;
        double dz = arrival.z() - z;
        double length = Math.hypot(dx, dz);
        if (length > SIGHT) {
            return false;
        }
        int steps = (int) Math.ceil(length / STEP);
        for (int i = 0; i <= steps; i++) {
            double part = steps == 0 ? 0 : (double) i / steps;
            if (layout.blockAt((int) Math.floor(x + CENTRE + dx * part), EYES, (int) Math.floor(z + CENTRE + dz * part)).isPresent()) {
                return false;
            }
        }
        return true;
    }
}
