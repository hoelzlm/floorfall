package dev.crawlmode.engine.ending;

public record ShardMotion(Way way, double height, double tiltX, double tiltZ) {
    public enum Way {
        SINK, TOPPLE, RISE
    }

    public record Pose(double up, double tiltX, double tiltZ) {}

    private static final double GRAVITY = 0.022;
    private static final double CREAKS = 6;
    private static final double LIFTS = 34;
    private static final double DRIFT = 0.012;
    private static final double LEANS = 26;

    public Pose at(double age) {
        double since = Math.max(0, age);
        return switch (way) {
            case SINK -> pose(-fallen(Math.max(0, since - CREAKS)) - 0.35 * Math.min(1, since / CREAKS), eased(since / LEANS));
            case TOPPLE -> pose(-fallen(Math.max(0, since - LEANS)) * 0.6 - 0.5 * Math.min(1, since / LEANS), eased(since / LEANS / 1.6));
            case RISE -> pose(height * eased(since / LIFTS) + DRIFT * since + 0.12 * Math.sin(since / 5) * Math.min(1, since / LIFTS), eased(since / LIFTS) + DRIFT * since);
        };
    }

    private Pose pose(double up, double lean) {
        return new Pose(0 + up, 0 + tiltX * lean, 0 + tiltZ * lean);
    }

    public static double fallen(double ticks) {
        return GRAVITY * ticks * ticks;
    }

    private static double eased(double share) {
        double at = Math.clamp(share, 0, 1);
        return at * at * (3 - 2 * at);
    }
}
