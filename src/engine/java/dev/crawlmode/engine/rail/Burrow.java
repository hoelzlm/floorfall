package dev.crawlmode.engine.rail;

public record Burrow(int ticks) {
    private static final int SETTLES = 18;
    private static final float RISES = 0.05F;

    public boolean isUnder(int tick) {
        return tick < ticks - 1;
    }

    public int settlesAt() {
        return Math.max(1, ticks - 1 - SETTLES);
    }

    public boolean travels(int tick) {
        return tick < settlesAt();
    }

    public float depth(float share) {
        return Math.clamp((1 - share) / RISES, 0F, 1F);
    }
}
