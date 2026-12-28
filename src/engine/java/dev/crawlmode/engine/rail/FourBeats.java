package dev.crawlmode.engine.rail;

import dev.crawlmode.engine.faction.Ability;
import java.util.OptionalInt;

public record FourBeats(int windup, int spacing, int beats) {
    public static final double CLEARED_AT = 0.6;

    public FourBeats {
        if (beats < 1 || spacing < 1 || windup < beats * spacing) {
            throw new IllegalArgumentException("the count-in needs as long as the beats");
        }
    }

    public static FourBeats of(Ability ability) {
        int beats = ability.specials().count();
        return new FourBeats(ability.windup(), ability.active() / beats, beats);
    }

    public OptionalInt countedAt(int tick) {
        return numbered(tick - (windup - beats * spacing), tick < windup);
    }

    public OptionalInt beatAt(int tick) {
        return numbered(tick - windup, tick >= windup);
    }

    public int fallsAt(int beat) {
        return windup + beat * spacing;
    }

    public static boolean isSpared(boolean onGround, double above) {
        return !onGround && above >= CLEARED_AT;
    }

    private OptionalInt numbered(int since, boolean inTime) {
        return inTime && since >= 0 && since % spacing == 0 && since / spacing < beats
                ? OptionalInt.of(since / spacing) : OptionalInt.empty();
    }
}
