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

    private SpellEffects() {}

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
