package dev.crawlmode.engine.backlot;

import dev.crawlmode.engine.boss.Lair;
import java.util.List;
import java.util.stream.IntStream;

public record Recast(Lair lair, double fromX, double fromZ, double radius) {
    private static final double CLEAR_OF_THE_BLAST = 1.6;
    private static final double OFF_THE_WALL = 1.5;
    private static final int WAYS = 8;

    public record Spot(double x, double z) {}

    public Recast {
        if (radius <= 0) {
            throw new IllegalArgumentException("a recast needs a blast");
        }
    }

    public boolean strikes(double x, double z, double reach) {
        return Math.hypot(x - fromX, z - fromZ) <= radius + reach;
    }

    public List<Spot> wayOut() {
        return IntStream.range(0, WAYS)
                .mapToObj(way -> way * 2 * Math.PI / WAYS)
                .map(turn -> new Spot(fromX + Math.cos(turn) * (radius + CLEAR_OF_THE_BLAST),
                        fromZ + Math.sin(turn) * (radius + CLEAR_OF_THE_BLAST)))
                .filter(spot -> spot.x() >= lair.minX() + OFF_THE_WALL && spot.x() <= lair.maxX() - OFF_THE_WALL
                        && spot.z() >= lair.minZ() + OFF_THE_WALL && spot.z() <= lair.maxZ() - OFF_THE_WALL)
                .toList();
    }
}
