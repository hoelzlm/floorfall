package dev.crawlmode.engine.backlot;

import dev.crawlmode.engine.boss.Lair;
import dev.crawlmode.engine.boss.Lane;
import dev.crawlmode.engine.floorgen.Side;
import java.util.Comparator;
import java.util.List;
import java.util.stream.DoubleStream;
import java.util.stream.Stream;

public record Facade(Lair lair, Side from) {
    public static final double WIDTH = 14;
    public static final double HEIGHT = 7;
    public static final double OPENING = 1.35;
    private static final double OPENING_HEIGHT = 3.5;
    private static final double[] OPENINGS = {-4.5, 0, 4.5};
    private static final int SIGHT = 3;
    private static final double HIDDEN_AT_MOST = 0.5;

    public record Opening(double x, double z) {}

    @FunctionalInterface
    public interface Solid {
        boolean at(int x, int up, int z);
    }

    public static Facade over(Lair lair, double x, double z, Solid set) {
        double east = x - lair.centreX();
        double south = z - lair.centreZ();
        List<Facade> nearest = Stream.of(Side.values())
                .sorted(Comparator.comparingDouble((Side side) -> -(east * side.dx + south * side.dz)))
                .map(side -> new Facade(lair, side))
                .toList();
        return nearest.stream().filter(facade -> facade.hidden(set) <= HIDDEN_AT_MOST).findFirst()
                .orElseGet(() -> nearest.stream().min(Comparator.comparingDouble(facade -> facade.hidden(set))).orElseThrow());
    }

    private double hidden(Solid set) {
        Lane falls = falls();
        int hidden = 0;
        for (int column = 0; column < WIDTH; column++) {
            double aside = column - (WIDTH - 1) / 2;
            for (int up = 0; up < HEIGHT; up++) {
                if (isBehindSomething(set, falls, aside, up)) {
                    hidden++;
                }
            }
        }
        return hidden / (WIDTH * HEIGHT);
    }

    private static boolean isBehindSomething(Solid set, Lane falls, double aside, int up) {
        for (int row = 0; row < SIGHT; row++) {
            double x = falls.x() + falls.towardsX() * (row + 0.5) + falls.towardsZ() * aside;
            double z = falls.z() + falls.towardsZ() * (row + 0.5) - falls.towardsX() * aside;
            if (set.at((int) Math.floor(x), up, (int) Math.floor(z))) {
                return true;
            }
        }
        return false;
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
