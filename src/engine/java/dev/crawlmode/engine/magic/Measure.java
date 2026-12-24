package dev.crawlmode.engine.magic;

import java.util.Locale;
import java.util.Optional;
import java.util.stream.Stream;

enum Measure {
    COST,
    COOLDOWN,
    POWER,
    RANGE,
    RADIUS,
    SECONDS,
    COUNT,
    HEALTH;

    String key() {
        return name().toLowerCase(Locale.ROOT);
    }

    static Optional<Measure> fromKey(String key) {
        return Stream.of(values()).filter(measure -> measure.key().equals(key)).findFirst();
    }
}
