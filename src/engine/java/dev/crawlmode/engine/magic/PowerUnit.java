package dev.crawlmode.engine.magic;

import java.util.Locale;

public enum PowerUnit {
    DAMAGE,
    HEALTH,
    BLOCKS,
    SECONDS;

    public String key() {
        return name().toLowerCase(Locale.ROOT);
    }
}
