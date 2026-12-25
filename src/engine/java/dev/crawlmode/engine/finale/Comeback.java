package dev.crawlmode.engine.finale;

import java.util.OptionalInt;

public final class Comeback {
    private enum Mood { FRESH, DOWN, SPENT }

    public static final int COUNTS_TO = 3;
    public static final int BEAT = 20;
    public static final double LEFT_LYING = 0.15;
    public static final double RISES_WITH = 0.5;

    private Mood mood = Mood.FRESH;
    private int elapsed;

    public boolean falls() {
        if (mood != Mood.FRESH) {
            return false;
        }
        mood = Mood.DOWN;
        return true;
    }

    public boolean isDown() {
        return mood == Mood.DOWN;
    }

    public OptionalInt counts() {
        return isDown() && elapsed % BEAT == 0 ? OptionalInt.of(COUNTS_TO - elapsed / BEAT) : OptionalInt.empty();
    }

    public boolean rises() {
        if (!isDown() || ++elapsed < COUNTS_TO * BEAT) {
            return false;
        }
        mood = Mood.SPENT;
        return true;
    }
}
