package dev.crawlmode.engine.arms;

import dev.crawlmode.engine.Clock;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class Rescues {
    private final ArmourSet set;
    private final Map<UUID, Long> readyAt = new HashMap<>();

    public Rescues(ArmourSet set) {
        this.set = set;
    }

    public boolean rescue(UUID crawler, int piecesWorn, long now) {
        if (!set.isComplete(piecesWorn) || now < readyAt.getOrDefault(crawler, now)) {
            return false;
        }
        readyAt.put(crawler, now + (long) set.rescueCooldownSeconds() * Clock.TICKS_PER_SECOND);
        return true;
    }

    public void forgetAll() {
        readyAt.clear();
    }
}
