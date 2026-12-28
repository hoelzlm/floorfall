package dev.crawlmode.engine.works;

import dev.crawlmode.engine.boss.Lair;
import dev.crawlmode.engine.boss.Lane;
import java.util.function.IntUnaryOperator;

public record Polarity(Lair lair, boolean splitAlongX, boolean redIsLow) {
    public enum Pole { RED, BLUE }

    private static final int WALL = 1;

    public static Polarity of(Lair lair, IntUnaryOperator random) {
        return new Polarity(lair, random.applyAsInt(2) == 0, random.applyAsInt(2) == 0);
    }

    public Pole at(double x, double z) {
        boolean low = splitAlongX ? z < lair.centreZ() : x < lair.centreX();
        return low == redIsLow ? Pole.RED : Pole.BLUE;
    }

    public boolean hurls(Pole charge, double x, double z) {
        return at(x, z) == charge;
    }

    public Lane half(Pole pole) {
        boolean low = (pole == Pole.RED) == redIsLow;
        double middle = splitAlongX ? lair.centreZ() : lair.centreX();
        double edge = low ? (splitAlongX ? lair.minZ() : lair.minX()) + WALL : (splitAlongX ? lair.maxZ() : lair.maxX()) - WALL;
        double across = (middle + edge) / 2;
        double halfWidth = Math.abs(middle - edge) / 2;
        double from = (splitAlongX ? lair.minX() : lair.minZ()) + WALL;
        double length = (splitAlongX ? lair.maxX() - lair.minX() : lair.maxZ() - lair.minZ()) - 2 * WALL;
        return splitAlongX ? new Lane(from, across, 1, 0, length, halfWidth) : new Lane(across, from, 0, 1, length, halfWidth);
    }
}
