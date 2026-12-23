package dev.crawlmode.engine.boss;

import dev.crawlmode.engine.content.DataFormatException;
import java.util.Locale;

public enum BossBar {
    PINK, BLUE, RED, GREEN, YELLOW, PURPLE, WHITE;

    static BossBar parse(String key) {
        try {
            return valueOf(key.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new DataFormatException("unknown bar colour '" + key + "'");
        }
    }
}
