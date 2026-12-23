package dev.crawlmode.engine.boss;

import dev.crawlmode.engine.faction.Surroundings;

public interface BossScene extends Surroundings {
    boolean crawlerInLair();

    boolean seesACrawler();

    long now();
}
