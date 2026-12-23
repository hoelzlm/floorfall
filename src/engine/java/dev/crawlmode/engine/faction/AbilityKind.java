package dev.crawlmode.engine.faction;

import java.util.Optional;
import java.util.Set;

public enum AbilityKind {
    SHOOT("shoot", true, Set.of("range", "damage", "speed", "look")),
    LOB("lob", true, Set.of("range", "damage", "radius", "speed", "look")),
    CHARGE("charge", true, Set.of("range", "damage", "speed", "active")),
    SLAM("slam", true, Set.of("range", "damage", "radius")),
    JET("jet", true, Set.of("range", "damage", "active")),
    DETONATE("detonate", true, Set.of("range", "damage", "radius")),
    FADE("fade", true, Set.of("range", "active")),
    SCATTER("scatter", true, Set.of("range", "damage", "speed", "look")),
    GRASP("grasp", true, Set.of("range", "damage", "speed", "look")),
    POUNCE("pounce", true, Set.of("range", "damage", "speed", "active")),
    TOSS("toss", true, Set.of("range", "damage", "speed")),
    ERUPT("erupt", true, Set.of("range", "damage", "radius", "active")),
    WHIRL("whirl", true, Set.of("range", "damage", "radius", "active")),
    RIPPLE("ripple", true, Set.of("range", "damage", "radius", "active")),
    HEAL("heal", false, Set.of("radius", "effect")),
    RALLY("rally", false, Set.of("radius", "effect")),
    HATCH("hatch", false, Set.of("into", "after")),
    BROOD("brood", false, Set.of("into", "count", "uses")),
    LEAP("leap", true, Set.of("range", "damage", "radius", "active")),
    DIVE("dive", true, Set.of("range", "damage", "speed", "active")),
    VOLLEY("volley", true, Set.of("range", "damage", "speed", "look", "count")),
    SWARM("swarm", true, Set.of("range", "damage", "speed", "look")),
    PUDDLE("puddle", true, Set.of("range", "damage", "radius", "speed", "look", "lasts")),
    LASSO("lasso", true, Set.of("range", "damage", "speed", "look"));

    private final String key;
    private final boolean attack;
    private final Set<String> required;

    AbilityKind(String key, boolean attack, Set<String> required) {
        this.key = key;
        this.attack = attack;
        this.required = required;
    }

    public String key() {
        return key;
    }

    public boolean isAttack() {
        return attack;
    }

    Set<String> required() {
        return required;
    }

    static Optional<AbilityKind> fromKey(String key) {
        for (AbilityKind kind : values()) {
            if (kind.key.equals(key)) {
                return Optional.of(kind);
            }
        }
        return Optional.empty();
    }
}
