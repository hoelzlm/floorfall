package dev.crawlmode.engine;

import dev.crawlmode.engine.save.Saved;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public final class SillyTriggers {
    private static final Map<String, String> DEATHS = Map.ofEntries(
            Map.entry("minecraft:lava", "death.lava"),
            Map.entry("minecraft:drown", "death.drown"),
            Map.entry("minecraft:cactus", "death.cactus"),
            Map.entry("minecraft:on_fire", "death.fire"),
            Map.entry("minecraft:in_fire", "death.fire"),
            Map.entry("minecraft:explosion", "death.explosion"),
            Map.entry("minecraft:player_explosion", "death.explosion"),
            Map.entry(ModId.of("blast"), "death.explosion"),
            Map.entry(ModId.of("night_train"), "death.train"),
            Map.entry("minecraft:starve", "death.starve"),
            Map.entry("minecraft:out_of_world", "death.void"),
            Map.entry("minecraft:lightning_bolt", "death.lightning"),
            Map.entry("minecraft:falling_anvil", "death.anvil"),
            Map.entry("minecraft:freeze", "death.freeze"),
            Map.entry("minecraft:sweet_berry_bush", "death.berry-bush"),
            Map.entry("minecraft:fly_into_wall", "death.wall"),
            Map.entry("minecraft:in_wall", "death.wall"));

    private static final Map<String, String> KILLS = Map.ofEntries(
            Map.entry("minecraft:chicken", "kill.chicken"),
            Map.entry("minecraft:sheep", "kill.sheep"),
            Map.entry("minecraft:cat", "kill.cat"),
            Map.entry("minecraft:bat", "kill.bat"),
            Map.entry("minecraft:pig", "kill.pig"),
            Map.entry(ModId.of("hothouse_novice_stub"), "kill.hothouse-stub"),
            Map.entry(ModId.of("hothouse_prize_specimen"), "kill.hothouse-prize"),
            Map.entry(ModId.of("hothouse_grand_collector"), "kill.hothouse-collector"),
            Map.entry(ModId.of("backlot_cardboard_cactus"), "kill.backlot-cactus"));

    private static final Map<String, String> EATS = Map.of(
            "minecraft:rotten_flesh", "eat.rotten-flesh",
            "minecraft:cake", "eat.cake",
            "minecraft:pufferfish", "eat.pufferfish");

    private static final Map<String, List<Integer>> MILESTONES = Map.of(
            "jump", List.of(100, 1000),
            "kill.grunt", List.of(10),
            "kill.any", List.of(50));

    static final String WASTED_BOX = "lootbox.poof";

    private SillyTriggers() {}

    public static Optional<String> death(String damageTypeId) {
        return Optional.ofNullable(DEATHS.get(damageTypeId));
    }

    public static Optional<String> kill(String entityTypeId) {
        return Optional.ofNullable(KILLS.get(entityTypeId));
    }

    public static Optional<String> eat(String itemId) {
        return Optional.ofNullable(EATS.get(itemId));
    }

    public static Set<String> allTriggers() {
        Set<String> all = new LinkedHashSet<>();
        all.addAll(DEATHS.values());
        all.addAll(KILLS.values());
        all.addAll(EATS.values());
        MILESTONES.forEach((kind, counts) -> counts.forEach(n -> all.add(kind + "." + n)));
        return all;
    }

    static boolean isSilly(String trigger) {
        return trigger.equals(WASTED_BOX) || allTriggers().contains(trigger);
    }

    public static final class Tally implements Saved<Tally.Snapshot> {
        public record Snapshot(Map<UUID, Map<String, Integer>> counts) {}

        private final Map<UUID, Map<String, Integer>> counts = new HashMap<>();

        public List<String> count(UUID crawler, String kind) {
            int n = counts.computeIfAbsent(crawler, c -> new HashMap<>()).merge(kind, 1, Integer::sum);
            return MILESTONES.getOrDefault(kind, List.of()).contains(n) ? List.of(kind + "." + n) : List.of();
        }

        @Override
        public Snapshot snapshot() {
            Map<UUID, Map<String, Integer>> copy = new HashMap<>();
            counts.forEach((crawler, kinds) -> copy.put(crawler, Map.copyOf(kinds)));
            return new Snapshot(copy);
        }

        @Override
        public void restore(Snapshot snapshot) {
            counts.clear();
            snapshot.counts().forEach((crawler, kinds) -> counts.put(crawler, new HashMap<>(kinds)));
        }
    }
}
