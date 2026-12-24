package dev.crawlmode.engine.backlot;

import dev.crawlmode.engine.boss.Lair;
import dev.crawlmode.engine.boss.Lane;
import dev.crawlmode.engine.floorgen.Side;
import java.util.List;
import java.util.stream.DoubleStream;

public record Facade(Lair lair, Side from) {
    public static final double WIDTH = 14;
    public static final double HEIGHT = 7;
    public static final double OPENING = 1.35;
    private static final double OPENING_HEIGHT = 3.5;
    private static final double[] OPENINGS = {-4.5, 0, 4.5};

    public record Opening(double x, double z) {}

    public static Facade over(Lair lair, double x, double z) {
        double east = x - lair.centreX();
        double south = z - lair.centreZ();
        if (Math.abs(east) > Math.abs(south)) {
            return new Facade(lair, east > 0 ? Side.EAST : Side.WEST);
        }
        return new Facade(lair, south > 0 ? Side.SOUTH : Side.NORTH);
    }

    public Lane falls() {
        double half = WIDTH / 2;
        return new Lane(lair.centreX() + from.dx * half, lair.centreZ() + from.dz * half, -from.dx, -from.dz, HEIGHT, half);
    }

    public List<Opening> openings() {
        Lane falls = falls();
        return DoubleStream.of(OPENINGS).mapToObj(aside -> new Opening(
                falls.x() + falls.towardsX() * OPENING_HEIGHT + falls.towardsZ() * aside,
                falls.z() + falls.towardsZ() * OPENING_HEIGHT - falls.towardsX() * aside)).toList();
    }

    public boolean strikes(double x, double z) {
        return falls().covers(x, z, 0) && openings().stream()
                .noneMatch(opening -> Math.max(Math.abs(opening.x() - x), Math.abs(opening.z() - z)) <= OPENING);
    }
}
