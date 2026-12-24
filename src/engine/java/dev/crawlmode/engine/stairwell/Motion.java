package dev.crawlmode.engine.stairwell;

public enum Motion {
    RISES,
    PARTS;

    public static final int TICKS = 70;
    private static final double SHUDDER = 0.12;

    public static double openShare(double ticks) {
        double share = Math.clamp(ticks / TICKS, 0, 1);
        double eased = share * share * (3 - 2 * share);
        return share == 1 ? 1 : Math.min(eased, Math.max(share - SHUDDER, 0) / (1 - SHUDDER));
    }

    public boolean frees(int column, int row, int width, int height, double ticks) {
        double open = openShare(ticks);
        return switch (this) {
            case RISES -> open * height >= row + 1;
            case PARTS -> open * width / 2 >= Math.abs(column + 0.5 - width / 2.0) + 0.5;
        };
    }
}
