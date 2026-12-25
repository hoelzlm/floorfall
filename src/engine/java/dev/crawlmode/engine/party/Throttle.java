package dev.crawlmode.engine.party;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class Throttle {
    private final long gap;
    private final Map<UUID, Long> last = new HashMap<>();

    public Throttle(long gapTicks) {
        this.gap = gapTicks;
    }

    public boolean allows(UUID who, long now) {
        Long before = last.get(who);
        if (before != null && now >= before && now - before < gap) {
            return false;
        }
        last.put(who, now);
        return true;
    }

    public void forget(UUID who) {
        last.remove(who);
    }
}
