package dev.crawlmode.engine.floorgen;

import java.util.Locale;
import java.util.Optional;
import java.util.stream.Stream;

public enum Prop {
    SPECTATOR,
    FOOTLIGHT_FIRST,
    FOOTLIGHT_SECOND;

    static Optional<Prop> named(String name) {
        return Stream.of(values()).filter(prop -> prop.name().toLowerCase(Locale.ROOT).equals(name)).findFirst();
    }
}
