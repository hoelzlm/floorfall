package dev.crawlmode.engine.faction;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

public record Offshoot(String id, String entity, String name, int health, int damage, List<Ability> abilities) {
    private static final Set<String> OPTIONS = Set.of("entity", "name", "health", "damage", "ability");

    static Offshoot parse(OptionLine line, Map<String, Ability> known) {
        String id = line.tokens().get(1);
        OptionLine.Options options = line.optionsFrom(2);
        options.allowOnly(OPTIONS);
        List<Ability> abilities = new ArrayList<>();
        for (String key : options.all("ability")) {
            Ability ability = known.get(key);
            if (ability == null) {
                throw new FactionFormatException("unknown ability '" + key + "', declare it on an 'ability' line above");
            }
            if (ability.specials().bringsOffshoots()) {
                throw new FactionFormatException("offshoot " + id + " must not bring offshoots of its own (" + key + ")");
            }
            abilities.add(ability);
        }
        return new Offshoot(id, options.id("entity"), options.text("name"), options.count("health"), options.count("damage"),
                List.copyOf(abilities));
    }
}
