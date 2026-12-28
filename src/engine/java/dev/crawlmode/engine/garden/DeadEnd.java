package dev.crawlmode.engine.garden;

import dev.crawlmode.engine.boss.Lair;
import dev.crawlmode.engine.boss.Lane;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.BiPredicate;
import java.util.stream.IntStream;

public record DeadEnd(double x, double z, double radius, double gapYaw) {
    public static final double THORNS = 0.45;
    public static final double HALF_GAP_DEGREES = 32;
    private static final int BEARINGS = 16;
    private static final double PAST_THE_GAP = 1.2;
    private static final double PATH_STEP = 0.5;
    private static final double SHARES_A_RING = 1;

    public record Spot(double x, double z) {
        private double distance(double toX, double toZ) {
            return Math.hypot(toX - x, toZ - z);
        }
    }

    public static List<DeadEnd> around(Lair lair, List<Spot> victims, double radius, int turn, BiPredicate<Double, Double> open) {
        List<Spot> centres = new ArrayList<>();
        for (Spot victim : victims) {
            if (centres.stream().noneMatch(centre -> centre.distance(victim.x(), victim.z()) < radius + SHARES_A_RING)) {
                centres.add(victim);
            }
        }
        return centres.stream().map(centre -> new DeadEnd(centre.x(), centre.z(), radius,
                bearing(lair, centre, centres, radius, turn, open))).toList();
    }

    private static double bearing(Lair lair, Spot centre, List<Spot> centres, double radius, int turn, BiPredicate<Double, Double> open) {
        List<Double> bearings = IntStream.range(0, BEARINGS)
                .mapToObj(index -> Math.floorMod(turn + index, BEARINGS) * 360.0 / BEARINGS)
                .toList();
        Comparator<Double> farthestFromOthers = Comparator.comparingDouble(yaw -> {
            Spot exit = new DeadEnd(centre.x(), centre.z(), radius, yaw).exit();
            return centres.stream().filter(other -> !other.equals(centre))
                    .mapToDouble(other -> other.distance(exit.x(), exit.z())).min().orElse(0);
        });
        return bearings.stream()
                .filter(yaw -> new DeadEnd(centre.x(), centre.z(), radius, yaw).leadsOut(lair, centres, open))
                .findFirst()
                .or(() -> bearings.stream().max(farthestFromOthers))
                .orElseThrow();
    }

    private boolean leadsOut(Lair lair, List<Spot> centres, BiPredicate<Double, Double> open) {
        Spot exit = exit();
        if (!lair.holds(exit.x(), exit.z(), 0.3)) {
            return false;
        }
        if (centres.stream().anyMatch(other -> (other.x() != x || other.z() != z) && other.distance(exit.x(), exit.z()) < radius + THORNS + 0.3)) {
            return false;
        }
        Lane path = path();
        for (double along = 0; along <= path.length(); along += PATH_STEP) {
            if (!open.test(x + path.towardsX() * along, z + path.towardsZ() * along)) {
                return false;
            }
        }
        return true;
    }

    public Lane path() {
        double yaw = Math.toRadians(gapYaw);
        return new Lane(x, z, -Math.sin(yaw), Math.cos(yaw), radius + PAST_THE_GAP, radius * Math.sin(Math.toRadians(HALF_GAP_DEGREES)) / 2);
    }

    public Spot exit() {
        Lane path = path();
        return new Spot(x + path.towardsX() * path.length(), z + path.towardsZ() * path.length());
    }

    public boolean isInTheGap(double atX, double atZ) {
        double yaw = Math.toDegrees(Math.atan2(-(atX - x), atZ - z));
        double off = Math.abs(Math.floorMod(Math.round((yaw - gapYaw) * 1000), 360_000L) / 1000.0);
        return Math.min(off, 360 - off) <= HALF_GAP_DEGREES;
    }

    public boolean pricks(double atX, double atZ) {
        return Math.abs(Math.hypot(atX - x, atZ - z) - radius) <= THORNS && !isInTheGap(atX, atZ);
    }

    public boolean crushes(double atX, double atZ) {
        return Math.hypot(atX - x, atZ - z) < radius - THORNS;
    }
}
