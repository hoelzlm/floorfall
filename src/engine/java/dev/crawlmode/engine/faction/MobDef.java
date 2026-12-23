package dev.crawlmode.engine.faction;

import java.util.List;
import java.util.Map;

public record MobDef(String factionId, Rank rank, String entity, String name, int health, int damage, int weight,
        Map<GearSlot, String> gear, List<Ability> abilities, List<String> leaves) {
    public MobDef(String factionId, Rank rank, String entity, String name, int health, int damage, int weight,
            Map<GearSlot, String> gear, List<Ability> abilities) {
        this(factionId, rank, entity, name, health, damage, weight, gear, abilities, List.of());
    }

    public int mostOffshoots() {
        return leaves.size() + abilities.stream().filter(ability -> ability.specials().bringsOffshoots())
                .mapToInt(ability -> ability.kind() == AbilityKind.HATCH ? 1 : ability.specials().count() * ability.specials().uses())
                .sum();
    }
}
