package dev.crawlmode.engine.feat;

import java.util.Optional;

public record Credits(int place, int stillInside, int level, Optional<String> calling, long kills, long bosses, long weapons,
        long mostViewers, long crates, long coinsSpent) {
    public static Credits of(int place, int stillInside, int level, Optional<String> calling) {
        return new Credits(place, stillInside, level, calling, 0, 0, 0, 0, 0, 0);
    }

    public boolean endsTheSeason() {
        return stillInside == 0;
    }

    public String hostTopic() {
        return place == 1 ? "win" : endsTheSeason() ? "win.last" : "win.next";
    }
}
