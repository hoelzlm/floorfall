package dev.crawlmode.engine.scale;

import dev.crawlmode.engine.save.Saved;
import java.util.Collection;
import java.util.Set;
import java.util.UUID;

public final class CrawlSize implements Saved<CrawlSize.Snapshot> {
    public static final int MOST_MONSTERS_PER_ROOM = 6;
    private static final int FEWEST_MONSTERS_PER_ROOM = 3;
    private static final int CRAWLERS_PER_MONSTER = 3;

    public record Snapshot(Set<UUID> present) {
        public Snapshot {
            present = Set.copyOf(present);
        }
    }

    private Set<UUID> present = Set.of();

    public void begin(Collection<UUID> crawlers) {
        present = Set.copyOf(crawlers);
    }

    public int crawlers() {
        return Math.max(1, present.size());
    }

    public int monstersPerRoom() {
        return Math.min(MOST_MONSTERS_PER_ROOM, FEWEST_MONSTERS_PER_ROOM + (crawlers() - 1) / CRAWLERS_PER_MONSTER);
    }

    public double killWorth(Set<UUID> out, int sharers, double abundance) {
        if (crawlers() == 1) {
            return 1;
        }
        int stillIn = Math.max(sharers, (int) present.stream().filter(crawler -> !out.contains(crawler)).count());
        return stillIn / (sharers * abundance);
    }

    @Override
    public Snapshot snapshot() {
        return new Snapshot(present);
    }

    @Override
    public void restore(Snapshot snapshot) {
        present = snapshot.present();
    }
}
