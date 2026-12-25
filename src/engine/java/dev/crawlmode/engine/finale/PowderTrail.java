package dev.crawlmode.engine.finale;

import dev.crawlmode.engine.space.Vector;

public final class PowderTrail {
    private static final double STAMPS_WITHIN = 1.3;
    private static final double SAFE_SHARE = 0.12;

    private final Vector from;
    private final Vector keg;
    private boolean out;

    public PowderTrail(Vector from, Vector keg) {
        this.from = from;
        this.keg = keg;
    }

    public Vector spark(double share) {
        return from.plus(keg.minus(from).times(Math.clamp(share, 0, 1)));
    }

    public Vector keg() {
        return keg;
    }

    public boolean isOut() {
        return out;
    }

    public boolean stamp(Vector foot, double share) {
        Vector way = foot.minus(spark(share));
        if (out || share < SAFE_SHARE || Math.hypot(way.x(), way.z()) > STAMPS_WITHIN) {
            return false;
        }
        out = true;
        return true;
    }
}
