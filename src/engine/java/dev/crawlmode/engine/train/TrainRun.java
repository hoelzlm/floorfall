package dev.crawlmode.engine.train;

public record TrainRun(TrainLine line, boolean forwards) {
    public static final int NOTICE = 100;
    public static final double LENGTH = 14;
    public static final double HEIGHT = 3.4;
    public static final double CRAWLER_SHARE = 0.45;
    public static final double MONSTER_SHARE = 0.6;
    private static final double SPEED = 1.3;

    public boolean isAnnounced(double tick) {
        return tick >= 0 && tick < NOTICE;
    }

    public double front(double tick) {
        return (tick - NOTICE) * SPEED;
    }

    public int lastTick() {
        return NOTICE + (int) Math.ceil((line.length() + LENGTH) / SPEED);
    }

    public boolean strikes(int tick, double x, double z, double halfBody) {
        if (tick < NOTICE || tick > lastTick() || line.isBeside(x, z)) {
            return false;
        }
        double along = line.along(x, z);
        double passed = forwards ? along : line.length() - along;
        double front = front(tick);
        return along >= 0 && along <= line.length() && passed <= front + SPEED + halfBody && passed >= front - LENGTH - halfBody;
    }
}
