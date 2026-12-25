package dev.crawlmode.engine.ending;

import dev.crawlmode.engine.Clock;

public final class Loop {
    private long waits;

    public boolean startsNow(double strength, boolean isHeard) {
        waits = Math.max(0, waits - 1);
        if (strength <= 0 || isHeard || waits > 0) {
            return false;
        }
        waits = Clock.TICKS_PER_SECOND;
        return true;
    }
}
