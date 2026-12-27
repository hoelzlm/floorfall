package dev.crawlmode.engine.cold;

import dev.crawlmode.engine.boss.Lair;
import dev.crawlmode.engine.boss.Lane;
import dev.crawlmode.engine.faction.Ability;

public record Tilt(Lair lair, Edge edge, double depth, double speed, int active) {
    public static final int GRACE = 10;
    public static final int BITES_EVERY = 20;
    private static final int WALL = 1;
    private static final double AIR_FRICTION = 0.91;

    public enum Edge {
        SOUTH(0, 1),
        WEST(-1, 0),
        NORTH(0, -1),
        EAST(1, 0);

        private final int towardsX;
        private final int towardsZ;

        Edge(int towardsX, int towardsZ) {
            this.towardsX = towardsX;
            this.towardsZ = towardsZ;
        }

        public int towardsX() {
            return towardsX;
        }

        public int towardsZ() {
            return towardsZ;
        }
    }

    public static Tilt of(Ability ability, Lair lair, Edge edge) {
        return new Tilt(lair, edge, ability.radius(), ability.speed(), ability.active());
    }

    public static double pull(double speed, double friction) {
        return speed * (1 - friction * AIR_FRICTION);
    }

    public double width() {
        return lair.maxX() - lair.minX() - 2.0 * WALL;
    }

    private double reach() {
        return width() / 2;
    }

    public boolean isOnTheBrink(double x, double z) {
        return lair.contains(x, z)
                && (x - lair.centreX()) * edge.towardsX + (z - lair.centreZ()) * edge.towardsZ >= reach() - depth;
    }

    public boolean bites(int tick) {
        return tick >= GRACE && tick < active && (tick - GRACE) % BITES_EVERY == 0;
    }

    public Lane brink() {
        double middle = reach() - depth / 2;
        double x = lair.centreX() + edge.towardsX * middle;
        double z = lair.centreZ() + edge.towardsZ * middle;
        double alongX = Math.abs(edge.towardsZ);
        double alongZ = Math.abs(edge.towardsX);
        return new Lane(x - alongX * reach(), z - alongZ * reach(), alongX, alongZ, width(), depth / 2);
    }

    public double yaw() {
        return Math.toDegrees(Math.atan2(-edge.towardsX, edge.towardsZ));
    }
}
