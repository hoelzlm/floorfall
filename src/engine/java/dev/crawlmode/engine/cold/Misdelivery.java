package dev.crawlmode.engine.cold;

import java.util.OptionalInt;

public record Misdelivery(int parcels, int notice, int gap) {
    private static final double GRAZES = 0.25;

    public static Misdelivery within(int ticks, int parcels, int notice) {
        return new Misdelivery(parcels, notice, (ticks - notice - 1) / Math.max(1, parcels - 1));
    }

    public OptionalInt addressedAt(int tick) {
        return beat(tick);
    }

    public OptionalInt landsAt(int tick) {
        return beat(tick - notice);
    }

    private OptionalInt beat(int tick) {
        return tick >= 0 && tick % gap == 0 && tick / gap < parcels ? OptionalInt.of(tick / gap) : OptionalInt.empty();
    }

    public static boolean returnsToSender(double distance, double radius, double bodyWidth) {
        return distance <= radius + bodyWidth * GRAZES;
    }
}
