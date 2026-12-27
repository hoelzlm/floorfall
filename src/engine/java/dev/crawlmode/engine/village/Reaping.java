package dev.crawlmode.engine.village;

import dev.crawlmode.engine.boss.Lair;
import dev.crawlmode.engine.boss.Lane;
import dev.crawlmode.engine.faction.Ability;
import java.util.List;
import java.util.stream.IntStream;

public record Reaping(Lair lair, boolean alongX, int rows, int second) {
    public static final int CUTS = 2;
    private static final int WALL = 1;
    private static final int SETTLES = 4;

    public static Reaping of(Ability ability, Lair lair, boolean alongX) {
        return new Reaping(lair, alongX, ability.specials().count(), ability.active() - SETTLES);
    }

    private double low() {
        return (alongX ? lair.minZ() : lair.minX()) + WALL;
    }

    public double width() {
        return ((alongX ? lair.maxZ() - lair.minZ() : lair.maxX() - lair.minX()) - 2 * WALL) / (double) rows;
    }

    public int rowAt(double x, double z) {
        int row = (int) Math.floor(((alongX ? z : x) - low()) / width());
        return Math.max(0, Math.min(rows - 1, row));
    }

    public boolean cuts(int cut, double x, double z) {
        return rowAt(x, z) % CUTS == cut;
    }

    public List<Lane> lanes(int cut) {
        double start = (alongX ? lair.minX() : lair.minZ()) + WALL;
        double length = (alongX ? lair.maxX() - lair.minX() : lair.maxZ() - lair.minZ()) - 2 * WALL;
        return IntStream.range(0, rows).filter(row -> row % CUTS == cut).mapToObj(row -> {
            double across = low() + (row + 0.5) * width();
            return new Lane(alongX ? start : across, alongX ? across : start, alongX ? 1 : 0, alongX ? 0 : 1, length, width() / 2);
        }).toList();
    }
}
