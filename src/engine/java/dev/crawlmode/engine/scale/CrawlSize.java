package dev.crawlmode.engine.scale;

import dev.crawlmode.engine.save.Saved;

public final class CrawlSize implements Saved<CrawlSize.Snapshot> {
    public static final int MOST_MONSTERS_PER_ROOM = 6;
    private static final int FEWEST_MONSTERS_PER_ROOM = 3;
    private static final int CRAWLERS_PER_MONSTER = 3;

    public record Snapshot(int crawlers) {}

    private int crawlers = 1;

    public void begin(int present) {
        crawlers = Math.max(1, present);
    }

    public int crawlers() {
        return crawlers;
    }

    public int monstersPerRoom() {
        return Math.min(MOST_MONSTERS_PER_ROOM, FEWEST_MONSTERS_PER_ROOM + (crawlers - 1) / CRAWLERS_PER_MONSTER);
    }

    public double killWorth(int out, int sharers, double abundance) {
        if (crawlers == 1) {
            return 1;
        }
        int stillIn = Math.max(sharers, crawlers - out);
        return stillIn / (sharers * abundance);
    }

    @Override
    public Snapshot snapshot() {
        return new Snapshot(crawlers);
    }

    @Override
    public void restore(Snapshot snapshot) {
        crawlers = snapshot.crawlers();
    }
}
