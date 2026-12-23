package dev.crawlmode.engine.audience;

import java.util.Locale;
import java.util.Optional;
import java.util.stream.Stream;

public enum Moment {
    KILL,
    NEW_WEAPON,
    EXPLOSION_KILL,
    SPELL_KILL,
    CLOSE_CALL,
    OWN_BLAST,
    CLOSE_KILL,
    MULTI_KILL,
    SILLY,
    BOSS_KILL;

    public String key() {
        return name().toLowerCase(Locale.ROOT).replace('_', '-');
    }

    static Optional<Moment> fromKey(String key) {
        return Stream.of(values()).filter(moment -> moment.key().equals(key)).findFirst();
    }
}
