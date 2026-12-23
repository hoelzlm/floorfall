package dev.crawlmode.engine.progression;

import java.util.Optional;
import java.util.stream.Stream;

public enum Stat {
    MIGHT("might"),
    AGILITY("agility"),
    VIGOR("vigor"),
    WITS("wits"),
    PRESENCE("presence");

    private final String key;

    Stat(String key) {
        this.key = key;
    }

    public String key() {
        return key;
    }

    public static Optional<Stat> fromKey(String key) {
        return Stream.of(values()).filter(stat -> stat.key.equals(key)).findFirst();
    }
}
