package dev.crawlmode.engine.boss;

import dev.crawlmode.engine.faction.Ability;

public final class SignatureRules {
    private static final int GETS_GOING_TICKS = 2;
    private static final double STOPPED_SHARE = 0.3;
    private static final int TIME_TO_DODGE_TICKS = 16;

    private SignatureRules() {}

    public static boolean rampageCrashes(Ability rampage, int tick, double covered) {
        return tick > GETS_GOING_TICKS && covered < rampage.speed() * STOPPED_SHARE;
    }

    public static int impaleLocksAt(Ability impale) {
        return impale.windup() - TIME_TO_DODGE_TICKS;
    }
}
