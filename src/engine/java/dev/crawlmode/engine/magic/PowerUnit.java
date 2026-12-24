package dev.crawlmode.engine.magic;

import java.util.Locale;

public enum PowerUnit {
    DAMAGE,
    HEALTH,
    BLOCKS,
    SECONDS,
    ENDURANCE,
    LAST_HEALTH,
    MORE_HARM,
    SHARED_HARM,
    LOST_HEALTH;

    public String key() {
        return name().toLowerCase(Locale.ROOT);
    }
}
