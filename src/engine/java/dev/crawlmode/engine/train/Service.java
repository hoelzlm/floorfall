package dev.crawlmode.engine.train;

public enum Service {
    NIGHT_LINE(100, 14, 1.3),
    EXPRESS(0, 7, 1.6),
    CALLED(20, 7, 1.6);

    private final int notice;
    private final double length;
    private final double speed;

    Service(int notice, double length, double speed) {
        this.notice = notice;
        this.length = length;
        this.speed = speed;
    }

    public double length() {
        return length;
    }

    double speed() {
        return speed;
    }

    public boolean isAnnounced(double tick) {
        return tick >= 0 && tick < notice;
    }

    public double notice(double tick) {
        return notice == 0 ? 1 : Math.clamp(tick / notice, 0, 1);
    }

    public double front(double tick) {
        return (tick - notice) * speed;
    }

    public int lastTick(double way) {
        return notice + (int) Math.ceil((way + length) / speed);
    }

    public boolean isPassing(int tick, double along, double halfBody) {
        return tick >= notice && along <= front(tick) + speed + halfBody && along >= front(tick) - length - halfBody;
    }
}
