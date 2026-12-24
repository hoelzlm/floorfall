package dev.crawlmode.engine.boss;

import java.util.ArrayList;
import java.util.List;

public record Carom(List<Lane> lanes) {
    public interface Floor {
        boolean isFree(double x, double z);
    }

    public record Point(double x, double z, double yaw) {}

    private static final double STEP = 0.2;

    public static Carom slide(Floor floor, Lane first, int rebounds) {
        List<Lane> lanes = new ArrayList<>();
        double x = first.x();
        double z = first.z();
        double towardsX = first.towardsX();
        double towardsZ = first.towardsZ();
        double fromX = x;
        double fromZ = z;
        double left = first.length();
        while (left > 0) {
            double nextX = x + towardsX * STEP;
            double nextZ = z + towardsZ * STEP;
            if (floor.isFree(nextX, nextZ)) {
                x = nextX;
                z = nextZ;
                left -= STEP;
                continue;
            }
            addLane(lanes, new Lane(fromX, fromZ, towardsX, towardsZ, Math.hypot(x - fromX, z - fromZ), first.halfWidth()));
            if (lanes.size() > rebounds) {
                return new Carom(List.copyOf(lanes));
            }
            boolean blockedX = !floor.isFree(nextX, z);
            boolean blockedZ = !floor.isFree(x, nextZ);
            towardsX = blockedX || !blockedZ ? -towardsX : towardsX;
            towardsZ = blockedZ || !blockedX ? -towardsZ : towardsZ;
            fromX = x;
            fromZ = z;
            left -= STEP;
        }
        addLane(lanes, new Lane(fromX, fromZ, towardsX, towardsZ, Math.hypot(x - fromX, z - fromZ), first.halfWidth()));
        return new Carom(List.copyOf(lanes));
    }

    private static void addLane(List<Lane> lanes, Lane lane) {
        if (lane.length() > 0) {
            lanes.add(lane);
        }
    }

    public double length() {
        return lanes.stream().mapToDouble(Lane::length).sum();
    }

    public Point at(double way) {
        double left = way;
        for (Lane lane : lanes) {
            if (left <= lane.length()) {
                return new Point(lane.x() + lane.towardsX() * left, lane.z() + lane.towardsZ() * left, lane.yaw());
            }
            left -= lane.length();
        }
        Lane last = lanes.getLast();
        return new Point(last.x() + last.towardsX() * last.length(), last.z() + last.towardsZ() * last.length(), last.yaw());
    }
}
