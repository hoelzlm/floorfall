package dev.crawlmode.engine.unboxing;

import dev.crawlmode.engine.Effect;
import dev.crawlmode.engine.LootItem;
import dev.crawlmode.engine.LootTier;
import dev.crawlmode.engine.save.Saved;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class Unboxings implements Saved<Unboxings.Snapshot> {
    public static final int TICKS_TO_FIRST_PRIZE = 30;
    public static final int TICKS_BETWEEN_PRIZES = 18;
    public static final int TICKS_BEFORE_HURRY = 15;

    private record Unboxing(List<LootItem> prizesLeft, long hurryFrom, long nextPrizeAt) {}

    public record Snapshot(Map<UUID, Unboxing> running) {
        public Snapshot {
            running = Map.copyOf(running);
        }
    }

    private final Map<UUID, Unboxing> running = new LinkedHashMap<>();

    public boolean isRunning(UUID crawler) {
        return running.containsKey(crawler);
    }

    public Effect begin(UUID crawler, LootTier tier, List<LootItem> prizes, long now) {
        if (isRunning(crawler)) {
            throw new IllegalStateException("one Loot Box at a time");
        }
        running.put(crawler, new Unboxing(List.copyOf(prizes), now + TICKS_BEFORE_HURRY, now + TICKS_TO_FIRST_PRIZE));
        return new Effect.LootBoxOpening(crawler, tier, TICKS_TO_FIRST_PRIZE);
    }

    public List<Effect> tick(long now, Set<UUID> present) {
        List<Effect> effects = new ArrayList<>();
        for (Map.Entry<UUID, Unboxing> entry : List.copyOf(running.entrySet())) {
            Unboxing unboxing = entry.getValue();
            if (present.contains(entry.getKey()) && now >= unboxing.nextPrizeAt()) {
                List<LootItem> left = unboxing.prizesLeft().subList(1, unboxing.prizesLeft().size());
                if (left.isEmpty()) {
                    running.remove(entry.getKey());
                } else {
                    running.put(entry.getKey(), new Unboxing(left, unboxing.hurryFrom(), now + TICKS_BETWEEN_PRIZES));
                }
                effects.add(new Effect.RevealPrize(entry.getKey(), unboxing.prizesLeft().getFirst(), left.isEmpty()));
            }
        }
        return effects;
    }

    public List<Effect> hurry(UUID crawler, long now) {
        Unboxing unboxing = running.get(crawler);
        return unboxing != null && now >= unboxing.hurryFrom() ? finish(crawler) : List.of();
    }

    public List<Effect> finish(UUID crawler) {
        Unboxing unboxing = running.remove(crawler);
        return unboxing == null ? List.of() : List.of(new Effect.HandOutPrizes(crawler, unboxing.prizesLeft()));
    }

    @Override
    public Snapshot snapshot() {
        return new Snapshot(running);
    }

    @Override
    public void restore(Snapshot snapshot) {
        running.clear();
        running.putAll(snapshot.running());
    }
}
