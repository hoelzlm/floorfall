package dev.crawlmode.engine.arcade;

import dev.crawlmode.engine.boss.Lair;
import dev.crawlmode.engine.boss.Lane;
import dev.crawlmode.engine.faction.Ability;
import java.util.List;
import java.util.stream.Stream;

public record Crosshair(Lair lair, int windup, double glide, double halfWidth) {
    public static final int STANDS_STILL_FOR = 24;
    public static final double CROSSING_FACTOR = 1.5;
    private static final double STEP_ASIDE = 3;
    private static final double OFF_THE_WALL = 1.5;

    public enum Hit { NONE, LINE, CROSSING }

    public record Point(double x, double z) {}

    public Crosshair {
        if (windup <= STANDS_STILL_FOR || glide <= 0 || halfWidth <= 0) {
            throw new IllegalArgumentException("a crosshair glides before it stands still");
        }
    }

    public static Crosshair of(Ability ability, Lair lair) {
        return new Crosshair(lair, ability.windup(), ability.speed(), ability.radius());
    }

    public boolean glides(int tick) {
        return tick < windup - STANDS_STILL_FOR;
    }

    public Point follow(Point from, Point victim) {
        return new Point(within(step(from.x(), victim.x()), lair.minX(), lair.maxX()),
                within(step(from.z(), victim.z()), lair.minZ(), lair.maxZ()));
    }

    public Lane eastward(Point at) {
        return new Lane(lair.minX(), at.z(), 1, 0, lair.maxX() - lair.minX(), halfWidth);
    }

    public Lane southward(Point at) {
        return new Lane(at.x(), lair.minZ(), 0, 1, lair.maxZ() - lair.minZ(), halfWidth);
    }

    public Hit hits(Point at, double x, double z, double reach) {
        boolean east = eastward(at).covers(x, z, reach);
        boolean south = southward(at).covers(x, z, reach);
        if (east && south) {
            return Hit.CROSSING;
        }
        return east || south ? Hit.LINE : Hit.NONE;
    }

    public List<Point> aside(Point at) {
        return Stream.of(new Point(-STEP_ASIDE, -STEP_ASIDE), new Point(STEP_ASIDE, -STEP_ASIDE),
                        new Point(-STEP_ASIDE, STEP_ASIDE), new Point(STEP_ASIDE, STEP_ASIDE))
                .map(way -> new Point(at.x() + way.x(), at.z() + way.z()))
                .filter(spot -> spot.x() >= lair.minX() + OFF_THE_WALL && spot.x() <= lair.maxX() - OFF_THE_WALL
                        && spot.z() >= lair.minZ() + OFF_THE_WALL && spot.z() <= lair.maxZ() - OFF_THE_WALL)
                .toList();
    }

    private double step(double from, double to) {
        return from + Math.clamp(to - from, -glide, glide);
    }

    private static double within(double value, int min, int max) {
        return Math.clamp(value, min + 1.0, max - 1.0);
    }
}
