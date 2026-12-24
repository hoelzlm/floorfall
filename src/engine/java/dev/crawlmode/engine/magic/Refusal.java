package dev.crawlmode.engine.magic;

import java.util.Locale;

public enum Refusal {
    NO_SPELL,
    SAFE_ROOM,
    TRUCE,
    COOLING_DOWN,
    NOT_ENOUGH_MANA,
    NOTHING_TO_DO;

    public String key() {
        return name().toLowerCase(Locale.ROOT);
    }
}
