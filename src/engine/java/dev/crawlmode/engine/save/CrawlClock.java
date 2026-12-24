package dev.crawlmode.engine.save;

import dev.crawlmode.engine.Clock;

public record CrawlClock(Clock sinceServerStart, long savedTicks) implements Clock {
    @Override
    public long nowTicks() {
        return savedTicks + sinceServerStart.nowTicks();
    }
}
