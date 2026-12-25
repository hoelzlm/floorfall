package dev.crawlmode.engine.train;

public record TrainRun(TrainLine line, boolean forwards) {
    public static final double HEIGHT = 3.4;
    public static final double CRAWLER_SHARE = 0.45;
    public static final double MONSTER_SHARE = 0.6;
    private static final Service SERVICE = Service.NIGHT_LINE;

    public TrainLine.Point start() {
        return line.at(forwards ? 0 : line.length());
    }

    public float yaw() {
        return line.towards().yaw() + (forwards ? 0 : 180);
    }

    public int lastTick() {
        return SERVICE.lastTick(line.length());
    }

    public boolean isAnnounced(double tick) {
        return SERVICE.isAnnounced(tick);
    }

    public boolean strikes(int tick, double x, double z, double halfBody) {
        double along = line.along(x, z);
        return tick <= lastTick() && line.isOnTrack(x, z)
                && SERVICE.isPassing(tick, forwards ? along : line.length() - along, halfBody);
    }
}
