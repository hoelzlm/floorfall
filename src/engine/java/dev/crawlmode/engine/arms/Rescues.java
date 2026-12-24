package dev.crawlmode.engine.arms;

import dev.crawlmode.engine.Clock;
import dev.crawlmode.engine.save.Saved;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class Rescues implements Saved<Rescues.Snapshot> {
    public record Snapshot(Map<UUID, Long> readyAt) {
        public static final Snapshot NONE = new Snapshot(Map.of());

        public Snapshot {
            readyAt = Map.copyOf(readyAt);
        }
    }

    private final SetPower.Rescue power;
    private final Map<UUID, Long> readyAt = new HashMap<>();

    public Rescues(SetPower.Rescue power) {
        this.power = power;
    }

    public boolean rescue(UUID crawler, int piecesWorn, long now) {
        if (!ArmourSet.isComplete(piecesWorn) || now < readyAt.getOrDefault(crawler, now)) {
            return false;
        }
        readyAt.put(crawler, now + (long) power.cooldownSeconds() * Clock.TICKS_PER_SECOND);
        return true;
    }

    public void forgetAll() {
        readyAt.clear();
    }

    @Override
    public Snapshot snapshot() {
        return new Snapshot(readyAt);
    }

    @Override
    public void restore(Snapshot snapshot) {
        readyAt.clear();
        readyAt.putAll(snapshot.readyAt());
    }
}
