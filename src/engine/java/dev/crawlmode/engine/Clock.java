package dev.crawlmode.engine;

public interface Clock {
    int TICKS_PER_SECOND = 20;

    static int ticks(double seconds) {
        return (int) Math.round(seconds * TICKS_PER_SECOND);
    }

    long nowTicks();
}
