package dev.crawlmode.engine.cold;

import java.util.OptionalInt;

public record Carving(int cuts, int gap, boolean fromTheLeft) {
    private static final double APART = 40;

    public double turn(int cut) {
        double turn = (cut - (cuts - 1) / 2.0) * APART;
        return fromTheLeft ? turn : -turn;
    }

    public int fallsAt(int cut) {
        return cut * gap;
    }

    public OptionalInt cutAt(int tick) {
        return tick >= 0 && tick % gap == 0 && tick / gap < cuts ? OptionalInt.of(tick / gap) : OptionalInt.empty();
    }
}
