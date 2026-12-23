package dev.crawlmode.engine.progression;

import java.util.Optional;
import java.util.stream.Stream;

public enum Bonus {
    MELEE_DAMAGE("melee-damage", Stat.MIGHT),
    MOVEMENT_SPEED("movement-speed", Stat.AGILITY),
    ATTACK_SPEED("attack-speed", Stat.AGILITY),
    MAX_HEALTH("max-health", Stat.VIGOR),
    MAX_MANA("max-mana", Stat.WITS),
    MANA_REGENERATION("mana-regeneration", Stat.WITS),
    SPELL_POWER("spell-power", Stat.WITS),
    AUDIENCE_GROWTH("audience-growth", Stat.PRESENCE),
    PRICE_DISCOUNT("price-discount", Stat.PRESENCE);

    private final String key;
    private final Stat stat;

    Bonus(String key, Stat stat) {
        this.key = key;
        this.stat = stat;
    }

    public String key() {
        return key;
    }

    public Stat stat() {
        return stat;
    }

    static Optional<Bonus> fromKey(String key) {
        return Stream.of(values()).filter(bonus -> bonus.key.equals(key)).findFirst();
    }
}
