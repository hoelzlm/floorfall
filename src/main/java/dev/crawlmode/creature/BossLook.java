package dev.crawlmode.creature;

public record BossLook(Mood mood, int phase, boolean guarded, boolean decoy) {
    public enum Mood { CALM, ENTERING, FIGHTING, CHANGING, STAGGERED }

    public static final BossLook NONE = new BossLook(Mood.CALM, 0, false, false);
    private static final int MOODS = Mood.values().length;
    private static final int FLAGS = 4;

    int packed() {
        return (phase * MOODS + mood.ordinal()) * FLAGS + (guarded ? 1 : 0) + (decoy ? 2 : 0);
    }

    static BossLook unpack(int packed) {
        int stage = packed / FLAGS;
        return new BossLook(Mood.values()[stage % MOODS], stage / MOODS, (packed & 1) != 0, (packed & 2) != 0);
    }
}
