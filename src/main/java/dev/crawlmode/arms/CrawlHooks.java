package dev.crawlmode.arms;

import java.util.UUID;

public interface CrawlHooks {
    boolean rescue(UUID crawler, int piecesWorn);

    int mana(UUID crawler);

    int maxMana(UUID crawler);

    void restoreMana(UUID crawler, double amount);
}
