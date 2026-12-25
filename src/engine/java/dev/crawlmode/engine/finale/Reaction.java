package dev.crawlmode.engine.finale;

import dev.crawlmode.engine.audience.Moment;

public enum Reaction {
    BOO,
    APPLAUSE,
    GASP,
    LAUGHTER,
    OVATION;

    public static Reaction to(Moment moment) {
        return switch (moment) {
            case KILL, NEW_WEAPON, EXPLOSION_KILL, SPELL_KILL -> APPLAUSE;
            case CLOSE_CALL -> GASP;
            case OWN_BLAST, SILLY -> LAUGHTER;
            case CLOSE_KILL, MULTI_KILL, BOSS_KILL -> OVATION;
        };
    }

    public boolean throwsRoses() {
        return this == OVATION;
    }

    public Reaction orStronger(Reaction other) {
        return other != null && other.compareTo(this) > 0 ? other : this;
    }
}
