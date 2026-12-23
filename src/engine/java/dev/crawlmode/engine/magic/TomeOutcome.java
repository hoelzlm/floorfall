package dev.crawlmode.engine.magic;

import java.util.Locale;

public enum TomeOutcome {
    LEARNED(true),
    PRACTISED(true),
    MASTERED(false),
    OUTSIDE_THE_CRAWL(false);

    private final boolean spendsTheTome;

    TomeOutcome(boolean spendsTheTome) {
        this.spendsTheTome = spendsTheTome;
    }

    public boolean spendsTheTome() {
        return spendsTheTome;
    }

    public String key() {
        return name().toLowerCase(Locale.ROOT);
    }
}
