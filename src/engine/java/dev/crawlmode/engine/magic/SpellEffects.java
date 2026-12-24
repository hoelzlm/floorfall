package dev.crawlmode.engine.magic;

public final class SpellEffects {
    public static final double LIGHTNING_JUMP = 7;
    public static final int CURTAIN_ABLAZE_SECONDS = 2;
    public static final double FROST_PUSH = 0.45;
    public static final double BUBBLE_PUSH = 0.35;
    public static final double DRAIN_PULL = 0.17;
    public static final double ROCK_REACH = 1.6;
    private static final double LIGHTNING_KEPT = 0.85;
    private static final double SHARE_FOR_OTHERS = 0.5;
    private static final int FROST_LEVELS = 4;
    private static final int CURTAIN_BURNS_EVERY = 10;

    private static final double MOST_APPLAUSE = 4;
    private static final double APPLAUSE_PER_TENFOLD = 0.6;
    private static final double SMALL_AUDIENCE = 1000;
    private static final double PERCENT = 100;
    private static final double MOST_SHARE = 0.75;
    private static final double MARK_ON_A_BOSS = 0.5;
    private static final double HEALTH_KEPT = 0.5;

    private SpellEffects() {}

    public static double applause(long viewers) {
        return Math.clamp(1 + APPLAUSE_PER_TENFOLD * Math.log10(Math.max(SMALL_AUDIENCE, viewers) / SMALL_AUDIENCE), 1, MOST_APPLAUSE);
    }

    private static double share(SpellStrength strength) {
        return Math.min(MOST_SHARE, strength.power() / PERCENT);
    }

    public static double markedHarm(SpellStrength strength, boolean boss) {
        return 1 + share(strength) * (boss ? MARK_ON_A_BOSS : 1);
    }

    public static double sharedHarm(SpellStrength strength, double harm) {
        return harm * share(strength);
    }

    public static double givenBack(SpellStrength strength, double healthBefore, double healthNow) {
        return Math.max(0, healthBefore - healthNow) * Math.min(1, strength.power() / PERCENT);
    }

    public static boolean canPay(SpellStrength strength, double health) {
        return health - strength.health() >= HEALTH_KEPT;
    }

    public static double lightning(SpellStrength strength, int jumps) {
        return strength.power() * Math.pow(LIGHTNING_KEPT, jumps);
    }

    public static double mending(SpellStrength strength, boolean caster) {
        return caster ? strength.power() : strength.power() * SHARE_FOR_OTHERS;
    }

    public static int frostLevel(SpellStrength strength, boolean boss) {
        return Math.max(1, (int) Math.round(FROST_LEVELS * strength.holdOn(boss)));
    }

    public static boolean curtainBurns(int tick) {
        return tick % CURTAIN_BURNS_EVERY == 1;
    }
}
