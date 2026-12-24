package dev.crawlmode.engine.cold;

import dev.crawlmode.engine.boss.Lane;
import java.util.ArrayList;
import java.util.List;

public record SnowSpiral(List<Lane> sides, double speed) {
    private static final List<Lap> LAPS = List.of(new Lap(5.6, 0.7), new Lap(3.4, 0.85), new Lap(1.2, 1));
    private static final int SIDES = 4;

    private record Lap(double out, double size) {}

    public record Spot(double x, double z, int side) {}

    public SnowSpiral {
        sides = List.copyOf(sides);
    }

    public static SnowSpiral around(double x, double z, int firstCorner, boolean clockwise, double radius, double speed) {
        List<Lane> sides = new ArrayList<>();
        int step = clockwise ? 1 : -1;
        for (int side = 0; side < LAPS.size() * SIDES; side++) {
            Lap lap = LAPS.get(side / SIDES);
            Lap next = LAPS.get(Math.min((side + 1) / SIDES, LAPS.size() - 1));
            double fromX = x + lap.out() * cornerX(firstCorner + side * step);
            double fromZ = z + lap.out() * cornerZ(firstCorner + side * step);
            double toX = x + next.out() * cornerX(firstCorner + (side + 1) * step);
            double toZ = z + next.out() * cornerZ(firstCorner + (side + 1) * step);
            sides.add(Lane.towards(fromX, fromZ, toX, toZ, Math.hypot(toX - fromX, toZ - fromZ), radius * lap.size()));
        }
        return new SnowSpiral(sides, speed);
    }

    private static int cornerX(int corner) {
        int at = Math.floorMod(corner, SIDES);
        return at == 1 || at == 2 ? 1 : -1;
    }

    private static int cornerZ(int corner) {
        return Math.floorMod(corner, SIDES) >= 2 ? 1 : -1;
    }

    public double length() {
        return sides.stream().mapToDouble(Lane::length).sum();
    }

    public int ticks() {
        return (int) Math.ceil(length() / speed);
    }

    public int reachesAt(int side) {
        return (int) (sides.subList(0, side).stream().mapToDouble(Lane::length).sum() / speed);
    }

    public Spot at(int tick) {
        double left = Math.min(tick * speed, length());
        int side = 0;
        while (side < sides.size() - 1 && left > sides.get(side).length()) {
            left -= sides.get(side).length();
            side++;
        }
        Lane lane = sides.get(side);
        double along = Math.min(left, lane.length());
        return new Spot(lane.x() + lane.towardsX() * along, lane.z() + lane.towardsZ() * along, side);
    }
}
