package dev.crawlmode.engine.garden;

import dev.crawlmode.engine.boss.Lair;
import dev.crawlmode.engine.boss.Lane;
import dev.crawlmode.engine.faction.Ability;

public record Turnover(Lair lair, int first, int digs, int beat) {
    public static final int QUARTERS = 4;
    private static final int WALL = 1;
    private static final int SETTLES = 4;

    public static Turnover of(Ability ability, Lair lair, double victimX, double victimZ) {
        int digs = ability.specials().count();
        int beat = (ability.active() - SETTLES) / Math.max(1, digs - 1);
        return new Turnover(lair, quarterAt(lair, victimX, victimZ), digs, beat);
    }

    private static int quarterAt(Lair lair, double x, double z) {
        boolean east = x >= lair.centreX();
        boolean south = z >= lair.centreZ();
        if (south) {
            return east ? 2 : 3;
        }
        return east ? 1 : 0;
    }

    public int quarterAt(double x, double z) {
        return quarterAt(lair, x, z);
    }

    public int dug(int dig) {
        return (first + dig) % QUARTERS;
    }

    public int behind(int dig) {
        return (first + dig + QUARTERS - 1) % QUARTERS;
    }

    public boolean digs(int dig, double x, double z) {
        return quarterAt(x, z) == dug(dig);
    }

    public Lane square(int quarter) {
        double side = (lair.maxX() - lair.minX() - 2 * WALL) / 2.0;
        double depth = (lair.maxZ() - lair.minZ() - 2 * WALL) / 2.0;
        boolean east = quarter == 1 || quarter == 2;
        boolean south = quarter >= 2;
        double middle = lair.centreX() + (east ? side : -side) / 2;
        double north = lair.centreZ() - (south ? 0 : depth);
        return new Lane(middle, north, 0, 1, depth, side / 2);
    }
}
