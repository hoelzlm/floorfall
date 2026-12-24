package dev.crawlmode.engine;

public final class FakeClock implements Clock {
    private long ticks;

    public void advance(long byTicks) {
        ticks += byTicks;
    }

    @Override
    public long nowTicks() {
        return ticks;
    }
}
