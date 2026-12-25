package dev.crawlmode.engine.finale;

public final class HotPotato<T> {
    private static final int HOLDS_AT_LEAST = 6;
    private static final int SLOWEST_TICKING = 14;
    private static final int FASTEST_TICKING = 2;

    private final int lasts;
    private T holder;
    private int elapsed;
    private int passedAt;

    public HotPotato(T holder, int lasts) {
        this.holder = holder;
        this.lasts = lasts;
    }

    public T holder() {
        return holder;
    }

    public boolean burnsDown() {
        return ++elapsed >= lasts;
    }

    public boolean pass(T from, T to) {
        if (!holder.equals(from) || from.equals(to) || elapsed - passedAt < HOLDS_AT_LEAST) {
            return false;
        }
        holder = to;
        passedAt = elapsed;
        return true;
    }

    public double left() {
        return Math.max(0, 1 - (double) elapsed / lasts);
    }

    public boolean ticksNow() {
        return elapsed % (FASTEST_TICKING + (int) Math.round((SLOWEST_TICKING - FASTEST_TICKING) * left())) == 0;
    }
}
