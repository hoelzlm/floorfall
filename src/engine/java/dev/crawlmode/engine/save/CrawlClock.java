package dev.crawlmode.engine.save;

import dev.crawlmode.engine.Clock;

public final class CrawlClock implements Clock {
    private final Clock server;
    private final long ahead;

    public CrawlClock(Clock server, long savedTicks) {
        this.server = server;
        this.ahead = savedTicks - server.nowTicks();
    }

    @Override
    public long nowTicks() {
        return server.nowTicks() + ahead;
    }
}
