package dev.crawlmode.engine.floorgen;

final class KeptFree {
    private static final int GATE_FROM = 6;
    private static final int GATE_TO = 9;
    private static final int LANE = 3;
    private static final int LAST = FloorTemplate.SIZE - 1;

    private KeptFree() {}

    static boolean in(Cell cell, int x, int z) {
        return isInALane(cell, x, z) || isOnATrack(cell, x, z) || isBesideATrader(cell, x, z)
                || cell.pos().equals(SpawnPoint.ARRIVAL_CELL) && isBeside(x, z, FloorTemplate.SIZE / 2, FloorTemplate.SIZE / 2);
    }

    private static boolean isInALane(Cell cell, int x, int z) {
        return cell.open().stream().anyMatch(side -> switch (side) {
            case NORTH -> isInFront(x, z);
            case SOUTH -> isInFront(x, LAST - z);
            case WEST -> isInFront(z, x);
            case EAST -> isInFront(z, LAST - x);
        });
    }

    private static boolean isInFront(int across, int inwards) {
        return across >= GATE_FROM && across <= GATE_TO && inwards <= LANE;
    }

    private static boolean isOnATrack(Cell cell, int x, int z) {
        return cell.template().track().filter(track -> {
            int across = track.towards().dx == 0 ? x : z;
            return across >= track.from() && across <= track.to();
        }).isPresent();
    }

    private static boolean isBesideATrader(Cell cell, int x, int z) {
        return cell.template().markers(FloorTemplate.Furniture.TRADER).stream().anyMatch(at -> isBeside(x, z, at.x(), at.z()));
    }

    private static boolean isBeside(int x, int z, int otherX, int otherZ) {
        return Math.abs(x - otherX) <= 1 && Math.abs(z - otherZ) <= 1;
    }
}
