package dev.crawlmode.engine.finale;

import java.util.OptionalInt;

public final class Comeback {
    private enum Mood { FRESH, DOWN, SPENT }

    public enum Call { STANDS, COUNTS, OUT, RISES }

    public static final int COUNTS_TO = 3;
    public static final int BEAT = 20;
    public static final int PIN = 30;
    public static final double PIN_REACH = 1.6;
    public static final double LEFT_LYING = 0.15;
    public static final double RISES_WITH = 0.5;

    private Mood mood = Mood.FRESH;
    private int elapsed;
    private int pinned;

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

    public Call count(boolean isPinned) {
        if (!isDown()) {
            return Call.STANDS;
        }
        elapsed++;
        pinned += isPinned ? 1 : 0;
        if (pinned < PIN && elapsed < COUNTS_TO * BEAT) {
            return Call.COUNTS;
        }
        mood = Mood.SPENT;
        return pinned >= PIN ? Call.OUT : Call.RISES;
    }
}
