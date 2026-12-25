package dev.crawlmode.engine.finale;

public final class Quadrille {
    public static final int TILE = 3;
    public static final int BEAT = 26;

    public enum Figure {
        WHITE, BLACK, FILES, RANKS;

        public boolean burns(int x, int z) {
            return switch (this) {
                case WHITE -> Math.floorMod(x + z, 2) == 0;
                case BLACK -> Math.floorMod(x + z, 2) == 1;
                case FILES -> Math.floorMod(x, 2) == 0;
                case RANKS -> Math.floorMod(z, 2) == 1;
            };
        }
    }

    private Quadrille() {}

    public static Figure figure(int beat) {
        return Figure.values()[Math.floorMod(beat, Figure.values().length)];
    }

    public static int tile(double at, double edge) {
        return (int) Math.floor((at - edge) / TILE);
    }

    public static boolean isStruck(int tick) {
        return tick % BEAT == 0;
    }
}
