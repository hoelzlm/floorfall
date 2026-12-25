package dev.crawlmode.engine.ending;

public record Show(Scene scene, int floor, long ticksLeft, long lasts) {
    public static final Show QUIET = new Show(Scene.QUIET, 0, 0, 0);

    public Show {
        if (ticksLeft < 0 || ticksLeft > lasts) {
            throw new IllegalArgumentException("A show of " + lasts + " ticks cannot have " + ticksLeft + " left");
        }
    }

    public Show later(long ticks) {
        return new Show(scene, floor, Math.max(0, ticksLeft - ticks), lasts);
    }

    public double progress() {
        return lasts == 0 ? 1 : 1 - (double) ticksLeft / lasts;
    }
}
